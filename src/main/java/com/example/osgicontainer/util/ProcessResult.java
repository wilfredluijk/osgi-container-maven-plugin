package com.example.osgicontainer.util;

import java.util.List;

public record ProcessResult(int exitCode, List<String> outputLines) {

    public ProcessResult {
        outputLines = outputLines == null ? List.of() : List.copyOf(outputLines);
    }
}
