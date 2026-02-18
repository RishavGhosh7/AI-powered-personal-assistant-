package com.productivity.agent.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Loads key=value pairs from a .env file into system properties so Spring ${VAR:default} resolves.
 * Only sets properties that are not already set (environment variables take precedence).
 * Call from main() before SpringApplication.run().
 */
public final class DotEnvLoader {

    private static final Logger log = LoggerFactory.getLogger(DotEnvLoader.class);
    private static final Pattern KEY_VALUE = Pattern.compile("^([A-Za-z_][A-Za-z0-9_]*)=(.*)$");

    public static void load() {
        Path env = findEnvFile();
        if (env == null || !Files.isReadable(env)) {
            return;
        }
        try {
            List<String> lines = Files.readAllLines(env);
            int count = 0;
            for (String line : lines) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                var matcher = KEY_VALUE.matcher(trimmed);
                if (matcher.matches()) {
                    String key = matcher.group(1);
                    String value = matcher.group(2).trim();
                    if (value.startsWith("\"") && value.endsWith("\"") && value.length() >= 2) {
                        value = value.substring(1, value.length() - 1).replace("\\\"", "\"");
                    } else if (value.startsWith("'") && value.endsWith("'") && value.length() >= 2) {
                        value = value.substring(1, value.length() - 1);
                    }
                    if (System.getProperty(key) == null && System.getenv(key) == null) {
                        System.setProperty(key, value);
                        count++;
                    }
                }
            }
            if (count > 0) {
                log.info("Loaded {} variables from {}", count, env.toAbsolutePath());
            }
        } catch (Exception e) {
            log.warn("Could not load .env from {}: {}", env, e.getMessage());
        }
    }

    private static Path findEnvFile() {
        Path cwd = Paths.get(System.getProperty("user.dir")).toAbsolutePath().normalize();
        for (Path dir : new Path[] { cwd, cwd.getParent(), cwd.getParent() != null ? cwd.getParent().getParent() : null }) {
            if (dir == null) continue;
            Path env = dir.resolve(".env").normalize();
            if (Files.exists(env) && Files.isReadable(env)) {
                return env;
            }
        }
        return null;
    }
}
