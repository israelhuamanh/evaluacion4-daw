package com.tecsup.mantenimiento.equipo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * DTO de entrada para creacion y actualizacion de un Equipo.
 */
public class EquipoRequestDto {

    @NotBlank(message = "El campo 'codigo' es obligatorio y no puede estar vacio")
    @Size(max = 50, message = "El campo 'codigo' no debe exceder 50 caracteres")
    private String codigo;

    @NotBlank(message = "El campo 'tipo' es obligatorio y no puede estar vacio")
    @Size(max = 80, message = "El campo 'tipo' no debe exceder 80 caracteres")
    private String tipo;

    @NotBlank(message = "El campo 'marca' es obligatorio y no puede estar vacio")
    @Size(max = 80, message = "El campo 'marca' no debe exceder 80 caracteres")
    private String marca;

    @NotBlank(message = "El campo 'modelo' es obligatorio y no puede estar vacio")
    @Size(max = 80, message = "El campo 'modelo' no debe exceder 80 caracteres")
    private String modelo;

    @NotNull(message = "El campo 'idCliente' es obligatorio")
    @Positive(message = "El campo 'idCliente' debe ser un numero positivo")
    private Long idCliente;

    public EquipoRequestDto() {
    }

    public EquipoRequestDto(String codigo, String tipo, String marca, String modelo, Long idCliente) {
        this.codigo = codigo;
        this.tipo = tipo;
        this.marca = marca;
        this.modelo = modelo;
        this.idCliente = idCliente;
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
