package com.example.osgicontainer.maven;

import com.example.osgicontainer.model.ArtifactCoordinate;
import com.example.osgicontainer.model.ResolvedArtifact;

import java.nio.file.Path;
import java.util.List;

public interface ArtifactResolver {

    List<ResolvedArtifact> resolveArtifacts(List<ArtifactCoordinate> coordinates, Path outputDirectory, boolean includeTransitive)
            throws ArtifactResolutionServiceException;

    ResolvedArtifact resolveArtifact(ArtifactCoordinate coordinate, Path outputDirectory)
            throws ArtifactResolutionServiceException;
}
