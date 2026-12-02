package com.tecsup.mantenimiento.orden.repository;

import com.tecsup.mantenimiento.orden.model.OrdenServicio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface OrdenServicioRepository extends JpaRepository<OrdenServicio, Long> {
}
