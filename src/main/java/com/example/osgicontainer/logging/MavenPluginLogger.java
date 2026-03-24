package com.example.osgicontainer.logging;

import org.apache.maven.plugin.logging.Log;

public final class MavenPluginLogger implements PluginLogger {

    private final Log delegate;

    public MavenPluginLogger(Log delegate) {
        this.delegate = delegate;
    }

    @Override
    public void info(String message) {
        delegate.info(message);
    }

    @Override
    public void warn(String message) {
        delegate.warn(message);
    }

    @Override
    public void debug(String message) {
        delegate.debug(message);
    }

    @Override
    public void error(String message) {
        delegate.error(message);
    }

    @Override
    public void error(String message, Throwable error) {
        delegate.error(message, error);
    }
}
