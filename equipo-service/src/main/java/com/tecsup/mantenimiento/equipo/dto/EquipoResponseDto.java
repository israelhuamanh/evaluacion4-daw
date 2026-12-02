package com.tecsup.mantenimiento.equipo.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * DTO de salida de Equipo enriquecido con datos de Cliente obtenidos via OpenFeign + Resilience4j.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class EquipoResponseDto {

    private Long id;
    private String codigo;
    private String tipo;
    private String marca;
    private String modelo;
    private Long idCliente;
    private ClienteResumenDto cliente;
    private Boolean fallbackActivo;
    private String mensajeResiliencia;

    public EquipoResponseDto() {
    }

    public EquipoResponseDto(Long id, String codigo, String tipo, String marca, String modelo, Long idCliente) {
        this.id = id;
        this.codigo = codigo;
        this.tipo = tipo;
        this.marca = marca;
        this.modelo = modelo;
        this.idCliente = idCliente;
    }

    public EquipoResponseDto(Long id, String codigo, String tipo, String marca, String modelo, Long idCliente,
                             ClienteResumenDto cliente, Boolean fallbackActivo, String mensajeResiliencia) {
        this.id = id;
        this.codigo = codigo;
        this.tipo = tipo;
        this.marca = marca;
        this.modelo = modelo;
        this.idCliente = idCliente;
        this.cliente = cliente;
        this.fallbackActivo = fallbackActivo;
        this.mensajeResiliencia = mensajeResiliencia;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public String getMarca() {
        return marca;
    }

    public void setMarca(String marca) {
        this.marca = marca;
    }

    public String getModelo() {
        return modelo;
    }

    public void setModelo(String modelo) {
        this.modelo = modelo;
    }

    public Long getIdCliente() {
        return idCliente;
    }

    public void setIdCliente(Long idCliente) {
        this.idCliente = idCliente;
    }

    public ClienteResumenDto getCliente() {
        return cliente;
    }

    public void setCliente(ClienteResumenDto cliente) {
        this.cliente = cliente;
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
