package com.mgj.servicio_social.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Value("${app.cors.allowed-origins}")
    private List<String> allowedOrigins;

    @Value("${app.image-folder}")
    private String imageFolder;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // Try to get the raw environment variable to avoid backslash stripping by Spring properties
        String rawPath = System.getenv("IMAGE_FOLDER");
        if (rawPath == null || rawPath.isEmpty()) {
            rawPath = imageFolder;
        }
        
        String path = rawPath.replace("\\", "/");
        if (!path.endsWith("/")) {
            path += "/";
        }
        
        // Ensure valid file URL format for Windows
        String resourceLocation = path.startsWith("/") ? "file:" + path : "file:///" + path;
        
        System.out.println("Property imageFolder: " + imageFolder);
        System.out.println("Env IMAGE_FOLDER: " + System.getenv("IMAGE_FOLDER"));
        System.out.println("Mapping /api/images/** to " + resourceLocation);
        
        registry.addResourceHandler("/api/images/**")
                .addResourceLocations(resourceLocation);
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
}
