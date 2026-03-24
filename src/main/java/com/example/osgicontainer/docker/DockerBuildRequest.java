package com.example.osgicontainer.docker;

import java.nio.file.Path;

public final class DockerBuildRequest {

    private final String imageTag;
    private final Path contextDirectory;
    private final String dockerfileName;

    public DockerBuildRequest(String imageTag, Path contextDirectory, String dockerfileName) {
        if (imageTag == null || imageTag.isBlank()) {
            throw new IllegalArgumentException("imageTag must not be blank");
        }
        if (contextDirectory == null) {
            throw new IllegalArgumentException("contextDirectory must not be null");
        }
        if (dockerfileName == null || dockerfileName.isBlank()) {
            throw new IllegalArgumentException("dockerfileName must not be blank");
        }
        this.imageTag = imageTag;
        this.contextDirectory = contextDirectory;
        this.dockerfileName = dockerfileName;
    }

    public String imageTag() {
        return imageTag;
    }

    public Path contextDirectory() {
        return contextDirectory;
    }

    public String dockerfileName() {
        return dockerfileName;
    }
}
