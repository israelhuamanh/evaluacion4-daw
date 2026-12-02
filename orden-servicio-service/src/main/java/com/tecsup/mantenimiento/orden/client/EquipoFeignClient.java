package com.tecsup.mantenimiento.orden.client;

import com.tecsup.mantenimiento.orden.dto.EquipoResumenDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Cliente declarativo OpenFeign que consume equipo-service
 * utilizando su nombre registrado en Eureka Server.
 */
@FeignClient(name = "equipo-service", url = "${EQUIPOS_SERVICE_URL:}")
public interface EquipoFeignClient {

    @GetMapping("/api/equipos/{id}")
    EquipoResumenDto obtenerEquipoPorId(@PathVariable("id") Long id);
}