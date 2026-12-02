package com.tecsup.mantenimiento.equipo.client;

import com.tecsup.mantenimiento.equipo.dto.ClienteResumenDto;
import com.tecsup.mantenimiento.equipo.exception.InvalidReferenceException;
import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Servicio de integracion con cliente-service protegido con Resilience4j Circuit Breaker y Fallback.
 */
@Service
public class ClienteIntegrationService {

    private static final Logger log = LoggerFactory.getLogger(ClienteIntegrationService.class);

    private final ClienteFeignClient clienteFeignClient;

    public ClienteIntegrationService(ClienteFeignClient clienteFeignClient) {
        this.clienteFeignClient = clienteFeignClient;
    }

    @CircuitBreaker(name = "clienteServiceCB", fallbackMethod = "consultarClienteFallback")
    public ClienteConsultaResult consultarCliente(Long idCliente) {
        try {
            ClienteResumenDto cliente = clienteFeignClient.obtenerClientePorId(idCliente);
            if (cliente == null || cliente.getId() == null) {
                throw new InvalidReferenceException(
                        "No se puede asociar el equipo: el cliente con ID " + idCliente + " no existe en cliente-service");
            }
            return new ClienteConsultaResult(
                    cliente,
                    false,
                    "OK - Informacion obtenida de cliente-service mediante OpenFeign"
            );
        } catch (FeignException.NotFound ex) {
            throw new InvalidReferenceException(
                    "No se puede asociar el equipo: el cliente con ID " + idCliente + " no existe en cliente-service");
        }
    }

    public ClienteConsultaResult consultarClienteFallback(Long idCliente, Throwable ex) {
        if (ex instanceof InvalidReferenceException invalidEx) {
            throw invalidEx;
        }
        log.warn("Circuit Breaker [clienteServiceCB] activo Fallback para cliente ID {}: {}", idCliente, ex.getMessage());
        ClienteResumenDto clienteContingencia = new ClienteResumenDto(
                idCliente,
                "Cliente Temporal (Fallback)",
                "Servicio cliente-service no disponible",
                "N/D",
                "fallback@mantenimiento.local"
        );
        return new ClienteConsultaResult(
                clienteContingencia,
                true,
                "FALLBACK ACTIVO (Resilience4j - clienteServiceCB): Servicio cliente-service no disponible. Se responde con datos alternativos sin interrumpir la operacion."
        );
    }
}
