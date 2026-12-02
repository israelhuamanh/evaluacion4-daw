package com.tecsup.mantenimiento.orden.services;

import com.tecsup.mantenimiento.orden.dto.CambiarEstadoOrdenRequestDto;
import com.tecsup.mantenimiento.orden.dto.OrdenServicioRequestDto;
import com.tecsup.mantenimiento.orden.dto.OrdenServicioResponseDto;

import java.util.List;

public interface OrdenServicioService {

    List<OrdenServicioResponseDto> listarTodas();

    OrdenServicioResponseDto obtenerPorId(Long id);

    OrdenServicioResponseDto crear(OrdenServicioRequestDto request);

    OrdenServicioResponseDto actualizar(Long id, OrdenServicioRequestDto request);

    OrdenServicioResponseDto cambiarEstado(Long id, CambiarEstadoOrdenRequestDto request);

    void eliminar(Long id);
}
