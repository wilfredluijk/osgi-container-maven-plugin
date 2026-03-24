package com.example.osgicontainer.model;

import com.example.osgicontainer.json.ArtifactCoordinateDeserializer;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;

@JsonDeserialize(using = ArtifactCoordinateDeserializer.class)
public final class ArtifactCoordinate {

    private final String groupId;
    private final String artifactId;
    private final String version;
    private final String classifier;
    private final String extension;

    public ArtifactCoordinate(String groupId, String artifactId, String version, String classifier, String extension) {
        this.groupId = require(groupId, "groupId");
        this.artifactId = require(artifactId, "artifactId");
        this.version = require(version, "version");
        this.extension = extension == null || extension.isBlank() ? "jar" : extension;
        this.classifier = classifier == null || classifier.isBlank() ? null : classifier;
    }

    public static ArtifactCoordinate parse(String coordinate) {
        if (coordinate == null || coordinate.isBlank()) {
            throw new IllegalArgumentException("Artifact coordinate must not be blank");
        }

        String[] parts = coordinate.split(":");
        switch (parts.length) {
            case 3:
                return new ArtifactCoordinate(parts[0], parts[1], parts[2], null, "jar");
            case 4:
                return new ArtifactCoordinate(parts[0], parts[1], parts[3], null, parts[2]);
            case 5:
                return new ArtifactCoordinate(parts[0], parts[1], parts[4], parts[3], parts[2]);
            default:
                throw new IllegalArgumentException(
                        "Unsupported artifact coordinate format. Expected g:a:v, g:a:ext:v, or g:a:ext:classifier:v");
        }
    }

    public String asMavenCoordinate() {
        if (classifier == null) {
            if ("jar".equals(extension)) {
                return groupId + ":" + artifactId + ":" + version;
            }
            return groupId + ":" + artifactId + ":" + extension + ":" + version;
        }
        return groupId + ":" + artifactId + ":" + extension + ":" + classifier + ":" + version;
    }

    private static String require(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return value;
    }

    public String groupId() {
        return groupId;
    }

    public String artifactId() {
        return artifactId;
    }

    public String version() {
        return version;
    }

    public String classifier() {
        return classifier;
    }

    public String extension() {
        return extension;
    }
}
