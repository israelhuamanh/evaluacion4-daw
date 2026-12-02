package com.tecsup.mantenimiento.equipo.client;

import com.tecsup.mantenimiento.equipo.dto.ClienteResumenDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Cliente declarativo OpenFeign que consume cliente-service
 * utilizando su nombre registrado en Eureka Server.
 */
@FeignClient(name = "cliente-service", url = "${CLIENTES_SERVICE_URL:}")
public interface ClienteFeignClient {

    @GetMapping("/api/clientes/{id}")
    ClienteResumenDto obtenerClientePorId(@PathVariable("id") Long id);
}
