package com.example.osgicontainer.docker;

import java.nio.file.Path;

public record DockerBuildRequest(String imageTag, Path contextArchive, String dockerfileName) {

    public DockerBuildRequest {
        if (imageTag == null || imageTag.isBlank()) {
            throw new IllegalArgumentException("imageTag must not be blank");
        }
        if (contextArchive == null) {
            throw new IllegalArgumentException("contextArchive must not be null");
        }
        if (dockerfileName == null || dockerfileName.isBlank()) {
            throw new IllegalArgumentException("dockerfileName must not be blank");
        }
    }
}
