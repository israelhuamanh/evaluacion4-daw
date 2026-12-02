package com.tecsup.mantenimiento.orden.model;

/**
 * Estados permitidos por el PDF (pagina 5, requerimiento 4):
 * RECIBIDO, EN_REPARACION, LISTO o ENTREGADO.
 */
public enum EstadoOrden {
    RECIBIDO,
    EN_REPARACION,
    LISTO,
    ENTREGADO
}
