package com.mgj.servicio_social.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.File;
import java.util.List;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Value("${app.cors.allowed-origins}")
    private List<String> allowedOrigins;

    @Value("${app.image-folder}")
    private String imageFolder;

    @Value("${app.documentos-folder}")
    private String documentosFolder;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        configHandler(registry, "/api/images/**", "IMAGE_FOLDER", imageFolder);
        configHandler(registry, "/api/documentos/**", "DOCUMENTOS_FOLDER", documentosFolder);
    }

    @Bean
    public CorsFilter corsFilter() {
        CorsConfiguration config = new CorsConfiguration();

        config.setAllowedOrigins(allowedOrigins);

        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"));

        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept"));

        config.setExposedHeaders(List.of("Content-Disposition"));

        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);

        return new CorsFilter(source);
    }

    private void configHandler(ResourceHandlerRegistry registry, String pattern, String envVar, String defaultPath) {
        String rawPath = System.getenv(envVar);
        if (rawPath == null || rawPath.isEmpty()) {
            rawPath = defaultPath;
        }
        String path = rawPath.replace("\\", "/");
        File file = new File(path);
        String resourceLocation = "file:///" + file.getAbsolutePath().replace("\\", "/") + "/";

        registry.addResourceHandler(pattern)
                .addResourceLocations(resourceLocation);
    }
}
