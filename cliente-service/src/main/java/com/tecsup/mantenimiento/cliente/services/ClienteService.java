package com.tecsup.mantenimiento.cliente.services;

import com.tecsup.mantenimiento.cliente.dto.ClienteRequestDto;
import com.tecsup.mantenimiento.cliente.dto.ClienteResponseDto;

import java.util.List;

public interface ClienteService {

    List<ClienteResponseDto> listarTodos();

    ClienteResponseDto obtenerPorId(Long id);

    ClienteResponseDto crear(ClienteRequestDto request);

    ClienteResponseDto actualizar(Long id, ClienteRequestDto request);

    void eliminar(Long id);
}
