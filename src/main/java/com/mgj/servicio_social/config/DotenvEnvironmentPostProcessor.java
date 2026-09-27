package com.mgj.servicio_social.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DotenvEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {

    public static final int ORDER = Ordered.HIGHEST_PRECEDENCE + 10;

    private static final String SOURCE_NAME = "dotenv";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        Path dotenvFile = findDotenvFile();
        if (dotenvFile == null) {
            return;
        }
        try {
            Map<String, Object> vars = parse(Files.readAllLines(dotenvFile, StandardCharsets.UTF_8));
            if (!vars.isEmpty()) {
                environment.getPropertySources().addLast(new MapPropertySource(SOURCE_NAME, vars));
            }
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer el archivo .env: " + dotenvFile, e);
        }
    }

    private Path findDotenvFile() {
        Path userDir = Paths.get(System.getProperty("user.dir")).toAbsolutePath();
        Path cwd = Paths.get(".").toAbsolutePath().normalize();
        return firstExisting(userDir.resolve(".env"), cwd.resolve(".env"));
    }

    private Path firstExisting(Path... candidates) {
        for (Path candidate : candidates) {
            if (Files.isRegularFile(candidate)) {
                return candidate;
            }
        }
        return null;
    }

    private Map<String, Object> parse(List<String> lines) {
        Map<String, Object> vars = new LinkedHashMap<>();
        for (String rawLine : lines) {
            String line = rawLine.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            int separator = line.indexOf('=');
            if (separator < 1) {
                continue;
            }
            String key = line.substring(0, separator).trim();
            String value = line.substring(separator + 1).trim();
            if (key.startsWith("export ")) {
                key = key.substring("export ".length()).trim();
            }
            vars.put(key, unquote(value));
        }
        return vars;
    }

    private String unquote(String value) {
        if (value.length() >= 2) {
            char first = value.charAt(0);
            char last = value.charAt(value.length() - 1);
            if ((first == '"' && last == '"') || (first == '\'' && last == '\'')) {
                return value.substring(1, value.length() - 1);
            }
        }
        return value;
    }

    @Override
    public int getOrder() {
        return ORDER;
    }
}