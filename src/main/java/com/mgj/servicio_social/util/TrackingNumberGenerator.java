package com.mgj.servicio_social.util;

import com.mgj.servicio_social.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class TrackingNumberGenerator {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private final TicketRepository ticketRepository;

    public String generate() {
        String prefix = "TKT-" + LocalDateTime.now().format(FORMAT) + "-";
        String candidate;
        do {
            String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase(Locale.ROOT);
            candidate = prefix + suffix;
        } while (ticketRepository.existsByTrackingNumber(candidate));
        return candidate;
    }
}
