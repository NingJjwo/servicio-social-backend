package com.mgj.servicio_social.model.enums;

public enum TicketPriority {

    BAJA("48 horas"),
    MEDIA("24 horas"),
    ALTA("4 horas");

    private final String estimatedResponseTime;

    TicketPriority(String estimatedResponseTime) {
        this.estimatedResponseTime = estimatedResponseTime;
    }

    public String estimatedResponseTime() {
        return estimatedResponseTime;
    }
}
