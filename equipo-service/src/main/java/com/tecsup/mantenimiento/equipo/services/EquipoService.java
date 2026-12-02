package com.tecsup.mantenimiento.equipo.services;

import com.tecsup.mantenimiento.equipo.dto.EquipoRequestDto;
import com.tecsup.mantenimiento.equipo.dto.EquipoResponseDto;

import java.util.List;

public interface EquipoService {

    List<EquipoResponseDto> listarTodos();

    EquipoResponseDto obtenerPorId(Long id);

    EquipoResponseDto crear(EquipoRequestDto request);

    EquipoResponseDto actualizar(Long id, EquipoRequestDto request);

    void eliminar(Long id);
}
