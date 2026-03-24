package com.example.osgicontainer.docker;

import com.example.osgicontainer.engine.ContainerEngineException;
import com.example.osgicontainer.logging.PluginLogger;
import com.example.osgicontainer.util.SimpleTarArchiveWriter;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.newsclub.net.unix.AFUNIXSocketAddress;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class PodmanUnixSocketDockerClient extends AbstractDockerApiClient {

    public PodmanUnixSocketDockerClient(
            DockerClientConfig clientConfig,
            ObjectMapper objectMapper,
            SimpleTarArchiveWriter tarArchiveWriter,
            PluginLogger logger) {
        super(clientConfig, objectMapper, tarArchiveWriter, logger);
    }

    @Override
    protected DockerApiResponse send(
            String method,
            String apiPath,
            String contentType,
            Path bodyFile,
            byte[] bodyBytes,
            Duration timeout) throws ContainerEngineException {
        long contentLength = 0L;
        try {
            if (bodyFile != null) {
                contentLength = Files.size(bodyFile);
            } else if (bodyBytes != null) {
                contentLength = bodyBytes.length;
            }

            AFUNIXSocketAddress address = AFUNIXSocketAddress.of(clientConfig.unixSocketPath());
            try (Socket socket = address.newConnectedSocket()) {
                socket.setSoTimeout((int) timeout.toMillis());

                OutputStream outputStream = socket.getOutputStream();
                writeRequest(outputStream, method, apiPath, contentType, contentLength);
                if (bodyFile != null) {
                    try (InputStream inputStream = Files.newInputStream(bodyFile)) {
                        copy(inputStream, outputStream);
                    }
                } else if (bodyBytes != null) {
                    outputStream.write(bodyBytes);
                }
                outputStream.flush();

                return readResponse(socket.getInputStream());
            }
        } catch (IOException e) {
            throw new ContainerEngineException(
                    "Could not reach the Podman unix socket at " + clientConfig.unixSocketPath(), e);
        }
    }

    private void writeRequest(
            OutputStream outputStream,
            String method,
            String apiPath,
            String contentType,
            long contentLength) throws IOException {
        StringBuilder builder = new StringBuilder();
        builder.append(method).append(' ').append(apiPath).append(" HTTP/1.1\r\n");
        builder.append("Host: localhost\r\n");
        builder.append("Connection: close\r\n");
        if (contentType != null) {
            builder.append("Content-Type: ").append(contentType).append("\r\n");
        }
        builder.append("Content-Length: ").append(contentLength).append("\r\n");
        builder.append("\r\n");
        outputStream.write(builder.toString().getBytes(StandardCharsets.UTF_8));
    }

    private DockerApiResponse readResponse(InputStream inputStream) throws IOException, ContainerEngineException {
        String statusLine = readLine(inputStream);
        if (statusLine == null || statusLine.isBlank()) {
            throw new ContainerEngineException("Podman unix socket returned an empty response");
        }

        int statusCode = parseStatusCode(statusLine);
        Map<String, String> headers = readHeaders(inputStream);
        byte[] body = readBody(inputStream, headers);
        return new DockerApiResponse(statusCode, responseBody(body));
    }

    private int parseStatusCode(String statusLine) throws ContainerEngineException {
        String[] parts = statusLine.split(" ", 3);
        if (parts.length < 2) {
            throw new ContainerEngineException("Unexpected HTTP status line: " + statusLine);
        }
        try {
            return Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            throw new ContainerEngineException("Unexpected HTTP status line: " + statusLine, e);
        }
    }

    private Map<String, String> readHeaders(InputStream inputStream) throws IOException {
        Map<String, String> headers = new LinkedHashMap<String, String>();
        String line;
        while ((line = readLine(inputStream)) != null) {
            if (line.isEmpty()) {
                break;
            }
            int separatorIndex = line.indexOf(':');
            if (separatorIndex > 0) {
                String name = line.substring(0, separatorIndex).trim().toLowerCase(Locale.ROOT);
                String value = line.substring(separatorIndex + 1).trim();
                headers.put(name, value);
            }
        }
        return headers;
    }

    private byte[] readBody(InputStream inputStream, Map<String, String> headers) throws IOException {
        String transferEncoding = headers.get("transfer-encoding");
        if (transferEncoding != null && transferEncoding.toLowerCase(Locale.ROOT).contains("chunked")) {
            return readChunkedBody(inputStream);
        }

        String contentLengthHeader = headers.get("content-length");
        if (contentLengthHeader != null) {
            return readFixedLengthBody(inputStream, Long.parseLong(contentLengthHeader));
        }
        return readUntilEof(inputStream);
    }

    private byte[] readChunkedBody(InputStream inputStream) throws IOException {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        while (true) {
            String chunkHeader = readLine(inputStream);
            if (chunkHeader == null) {
                break;
            }
            int separator = chunkHeader.indexOf(';');
            String sizeText = separator >= 0 ? chunkHeader.substring(0, separator) : chunkHeader;
            int chunkSize = Integer.parseInt(sizeText.trim(), 16);
            if (chunkSize == 0) {
                consumeTrailerHeaders(inputStream);
                break;
            }
            copyFixed(inputStream, outputStream, chunkSize);
            consumeExpectedLineBreak(inputStream);
        }
        return outputStream.toByteArray();
    }

    private byte[] readFixedLengthBody(InputStream inputStream, long contentLength) throws IOException {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        copyFixed(inputStream, outputStream, contentLength);
        return outputStream.toByteArray();
    }

    private byte[] readUntilEof(InputStream inputStream) throws IOException {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        copy(inputStream, outputStream);
        return outputStream.toByteArray();
    }

    private static String readLine(InputStream inputStream) throws IOException {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        int current;
        while ((current = inputStream.read()) != -1) {
            if (current == '\n') {
                break;
            }
            if (current != '\r') {
                outputStream.write(current);
            }
        }
        if (current == -1 && outputStream.size() == 0) {
            return null;
        }
        return outputStream.toString(StandardCharsets.UTF_8.name());
    }

    private static void copy(InputStream inputStream, OutputStream outputStream) throws IOException {
        byte[] buffer = new byte[8192];
        int read;
        while ((read = inputStream.read(buffer)) >= 0) {
            if (read == 0) {
                continue;
            }
            outputStream.write(buffer, 0, read);
        }
    }

    private static void copyFixed(InputStream inputStream, OutputStream outputStream, long bytesToRead) throws IOException {
        byte[] buffer = new byte[8192];
        long remaining = bytesToRead;
        while (remaining > 0) {
            int read = inputStream.read(buffer, 0, (int) Math.min(buffer.length, remaining));
            if (read < 0) {
                throw new IOException("Unexpected end of stream");
            }
            outputStream.write(buffer, 0, read);
            remaining -= read;
        }
    }

    private static void consumeExpectedLineBreak(InputStream inputStream) throws IOException {
        int first = inputStream.read();
        int second = inputStream.read();
        if (first != '\r' || second != '\n') {
            throw new IOException("Malformed chunked response");
        }
    }

    private static void consumeTrailerHeaders(InputStream inputStream) throws IOException {
        String line;
        while ((line = readLine(inputStream)) != null) {
            if (line.isEmpty()) {
                break;
            }
        }
    }
}
