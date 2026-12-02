package com.tecsup.mantenimiento.orden.dto;

/**
 * DTO auxiliar para deserializar la respuesta REST de equipo-service al validar idEquipo.
 */
public class EquipoResumenDto {

    private Long id;
    private String codigo;
    private String tipo;
    private String marca;
    private String modelo;
    private Long idCliente;

    public EquipoResumenDto() {
    }

    public EquipoResumenDto(Long id, String codigo, String tipo, String marca, String modelo, Long idCliente) {
        this.id = id;
        this.codigo = codigo;
        this.tipo = tipo;
        this.marca = marca;
        this.modelo = modelo;
        this.idCliente = idCliente;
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
}
