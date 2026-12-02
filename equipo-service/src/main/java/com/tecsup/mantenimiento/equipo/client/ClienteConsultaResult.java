package com.tecsup.mantenimiento.equipo.client;

import com.tecsup.mantenimiento.equipo.dto.ClienteResumenDto;

/**
 * Resultado envolvente de la consulta inter-servicio con metadatos de resiliencia.
 */
public record ClienteConsultaResult(
        ClienteResumenDto cliente,
        boolean fallbackActivo,
        String mensajeResiliencia
) {
}
