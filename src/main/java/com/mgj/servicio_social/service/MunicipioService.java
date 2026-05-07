package com.mgj.servicio_social.service;


import com.mgj.servicio_social.model.Municipio;
import com.mgj.servicio_social.repository.MunicipioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MunicipioService {

    private final MunicipioRepository repository;

    @Transactional(readOnly = true)
    public List<Municipio> findByDepartamentoId(UUID departamentoId) {
        return repository.findByDepartamento_IdOrderByNombreAsc(departamentoId);
    }


}
