package com.example.osgicontainer.docker;

import java.nio.file.Path;

public record DockerBuildContextRequest(
        Path containerFile,
        Path executableJar,
        Path archiveFile,
        String dockerfileName,
        String executableJarEntryName) {

    public DockerBuildContextRequest {
        if (containerFile == null) {
            throw new IllegalArgumentException("containerFile must not be null");
        }
        if (executableJar == null) {
            throw new IllegalArgumentException("executableJar must not be null");
        }
        if (archiveFile == null) {
            throw new IllegalArgumentException("archiveFile must not be null");
        }
        if (dockerfileName == null || dockerfileName.isBlank()) {
            throw new IllegalArgumentException("dockerfileName must not be blank");
        }
        if (executableJarEntryName == null || executableJarEntryName.isBlank()) {
            throw new IllegalArgumentException("executableJarEntryName must not be blank");
        }
    }
}
