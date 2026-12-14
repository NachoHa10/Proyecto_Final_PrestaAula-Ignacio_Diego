package cl.duoc.prestaaula.model

/** Reglas de disponibilidad sin dependencias de Android para poder probarlas con JUnit local. */
object ReglasPrestamo {
    /** RESERVADO y RETIRADO ocupan el horario; DEVUELTO y CANCELADO lo liberan. */
    fun esActivo(prestamo: Prestamo): Boolean =
        prestamo.estado == EstadoPrestamo.RESERVADO || prestamo.estado == EstadoPrestamo.RETIRADO

    /** Un equipo inexistente o en mantención no se puede reservar. */
    fun equipoLibre(
        equipo: Equipo?,
        prestamos: List<Prestamo>,
        fecha: String,
        bloque: String
    ): Boolean {
        if (equipo == null || equipo.estado == EstadoEquipo.MANTENCION) return false
        return prestamos.none {
            esActivo(it) && it.equipoId == equipo.id && it.fecha == fecha && it.bloque == bloque
        }
    }

    /** Un docente no puede mantener dos reservas activas en el mismo bloque. */
    fun docenteOcupado(
        docente: String,
        prestamos: List<Prestamo>,
        fecha: String,
        bloque: String
    ): Boolean = prestamos.any {
        esActivo(it) && it.docente == docente && it.fecha == fecha && it.bloque == bloque
    }
}
