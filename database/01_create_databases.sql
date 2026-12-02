-- ============================================================================
-- EVALUACION N.º 03 - DESARROLLO DE APLICACIONES WEB: MICROSERVICIOS
-- Proyecto : Sistema de Gestion de Mantenimiento de Equipos (Laboratorio 08/09)
-- Estudiante: Huaman Huaman Israel Angel
-- Motor    : MySQL / MariaDB (puerto 3306 por defecto en entorno dev)
-- ============================================================================
-- Nota sobre la creacion de tablas:
-- En el perfil "dev", cada microservicio configura:
--   spring.jpa.hibernate.ddl-auto: update
-- Por ello, Hibernate genera/actualiza automaticamente las tablas (clientes,
-- equipos, ordenes_servicio) dentro de su base de datos correspondiente al
-- iniciar cada microservicio. A continuacion se incluyen tambien las sentencias
-- CREATE TABLE IF NOT EXISTS equivalentes al modelo JPA para referencia y para
-- despliegues donde se utilice ddl-auto: validate.
-- ============================================================================

CREATE DATABASE IF NOT EXISTS bd_cliente
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

CREATE DATABASE IF NOT EXISTS bd_equipo
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

CREATE DATABASE IF NOT EXISTS bd_orden_servicio
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

-- ============================================================================
-- 1. Base de datos de cliente-service (bd_cliente)
-- ============================================================================
USE bd_cliente;

CREATE TABLE IF NOT EXISTS clientes (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nombres VARCHAR(100) NOT NULL,
    apellidos VARCHAR(100) NOT NULL,
    telefono VARCHAR(20) NULL,
    email VARCHAR(120) NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 2. Base de datos de equipo-service (bd_equipo)
-- Nota: id_cliente almacena solo el ID logico del cliente en cliente-service.
-- No existe FOREIGN KEY hacia bd_cliente para respetar el aislamiento de BD.
-- ============================================================================
USE bd_equipo;

CREATE TABLE IF NOT EXISTS equipos (
    id BIGINT NOT NULL AUTO_INCREMENT,
    codigo VARCHAR(50) NOT NULL,
    tipo VARCHAR(80) NOT NULL,
    marca VARCHAR(80) NOT NULL,
    modelo VARCHAR(80) NOT NULL,
    id_cliente BIGINT NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_equipos_codigo (codigo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 3. Base de datos de orden-servicio-service (bd_orden_servicio)
-- Nota: id_equipo almacena solo el ID logico del equipo en equipo-service.
-- Estados validos: RECIBIDO, EN_REPARACION, LISTO, ENTREGADO.
-- ============================================================================
USE bd_orden_servicio;

CREATE TABLE IF NOT EXISTS ordenes_servicio (
    id BIGINT NOT NULL AUTO_INCREMENT,
    id_equipo BIGINT NOT NULL,
    fecha_ingreso DATETIME(6) NOT NULL,
    descripcion VARCHAR(500) NOT NULL,
    costo_estimado DECIMAL(10, 2) NOT NULL,
    estado VARCHAR(30) NOT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
