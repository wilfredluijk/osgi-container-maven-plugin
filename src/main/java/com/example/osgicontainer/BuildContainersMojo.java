package com.example.osgicontainer;

import com.example.osgicontainer.bnd.BndExecutableJarBuilder;
import com.example.osgicontainer.bnd.BndRunFileWriter;
import com.example.osgicontainer.bnd.ExecutableJarBuilder;
import com.example.osgicontainer.buildah.BuildahContainerEngineClient;
import com.example.osgicontainer.config.BuildExecutionOptions;
import com.example.osgicontainer.docker.DockerBuildContextPreparer;
import com.example.osgicontainer.docker.DockerClientConfig;
import com.example.osgicontainer.docker.DockerContextPreparer;
import com.example.osgicontainer.docker.HttpDockerClient;
import com.example.osgicontainer.docker.PodmanUnixSocketDockerClient;
import com.example.osgicontainer.engine.ContainerEngineClient;
import com.example.osgicontainer.engine.ContainerEngineType;
import com.example.osgicontainer.json.ContainerSpecReader;
import com.example.osgicontainer.json.JacksonContainerSpecReader;
import com.example.osgicontainer.json.JsonMapperFactory;
import com.example.osgicontainer.logging.MavenPluginLogger;
import com.example.osgicontainer.logging.PluginLogger;
import com.example.osgicontainer.maven.ArtifactResolver;
import com.example.osgicontainer.maven.MavenArtifactResolver;
import com.example.osgicontainer.model.ArtifactCoordinate;
import com.example.osgicontainer.model.ContainerBuildResult;
import com.example.osgicontainer.service.ContainerBuildServiceException;
import com.example.osgicontainer.service.ContainerBuilderService;
import com.example.osgicontainer.service.DefaultContainerBuilderService;
import com.example.osgicontainer.util.ProcessBuilderRunner;
import com.example.osgicontainer.util.ProcessRunner;
import com.example.osgicontainer.util.SimpleTarArchiveWriter;
import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugins.annotations.Component;
import org.apache.maven.plugins.annotations.LifecyclePhase;
import org.apache.maven.plugins.annotations.Mojo;
import org.apache.maven.plugins.annotations.Parameter;
import org.eclipse.aether.RepositorySystem;
import org.eclipse.aether.RepositorySystemSession;
import org.eclipse.aether.repository.RemoteRepository;

import java.io.File;
import java.net.http.HttpClient;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

@Mojo(name = "build-containers", defaultPhase = LifecyclePhase.PACKAGE, threadSafe = true)
public final class BuildContainersMojo extends AbstractMojo {

    @Parameter(property = "osgi.container.descriptorFile", required = true)
    private File descriptorFile;

    @Parameter(property = "osgi.container.containerFile", required = true)
    private File containerFile;

    @Parameter(property = "osgi.container.outputDirectory", defaultValue = "${project.build.directory}/osgi-containers")
    private File outputDirectory;

    @Parameter(property = "osgi.container.frameworkCoordinate",
            defaultValue = "org.apache.felix:org.apache.felix.framework:7.0.5")
    private String frameworkCoordinate;

    @Parameter(property = "osgi.container.runtimeExecutionEnvironment", defaultValue = "JavaSE-11")
    private String runtimeExecutionEnvironment;

    @Parameter(property = "osgi.container.resolveTransitively", defaultValue = "false")
    private boolean resolveTransitively;

    @Parameter(property = "osgi.container.createContainers", defaultValue = "true")
    private boolean createContainers;

    @Parameter(property = "osgi.container.startContainers", defaultValue = "false")
    private boolean startContainers;

    @Parameter(property = "osgi.container.dockerHost")
    private String dockerHost;

    @Parameter(property = "osgi.container.dockerApiVersion")
    private String dockerApiVersion;

    @Parameter(property = "osgi.container.dockerConnectTimeoutSeconds", defaultValue = "30")
    private int dockerConnectTimeoutSeconds;

    @Parameter(property = "osgi.container.executableJarName", defaultValue = "application.jar")
    private String executableJarName;

    @Parameter(property = "osgi.container.bndCommand", defaultValue = "bnd")
    private String bndCommand;

    @Parameter(property = "osgi.container.buildahCommand", defaultValue = "buildah")
    private String buildahCommand;

    @Parameter(property = "osgi.container.podmanCommand", defaultValue = "podman")
    private String podmanCommand;

    @Parameter(property = "osgi.container.containerEngine", defaultValue = "podman-unix")
    private String containerEngine;

    @Parameter(defaultValue = "${project.basedir}", readonly = true, required = true)
    private File projectBaseDirectory;

    @Parameter(defaultValue = "${repositorySystemSession}", readonly = true, required = true)
    private RepositorySystemSession repositorySystemSession;

    @Parameter(defaultValue = "${project.remoteProjectRepositories}", readonly = true, required = true)
    private List<RemoteRepository> remoteRepositories;

    @Component
    private RepositorySystem repositorySystem;

    @Override
    public void execute() throws MojoExecutionException {
        PluginLogger logger = new MavenPluginLogger(getLog());
        try {
            BuildExecutionOptions options = buildOptions();
            validateInputFiles(options);

            ContainerSpecReader containerSpecReader = new JacksonContainerSpecReader(JsonMapperFactory.create());
            ArtifactResolver artifactResolver = new MavenArtifactResolver(
                    repositorySystem,
                    repositorySystemSession,
                    remoteRepositories,
                    logger);
            ProcessRunner processRunner = new ProcessBuilderRunner(logger);
            ExecutableJarBuilder executableJarBuilder = new BndExecutableJarBuilder(
                    processRunner,
                    new BndRunFileWriter(),
                    logger);
            DockerContextPreparer dockerContextPreparer = new DockerBuildContextPreparer(logger);
            ContainerEngineClient containerEngineClient = createContainerEngineClient(options, processRunner, logger);
            ContainerBuilderService containerBuilderService = new DefaultContainerBuilderService(
                    containerSpecReader,
                    artifactResolver,
                    executableJarBuilder,
                    dockerContextPreparer,
                    containerEngineClient,
                    logger);

            List<ContainerBuildResult> results = containerBuilderService.buildContainers(options);
            for (ContainerBuildResult result : results) {
                logger.info("Built container '" + result.containerName() + "' as image " + result.imageTag()
                        + " using executable jar " + result.executableJar()
                        + (result.containerId() == null ? "" : " and created Docker container " + result.containerId()));
            }
        } catch (IllegalArgumentException e) {
            throw new MojoExecutionException("Invalid plugin configuration: " + e.getMessage(), e);
        } catch (ContainerBuildServiceException e) {
            throw new MojoExecutionException("Could not build OSGi containers", e);
        }
    }

    private BuildExecutionOptions buildOptions() {
        Path descriptorPath = resolveAgainstProjectBase(descriptorFile);
        Path defaultContainerFile = resolveAgainstProjectBase(containerFile);
        Path targetDirectory = resolveAgainstProjectBase(outputDirectory);
        Path descriptorDirectory = descriptorPath.getParent() == null ? projectBaseDirectory.toPath() : descriptorPath.getParent();

        return new BuildExecutionOptions(
                descriptorPath,
                descriptorDirectory,
                defaultContainerFile,
                targetDirectory,
                bndCommand,
                buildahCommand,
                podmanCommand,
                ArtifactCoordinate.parse(frameworkCoordinate),
                runtimeExecutionEnvironment,
                resolveTransitively,
                createContainers,
                startContainers,
                dockerHost,
                dockerApiVersion,
                Duration.ofSeconds(dockerConnectTimeoutSeconds),
                executableJarName,
                containerEngine);
    }

    private void validateInputFiles(BuildExecutionOptions options) throws MojoExecutionException {
        if (!Files.exists(options.descriptorFile())) {
            throw new MojoExecutionException("Descriptor file does not exist: " + options.descriptorFile());
        }
        if (!Files.exists(options.defaultContainerFile())) {
            throw new MojoExecutionException("Container file does not exist: " + options.defaultContainerFile());
        }
    }

    private Path resolveAgainstProjectBase(File file) {
        Path path = file.toPath();
        if (path.isAbsolute()) {
            return path.normalize();
        }
        return projectBaseDirectory.toPath().resolve(path).normalize();
    }

    private ContainerEngineClient createContainerEngineClient(
            BuildExecutionOptions options,
            ProcessRunner processRunner,
            PluginLogger logger) {
        ContainerEngineType engineType = ContainerEngineType.from(options.containerEngine());
        SimpleTarArchiveWriter tarArchiveWriter = new SimpleTarArchiveWriter();

        switch (engineType) {
            case DOCKER_HTTP:
                return new HttpDockerClient(
                        HttpClient.newBuilder()
                                .connectTimeout(options.dockerConnectTimeout())
                                .build(),
                        DockerClientConfig.fromHttpHost(
                                options.dockerHost(),
                                options.dockerApiVersion(),
                                options.dockerConnectTimeout()),
                        JsonMapperFactory.create(),
                        tarArchiveWriter,
                        logger);
            case PODMAN_UNIX:
                return new PodmanUnixSocketDockerClient(
                        DockerClientConfig.fromPodmanUnixSocket(
                                options.dockerHost(),
                                options.dockerApiVersion(),
                                options.dockerConnectTimeout()),
                        JsonMapperFactory.create(),
                        tarArchiveWriter,
                        logger);
            case BUILDAH:
                return new BuildahContainerEngineClient(
                        processRunner,
                        logger,
                        options.buildahCommand(),
                        options.podmanCommand());
            default:
                throw new IllegalArgumentException("Unsupported container engine " + engineType.configValue());
        }
    }
}
