package com.example.osgicontainer.util;

import java.nio.file.Path;
import java.util.List;

public final class ProcessRequest {

    private final List<String> command;
    private final Path workingDirectory;

    public ProcessRequest(List<String> command, Path workingDirectory) {
        if (command == null || command.isEmpty()) {
            throw new IllegalArgumentException("command must not be empty");
        }
        if (workingDirectory == null) {
            throw new IllegalArgumentException("workingDirectory must not be null");
        }
        this.command = List.copyOf(command);
        this.workingDirectory = workingDirectory;
    }

    public List<String> command() {
        return command;
    }

    public Path workingDirectory() {
        return workingDirectory;
    }
}
