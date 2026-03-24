package com.example.osgicontainer.logging;

public interface PluginLogger {

    void info(String message);

    void warn(String message);

    void debug(String message);

    void error(String message);

    void error(String message, Throwable error);
}
