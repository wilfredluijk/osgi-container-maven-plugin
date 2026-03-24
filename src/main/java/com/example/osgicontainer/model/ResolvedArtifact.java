package com.example.osgicontainer.model;

import java.nio.file.Path;

public record ResolvedArtifact(ArtifactCoordinate coordinate, Path file) {
}
