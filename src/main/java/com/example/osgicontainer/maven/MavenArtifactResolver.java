package com.example.osgicontainer.maven;

import com.example.osgicontainer.logging.PluginLogger;
import com.example.osgicontainer.model.ArtifactCoordinate;
import com.example.osgicontainer.model.ResolvedArtifact;
import org.eclipse.aether.RepositorySystem;
import org.eclipse.aether.RepositorySystemSession;
import org.eclipse.aether.artifact.Artifact;
import org.eclipse.aether.artifact.DefaultArtifact;
import org.eclipse.aether.collection.CollectRequest;
import org.eclipse.aether.graph.Dependency;
import org.eclipse.aether.repository.RemoteRepository;
import org.eclipse.aether.resolution.ArtifactRequest;
import org.eclipse.aether.resolution.ArtifactResolutionException;
import org.eclipse.aether.resolution.ArtifactResult;
import org.eclipse.aether.resolution.DependencyRequest;
import org.eclipse.aether.resolution.DependencyResolutionException;
import org.eclipse.aether.resolution.DependencyResult;
import org.eclipse.aether.util.artifact.JavaScopes;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class MavenArtifactResolver implements ArtifactResolver {

    private final RepositorySystem repositorySystem;
    private final RepositorySystemSession repositorySystemSession;
    private final List<RemoteRepository> remoteRepositories;
    private final PluginLogger logger;

    public MavenArtifactResolver(
            RepositorySystem repositorySystem,
            RepositorySystemSession repositorySystemSession,
            List<RemoteRepository> remoteRepositories,
            PluginLogger logger) {
        this.repositorySystem = repositorySystem;
        this.repositorySystemSession = repositorySystemSession;
        this.remoteRepositories = remoteRepositories == null ? List.of() : List.copyOf(remoteRepositories);
        this.logger = logger;
    }

    @Override
    public List<ResolvedArtifact> resolveArtifacts(
            List<ArtifactCoordinate> coordinates,
            Path outputDirectory,
            boolean includeTransitive) throws ArtifactResolutionServiceException {
        try {
            Files.createDirectories(outputDirectory);
            Map<String, ResolvedArtifact> resolvedArtifacts = new LinkedHashMap<>();
            for (ArtifactCoordinate coordinate : coordinates) {
                if (includeTransitive) {
                    resolveTransitively(coordinate, outputDirectory, resolvedArtifacts);
                } else {
                    addResolvedArtifact(resolveSingle(coordinate), outputDirectory, resolvedArtifacts);
                }
            }
            return new ArrayList<>(resolvedArtifacts.values());
        } catch (IOException e) {
            throw new ArtifactResolutionServiceException("Could not create the artifact output directory " + outputDirectory, e);
        }
    }

    @Override
    public ResolvedArtifact resolveArtifact(ArtifactCoordinate coordinate, Path outputDirectory)
            throws ArtifactResolutionServiceException {
        try {
            Files.createDirectories(outputDirectory);
            return addResolvedArtifact(resolveSingle(coordinate), outputDirectory, new LinkedHashMap<>());
        } catch (IOException e) {
            throw new ArtifactResolutionServiceException("Could not create the artifact output directory " + outputDirectory, e);
        }
    }

    private ArtifactResult resolveSingle(ArtifactCoordinate coordinate) throws ArtifactResolutionServiceException {
        ArtifactRequest request = new ArtifactRequest();
        request.setArtifact(toAetherArtifact(coordinate));
        request.setRepositories(remoteRepositories);
        try {
            logger.info("Resolving artifact " + coordinate.asMavenCoordinate());
            return repositorySystem.resolveArtifact(repositorySystemSession, request);
        } catch (ArtifactResolutionException e) {
            throw new ArtifactResolutionServiceException("Could not resolve artifact " + coordinate.asMavenCoordinate(), e);
        }
    }

    private void resolveTransitively(
            ArtifactCoordinate coordinate,
            Path outputDirectory,
            Map<String, ResolvedArtifact> resolvedArtifacts) throws ArtifactResolutionServiceException {
        CollectRequest collectRequest = new CollectRequest();
        collectRequest.setRoot(new Dependency(toAetherArtifact(coordinate), JavaScopes.RUNTIME));
        collectRequest.setRepositories(remoteRepositories);

        DependencyRequest dependencyRequest = new DependencyRequest();
        dependencyRequest.setCollectRequest(collectRequest);

        try {
            logger.info("Resolving artifact tree for " + coordinate.asMavenCoordinate());
            DependencyResult dependencyResult = repositorySystem.resolveDependencies(repositorySystemSession, dependencyRequest);
            for (ArtifactResult artifactResult : dependencyResult.getArtifactResults()) {
                addResolvedArtifact(artifactResult, outputDirectory, resolvedArtifacts);
            }
        } catch (DependencyResolutionException e) {
            throw new ArtifactResolutionServiceException(
                    "Could not resolve dependency tree for " + coordinate.asMavenCoordinate(), e);
        }
    }

    private ResolvedArtifact addResolvedArtifact(
            ArtifactResult artifactResult,
            Path outputDirectory,
            Map<String, ResolvedArtifact> resolvedArtifacts) throws ArtifactResolutionServiceException {
        Artifact artifact = artifactResult.getArtifact();
        if (artifact == null || artifact.getFile() == null) {
            throw new ArtifactResolutionServiceException("Artifact resolution completed without a local file");
        }

        ArtifactCoordinate coordinate = toCoordinate(artifact);
        String key = coordinate.asMavenCoordinate();
        ResolvedArtifact existing = resolvedArtifacts.get(key);
        if (existing != null) {
            return existing;
        }

        Path source = artifact.getFile().toPath();
        Path target = outputDirectory.resolve(source.getFileName().toString());
        try {
            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new ArtifactResolutionServiceException("Could not copy " + source + " to " + target, e);
        }

        ResolvedArtifact resolvedArtifact = new ResolvedArtifact(coordinate, target);
        resolvedArtifacts.put(key, resolvedArtifact);
        logger.debug("Copied " + key + " to " + target);
        return resolvedArtifact;
    }

    private static DefaultArtifact toAetherArtifact(ArtifactCoordinate coordinate) {
        return new DefaultArtifact(
                coordinate.groupId(),
                coordinate.artifactId(),
                coordinate.classifier(),
                coordinate.extension(),
                coordinate.version());
    }

    private static ArtifactCoordinate toCoordinate(Artifact artifact) {
        return new ArtifactCoordinate(
                artifact.getGroupId(),
                artifact.getArtifactId(),
                artifact.getVersion(),
                artifact.getClassifier(),
                artifact.getExtension());
    }
}
