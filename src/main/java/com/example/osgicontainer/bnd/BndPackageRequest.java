package com.example.osgicontainer.bnd;

import com.example.osgicontainer.model.ResolvedArtifact;

import java.nio.file.Path;
import java.util.List;

public final class BndPackageRequest {

    private final String containerName;
    private final Path workingDirectory;
    private final List<ResolvedArtifact> bundles;
    private final ResolvedArtifact framework;
    private final String runtimeExecutionEnvironment;
    private final String bndCommand;
    private final String executableJarName;

    public BndPackageRequest(
            String containerName,
            Path workingDirectory,
            List<ResolvedArtifact> bundles,
            ResolvedArtifact framework,
            String runtimeExecutionEnvironment,
            String bndCommand,
            String executableJarName) {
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
        this.containerName = containerName;
        this.workingDirectory = workingDirectory;
        this.bundles = List.copyOf(bundles);
        this.framework = framework;
        this.runtimeExecutionEnvironment = runtimeExecutionEnvironment;
        this.bndCommand = bndCommand;
        this.executableJarName = executableJarName;
    }

    public String containerName() {
        return containerName;
    }

    public Path workingDirectory() {
        return workingDirectory;
    }

    public List<ResolvedArtifact> bundles() {
        return bundles;
    }

    public ResolvedArtifact framework() {
        return framework;
    }

    public String runtimeExecutionEnvironment() {
        return runtimeExecutionEnvironment;
    }

    public String bndCommand() {
        return bndCommand;
    }

    public String executableJarName() {
        return executableJarName;
    }
}
