package com.tornidoscopio.tp.servicio;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Implementación concreta del Patrón Strategy ({@link IAuditor}) para el registro
 * de auditoría (Requerimiento Especial CU023).
 * Registra usuario, fecha/hora y evento en el log del sistema.
 */
@Component
public class AuditorLog implements IAuditor {

    private static final Logger logger = LoggerFactory.getLogger(AuditorLog.class);
    private static final DateTimeFormatter FORMATO_FECHA_HORA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public void registrar(String evento, String idUsuario) {
        String usuario = (idUsuario == null || idUsuario.isBlank()) ? "SISTEMA" : idUsuario.trim();
        LocalDateTime fechaHora = LocalDateTime.now();
        logger.info("[AUDITORIA] Fecha/Hora: {} | Usuario: {} | Evento: {}",
                fechaHora.format(FORMATO_FECHA_HORA), usuario, evento);
    }
}
