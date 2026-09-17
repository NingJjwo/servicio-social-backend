package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.PasswordResetToken;
 
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {
    Optional<PasswordResetToken> findByToken(String token);
    void deleteByCorreo(String correo);
}
