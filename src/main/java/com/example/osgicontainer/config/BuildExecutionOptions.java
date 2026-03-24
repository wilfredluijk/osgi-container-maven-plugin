package com.example.osgicontainer.config;

import com.example.osgicontainer.model.ArtifactCoordinate;

import java.nio.file.Path;
import java.time.Duration;

public record BuildExecutionOptions(
        Path descriptorFile,
        Path descriptorDirectory,
        Path defaultContainerFile,
        Path outputDirectory,
        String bndCommand,
        ArtifactCoordinate frameworkCoordinate,
        String runtimeExecutionEnvironment,
        boolean resolveTransitively,
        boolean createContainers,
        boolean startContainers,
        String dockerHost,
        String dockerApiVersion,
        Duration dockerConnectTimeout,
        String executableJarName) {

    public BuildExecutionOptions {
        descriptorFile = require(descriptorFile, "descriptorFile");
        descriptorDirectory = require(descriptorDirectory, "descriptorDirectory");
        defaultContainerFile = require(defaultContainerFile, "defaultContainerFile");
        outputDirectory = require(outputDirectory, "outputDirectory");
        bndCommand = requireString(bndCommand, "bndCommand");
        frameworkCoordinate = require(frameworkCoordinate, "frameworkCoordinate");
        runtimeExecutionEnvironment = requireString(runtimeExecutionEnvironment, "runtimeExecutionEnvironment");
        dockerConnectTimeout = dockerConnectTimeout == null ? Duration.ofSeconds(30) : dockerConnectTimeout;
        executableJarName = requireString(executableJarName, "executableJarName");
    }

    private static <T> T require(T value, String fieldName) {
        if (value == null) {
            throw new IllegalArgumentException(fieldName + " must not be null");
        }
        return value;
    }

    private static String requireString(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return value;
    }
}
