package com.example.osgicontainer.docker;

import java.util.List;
import java.util.Map;

public record DockerCreateRequest(
        String containerName,
        String imageTag,
        Map<String, String> environment,
        Map<String, String> labels,
        List<String> command) {

    public DockerCreateRequest {
        if (containerName == null || containerName.isBlank()) {
            throw new IllegalArgumentException("containerName must not be blank");
        }
        if (imageTag == null || imageTag.isBlank()) {
            throw new IllegalArgumentException("imageTag must not be blank");
        }
        environment = environment == null ? Map.of() : Map.copyOf(environment);
        labels = labels == null ? Map.of() : Map.copyOf(labels);
        command = command == null ? List.of() : List.copyOf(command);
    }
}
