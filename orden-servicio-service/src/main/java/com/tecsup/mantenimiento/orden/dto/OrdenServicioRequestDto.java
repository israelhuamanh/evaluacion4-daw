package com.tecsup.mantenimiento.orden.dto;

import com.tecsup.mantenimiento.orden.model.EstadoOrden;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO de entrada para crear o actualizar una Orden de Servicio.
 * Si 'estado' no se envia al crear, se asigna RECIBIDO por defecto.
 * Si 'fechaIngreso' no se envia al crear, se asigna la fecha/hora actual.
 */
public class OrdenServicioRequestDto {

    @NotNull(message = "El campo 'idEquipo' es obligatorio")
    @Positive(message = "El campo 'idEquipo' debe ser un numero positivo")
    private Long idEquipo;

    private LocalDateTime fechaIngreso;

    @NotBlank(message = "El campo 'descripcion' es obligatorio y no puede estar vacio")
    @Size(max = 500, message = "El campo 'descripcion' no debe exceder 500 caracteres")
    private String descripcion;

    @NotNull(message = "El campo 'costoEstimado' es obligatorio")
    @DecimalMin(value = "0.00", inclusive = true, message = "El campo 'costoEstimado' debe ser mayor o igual a 0")
    private BigDecimal costoEstimado;

    private EstadoOrden estado;

    public OrdenServicioRequestDto() {
    }

    public OrdenServicioRequestDto(Long idEquipo, LocalDateTime fechaIngreso, String descripcion,
                                   BigDecimal costoEstimado, EstadoOrden estado) {
        this.idEquipo = idEquipo;
        this.fechaIngreso = fechaIngreso;
        this.descripcion = descripcion;
        this.costoEstimado = costoEstimado;
        this.estado = estado;
    }

    public Long getIdEquipo() {
        return idEquipo;
    }

    public void setIdEquipo(Long idEquipo) {
        this.idEquipo = idEquipo;
    }

    public LocalDateTime getFechaIngreso() {
        return fechaIngreso;
    }

    public void setFechaIngreso(LocalDateTime fechaIngreso) {
        this.fechaIngreso = fechaIngreso;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public BigDecimal getCostoEstimado() {
        return costoEstimado;
    }

    public void setCostoEstimado(BigDecimal costoEstimado) {
        this.costoEstimado = costoEstimado;
    }

    public EstadoOrden getEstado() {
        return estado;
    }

    public void setEstado(EstadoOrden estado) {
        this.estado = estado;
    }
}
