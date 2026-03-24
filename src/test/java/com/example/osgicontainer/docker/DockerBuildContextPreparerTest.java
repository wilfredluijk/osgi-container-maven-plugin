package com.example.osgicontainer.docker;

import com.example.osgicontainer.logging.PluginLogger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DockerBuildContextPreparerTest {

    @TempDir
    Path tempDir;

    @Test
    void createsDirectoryContainingContainerfileAndExecutableJar() throws Exception {
        Path containerFile = Files.writeString(tempDir.resolve("Containerfile"), "FROM scratch");
        Path executableJar = Files.writeString(tempDir.resolve("application.jar"), "jar-bytes");
        Path contextDirectory = tempDir.resolve("context");

        DockerBuildContextPreparer preparer = new DockerBuildContextPreparer(new NoOpLogger());
        Path preparedDirectory = preparer.prepare(new DockerBuildContextRequest(
                containerFile,
                executableJar,
                contextDirectory,
                "Containerfile",
                "application.jar"));

        assertEquals(contextDirectory, preparedDirectory);
        assertTrue(Files.exists(preparedDirectory.resolve("Containerfile")));
        assertTrue(Files.exists(preparedDirectory.resolve("application.jar")));
        assertEquals("FROM scratch", Files.readString(preparedDirectory.resolve("Containerfile")));
        assertEquals("jar-bytes", Files.readString(preparedDirectory.resolve("application.jar")));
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
