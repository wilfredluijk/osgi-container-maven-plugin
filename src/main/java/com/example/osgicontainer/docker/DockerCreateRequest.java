package com.example.osgicontainer.docker;

import java.util.List;
import java.util.Map;

public final class DockerCreateRequest {

    private final String containerName;
    private final String imageTag;
    private final Map<String, String> environment;
    private final Map<String, String> labels;
    private final List<String> command;

    public DockerCreateRequest(
            String containerName,
            String imageTag,
            Map<String, String> environment,
            Map<String, String> labels,
            List<String> command) {
        if (containerName == null || containerName.isBlank()) {
            throw new IllegalArgumentException("containerName must not be blank");
        }
        if (imageTag == null || imageTag.isBlank()) {
            throw new IllegalArgumentException("imageTag must not be blank");
        }
        this.containerName = containerName;
        this.imageTag = imageTag;
        this.environment = environment == null ? Map.of() : Map.copyOf(environment);
        this.labels = labels == null ? Map.of() : Map.copyOf(labels);
        this.command = command == null ? List.of() : List.copyOf(command);
    }

    public String containerName() {
        return containerName;
    }

    public String imageTag() {
        return imageTag;
    }

    public Map<String, String> environment() {
        return environment;
    }

    public Map<String, String> labels() {
        return labels;
    }

    public List<String> command() {
        return command;
    }
}
