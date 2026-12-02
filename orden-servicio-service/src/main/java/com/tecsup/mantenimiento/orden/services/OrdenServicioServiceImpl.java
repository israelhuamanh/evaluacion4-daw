package com.tecsup.mantenimiento.orden.services;

import com.tecsup.mantenimiento.orden.client.EquipoConsultaResult;
import com.tecsup.mantenimiento.orden.client.EquipoIntegrationService;
import com.tecsup.mantenimiento.orden.dto.CambiarEstadoOrdenRequestDto;
import com.tecsup.mantenimiento.orden.dto.OrdenServicioRequestDto;
import com.tecsup.mantenimiento.orden.dto.OrdenServicioResponseDto;
import com.tecsup.mantenimiento.orden.exception.ResourceNotFoundException;
import com.tecsup.mantenimiento.orden.model.EstadoOrden;
import com.tecsup.mantenimiento.orden.model.OrdenServicio;
import com.tecsup.mantenimiento.orden.repository.OrdenServicioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class OrdenServicioServiceImpl implements OrdenServicioService {

    private final OrdenServicioRepository ordenRepository;
    private final EquipoIntegrationService equipoIntegrationService;

    public OrdenServicioServiceImpl(OrdenServicioRepository ordenRepository,
                                    EquipoIntegrationService equipoIntegrationService) {
        this.ordenRepository = ordenRepository;
        this.equipoIntegrationService = equipoIntegrationService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrdenServicioResponseDto> listarTodas() {
        return ordenRepository.findAll()
                .stream()
                .map(this::toBasicResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public OrdenServicioResponseDto obtenerPorId(Long id) {
        OrdenServicio orden = buscarEntidadPorId(id);
        EquipoConsultaResult resultadoEquipo = equipoIntegrationService.consultarEquipo(orden.getIdEquipo());
        return toEnrichedResponseDto(orden, resultadoEquipo);
    }

    @Override
    public OrdenServicioResponseDto crear(OrdenServicioRequestDto request) {
        // Comunicacion OpenFeign + Resilience4j Circuit Breaker con equipo-service
        EquipoConsultaResult resultadoEquipo = equipoIntegrationService.consultarEquipo(request.getIdEquipo());

        OrdenServicio nueva = new OrdenServicio();
        nueva.setIdEquipo(request.getIdEquipo());
        nueva.setFechaIngreso(request.getFechaIngreso() != null ? request.getFechaIngreso() : LocalDateTime.now());
        nueva.setDescripcion(request.getDescripcion().trim());
        nueva.setCostoEstimado(request.getCostoEstimado());
        nueva.setEstado(request.getEstado() != null ? request.getEstado() : EstadoOrden.RECIBIDO);

        OrdenServicio guardada = ordenRepository.save(nueva);
        return toEnrichedResponseDto(guardada, resultadoEquipo);
    }

    @Override
    public OrdenServicioResponseDto actualizar(Long id, OrdenServicioRequestDto request) {
        OrdenServicio existente = buscarEntidadPorId(id);

        EquipoConsultaResult resultadoEquipo = equipoIntegrationService.consultarEquipo(request.getIdEquipo());

        existente.setIdEquipo(request.getIdEquipo());
        if (request.getFechaIngreso() != null) {
            existente.setFechaIngreso(request.getFechaIngreso());
        }
        existente.setDescripcion(request.getDescripcion().trim());
        existente.setCostoEstimado(request.getCostoEstimado());
        if (request.getEstado() != null) {
            existente.setEstado(request.getEstado());
        }

        OrdenServicio actualizada = ordenRepository.save(existente);
        return toEnrichedResponseDto(actualizada, resultadoEquipo);
    }

    @Override
    public OrdenServicioResponseDto cambiarEstado(Long id, CambiarEstadoOrdenRequestDto request) {
        OrdenServicio existente = buscarEntidadPorId(id);
        existente.setEstado(request.getEstado());
        OrdenServicio actualizada = ordenRepository.save(existente);
        EquipoConsultaResult resultadoEquipo = equipoIntegrationService.consultarEquipo(actualizada.getIdEquipo());
        return toEnrichedResponseDto(actualizada, resultadoEquipo);
    }

    @Override
    public void eliminar(Long id) {
        OrdenServicio existente = buscarEntidadPorId(id);
        ordenRepository.delete(existente);
    }

    private OrdenServicio buscarEntidadPorId(Long id) {
        return ordenRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No se encontro la orden de servicio con ID: " + id));
    }

    private OrdenServicioResponseDto toBasicResponseDto(OrdenServicio orden) {
        return new OrdenServicioResponseDto(
                orden.getId(),
                orden.getIdEquipo(),
                orden.getFechaIngreso(),
                orden.getDescripcion(),
                orden.getCostoEstimado(),
                orden.getEstado()
        );
    }

    private OrdenServicioResponseDto toEnrichedResponseDto(OrdenServicio orden, EquipoConsultaResult resultadoEquipo) {
        return new OrdenServicioResponseDto(
                orden.getId(),
                orden.getIdEquipo(),
                orden.getFechaIngreso(),
                orden.getDescripcion(),
                orden.getCostoEstimado(),
                orden.getEstado(),
                resultadoEquipo.equipo(),
                resultadoEquipo.fallbackActivo(),
                resultadoEquipo.mensajeResiliencia()
        );
    }
}