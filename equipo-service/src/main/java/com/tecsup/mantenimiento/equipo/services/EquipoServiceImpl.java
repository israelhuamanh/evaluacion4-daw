package com.tecsup.mantenimiento.equipo.services;

import com.tecsup.mantenimiento.equipo.client.ClienteConsultaResult;
import com.tecsup.mantenimiento.equipo.client.ClienteIntegrationService;
import com.tecsup.mantenimiento.equipo.dto.EquipoRequestDto;
import com.tecsup.mantenimiento.equipo.dto.EquipoResponseDto;
import com.tecsup.mantenimiento.equipo.exception.DuplicateResourceException;
import com.tecsup.mantenimiento.equipo.exception.ResourceNotFoundException;
import com.tecsup.mantenimiento.equipo.model.Equipo;
import com.tecsup.mantenimiento.equipo.repository.EquipoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class EquipoServiceImpl implements EquipoService {

    private final EquipoRepository equipoRepository;
    private final ClienteIntegrationService clienteIntegrationService;

    public EquipoServiceImpl(EquipoRepository equipoRepository,
                             ClienteIntegrationService clienteIntegrationService) {
        this.equipoRepository = equipoRepository;
        this.clienteIntegrationService = clienteIntegrationService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<EquipoResponseDto> listarTodos() {
        return equipoRepository.findAll()
                .stream()
                .map(this::toBasicResponseDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public EquipoResponseDto obtenerPorId(Long id) {
        Equipo equipo = buscarEntidadPorId(id);
        ClienteConsultaResult resultadoCliente = clienteIntegrationService.consultarCliente(equipo.getIdCliente());
        return toEnrichedResponseDto(equipo, resultadoCliente);
    }

    @Override
    public EquipoResponseDto crear(EquipoRequestDto request) {
        String codigoNormalizado = request.getCodigo().trim();
        if (equipoRepository.existsByCodigoIgnoreCase(codigoNormalizado)) {
            throw new DuplicateResourceException(
                    "Ya existe un equipo registrado con el codigo: " + codigoNormalizado);
        }

        // Comunicacion OpenFeign + Resilience4j Circuit Breaker con cliente-service
        ClienteConsultaResult resultadoCliente = clienteIntegrationService.consultarCliente(request.getIdCliente());

        Equipo nuevo = new Equipo();
        aplicarDatos(nuevo, request, codigoNormalizado);
        Equipo guardado = equipoRepository.save(nuevo);
        return toEnrichedResponseDto(guardado, resultadoCliente);
    }

    @Override
    public EquipoResponseDto actualizar(Long id, EquipoRequestDto request) {
        Equipo existente = buscarEntidadPorId(id);
        String codigoNormalizado = request.getCodigo().trim();

        equipoRepository.findByCodigoIgnoreCase(codigoNormalizado)
                .filter(otro -> !otro.getId().equals(id))
                .ifPresent(otro -> {
                    throw new DuplicateResourceException(
                            "Ya existe otro equipo registrado con el codigo: " + codigoNormalizado);
                });

        ClienteConsultaResult resultadoCliente = clienteIntegrationService.consultarCliente(request.getIdCliente());

        aplicarDatos(existente, request, codigoNormalizado);
        Equipo actualizado = equipoRepository.save(existente);
        return toEnrichedResponseDto(actualizado, resultadoCliente);
    }

    @Override
    public void eliminar(Long id) {
        Equipo existente = buscarEntidadPorId(id);
        equipoRepository.delete(existente);
    }

    private Equipo buscarEntidadPorId(Long id) {
        return equipoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No se encontro el equipo con ID: " + id));
    }

    private void aplicarDatos(Equipo equipo, EquipoRequestDto request, String codigoNormalizado) {
        equipo.setCodigo(codigoNormalizado);
        equipo.setTipo(request.getTipo().trim());
        equipo.setMarca(request.getMarca().trim());
        equipo.setModelo(request.getModelo().trim());
        equipo.setIdCliente(request.getIdCliente());
    }

    private EquipoResponseDto toBasicResponseDto(Equipo equipo) {
        return new EquipoResponseDto(
                equipo.getId(),
                equipo.getCodigo(),
                equipo.getTipo(),
                equipo.getMarca(),
                equipo.getModelo(),
                equipo.getIdCliente()
        );
    }

    private EquipoResponseDto toEnrichedResponseDto(Equipo equipo, ClienteConsultaResult resultadoCliente) {
        return new EquipoResponseDto(
                equipo.getId(),
                equipo.getCodigo(),
                equipo.getTipo(),
                equipo.getMarca(),
                equipo.getModelo(),
                equipo.getIdCliente(),
                resultadoCliente.cliente(),
                resultadoCliente.fallbackActivo(),
                resultadoCliente.mensajeResiliencia()
        );
    }
}