package com.example.osgicontainer.model;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ContainerDescriptor {

    private String name;
    private List<ArtifactCoordinate> artifacts = new ArrayList<>();
    private String imageTag;
    private String containerName;
    private String containerFile;
    private Map<String, String> environment = new LinkedHashMap<>();
    private Map<String, String> labels = new LinkedHashMap<>();
    private List<String> command = new ArrayList<>();
    private Boolean createContainer;
    private Boolean startContainer;

    public void validate() {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Container name must not be blank");
        }
        if (artifacts == null || artifacts.isEmpty()) {
            throw new IllegalArgumentException("Container '" + name + "' must declare at least one artifact");
        }
    }

    public String effectiveImageTag() {
        return imageTag == null || imageTag.isBlank() ? name + ":latest" : imageTag;
    }

    public String effectiveContainerName() {
        return containerName == null || containerName.isBlank() ? name : containerName;
    }

    public boolean shouldCreateContainer(boolean defaultValue) {
        return createContainer == null ? defaultValue : createContainer;
    }

    public boolean shouldStartContainer(boolean defaultValue) {
        return startContainer == null ? defaultValue : startContainer;
    }

    public Path resolveContainerFile(Path defaultContainerFile, Path descriptorDirectory) {
        String candidate = containerFile == null || containerFile.isBlank() ? null : containerFile;
        if (candidate == null) {
            return defaultContainerFile;
        }

        Path raw = Path.of(candidate);
        return raw.isAbsolute() ? raw : descriptorDirectory.resolve(raw).normalize();
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public List<ArtifactCoordinate> getArtifacts() {
        return artifacts == null ? List.of() : List.copyOf(artifacts);
    }

    public void setArtifacts(List<ArtifactCoordinate> artifacts) {
        this.artifacts = artifacts;
    }

    public String getImageTag() {
        return imageTag;
    }

    public void setImageTag(String imageTag) {
        this.imageTag = imageTag;
    }

    public String getContainerName() {
        return containerName;
    }

    public void setContainerName(String containerName) {
        this.containerName = containerName;
    }

    public String getContainerFile() {
        return containerFile;
    }

    public void setContainerFile(String containerFile) {
        this.containerFile = containerFile;
    }

    public Map<String, String> getEnvironment() {
        return environment == null ? Map.of() : Map.copyOf(environment);
    }

    public void setEnvironment(Map<String, String> environment) {
        this.environment = environment;
    }

    public Map<String, String> getLabels() {
        return labels == null ? Map.of() : Map.copyOf(labels);
    }

    public void setLabels(Map<String, String> labels) {
        this.labels = labels;
    }

    public List<String> getCommand() {
        return command == null ? List.of() : List.copyOf(command);
    }

    public void setCommand(List<String> command) {
        this.command = command;
    }

    public Boolean getCreateContainer() {
        return createContainer;
    }

    public void setCreateContainer(Boolean createContainer) {
        this.createContainer = createContainer;
    }

    public Boolean getStartContainer() {
        return startContainer;
    }

    public void setStartContainer(Boolean startContainer) {
        this.startContainer = startContainer;
    }
}
