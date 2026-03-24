package com.example.osgicontainer.util;

import com.example.osgicontainer.logging.PluginLogger;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;

public final class ProcessBuilderRunner implements ProcessRunner {

    private final PluginLogger logger;

    public ProcessBuilderRunner(PluginLogger logger) {
        this.logger = logger;
    }

    @Override
    public ProcessResult run(ProcessRequest request) throws ProcessExecutionException {
        ProcessBuilder processBuilder = new ProcessBuilder(request.command());
        processBuilder.directory(request.workingDirectory().toFile());
        processBuilder.redirectErrorStream(true);

        logger.info("Executing command: " + String.join(" ", request.command()));

        try {
            Process process = processBuilder.start();
            List<String> lines = new ArrayList<>();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), Charset.defaultCharset()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    lines.add(line);
                    logger.debug("[process] " + line);
                }
            }

            int exitCode = process.waitFor();
            if (exitCode != 0) {
                throw new ProcessExecutionException(
                        "Command failed with exit code " + exitCode + ": " + String.join(" ", request.command()));
            }
            return new ProcessResult(exitCode, lines);
        } catch (IOException e) {
            throw new ProcessExecutionException("Could not execute command " + String.join(" ", request.command()), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ProcessExecutionException("Command execution was interrupted", e);
        }
    }
}
