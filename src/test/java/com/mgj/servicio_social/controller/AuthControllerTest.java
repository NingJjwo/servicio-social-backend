package com.mgj.servicio_social.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mgj.servicio_social.dto.RegisterRequestDTO;
import com.mgj.servicio_social.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = AuthController.class,
        excludeAutoConfiguration = {
                org.springframework.boot.security.autoconfigure.SecurityAutoConfiguration.class,
                org.springframework.boot.security.autoconfigure.web.servlet.ServletWebSecurityAutoConfiguration.class,
                org.springframework.boot.security.oauth2.server.resource.autoconfigure.servlet.OAuth2ResourceServerAutoConfiguration.class
        }
)
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {
    
    @org.springframework.boot.test.context.TestConfiguration
    static class TestConfig {
        @org.springframework.context.annotation.Bean
        public com.fasterxml.jackson.databind.ObjectMapper objectMapper() {
            return new com.fasterxml.jackson.databind.ObjectMapper()
                    .registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule());
        }
    }


    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AuthService authService;


    @Test
    void register_withValidData_shouldReturn201() throws Exception {
        // Arrange
        RegisterRequestDTO request = new RegisterRequestDTO(
                "1234567890",
                UUID.randomUUID(),
                "John",
                "Doe",
                "555-1234",
                "Calle 123",
                "john.doe@example.com",
                "Password123!",
                "M",
                null,
                null,
                null,
                null,
                null,
                null
        );

        doNothing().when(authService).register(any(RegisterRequestDTO.class));

        // Act & Assert
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mensaje").value("Usuario registrado exitosamente con el correo: john.doe@example.com"));
    }

    @Test
    void register_withMissingFields_shouldReturn400() throws Exception {
        // Arrange (Missing names, invalid email, etc.)
        RegisterRequestDTO request = new RegisterRequestDTO(
                "", // Blank identification
                null, // Null type id
                "", // Blank name
                "Doe",
                "555-1234",
                "Calle 123",
                "invalid-email", // Invalid email
                "", // Blank password
                "M",
                null,
                null,
                null,
                null,
                null,
                null
        );

        // Act & Assert
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }
}
