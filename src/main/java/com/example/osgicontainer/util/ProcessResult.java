package com.example.osgicontainer.util;

import java.util.List;

public final class ProcessResult {

    private final int exitCode;
    private final List<String> outputLines;

    public ProcessResult(int exitCode, List<String> outputLines) {
        this.exitCode = exitCode;
        this.outputLines = outputLines == null ? List.of() : List.copyOf(outputLines);
    }

    public int exitCode() {
        return exitCode;
    }

    public List<String> outputLines() {
        return outputLines;
    }
}
