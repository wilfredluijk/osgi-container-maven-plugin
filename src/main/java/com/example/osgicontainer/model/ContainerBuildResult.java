package com.example.osgicontainer.model;

import java.nio.file.Path;

public final class ContainerBuildResult {

    private final String containerName;
    private final String imageTag;
    private final String containerId;
    private final Path executableJar;

    public ContainerBuildResult(String containerName, String imageTag, String containerId, Path executableJar) {
        this.containerName = containerName;
        this.imageTag = imageTag;
        this.containerId = containerId;
        this.executableJar = executableJar;
    }

    public String containerName() {
        return containerName;
    }

    public String imageTag() {
        return imageTag;
    }

    public String containerId() {
        return containerId;
    }

    public Path executableJar() {
        return executableJar;
    }
}
