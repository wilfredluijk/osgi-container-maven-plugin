package com.example.osgicontainer.json;

import com.example.osgicontainer.model.ContainerSpec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class JacksonContainerSpecReaderTest {

    @TempDir
    Path tempDir;

    @Test
    void readsStringAndObjectArtifactCoordinates() throws Exception {
        Path descriptor = tempDir.resolve("containers.json");
        Files.writeString(descriptor, """
                {
                  "containers": [
                    {
                      "name": "orders",
                      "artifacts": [
                        "com.acme:orders-app:1.0.0",
                        {
                          "groupId": "com.acme",
                          "artifactId": "orders-api",
                          "version": "1.0.0",
                          "classifier": "runtime",
                          "extension": "jar"
                        }
                      ]
                    }
                  ]
                }
                """);

        JacksonContainerSpecReader reader = new JacksonContainerSpecReader(JsonMapperFactory.create());
        ContainerSpec spec = reader.read(descriptor);

        spec.validate();
        assertEquals(1, spec.getContainers().size());
        assertEquals("orders", spec.getContainers().get(0).getName());
        assertEquals(2, spec.getContainers().get(0).getArtifacts().size());
        assertEquals("com.acme:orders-app:1.0.0",
                spec.getContainers().get(0).getArtifacts().get(0).asMavenCoordinate());
        assertEquals("com.acme:orders-api:jar:runtime:1.0.0",
                spec.getContainers().get(0).getArtifacts().get(1).asMavenCoordinate());
        assertFalse(spec.getContainers().get(0).getArtifacts().isEmpty());
    }
}
