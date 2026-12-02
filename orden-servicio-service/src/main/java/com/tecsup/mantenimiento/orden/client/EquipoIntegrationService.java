package com.tecsup.mantenimiento.orden.client;

import com.tecsup.mantenimiento.orden.dto.EquipoResumenDto;
import com.tecsup.mantenimiento.orden.exception.InvalidReferenceException;
import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Servicio de comunicacion con equipo-service protegido mediante Resilience4j Circuit Breaker y Fallback.
 */
@Service
public class EquipoIntegrationService {

    private static final Logger log = LoggerFactory.getLogger(EquipoIntegrationService.class);

    private final EquipoFeignClient equipoFeignClient;

    public EquipoIntegrationService(EquipoFeignClient equipoFeignClient) {
        this.equipoFeignClient = equipoFeignClient;
    }

    @CircuitBreaker(name = "equipoServiceCB", fallbackMethod = "consultarEquipoFallback")
    public EquipoConsultaResult consultarEquipo(Long idEquipo) {
        try {
            EquipoResumenDto equipo = equipoFeignClient.obtenerEquipoPorId(idEquipo);
            if (equipo == null || equipo.getId() == null) {
                throw new InvalidReferenceException(
                        "No se puede registrar la orden: el equipo con ID " + idEquipo + " no existe en equipo-service");
            }
            return new EquipoConsultaResult(
                    equipo,
                    false,
                    "OK - Informacion obtenida de equipo-service mediante OpenFeign"
            );
        } catch (FeignException.NotFound ex) {
            throw new InvalidReferenceException(
                    "No se puede registrar la orden: el equipo con ID " + idEquipo + " no existe en equipo-service");
        }
    }

    public EquipoConsultaResult consultarEquipoFallback(Long idEquipo, Throwable ex) {
        if (ex instanceof InvalidReferenceException invalidEx) {
            throw invalidEx;
        }
        log.warn("Circuit Breaker [equipoServiceCB] activo Fallback para equipo ID {}: {}", idEquipo, ex.getMessage());
        EquipoResumenDto equipoContingencia = new EquipoResumenDto(
                idEquipo,
                "EQ-FALLBACK-" + idEquipo,
                "Equipo en modo contingencia",
                "Fallback Resilience4j",
                "Servicio equipo-service temporalmente no disponible",
                null
        );
        return new EquipoConsultaResult(
                equipoContingencia,
                true,
                "FALLBACK ACTIVO (Resilience4j - equipoServiceCB): Servicio equipo-service no disponible. Se responde mediante el metodo alternativo sin interrumpir la operacion."
        );
    }
}