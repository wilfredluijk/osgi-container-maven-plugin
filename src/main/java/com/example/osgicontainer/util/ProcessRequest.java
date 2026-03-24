package com.example.osgicontainer.util;

import java.nio.file.Path;
import java.util.List;

public record ProcessRequest(List<String> command, Path workingDirectory) {

    public ProcessRequest {
        if (command == null || command.isEmpty()) {
            throw new IllegalArgumentException("command must not be empty");
        }
        if (workingDirectory == null) {
            throw new IllegalArgumentException("workingDirectory must not be null");
        }
        command = List.copyOf(command);
    }
}
