package com.example.osgicontainer.config;

import com.example.osgicontainer.model.ArtifactCoordinate;

import java.nio.file.Path;
import java.time.Duration;

public final class BuildExecutionOptions {

    private final Path descriptorFile;
    private final Path descriptorDirectory;
    private final Path defaultContainerFile;
    private final Path outputDirectory;
    private final String bndCommand;
    private final String buildahCommand;
    private final String podmanCommand;
    private final ArtifactCoordinate frameworkCoordinate;
    private final String runtimeExecutionEnvironment;
    private final boolean resolveTransitively;
    private final boolean createContainers;
    private final boolean startContainers;
    private final String dockerHost;
    private final String dockerApiVersion;
    private final Duration dockerConnectTimeout;
    private final String executableJarName;
    private final String containerEngine;

    public BuildExecutionOptions(
            Path descriptorFile,
            Path descriptorDirectory,
            Path defaultContainerFile,
            Path outputDirectory,
            String bndCommand,
            String buildahCommand,
            String podmanCommand,
            ArtifactCoordinate frameworkCoordinate,
            String runtimeExecutionEnvironment,
            boolean resolveTransitively,
            boolean createContainers,
            boolean startContainers,
            String dockerHost,
            String dockerApiVersion,
            Duration dockerConnectTimeout,
            String executableJarName,
            String containerEngine) {
        this.descriptorFile = require(descriptorFile, "descriptorFile");
        this.descriptorDirectory = require(descriptorDirectory, "descriptorDirectory");
        this.defaultContainerFile = require(defaultContainerFile, "defaultContainerFile");
        this.outputDirectory = require(outputDirectory, "outputDirectory");
        this.bndCommand = requireString(bndCommand, "bndCommand");
        this.buildahCommand = requireString(buildahCommand, "buildahCommand");
        this.podmanCommand = requireString(podmanCommand, "podmanCommand");
        this.frameworkCoordinate = require(frameworkCoordinate, "frameworkCoordinate");
        this.runtimeExecutionEnvironment = requireString(runtimeExecutionEnvironment, "runtimeExecutionEnvironment");
        this.resolveTransitively = resolveTransitively;
        this.createContainers = createContainers;
        this.startContainers = startContainers;
        this.dockerHost = dockerHost;
        this.dockerApiVersion = dockerApiVersion;
        this.dockerConnectTimeout = dockerConnectTimeout == null ? Duration.ofSeconds(30) : dockerConnectTimeout;
        this.executableJarName = requireString(executableJarName, "executableJarName");
        this.containerEngine = requireString(containerEngine, "containerEngine");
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

    public Path descriptorFile() {
        return descriptorFile;
    }

    public Path descriptorDirectory() {
        return descriptorDirectory;
    }

    public Path defaultContainerFile() {
        return defaultContainerFile;
    }

    public Path outputDirectory() {
        return outputDirectory;
    }

    public String bndCommand() {
        return bndCommand;
    }

    public String buildahCommand() {
        return buildahCommand;
    }

    public String podmanCommand() {
        return podmanCommand;
    }

    public ArtifactCoordinate frameworkCoordinate() {
        return frameworkCoordinate;
    }

    public String runtimeExecutionEnvironment() {
        return runtimeExecutionEnvironment;
    }

    public boolean resolveTransitively() {
        return resolveTransitively;
    }

    public boolean createContainers() {
        return createContainers;
    }

    public boolean startContainers() {
        return startContainers;
    }

    public String dockerHost() {
        return dockerHost;
    }

    public String dockerApiVersion() {
        return dockerApiVersion;
    }

    public Duration dockerConnectTimeout() {
        return dockerConnectTimeout;
    }

    public String executableJarName() {
        return executableJarName;
    }

    public String containerEngine() {
        return containerEngine;
    }
}
