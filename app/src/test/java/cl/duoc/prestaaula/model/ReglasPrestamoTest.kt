package cl.duoc.prestaaula.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReglasPrestamoTest {
    private val fecha = "15/12/2026"
    private val bloque = BLOQUES.first()
    private val equipo = Equipo("NB-001", "Notebook", "Lenovo")

    @Test
    fun equipoDisponibleYHorarioLibrePermitenReservar() {
        assertTrue(ReglasPrestamo.equipoLibre(equipo, emptyList(), fecha, bloque))
    }

    @Test
    fun equipoEnMantencionNoSePuedeReservar() {
        val enMantencion = equipo.copy(estado = EstadoEquipo.MANTENCION)

        assertFalse(ReglasPrestamo.equipoLibre(enMantencion, emptyList(), fecha, bloque))
    }

    @Test
    fun equipoInexistenteNoSePuedeReservar() {
        assertFalse(ReglasPrestamo.equipoLibre(null, emptyList(), fecha, bloque))
    }

    @Test
    fun reservaActivaDelMismoEquipoBloqueaEseHorario() {
        val reserva = prestamo(estado = EstadoPrestamo.RESERVADO)

        assertFalse(ReglasPrestamo.equipoLibre(equipo, listOf(reserva), fecha, bloque))
    }

    @Test
    fun prestamoRetiradoTambienBloqueaElHorario() {
        val retiro = prestamo(estado = EstadoPrestamo.RETIRADO)

        assertFalse(ReglasPrestamo.equipoLibre(equipo, listOf(retiro), fecha, bloque))
    }

    @Test
    fun prestamoDevueltoOLiberadoNoBloqueaElHorario() {
        val finalizados = listOf(
            prestamo(estado = EstadoPrestamo.DEVUELTO),
            prestamo(estado = EstadoPrestamo.CANCELADO)
        )

        assertTrue(ReglasPrestamo.equipoLibre(equipo, finalizados, fecha, bloque))
    }

    @Test
    fun docenteConReservaActivaNoPuedeReservarOtroEquipoEnElMismoBloque() {
        val reserva = prestamo(equipoId = "TB-001", docente = "Ana Torres")

        assertTrue(ReglasPrestamo.docenteOcupado("Ana Torres", listOf(reserva), fecha, bloque))
    }

    @Test
    fun otraFechaOtroBloqueYOtroDocenteNoCuentanComoOcupacion() {
        val reserva = prestamo(equipoId = "TB-001", docente = "Luis Rojas")

        assertFalse(ReglasPrestamo.docenteOcupado("Ana Torres", listOf(reserva), fecha, bloque))
        assertFalse(ReglasPrestamo.docenteOcupado("Luis Rojas", listOf(reserva), "16/12/2026", bloque))
        assertFalse(ReglasPrestamo.docenteOcupado("Luis Rojas", listOf(reserva), fecha, BLOQUES.last()))
    }

    @Test
    fun prestamosFinalizadosNoMantienenOcupadoAlDocente() {
        val finalizados = listOf(
            prestamo(estado = EstadoPrestamo.DEVUELTO),
            prestamo(estado = EstadoPrestamo.CANCELADO)
        )

        assertFalse(ReglasPrestamo.docenteOcupado("Ana Torres", finalizados, fecha, bloque))
    }

    private fun prestamo(
        equipoId: String = equipo.id,
        docente: String = "Ana Torres",
        estado: EstadoPrestamo = EstadoPrestamo.RESERVADO,
        fechaPrestamo: String = fecha,
        bloquePrestamo: String = bloque
    ) = Prestamo(
        equipoId = equipoId,
        docente = docente,
        curso = "7°A",
        fecha = fechaPrestamo,
        bloque = bloquePrestamo,
        estado = estado
    )
}
