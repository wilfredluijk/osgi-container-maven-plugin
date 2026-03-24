package com.example.osgicontainer.docker;

import java.net.URI;
import java.time.Duration;

public record DockerClientConfig(URI baseUri, String apiVersion, Duration connectTimeout) {

    public static DockerClientConfig from(String dockerHost, String dockerApiVersion, Duration connectTimeout) {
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
        return new DockerClientConfig(URI.create(normalizedHost), normalizedApiVersion, timeout);
    }

    private static String normalizeApiVersion(String dockerApiVersion) {
        if (dockerApiVersion == null || dockerApiVersion.isBlank()) {
            return null;
        }
        String normalized = dockerApiVersion.startsWith("/") ? dockerApiVersion.substring(1) : dockerApiVersion;
        return normalized.startsWith("v") ? normalized : "v" + normalized;
    }
}
