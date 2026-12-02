package com.tecsup.mantenimiento.orden.client;

import com.tecsup.mantenimiento.orden.dto.EquipoResumenDto;

/**
 * Resultado envolvente de la consulta a equipo-service con estado de resiliencia.
 */
public record EquipoConsultaResult(
        EquipoResumenDto equipo,
        boolean fallbackActivo,
        String mensajeResiliencia
) {
}