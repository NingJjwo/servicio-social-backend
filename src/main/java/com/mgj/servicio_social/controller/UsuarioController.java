package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
@Tag(name = "Usuarios del Sistema", description = "Gestión de los perfiles para estudiantes, administradores y personal de las entidades")
public class UsuarioController {

    private final UsuarioService service;

    @Operation(summary = "Padrón completo de usuarios", description = "Fuerza la entrega de una lista completa con todos y cada uno de los actores involucrados en la plataforma.")
    @GetMapping
    public ResponseEntity<List<Usuario>> findAll() {
        return ResponseEntity.ok(service.findAll());
    }

    @Operation(summary = "Examinar un usuario en particular", description = "Recoge los datos del perfil privado de un usuario partiendo estrictamente de su UUID referencial.")
    @GetMapping("/{id}")
    public ResponseEntity<Usuario> findById(@Parameter(description = "Identificador central de base de datos") @PathVariable UUID id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @Operation(summary = "Validar correo de usuario", description = "Sondea la existencia y carga los datos de perfil usando únicamente un formato de correo o e-mail válido.")
    @GetMapping("/correo/{correo}")
    public ResponseEntity<Usuario> findByCorreo(@Parameter(description = "Cadena de texto con el formato de correo") @PathVariable String correo) {
        return ResponseEntity.ok(service.findByCorreo(correo));
    }

    @Operation(summary = "Filtrar integrantes de universidad", description = "Produce el catálogo de estudiantes y decanos que pertenecen nativamente a la misma universidad.")
    @GetMapping("/entidad-educativa/{entidadId}")
    public ResponseEntity<List<Usuario>> findByEntidadEducativa(@Parameter(description = "ID raíz de la facultad/universidad") @PathVariable UUID entidadId) {
        return ResponseEntity.ok(service.findByEntidadEducativaId(entidadId));
    }

    @Operation(summary = "Usuarios inactivos o activos", description = "Separa funcionalmente la cantidad de perfiles dados de baja temporal frente a los habilitados.")
    @GetMapping("/estado/{activo}")
    public ResponseEntity<List<Usuario>> findByActivo(@Parameter(description = "Booleano que señala si están habilitados (true) o suspendidos (false)") @PathVariable Boolean activo) {
        return ResponseEntity.ok(service.findByActivo(activo));
    }

    @Operation(summary = "Participantes por entidad receptora", description = "Extrae todos los usuarios asignados operativamente a una entidad de servicio social.")
    @GetMapping("/entidad-ss/{entidadId}")
    public ResponseEntity<List<Usuario>> findByEntidadSs(@Parameter(description = "UUID base de la entidad receptora") @PathVariable UUID entidadId) {
        return ResponseEntity.ok(service.findByEntidadSsId(entidadId));
    }

    @Operation(summary = "Crear nuevo usuario", description = "Suma oficialmente un nuevo participante (ya sea un alumno, docente vinculador o empleador) al servicio unificado.")
    @PostMapping
    public ResponseEntity<Usuario> create(@RequestBody Usuario entity) {
        return new ResponseEntity<>(service.save(entity), HttpStatus.CREATED);
    }

    @Operation(summary = "Sincronizar correcciones de perfil", description = "Actúa cambiando de golpe números de teléfono, correos de contacto o las respectivas contraseñas vinculadas.")
    @PutMapping("/{id}")
    public ResponseEntity<Usuario> update(
            @Parameter(description = "UUID personal referenciado a cambiar") @PathVariable UUID id, 
            @RequestBody Usuario entity) {
        return ResponseEntity.ok(service.update(id, entity));
    }

    @Operation(summary = "Expulsar/Eliminar cuenta", description = "Ejecuta un borrado profundo para deshacer la existencia del perfil en el flujo arquitectónico normal.")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@Parameter(description = "UUID central a depurar") @PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
