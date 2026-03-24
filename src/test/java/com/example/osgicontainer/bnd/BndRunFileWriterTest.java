package com.example.osgicontainer.bnd;

import com.example.osgicontainer.model.ArtifactCoordinate;
import com.example.osgicontainer.model.ResolvedArtifact;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class BndRunFileWriterTest {

    @TempDir
    Path tempDir;

    @Test
    void writesFileBasedRunFrameworkAndRunBundles() throws Exception {
        Path artifactsDir = tempDir.resolve("artifacts");
        Files.createDirectories(artifactsDir);

        Path frameworkJar = Files.writeString(artifactsDir.resolve("org.apache.felix.framework-7.0.5.jar"), "framework");
        Path bundleJar = Files.writeString(artifactsDir.resolve("orders-app-1.0.0.jar"), "bundle");

        BndPackageRequest request = new BndPackageRequest(
                "orders",
                tempDir,
                List.of(new ResolvedArtifact(ArtifactCoordinate.parse("com.acme:orders-app:1.0.0"), bundleJar)),
                new ResolvedArtifact(ArtifactCoordinate.parse("org.apache.felix:org.apache.felix.framework:7.0.5"), frameworkJar),
                "JavaSE-17",
                "bnd",
                "application.jar");

        Path bndrunFile = new BndRunFileWriter().write(request);
        String content = Files.readString(bndrunFile);

        assertTrue(content.contains("-runfw: artifacts/org.apache.felix.framework-7.0.5.jar;version=file"));
        assertTrue(content.contains("-runbundles: \\"));
        assertTrue(content.contains("artifacts/orders-app-1.0.0.jar;version=file"));
        assertTrue(content.contains("-runnoreferences: true"));
    }
}
