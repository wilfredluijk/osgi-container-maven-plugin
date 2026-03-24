package com.example.osgicontainer.docker;

import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;

public final class DockerClientConfig {

    private final URI baseUri;
    private final Path unixSocketPath;
    private final String apiVersion;
    private final Duration connectTimeout;

    private DockerClientConfig(URI baseUri, Path unixSocketPath, String apiVersion, Duration connectTimeout) {
        this.baseUri = baseUri;
        this.unixSocketPath = unixSocketPath;
        this.apiVersion = apiVersion;
        this.connectTimeout = connectTimeout;
    }

    public static DockerClientConfig fromHttpHost(String dockerHost, String dockerApiVersion, Duration connectTimeout) {
        String host = dockerHost;
        if (host == null || host.isBlank()) {
            host = System.getenv("DOCKER_HOST");
        }
        if (host == null || host.isBlank()) {
            host = "http://localhost:2375";
        }
        if (host.startsWith("tcp://")) {
            host = "http://" + host.substring("tcp://".length());
        }
        if (host.startsWith("unix://") || host.startsWith("npipe://")) {
            throw new IllegalArgumentException(
                    "This implementation supports HTTP(S)/TCP Docker hosts only. Configure dockerHost accordingly.");
        }

        String normalizedHost = host.endsWith("/") ? host.substring(0, host.length() - 1) : host;
        String normalizedApiVersion = normalizeApiVersion(dockerApiVersion);
        Duration timeout = connectTimeout == null ? Duration.ofSeconds(30) : connectTimeout;
        return new DockerClientConfig(URI.create(normalizedHost), null, normalizedApiVersion, timeout);
    }

    public static DockerClientConfig fromPodmanUnixSocket(String dockerHost, String dockerApiVersion, Duration connectTimeout) {
        String host = dockerHost;
        if (host == null || host.isBlank()) {
            host = defaultPodmanSocketHost();
        }
        if (!host.startsWith("unix://")) {
            throw new IllegalArgumentException("podman-unix requires dockerHost to be empty or start with unix://");
        }

        String normalizedApiVersion = normalizeApiVersion(
                dockerApiVersion == null || dockerApiVersion.isBlank() ? "v1.40" : dockerApiVersion);
        Duration timeout = connectTimeout == null ? Duration.ofSeconds(30) : connectTimeout;
        URI uri = URI.create(host);
        if (uri.getPath() == null || uri.getPath().isBlank()) {
            throw new IllegalArgumentException("dockerHost does not contain a unix socket path: " + host);
        }
        return new DockerClientConfig(null, Path.of(uri.getPath()), normalizedApiVersion, timeout);
    }

    private static String normalizeApiVersion(String dockerApiVersion) {
        if (dockerApiVersion == null || dockerApiVersion.isBlank()) {
            return null;
        }
        String normalized = dockerApiVersion.startsWith("/") ? dockerApiVersion.substring(1) : dockerApiVersion;
        return normalized.startsWith("v") ? normalized : "v" + normalized;
    }

    private static String defaultPodmanSocketHost() {
        String runtimeDirectory = System.getenv("XDG_RUNTIME_DIR");
        if (runtimeDirectory != null && !runtimeDirectory.isBlank()) {
            return "unix://" + runtimeDirectory + "/podman/podman.sock";
        }
        return "unix:///run/podman/podman.sock";
    }

    public URI baseUri() {
        return baseUri;
    }

    public Path unixSocketPath() {
        return unixSocketPath;
    }

    public String apiVersion() {
        return apiVersion;
    }

    public Duration connectTimeout() {
        return connectTimeout;
    }
}
