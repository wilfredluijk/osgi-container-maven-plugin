package com.example.osgicontainer.bnd;

import com.example.osgicontainer.model.ResolvedArtifact;

import java.nio.file.Path;
import java.util.List;

public record BndPackageRequest(
        String containerName,
        Path workingDirectory,
        List<ResolvedArtifact> bundles,
        ResolvedArtifact framework,
        String runtimeExecutionEnvironment,
        String bndCommand,
        String executableJarName) {

    public BndPackageRequest {
        if (containerName == null || containerName.isBlank()) {
            throw new IllegalArgumentException("containerName must not be blank");
        }
        if (workingDirectory == null) {
            throw new IllegalArgumentException("workingDirectory must not be null");
        }
        if (bundles == null || bundles.isEmpty()) {
            throw new IllegalArgumentException("bundles must not be empty");
        }
        if (framework == null) {
            throw new IllegalArgumentException("framework must not be null");
        }
        if (runtimeExecutionEnvironment == null || runtimeExecutionEnvironment.isBlank()) {
            throw new IllegalArgumentException("runtimeExecutionEnvironment must not be blank");
        }
        if (bndCommand == null || bndCommand.isBlank()) {
            throw new IllegalArgumentException("bndCommand must not be blank");
        }
        if (executableJarName == null || executableJarName.isBlank()) {
            throw new IllegalArgumentException("executableJarName must not be blank");
        }
        bundles = List.copyOf(bundles);
    }
}
