package com.example.osgicontainer.docker;

import com.example.osgicontainer.logging.PluginLogger;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

public final class HttpDockerClient implements DockerClient {

    private final HttpClient httpClient;
    private final DockerClientConfig clientConfig;
    private final ObjectMapper objectMapper;
    private final PluginLogger logger;

    public HttpDockerClient(
            HttpClient httpClient,
            DockerClientConfig clientConfig,
            ObjectMapper objectMapper,
            PluginLogger logger) {
        this.httpClient = httpClient;
        this.clientConfig = clientConfig;
        this.objectMapper = objectMapper;
        this.logger = logger;
    }

    @Override
    public void buildImage(DockerBuildRequest request) throws DockerApiException {
        logger.info("Building Docker image " + request.imageTag());
        URI uri = buildUri("/build", Map.of(
                "t", request.imageTag(),
                "dockerfile", request.dockerfileName(),
                "rm", "1"));
        try {
            HttpRequest httpRequest = HttpRequest.newBuilder(uri)
                    .timeout(clientConfig.connectTimeout().plus(Duration.ofMinutes(5)))
                    .header("Content-Type", "application/x-tar")
                    .POST(HttpRequest.BodyPublishers.ofFile(request.contextArchive()))
                    .build();

            HttpResponse<InputStream> response = send(httpRequest, HttpResponse.BodyHandlers.ofInputStream());
            ensureSuccess(response.statusCode(), response.body(), "Docker image build failed");
            try (InputStream body = response.body()) {
                readBuildOutput(body);
            }
        } catch (IOException e) {
            throw new DockerApiException("Could not submit the Docker build context archive", e);
        }
    }

    @Override
    public String createContainer(DockerCreateRequest request) throws DockerApiException {
        logger.info("Creating Docker container " + request.containerName());
        URI uri = buildUri("/containers/create", Map.of("name", request.containerName()));

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("Image", request.imageTag());
        if (!request.environment().isEmpty()) {
            payload.put("Env", request.environment().entrySet().stream()
                    .map(entry -> entry.getKey() + "=" + entry.getValue())
                    .toList());
        }
        if (!request.labels().isEmpty()) {
            payload.put("Labels", request.labels());
        }
        if (!request.command().isEmpty()) {
            payload.put("Cmd", request.command());
        }

        try {
            HttpRequest httpRequest = HttpRequest.newBuilder(uri)
                    .timeout(clientConfig.connectTimeout().plus(Duration.ofSeconds(30)))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                    .build();

            HttpResponse<String> response = send(httpRequest, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new DockerApiException("Docker container creation failed with status "
                        + response.statusCode() + ": " + response.body());
            }
            JsonNode node = objectMapper.readTree(response.body());
            JsonNode idNode = node.get("Id");
            if (idNode == null || idNode.asText().isBlank()) {
                throw new DockerApiException("Docker did not return a container id");
            }
            return idNode.asText();
        } catch (IOException e) {
            throw new DockerApiException("Could not serialize the Docker create container request", e);
        }
    }

    @Override
    public void startContainer(String containerId) throws DockerApiException {
        logger.info("Starting Docker container " + containerId);
        URI uri = buildUri("/containers/" + containerId + "/start", Map.of());
        HttpRequest httpRequest = HttpRequest.newBuilder(uri)
                .timeout(clientConfig.connectTimeout().plus(Duration.ofSeconds(30)))
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();

        HttpResponse<String> response = send(httpRequest, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() != 204) {
            throw new DockerApiException("Docker container start failed with status "
                    + response.statusCode() + ": " + response.body());
        }
    }

    private void readBuildOutput(InputStream inputStream) throws IOException, DockerApiException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                JsonNode node = objectMapper.readTree(line);
                JsonNode errorNode = node.get("error");
                if (errorNode != null && !errorNode.asText().isBlank()) {
                    throw new DockerApiException(errorNode.asText());
                }

                JsonNode streamNode = node.get("stream");
                if (streamNode != null) {
                    String message = streamNode.asText().trim();
                    if (!message.isEmpty()) {
                        logger.debug("[docker] " + message);
                    }
                    continue;
                }

                JsonNode statusNode = node.get("status");
                if (statusNode != null) {
                    logger.debug("[docker] " + statusNode.asText());
                }
            }
        }
    }

    private URI buildUri(String path, Map<String, String> queryParameters) {
        StringBuilder builder = new StringBuilder(clientConfig.baseUri().toString());
        builder.append('/');
        if (clientConfig.apiVersion() != null) {
            builder.append(clientConfig.apiVersion()).append('/');
        }
        builder.append(path.startsWith("/") ? path.substring(1) : path);

        if (!queryParameters.isEmpty()) {
            builder.append('?');
            builder.append(queryParameters.entrySet().stream()
                    .map(entry -> encode(entry.getKey()) + "=" + encode(entry.getValue()))
                    .collect(Collectors.joining("&")));
        }
        return URI.create(builder.toString());
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private <T> HttpResponse<T> send(HttpRequest request, HttpResponse.BodyHandler<T> bodyHandler) throws DockerApiException {
        try {
            return httpClient.send(request, bodyHandler);
        } catch (IOException e) {
            throw new DockerApiException("Could not reach the Docker API at " + clientConfig.baseUri(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new DockerApiException("Docker API request was interrupted", e);
        }
    }

    private static void ensureSuccess(int statusCode, InputStream body, String message) throws DockerApiException {
        if (statusCode >= 200 && statusCode < 300) {
            return;
        }
        try (InputStream inputStream = body) {
            String responseBody = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
            throw new DockerApiException(message + " with status " + statusCode + ": " + responseBody);
        } catch (IOException e) {
            throw new DockerApiException(message + " with status " + statusCode, e);
        }
    }
}
