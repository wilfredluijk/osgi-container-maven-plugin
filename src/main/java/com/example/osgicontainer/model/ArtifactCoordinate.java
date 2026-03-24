package com.example.osgicontainer.model;

import com.example.osgicontainer.json.ArtifactCoordinateDeserializer;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;

@JsonDeserialize(using = ArtifactCoordinateDeserializer.class)
public record ArtifactCoordinate(
        String groupId,
        String artifactId,
        String version,
        String classifier,
        String extension) {

    public ArtifactCoordinate {
        groupId = require(groupId, "groupId");
        artifactId = require(artifactId, "artifactId");
        version = require(version, "version");
        extension = extension == null || extension.isBlank() ? "jar" : extension;
        classifier = classifier == null || classifier.isBlank() ? null : classifier;
    }

    public static ArtifactCoordinate parse(String coordinate) {
        if (coordinate == null || coordinate.isBlank()) {
            throw new IllegalArgumentException("Artifact coordinate must not be blank");
        }

        String[] parts = coordinate.split(":");
        return switch (parts.length) {
            case 3 -> new ArtifactCoordinate(parts[0], parts[1], parts[2], null, "jar");
            case 4 -> new ArtifactCoordinate(parts[0], parts[1], parts[3], null, parts[2]);
            case 5 -> new ArtifactCoordinate(parts[0], parts[1], parts[4], parts[3], parts[2]);
            default -> throw new IllegalArgumentException(
                    "Unsupported artifact coordinate format. Expected g:a:v, g:a:ext:v, or g:a:ext:classifier:v");
        };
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
}
