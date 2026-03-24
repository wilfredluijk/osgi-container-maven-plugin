package com.example.osgicontainer.service;

import com.example.osgicontainer.bnd.BndPackageRequest;
import com.example.osgicontainer.bnd.ExecutableJarBuildException;
import com.example.osgicontainer.bnd.ExecutableJarBuilder;
import com.example.osgicontainer.config.BuildExecutionOptions;
import com.example.osgicontainer.docker.DockerBuildContextRequest;
import com.example.osgicontainer.docker.DockerBuildRequest;
import com.example.osgicontainer.docker.DockerContextPreparer;
import com.example.osgicontainer.docker.DockerCreateRequest;
import com.example.osgicontainer.engine.ContainerEngineClient;
import com.example.osgicontainer.engine.ContainerEngineException;
import com.example.osgicontainer.json.ContainerSpecReader;
import com.example.osgicontainer.logging.PluginLogger;
import com.example.osgicontainer.maven.ArtifactResolutionServiceException;
import com.example.osgicontainer.maven.ArtifactResolver;
import com.example.osgicontainer.model.ContainerBuildResult;
import com.example.osgicontainer.model.ContainerDescriptor;
import com.example.osgicontainer.model.ContainerSpec;
import com.example.osgicontainer.model.ResolvedArtifact;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class DefaultContainerBuilderService implements ContainerBuilderService {

    private final ContainerSpecReader containerSpecReader;
    private final ArtifactResolver artifactResolver;
    private final ExecutableJarBuilder executableJarBuilder;
    private final DockerContextPreparer dockerContextPreparer;
    private final ContainerEngineClient containerEngineClient;
    private final PluginLogger logger;

    public DefaultContainerBuilderService(
            ContainerSpecReader containerSpecReader,
            ArtifactResolver artifactResolver,
            ExecutableJarBuilder executableJarBuilder,
            DockerContextPreparer dockerContextPreparer,
            ContainerEngineClient containerEngineClient,
            PluginLogger logger) {
        this.containerSpecReader = containerSpecReader;
        this.artifactResolver = artifactResolver;
        this.executableJarBuilder = executableJarBuilder;
        this.dockerContextPreparer = dockerContextPreparer;
        this.containerEngineClient = containerEngineClient;
        this.logger = logger;
    }

    @Override
    public List<ContainerBuildResult> buildContainers(BuildExecutionOptions options) throws ContainerBuildServiceException {
        try {
            Files.createDirectories(options.outputDirectory());
            ContainerSpec spec = containerSpecReader.read(options.descriptorFile());
            spec.validate();

            List<ContainerBuildResult> results = new ArrayList<>();
            for (ContainerDescriptor container : spec.getContainers()) {
                results.add(buildSingleContainer(container, options));
            }
            return results;
        } catch (IOException e) {
            throw new ContainerBuildServiceException("Could not read the container descriptor", e);
        } catch (IllegalArgumentException e) {
            throw new ContainerBuildServiceException("The container descriptor is invalid: " + e.getMessage(), e);
        }
    }

    private ContainerBuildResult buildSingleContainer(ContainerDescriptor container, BuildExecutionOptions options)
            throws ContainerBuildServiceException {
        container.validate();

        Path containerWorkDirectory = options.outputDirectory().resolve(sanitizeName(container.getName()));
        Path artifactDirectory = containerWorkDirectory.resolve("artifacts");

        try {
            Files.createDirectories(artifactDirectory);
            Path containerFile = container.resolveContainerFile(options.defaultContainerFile(), options.descriptorDirectory());
            if (!Files.exists(containerFile)) {
                throw new ContainerBuildServiceException(
                        "Container file does not exist for container '" + container.getName() + "': " + containerFile);
            }

            logger.info("Preparing container '" + container.getName() + "'");
            List<ResolvedArtifact> bundles = artifactResolver.resolveArtifacts(
                    container.getArtifacts(), artifactDirectory, options.resolveTransitively());
            ResolvedArtifact framework = artifactResolver.resolveArtifact(options.frameworkCoordinate(), artifactDirectory);

            Path executableJar = executableJarBuilder.buildExecutableJar(new BndPackageRequest(
                    container.getName(),
                    containerWorkDirectory,
                    bundles,
                    framework,
                    options.runtimeExecutionEnvironment(),
                    options.bndCommand(),
                    options.executableJarName()));

            Path buildContextDirectory = dockerContextPreparer.prepare(new DockerBuildContextRequest(
                    containerFile,
                    executableJar,
                    containerWorkDirectory.resolve("image-context"),
                    containerFile.getFileName().toString(),
                    "application.jar"));

            String imageTag = container.effectiveImageTag();
            containerEngineClient.buildImage(new DockerBuildRequest(
                    imageTag,
                    buildContextDirectory,
                    containerFile.getFileName().toString()));

            String containerId = null;
            if (container.shouldCreateContainer(options.createContainers())) {
                containerId = containerEngineClient.createContainer(new DockerCreateRequest(
                        container.effectiveContainerName(),
                        imageTag,
                        container.getEnvironment(),
                        container.getLabels(),
                        container.getCommand()));

                if (container.shouldStartContainer(options.startContainers())) {
                    containerEngineClient.startContainer(containerId);
                }
            }

            return new ContainerBuildResult(container.getName(), imageTag, containerId, executableJar);
        } catch (IOException e) {
            throw new ContainerBuildServiceException("Could not prepare the working directory for " + container.getName(), e);
        } catch (ArtifactResolutionServiceException e) {
            throw new ContainerBuildServiceException("Artifact resolution failed for " + container.getName(), e);
        } catch (ExecutableJarBuildException e) {
            throw new ContainerBuildServiceException("Executable jar build failed for " + container.getName(), e);
        } catch (ContainerEngineException e) {
            throw new ContainerBuildServiceException("Container engine step failed for " + container.getName(), e);
        } catch (IllegalArgumentException e) {
            throw new ContainerBuildServiceException("Invalid container configuration for " + container.getName() + ": " + e.getMessage(), e);
        }
    }

    private static String sanitizeName(String containerName) {
        return containerName.replaceAll("[^A-Za-z0-9._-]", "_");
    }
}
