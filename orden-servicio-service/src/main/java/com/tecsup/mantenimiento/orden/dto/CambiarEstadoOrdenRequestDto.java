package com.tecsup.mantenimiento.orden.dto;

import com.tecsup.mantenimiento.orden.model.EstadoOrden;
import jakarta.validation.constraints.NotNull;

/**
 * DTO de entrada especifico para el endpoint PUT /api/ordenes/{id}/estado.
 */
public class CambiarEstadoOrdenRequestDto {

    @NotNull(message = "El campo 'estado' es obligatorio (RECIBIDO, EN_REPARACION, LISTO, ENTREGADO)")
    private EstadoOrden estado;

    public CambiarEstadoOrdenRequestDto() {
    }

    public CambiarEstadoOrdenRequestDto(EstadoOrden estado) {
        this.estado = estado;
    }

    public EstadoOrden getEstado() {
        return estado;
    }

    public void setEstado(EstadoOrden estado) {
        this.estado = estado;
    }
}
