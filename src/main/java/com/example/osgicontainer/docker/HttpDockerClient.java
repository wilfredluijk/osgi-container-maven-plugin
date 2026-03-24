package com.example.osgicontainer.docker;

import com.example.osgicontainer.engine.ContainerEngineException;
import com.example.osgicontainer.logging.PluginLogger;
import com.example.osgicontainer.util.SimpleTarArchiveWriter;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;

public final class HttpDockerClient extends AbstractDockerApiClient {

    private final HttpClient httpClient;

    public HttpDockerClient(
            HttpClient httpClient,
            DockerClientConfig clientConfig,
            ObjectMapper objectMapper,
            SimpleTarArchiveWriter tarArchiveWriter,
            PluginLogger logger) {
        super(clientConfig, objectMapper, tarArchiveWriter, logger);
        this.httpClient = httpClient;
    }

    @Override
    protected DockerApiResponse send(
            String method,
            String apiPath,
            String contentType,
            Path bodyFile,
            byte[] bodyBytes,
            Duration timeout) throws ContainerEngineException {
        HttpRequest.Builder builder = HttpRequest.newBuilder(buildUri(apiPath))
                .timeout(timeout);
        if (contentType != null) {
            builder.header("Content-Type", contentType);
        }
        if ("POST".equals(method)) {
            if (bodyFile != null) {
                builder.POST(HttpRequest.BodyPublishers.ofFile(bodyFile));
            } else if (bodyBytes != null) {
                builder.POST(HttpRequest.BodyPublishers.ofByteArray(bodyBytes));
            } else {
                builder.POST(HttpRequest.BodyPublishers.noBody());
            }
        } else {
            throw new ContainerEngineException("Unsupported HTTP method for Docker-compatible client: " + method);
        }

        try {
            HttpResponse<byte[]> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofByteArray());
            return new DockerApiResponse(response.statusCode(), new String(response.body(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new ContainerEngineException("Could not reach the Docker-compatible API at " + clientConfig.baseUri(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ContainerEngineException("Docker-compatible API request was interrupted", e);
        }
    }

    private URI buildUri(String apiPath) {
        String base = clientConfig.baseUri().toString();
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return URI.create(base + apiPath);
    }
}
