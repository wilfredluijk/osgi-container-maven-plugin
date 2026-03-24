package com.example.osgicontainer.docker;

import java.nio.file.Path;

public final class DockerBuildContextRequest {

    private final Path containerFile;
    private final Path executableJar;
    private final Path contextDirectory;
    private final String dockerfileName;
    private final String executableJarEntryName;

    public DockerBuildContextRequest(
            Path containerFile,
            Path executableJar,
            Path contextDirectory,
            String dockerfileName,
            String executableJarEntryName) {
        if (containerFile == null) {
            throw new IllegalArgumentException("containerFile must not be null");
        }
        if (executableJar == null) {
            throw new IllegalArgumentException("executableJar must not be null");
        }
        if (contextDirectory == null) {
            throw new IllegalArgumentException("contextDirectory must not be null");
        }
        if (dockerfileName == null || dockerfileName.isBlank()) {
            throw new IllegalArgumentException("dockerfileName must not be blank");
        }
        if (executableJarEntryName == null || executableJarEntryName.isBlank()) {
            throw new IllegalArgumentException("executableJarEntryName must not be blank");
        }
        this.containerFile = containerFile;
        this.executableJar = executableJar;
        this.contextDirectory = contextDirectory;
        this.dockerfileName = dockerfileName;
        this.executableJarEntryName = executableJarEntryName;
    }

    public Path containerFile() {
        return containerFile;
    }

    public Path executableJar() {
        return executableJar;
    }

    public Path contextDirectory() {
        return contextDirectory;
    }

    public String dockerfileName() {
        return dockerfileName;
    }

    public String executableJarEntryName() {
        return executableJarEntryName;
    }
}
