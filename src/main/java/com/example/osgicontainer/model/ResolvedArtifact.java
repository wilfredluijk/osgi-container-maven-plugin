package com.example.osgicontainer.model;

import java.nio.file.Path;

public final class ResolvedArtifact {

    private final ArtifactCoordinate coordinate;
    private final Path file;

    public ResolvedArtifact(ArtifactCoordinate coordinate, Path file) {
        this.coordinate = coordinate;
        this.file = file;
    }

    public ArtifactCoordinate coordinate() {
        return coordinate;
    }

    public Path file() {
        return file;
    }
}
