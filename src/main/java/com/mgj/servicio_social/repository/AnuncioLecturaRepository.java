package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.AnuncioLectura;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AnuncioLecturaRepository extends JpaRepository<AnuncioLectura, UUID> {

    boolean existsByIdAnuncioAndIdUsuario(UUID idAnuncio, UUID idUsuario);

    List<AnuncioLectura> findAllByIdUsuario(UUID idUsuario);

    @Query("SELECT COUNT(al) FROM AnuncioLectura al WHERE al.idAnuncio = :idAnuncio")
    long countLecturasByAnuncio(UUID idAnuncio);

    void deleteByIdAnuncio(UUID idAnuncio);
}
