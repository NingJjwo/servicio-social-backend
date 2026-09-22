package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.AnuncioLectura;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface AnuncioLecturaRepository extends JpaRepository<AnuncioLectura, UUID> {

    boolean existsByIdAnuncioAndIdUsuario(UUID idAnuncio, UUID idUsuario);

    @Query("SELECT COUNT(al) FROM AnuncioLectura al WHERE al.idAnuncio = :idAnuncio")
    long countLecturasByAnuncio(UUID idAnuncio);

    @Query("SELECT al.idAnuncio, COUNT(al) FROM AnuncioLectura al WHERE al.idAnuncio IN :anuncioIds GROUP BY al.idAnuncio")
    List<Object[]> countByIdAnuncioIn(@Param("anuncioIds") Set<UUID> anuncioIds);

    @Query("SELECT DISTINCT al.idAnuncio FROM AnuncioLectura al WHERE al.idAnuncio IN :anuncioIds AND al.idUsuario = :idUsuario")
    Set<UUID> findIdAnuncioLeidosByUsuario(@Param("anuncioIds") Set<UUID> anuncioIds, @Param("idUsuario") UUID idUsuario);

    void deleteByIdAnuncio(UUID idAnuncio);
}
