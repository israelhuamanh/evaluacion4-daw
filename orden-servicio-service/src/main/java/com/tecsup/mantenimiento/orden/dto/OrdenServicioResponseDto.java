package com.tecsup.mantenimiento.orden.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.tecsup.mantenimiento.orden.model.EstadoOrden;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO de salida de Orden de Servicio enriquecido con informacion del Equipo via OpenFeign + Resilience4j.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class OrdenServicioResponseDto {

    private Long id;
    private Long idEquipo;
    private LocalDateTime fechaIngreso;
    private String descripcion;
    private BigDecimal costoEstimado;
    private EstadoOrden estado;
    private EquipoResumenDto equipo;
    private Boolean fallbackActivo;
    private String mensajeResiliencia;

    public OrdenServicioResponseDto() {
    }

    public OrdenServicioResponseDto(Long id, Long idEquipo, LocalDateTime fechaIngreso, String descripcion,
                                    BigDecimal costoEstimado, EstadoOrden estado) {
        this.id = id;
        this.idEquipo = idEquipo;
        this.fechaIngreso = fechaIngreso;
        this.descripcion = descripcion;
        this.costoEstimado = costoEstimado;
        this.estado = estado;
    }

    public OrdenServicioResponseDto(Long id, Long idEquipo, LocalDateTime fechaIngreso, String descripcion,
                                    BigDecimal costoEstimado, EstadoOrden estado,
                                    EquipoResumenDto equipo, Boolean fallbackActivo, String mensajeResiliencia) {
        this.id = id;
        this.idEquipo = idEquipo;
        this.fechaIngreso = fechaIngreso;
        this.descripcion = descripcion;
        this.costoEstimado = costoEstimado;
        this.estado = estado;
        this.equipo = equipo;
        this.fallbackActivo = fallbackActivo;
        this.mensajeResiliencia = mensajeResiliencia;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public EquipoResumenDto getEquipo() {
        return equipo;
    }

    public void setEquipo(EquipoResumenDto equipo) {
        this.equipo = equipo;
    }

    public Boolean getFallbackActivo() {
        return fallbackActivo;
    }

    public void setFallbackActivo(Boolean fallbackActivo) {
        this.fallbackActivo = fallbackActivo;
    }

    public String getMensajeResiliencia() {
        return mensajeResiliencia;
    }

    public void setMensajeResiliencia(String mensajeResiliencia) {
        this.mensajeResiliencia = mensajeResiliencia;
    }
}