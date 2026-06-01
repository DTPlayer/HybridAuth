package io.refactor.hybridAuth;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class HybridAuthConfig {
    private static final String FILE_NAME = "config.properties";

    private final boolean metricsEnabled;
    private final boolean elyBySupport;
    private final boolean fullOfflineSupport;
    private final boolean newInstance;

    private HybridAuthConfig(Properties properties, boolean newInstance) {
        this.metricsEnabled = Boolean.parseBoolean(properties.getProperty("metrics.enabled"));
        this.elyBySupport = Boolean.parseBoolean(properties.getProperty("support.elyby"));
        this.fullOfflineSupport = Boolean.parseBoolean(properties.getProperty("support.offline"));
        this.newInstance = newInstance;
    }

    public static HybridAuthConfig load(Path dataDirectory) {
        Path configPath = dataDirectory.resolve(FILE_NAME);
        Properties properties = new Properties();
        boolean newInstance = false;

        try {
            Files.createDirectories(dataDirectory);

            if (Files.notExists(configPath)) {
                newInstance = true;
                properties.setProperty("metrics.enabled", "true");
                properties.setProperty("support.elyby", "true");
                properties.setProperty("support.offline", "true");

                try (OutputStream outputStream = Files.newOutputStream(configPath)) {
                    properties.store(outputStream, "HybridAuth configuration");
                }
            } else {
                try (InputStream inputStream = Files.newInputStream(configPath)) {
                    properties.load(inputStream);
                }
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        return new HybridAuthConfig(properties, newInstance);
    }

    public boolean isElyBySupport() {
        return elyBySupport;
    }

    public boolean isFullOfflineSupport() {
        return fullOfflineSupport;
    }

    public boolean isMetricsEnabled() {
        return metricsEnabled;
    }

    public boolean isNewInstance() {
        return newInstance;
    }
}
