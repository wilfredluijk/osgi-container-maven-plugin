package com.example.osgicontainer.buildah;

import com.example.osgicontainer.docker.DockerBuildRequest;
import com.example.osgicontainer.docker.DockerCreateRequest;
import com.example.osgicontainer.logging.PluginLogger;
import com.example.osgicontainer.util.ProcessExecutionException;
import com.example.osgicontainer.util.ProcessRequest;
import com.example.osgicontainer.util.ProcessResult;
import com.example.osgicontainer.util.ProcessRunner;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BuildahContainerEngineClientTest {

    @TempDir
    Path tempDir;

    @Test
    void usesBuildahForBuildAndPodmanForContainerLifecycle() throws Exception {
        CapturingProcessRunner processRunner = new CapturingProcessRunner();
        BuildahContainerEngineClient client = new BuildahContainerEngineClient(
                processRunner,
                new NoOpLogger(),
                "buildah",
                "podman");

        client.buildImage(new DockerBuildRequest("acme/orders:latest", tempDir, "Containerfile"));
        String containerId = client.createContainer(new DockerCreateRequest(
                "orders",
                "acme/orders:latest",
                Map.of("JAVA_OPTS", "-Xmx256m"),
                Map.of("app", "orders"),
                List.of("java", "-jar", "/opt/app/application.jar")));
        client.startContainer(containerId);

        assertEquals(List.of("buildah", "bud", "--tag", "acme/orders:latest", "--file", "Containerfile", tempDir.toString()),
                processRunner.commands.get(0));
        assertEquals(List.of(
                        "podman", "create", "--name", "orders",
                        "--env", "JAVA_OPTS=-Xmx256m",
                        "--label", "app=orders",
                        "acme/orders:latest",
                        "java", "-jar", "/opt/app/application.jar"),
                processRunner.commands.get(1));
        assertEquals(List.of("podman", "start", "created-orders"), processRunner.commands.get(2));
        assertEquals("created-orders", containerId);
    }

    private static final class CapturingProcessRunner implements ProcessRunner {

        private final List<List<String>> commands = new ArrayList<List<String>>();

        @Override
        public ProcessResult run(ProcessRequest request) throws ProcessExecutionException {
            commands.add(request.command());
            if (!commands.isEmpty() && "create".equals(request.command().get(1))) {
                return new ProcessResult(0, List.of("created-orders"));
            }
            return new ProcessResult(0, List.of());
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
