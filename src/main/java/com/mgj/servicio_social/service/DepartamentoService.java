package com.mgj.servicio_social.service;


import com.mgj.servicio_social.model.Departamento;
import com.mgj.servicio_social.repository.DepartamentoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DepartamentoService {

    private final DepartamentoRepository repository;

    @Transactional(readOnly = true)
    public List<Departamento> findAll() {
        return repository.findAllByOrderByNombreAsc();
    }


}
