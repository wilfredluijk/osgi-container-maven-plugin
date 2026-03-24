package com.example.osgicontainer.json;

import com.example.osgicontainer.model.ContainerSpec;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

public final class JacksonContainerSpecReader implements ContainerSpecReader {

    private final ObjectMapper objectMapper;

    public JacksonContainerSpecReader(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public ContainerSpec read(Path descriptorFile) throws IOException {
        try (InputStream inputStream = Files.newInputStream(descriptorFile)) {
            return objectMapper.readValue(inputStream, ContainerSpec.class);
        }
    }
}
