package com.tecsup.mantenimiento.cliente.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * DTO de entrada para creacion y actualizacion de un Cliente.
 */
public class ClienteRequestDto {

    @NotBlank(message = "El campo 'nombres' es obligatorio y no puede estar vacio")
    @Size(max = 100, message = "El campo 'nombres' no debe exceder 100 caracteres")
    private String nombres;

    @NotBlank(message = "El campo 'apellidos' es obligatorio y no puede estar vacio")
    @Size(max = 100, message = "El campo 'apellidos' no debe exceder 100 caracteres")
    private String apellidos;

    @Size(max = 20, message = "El campo 'telefono' no debe exceder 20 caracteres")
    private String telefono;

    @Email(message = "El campo 'email' debe tener un formato de correo valido")
    @Size(max = 120, message = "El campo 'email' no debe exceder 120 caracteres")
    private String email;

    public ClienteRequestDto() {
    }

    public ClienteRequestDto(String nombres, String apellidos, String telefono, String email) {
        this.nombres = nombres;
        this.apellidos = apellidos;
        this.telefono = telefono;
        this.email = email;
    }

    public String getNombres() {
        return nombres;
    }

    public void setNombres(String nombres) {
        this.nombres = nombres;
    }

    public String getApellidos() {
        return apellidos;
    }

    public void setApellidos(String apellidos) {
        this.apellidos = apellidos;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}
