package com.tecsup.mantenimiento.equipo.repository;

import com.tecsup.mantenimiento.equipo.model.Equipo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EquipoRepository extends JpaRepository<Equipo, Long> {

    boolean existsByCodigoIgnoreCase(String codigo);

    Optional<Equipo> findByCodigoIgnoreCase(String codigo);
}
