package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.VistaSeguimientoEstudiante;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface DashboardRepository extends JpaRepository<VistaSeguimientoEstudiante, UUID> {

    @Query("SELECT v FROM VistaSeguimientoEstudiante v WHERE " +
           "v.entidadEduId = :idEntEdu AND " +
           "(:grado IS NULL OR v.grado = :grado) AND " +
           "(:busqueda IS NULL OR LOWER(v.nombreCompleto) LIKE LOWER(CONCAT('%', :busqueda, '%')) OR v.identificacion LIKE CONCAT('%', :busqueda, '%'))")
    List<VistaSeguimientoEstudiante> findByFiltros(@Param("idEntEdu") UUID idEntEdu, @Param("grado") String grado, @Param("busqueda") String busqueda);

    @Query("SELECT v.estado, COUNT(v) FROM VistaSeguimientoEstudiante v WHERE v.entidadEduId = :idEntEdu AND v.estudianteId != :idExcluir GROUP BY v.estado")
    List<Object[]> countByEstado(@Param("idEntEdu") UUID idEntEdu, @Param("idExcluir") UUID idExcluir);

    @Query("SELECT v.grado, AVG( (v.horasValidadas * 100.0) / v.horasTotales ) FROM VistaSeguimientoEstudiante v WHERE v.entidadEduId = :idEntEdu GROUP BY v.grado")
    List<Object[]> getPromedioCumplimientoPorGrado(@Param("idEntEdu") UUID idEntEdu);
    
    List<VistaSeguimientoEstudiante> findByEntidadEduId(UUID idEntEdu);

    @Query("SELECT MONTH(a.horaInicio), SUM(ae.horasValidadas) " +
           "FROM ActividadEstudiante ae JOIN ae.actividad a JOIN ae.estudiante u " +
           "WHERE u.entidadEducativa.id = :idEntEdu AND ae.asistencia = true " +
           "GROUP BY MONTH(a.horaInicio)")
    List<Object[]> getEvolucionMensual(@Param("idEntEdu") UUID idEntEdu);

    @Query("SELECT e.nombre, SUM(ae.horasValidadas), COUNT(DISTINCT u.id) " +
           "FROM ActividadEstudiante ae " +
           "JOIN ae.actividad a " +
           "JOIN a.ofertaEntidad oe " +
           "JOIN oe.entidad e " +
           "JOIN ae.estudiante u " +
           "WHERE u.entidadEducativa.id = :idEntEdu AND ae.asistencia = true " +
           "GROUP BY e.nombre " +
           "ORDER BY SUM(ae.horasValidadas) DESC")
    List<Object[]> getTopEntidades(@Param("idEntEdu") UUID idEntEdu);
}
