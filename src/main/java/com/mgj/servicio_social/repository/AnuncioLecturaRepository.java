package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.AnuncioLectura;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.UUID;

public interface AnuncioLecturaRepository extends JpaRepository<AnuncioLectura, UUID> {

    boolean existsByIdAnuncioAndIdUsuario(UUID idAnuncio, UUID idUsuario);

    @Query("SELECT COUNT(al) FROM AnuncioLectura al WHERE al.idAnuncio = :idAnuncio")
    long countLecturasByAnuncio(UUID idAnuncio);

    void deleteByIdAnuncio(UUID idAnuncio);
}
