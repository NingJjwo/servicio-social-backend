package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.ForgotPasswordRequestDTO;
import com.mgj.servicio_social.dto.RegisterRequestDTO;
import com.mgj.servicio_social.dto.ResetPasswordRequestDTO;
import com.mgj.servicio_social.model.GenericResponse;
import com.mgj.servicio_social.model.ModeloGenerico;
import com.mgj.servicio_social.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@PreAuthorize("permitAll()")
@Tag(name = "Autenticación y Registro", description = "Gestión del ciclo de vida de usuarios: registro e integración con Keycloak")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @Operation(summary = "Registrar nuevo usuario", description = "Creacion de un nuevo usuario en la plataforma.")
    public ResponseEntity<ModeloGenerico> register(@Valid @RequestBody RegisterRequestDTO request) {
        authService.register(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(GenericResponse.builder()
                        .mensaje("Usuario registrado exitosamente con el correo: " + request.correo())
                        .build());
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Solicitar recuperación de contraseña", description = "Envía un código de verificación al correo del usuario.")
    public ResponseEntity<ModeloGenerico> forgotPassword(@Valid @RequestBody ForgotPasswordRequestDTO request) {
        authService.forgotPassword(request.correo());
        return ResponseEntity.ok(GenericResponse.builder()
                .mensaje("Si el correo está registrado, recibirás un código de verificación.")
                .build());
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Restablecer contraseña", description = "Valida el código y actualiza la contraseña del usuario.")
    public ResponseEntity<ModeloGenerico> resetPassword(@Valid @RequestBody ResetPasswordRequestDTO request) {
        authService.resetPassword(request.token(), request.nuevaClave());
        return ResponseEntity.ok(GenericResponse.builder()
                .mensaje("Contraseña restablecida exitosamente.")
                .build());
    }
}
