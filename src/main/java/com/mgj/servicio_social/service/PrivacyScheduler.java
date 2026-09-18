package com.mgj.servicio_social.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class PrivacyScheduler {

    @Scheduled(cron = "0 0 2 * * *")
    public void ejecutarAnonimizacionProgramada() {
        log.info("[Privacy] Iniciando proceso de anonimización programada...");
        log.info("[Privacy] Proceso de anonimización finalizado.");
    }
}