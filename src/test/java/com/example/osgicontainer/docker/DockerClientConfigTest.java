package com.example.osgicontainer.docker;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DockerClientConfigTest {

    @Test
    void podmanUnixSocketDefaultsToDockerCompatibilityVersion() {
        DockerClientConfig config = DockerClientConfig.fromPodmanUnixSocket(
                "unix:///tmp/podman.sock",
                null,
                Duration.ofSeconds(15));

        assertEquals("v1.40", config.apiVersion());
        assertEquals("/tmp/podman.sock", config.unixSocketPath().toString().replace('\\', '/'));
        assertEquals(Duration.ofSeconds(15), config.connectTimeout());
    }

    @Test
    void dockerHttpNormalizesTcpHostsAndApiVersion() {
        DockerClientConfig config = DockerClientConfig.fromHttpHost(
                "tcp://127.0.0.1:2375",
                "1.43",
                Duration.ofSeconds(10));

        assertEquals("http://127.0.0.1:2375", config.baseUri().toString());
        assertEquals("v1.43", config.apiVersion());
    }
}
