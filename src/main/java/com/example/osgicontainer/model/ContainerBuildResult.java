package com.example.osgicontainer.model;

import java.nio.file.Path;

public record ContainerBuildResult(String containerName, String imageTag, String containerId, Path executableJar) {
}
