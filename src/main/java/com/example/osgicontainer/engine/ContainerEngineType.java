package com.example.osgicontainer.engine;

public enum ContainerEngineType {
    DOCKER_HTTP("docker-http"),
    PODMAN_UNIX("podman-unix"),
    BUILDAH("buildah");

    private final String configValue;

    ContainerEngineType(String configValue) {
        this.configValue = configValue;
    }

    public static ContainerEngineType from(String value) {
        if (value == null || value.isBlank()) {
            return PODMAN_UNIX;
        }
        for (ContainerEngineType candidate : values()) {
            if (candidate.configValue.equalsIgnoreCase(value)) {
                return candidate;
            }
        }
        throw new IllegalArgumentException(
                "Unsupported containerEngine '" + value + "'. Supported values: docker-http, podman-unix, buildah");
    }

    public String configValue() {
        return configValue;
    }
}
