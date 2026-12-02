package com.tecsup.mantenimiento.orden.controller;

import com.tecsup.mantenimiento.orden.dto.CambiarEstadoOrdenRequestDto;
import com.tecsup.mantenimiento.orden.dto.OrdenServicioRequestDto;
import com.tecsup.mantenimiento.orden.dto.OrdenServicioResponseDto;
import com.tecsup.mantenimiento.orden.services.OrdenServicioService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/ordenes")
public class OrdenServicioController {

    private final OrdenServicioService ordenService;

    public OrdenServicioController(OrdenServicioService ordenService) {
        this.ordenService = ordenService;
    }

    @GetMapping
    public ResponseEntity<List<OrdenServicioResponseDto>> listarOrdenes() {
        return ResponseEntity.ok(ordenService.listarTodas());
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrdenServicioResponseDto> obtenerOrdenPorId(@PathVariable Long id) {
        return ResponseEntity.ok(ordenService.obtenerPorId(id));
    }

    @GetMapping("/{id}/detalle")
    public ResponseEntity<OrdenServicioResponseDto> obtenerDetalleOrdenConEquipo(@PathVariable Long id) {
        return ResponseEntity.ok(ordenService.obtenerPorId(id));
    }

    @PostMapping
    public ResponseEntity<OrdenServicioResponseDto> crearOrden(@Valid @RequestBody OrdenServicioRequestDto request) {
        OrdenServicioResponseDto creada = ordenService.crear(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(creada.getId())
                .toUri();
        return ResponseEntity.created(location).body(creada);
    }

    @PutMapping("/{id}")
    public ResponseEntity<OrdenServicioResponseDto> actualizarOrden(
            @PathVariable Long id,
            @Valid @RequestBody OrdenServicioRequestDto request) {
        return ResponseEntity.ok(ordenService.actualizar(id, request));
    }

    @PutMapping("/{id}/estado")
    public ResponseEntity<OrdenServicioResponseDto> cambiarEstadoOrden(
            @PathVariable Long id,
            @Valid @RequestBody CambiarEstadoOrdenRequestDto request) {
        return ResponseEntity.ok(ordenService.cambiarEstado(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarOrden(@PathVariable Long id) {
        ordenService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}