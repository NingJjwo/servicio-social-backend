package com.mgj.servicio_social.export;

import com.mgj.servicio_social.model.Auditoria;

import java.util.List;

@FunctionalInterface
public interface AuditoriaExporter {

    byte[] export(List<Auditoria> data);
}
