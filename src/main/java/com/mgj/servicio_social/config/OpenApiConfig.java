package com.mgj.servicio_social.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("API de Gestión del Servicio Social - Universidad Mariana")
                        .version("1.0.0")
                        .description("Esta API proporciona los servicios base para la plataforma de Servicio Social, gestionando entidades, convenios, usuarios, ofertas, y el control de actividades de los estudiantes.")
                        .contact(new Contact()
                                .name("Equipo de Desarrollo")
                                .email("soporte@umariana.edu.co"))
                        .license(new License()
                                .name("Uso Interno Administrativo")
                        )
                );
    }
}
