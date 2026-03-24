package com.example.osgicontainer.util;

public interface ProcessRunner {

    ProcessResult run(ProcessRequest request) throws ProcessExecutionException;
}
