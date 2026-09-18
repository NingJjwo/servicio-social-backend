package com.mgj.servicio_social.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.info.License;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;

import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "API de Gestión del Servicio Social - Universidad Mariana",
                version = "1.0.0",
                description = "Esta API proporciona los servicios base para la plataforma de Servicio Social, gestionando entidades, convenios, usuarios, ofertas, y el control de actividades de los estudiantes.",
                contact = @Contact(name = "Equipo de Desarrollo", email = "soporte@umariana.edu.co"),
                license = @License(name = "Uso Interno Administrativo")
        ),
        security = @SecurityRequirement(name = "bearerAuth")
)
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        bearerFormat = "JWT",
        scheme = "bearer"
)
public class OpenApiConfig {}