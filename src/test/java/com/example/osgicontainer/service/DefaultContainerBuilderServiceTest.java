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
import com.example.osgicontainer.json.ContainerSpecReader;
import com.example.osgicontainer.logging.PluginLogger;
import com.example.osgicontainer.maven.ArtifactResolutionServiceException;
import com.example.osgicontainer.maven.ArtifactResolver;
import com.example.osgicontainer.model.ArtifactCoordinate;
import com.example.osgicontainer.model.ContainerBuildResult;
import com.example.osgicontainer.model.ContainerDescriptor;
import com.example.osgicontainer.model.ContainerSpec;
import com.example.osgicontainer.model.ResolvedArtifact;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class DefaultContainerBuilderServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void orchestratesArtifactResolutionPackagingAndDockerCalls() throws Exception {
        Path descriptor = Files.writeString(tempDir.resolve("containers.json"), "{}");
        Path containerFile = Files.writeString(tempDir.resolve("Containerfile"), "FROM scratch");
        Path outputDirectory = tempDir.resolve("target");
        Path executableJar = Files.writeString(tempDir.resolve("application.jar"), "jar");
        Path contextDirectory = Files.createDirectory(tempDir.resolve("context"));

        ContainerDescriptor container = new ContainerDescriptor();
        container.setName("orders");
        container.setStartContainer(true);
        container.setArtifacts(List.of(ArtifactCoordinate.parse("com.acme:orders-app:1.0.0")));
        container.setEnvironment(Map.of("JAVA_OPTS", "-Xmx256m"));

        ContainerSpec spec = new ContainerSpec();
        spec.setContainers(List.of(container));

        FakeArtifactResolver artifactResolver = new FakeArtifactResolver(tempDir.resolve("resolved.jar"));
        FakeExecutableJarBuilder executableJarBuilder = new FakeExecutableJarBuilder(executableJar);
        FakeDockerContextPreparer dockerContextPreparer = new FakeDockerContextPreparer(contextDirectory);
        FakeContainerEngineClient containerEngineClient = new FakeContainerEngineClient();

        DefaultContainerBuilderService service = new DefaultContainerBuilderService(
                new StaticContainerSpecReader(spec),
                artifactResolver,
                executableJarBuilder,
                dockerContextPreparer,
                containerEngineClient,
                new NoOpLogger());

        BuildExecutionOptions options = new BuildExecutionOptions(
                descriptor,
                descriptor.getParent(),
                containerFile,
                outputDirectory,
                "bnd",
                "buildah",
                "podman",
                ArtifactCoordinate.parse("org.apache.felix:org.apache.felix.framework:7.0.5"),
                "JavaSE-11",
                false,
                true,
                true,
                "http://localhost:2375",
                "v1.43",
                Duration.ofSeconds(30),
                "application.jar",
                "docker-http");

        List<ContainerBuildResult> results = service.buildContainers(options);

        assertEquals(1, results.size());
        assertEquals("orders:latest", results.get(0).imageTag());
        assertNotNull(results.get(0).containerId());
        assertEquals(executableJar, results.get(0).executableJar());
        assertEquals("orders:latest", containerEngineClient.buildRequest.imageTag());
        assertEquals("orders", containerEngineClient.createRequest.containerName());
        assertEquals("created-orders", containerEngineClient.startedContainerId);
        assertEquals(executableJar, executableJarBuilder.lastRequestOutput());
        assertEquals("application.jar", dockerContextPreparer.lastRequest.executableJarEntryName());
    }

    private static final class StaticContainerSpecReader implements ContainerSpecReader {

        private final ContainerSpec spec;

        private StaticContainerSpecReader(ContainerSpec spec) {
            this.spec = spec;
        }

        @Override
        public ContainerSpec read(Path descriptorFile) {
            return spec;
        }
    }

    private static final class FakeArtifactResolver implements ArtifactResolver {

        private FakeArtifactResolver(Path resolvedFile) {
        }

        @Override
        public List<ResolvedArtifact> resolveArtifacts(List<ArtifactCoordinate> coordinates, Path outputDirectory, boolean includeTransitive)
                throws ArtifactResolutionServiceException {
            try {
                Files.createDirectories(outputDirectory);
                Path file = Files.writeString(outputDirectory.resolve("orders-app-1.0.0.jar"), "bundle");
                return List.of(new ResolvedArtifact(coordinates.get(0), file));
            } catch (IOException e) {
                throw new ArtifactResolutionServiceException("failed", e);
            }
        }

        @Override
        public ResolvedArtifact resolveArtifact(ArtifactCoordinate coordinate, Path outputDirectory)
                throws ArtifactResolutionServiceException {
            try {
                Files.createDirectories(outputDirectory);
                Path file = Files.writeString(outputDirectory.resolve("org.apache.felix.framework-7.0.5.jar"), "framework");
                return new ResolvedArtifact(coordinate, file);
            } catch (IOException e) {
                throw new ArtifactResolutionServiceException("failed", e);
            }
        }
    }

    private static final class FakeExecutableJarBuilder implements ExecutableJarBuilder {

        private final Path executableJar;
        private BndPackageRequest lastRequest;

        private FakeExecutableJarBuilder(Path executableJar) {
            this.executableJar = executableJar;
        }

        @Override
        public Path buildExecutableJar(BndPackageRequest request) throws ExecutableJarBuildException {
            this.lastRequest = request;
            return executableJar;
        }

        private Path lastRequestOutput() {
            return executableJar;
        }
    }

    private static final class FakeDockerContextPreparer implements DockerContextPreparer {

        private final Path contextDirectory;
        private DockerBuildContextRequest lastRequest;

        private FakeDockerContextPreparer(Path contextDirectory) {
            this.contextDirectory = contextDirectory;
        }

        @Override
        public Path prepare(DockerBuildContextRequest request) {
            this.lastRequest = request;
            return contextDirectory;
        }
    }

    private static final class FakeContainerEngineClient implements ContainerEngineClient {

        private DockerBuildRequest buildRequest;
        private DockerCreateRequest createRequest;
        private String startedContainerId;

        @Override
        public void buildImage(DockerBuildRequest request) {
            this.buildRequest = request;
        }

        @Override
        public String createContainer(DockerCreateRequest request) {
            this.createRequest = request;
            return "created-orders";
        }

        @Override
        public void startContainer(String containerId) {
            this.startedContainerId = containerId;
        }
    }

    private static final class NoOpLogger implements PluginLogger {

        @Override
        public void info(String message) {
        }

        @Override
        public void warn(String message) {
        }

        @Override
        public void debug(String message) {
        }

        @Override
        public void error(String message) {
        }

        @Override
        public void error(String message, Throwable error) {
        }
    }
}
