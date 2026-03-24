package com.example.osgicontainer.docker;

import com.example.osgicontainer.engine.ContainerEngineClient;
import com.example.osgicontainer.engine.ContainerEngineException;
import com.example.osgicontainer.logging.PluginLogger;
import com.example.osgicontainer.util.SimpleTarArchiveWriter;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

abstract class AbstractDockerApiClient implements ContainerEngineClient {

    private static final String EXECUTABLE_JAR_ENTRY_NAME = "application.jar";

    protected final DockerClientConfig clientConfig;
    protected final ObjectMapper objectMapper;
    protected final SimpleTarArchiveWriter tarArchiveWriter;
    protected final PluginLogger logger;

    protected AbstractDockerApiClient(
            DockerClientConfig clientConfig,
            ObjectMapper objectMapper,
            SimpleTarArchiveWriter tarArchiveWriter,
            PluginLogger logger) {
        this.clientConfig = clientConfig;
        this.objectMapper = objectMapper;
        this.tarArchiveWriter = tarArchiveWriter;
        this.logger = logger;
    }

    @Override
    public void buildImage(DockerBuildRequest request) throws ContainerEngineException {
        Path archiveFile = null;
        try {
            archiveFile = Files.createTempFile(request.contextDirectory(), "container-context-", ".tar");
            tarArchiveWriter.write(archiveFile, buildArchiveEntries(request));

            logger.info("Building Docker-compatible image " + request.imageTag());
            DockerApiResponse response = send(
                    "POST",
                    buildApiPath("/build", mapOf(
                            "t", request.imageTag(),
                            "dockerfile", request.dockerfileName(),
                            "rm", "1")),
                    "application/x-tar",
                    archiveFile,
                    null,
                    clientConfig.connectTimeout().plus(Duration.ofMinutes(5)));
            ensureSuccess(response.statusCode(), response.body(), "Docker-compatible image build failed");
            readBuildOutput(response.body());
        } catch (IOException e) {
            throw new ContainerEngineException("Could not prepare the Docker-compatible build archive", e);
        } finally {
            if (archiveFile != null) {
                try {
                    Files.deleteIfExists(archiveFile);
                } catch (IOException ignored) {
                    logger.debug("Could not delete temporary archive " + archiveFile);
                }
            }
        }
    }

    @Override
    public String createContainer(DockerCreateRequest request) throws ContainerEngineException {
        logger.info("Creating container " + request.containerName());
        Map<String, Object> payload = new LinkedHashMap<String, Object>();
        payload.put("Image", request.imageTag());
        if (!request.environment().isEmpty()) {
            payload.put("Env", request.environment().entrySet().stream()
                    .map(entry -> entry.getKey() + "=" + entry.getValue())
                    .collect(Collectors.toList()));
        }
        if (!request.labels().isEmpty()) {
            payload.put("Labels", request.labels());
        }
        if (!request.command().isEmpty()) {
            payload.put("Cmd", request.command());
        }

        try {
            DockerApiResponse response = send(
                    "POST",
                    buildApiPath("/containers/create", mapOf("name", request.containerName())),
                    "application/json",
                    null,
                    objectMapper.writeValueAsBytes(payload),
                    clientConfig.connectTimeout().plus(Duration.ofSeconds(30)));
            ensureSuccess(response.statusCode(), response.body(), "Container creation failed");

            JsonNode node = objectMapper.readTree(response.body());
            JsonNode idNode = node.get("Id");
            if (idNode == null || idNode.asText().isBlank()) {
                throw new ContainerEngineException("Container engine did not return a container id");
            }
            return idNode.asText();
        } catch (IOException e) {
            throw new ContainerEngineException("Could not serialize the create-container request", e);
        }
    }

    @Override
    public void startContainer(String containerId) throws ContainerEngineException {
        logger.info("Starting container " + containerId);
        DockerApiResponse response = send(
                "POST",
                buildApiPath("/containers/" + containerId + "/start", mapOf()),
                null,
                null,
                null,
                clientConfig.connectTimeout().plus(Duration.ofSeconds(30)));
        if (response.statusCode() != 204) {
            throw new ContainerEngineException(
                    "Container start failed with status " + response.statusCode() + ": " + response.body());
        }
    }

    protected abstract DockerApiResponse send(
            String method,
            String apiPath,
            String contentType,
            Path bodyFile,
            byte[] bodyBytes,
            Duration timeout) throws ContainerEngineException;

    protected final String buildApiPath(String path, Map<String, String> queryParameters) {
        StringBuilder builder = new StringBuilder();
        builder.append('/');
        if (clientConfig.apiVersion() != null) {
            builder.append(clientConfig.apiVersion()).append('/');
        }
        builder.append(path.startsWith("/") ? path.substring(1) : path);
        if (!queryParameters.isEmpty()) {
            builder.append('?');
            boolean first = true;
            for (Map.Entry<String, String> entry : queryParameters.entrySet()) {
                if (!first) {
                    builder.append('&');
                }
                first = false;
                builder.append(encode(entry.getKey())).append('=').append(encode(entry.getValue()));
            }
        }
        return builder.toString();
    }

    protected final String responseBody(byte[] bytes) {
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private Map<String, Path> buildArchiveEntries(DockerBuildRequest request) {
        Map<String, Path> entries = new LinkedHashMap<String, Path>();
        entries.put(request.dockerfileName(), request.contextDirectory().resolve(request.dockerfileName()));
        entries.put(EXECUTABLE_JAR_ENTRY_NAME, request.contextDirectory().resolve(EXECUTABLE_JAR_ENTRY_NAME));
        return entries;
    }

    private void readBuildOutput(String responseBody) throws ContainerEngineException {
        if (responseBody == null || responseBody.isBlank()) {
            return;
        }

        String[] lines = responseBody.split("\\r?\\n");
        for (String line : lines) {
            if (line == null || line.isBlank()) {
                continue;
            }
            try {
                JsonNode node = objectMapper.readTree(line);
                JsonNode errorNode = node.get("error");
                if (errorNode != null && !errorNode.asText().isBlank()) {
                    throw new ContainerEngineException(errorNode.asText());
                }

                JsonNode streamNode = node.get("stream");
                if (streamNode != null) {
                    String message = streamNode.asText().trim();
                    if (!message.isEmpty()) {
                        logger.debug("[container-build] " + message);
                    }
                    continue;
                }

                JsonNode statusNode = node.get("status");
                if (statusNode != null) {
                    logger.debug("[container-build] " + statusNode.asText());
                }
            } catch (IOException e) {
                logger.debug("[container-build] " + line);
            }
        }
    }

    private static void ensureSuccess(int statusCode, String body, String message) throws ContainerEngineException {
        if (statusCode >= 200 && statusCode < 300) {
            return;
        }
        throw new ContainerEngineException(message + " with status " + statusCode + ": " + body);
    }

    private static String encode(String value) {
        try {
            return java.net.URLEncoder.encode(value, StandardCharsets.UTF_8.name());
        } catch (IOException e) {
            throw new IllegalStateException("Could not encode query parameter", e);
        }
    }

    private static Map<String, String> mapOf(String... pairs) {
        Map<String, String> values = new LinkedHashMap<String, String>();
        for (int i = 0; i < pairs.length; i += 2) {
            values.put(pairs[i], pairs[i + 1]);
        }
        return values;
    }
}
