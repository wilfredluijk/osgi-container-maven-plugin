package com.example.osgicontainer.docker;

import com.example.osgicontainer.logging.PluginLogger;
import com.example.osgicontainer.util.SimpleTarArchiveWriter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class DockerBuildContextPreparerTest {

    @TempDir
    Path tempDir;

    @Test
    void createsTarArchiveContainingContainerfileAndExecutableJar() throws Exception {
        Path containerFile = Files.writeString(tempDir.resolve("Containerfile"), "FROM scratch");
        Path executableJar = Files.writeString(tempDir.resolve("application.jar"), "jar-bytes");
        Path archive = tempDir.resolve("docker-context.tar");

        DockerBuildContextPreparer preparer = new DockerBuildContextPreparer(new SimpleTarArchiveWriter(), new NoOpLogger());
        Path archiveFile = preparer.prepare(new DockerBuildContextRequest(
                containerFile,
                executableJar,
                archive,
                "Containerfile",
                "application.jar"));

        String tarText = Files.readString(archiveFile, StandardCharsets.ISO_8859_1);
        assertTrue(Files.exists(archiveFile));
        assertTrue(tarText.contains("Containerfile"));
        assertTrue(tarText.contains("application.jar"));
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
