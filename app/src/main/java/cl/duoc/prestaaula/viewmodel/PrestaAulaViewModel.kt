package cl.duoc.prestaaula.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.prestaaula.data.AppDatabase
import cl.duoc.prestaaula.model.*
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class PrestaAulaViewModel(app: Application) : AndroidViewModel(app) {

    private val db = AppDatabase.obtener(app)
    private val usuarioDao = db.usuarioDao()
    private val equipoDao = db.equipoDao()
    private val prestamoDao = db.prestamoDao()
    private val favoritoDao = db.favoritoDao()

    var usuario by mutableStateOf<Usuario?>(null)
        private set
    var equipos by mutableStateOf<List<Equipo>>(emptyList())
        private set
    var prestamos by mutableStateOf<List<Prestamo>>(emptyList())
        private set
    var favoritos by mutableStateOf<List<Favorito>>(emptyList())
        private set

    private val semilla = viewModelScope.launch {
        if (usuarioDao.contar() == 0) {
            usuarioDao.insertarTodos(
                listOf(
                    Usuario(nombre = "Ana Torres", correo = "docente1@marcelapaz.cl", clave = "docente123", perfil = Perfil.DOCENTE),
                    Usuario(nombre = "Luis Rojas", correo = "docente2@marcelapaz.cl", clave = "docente123", perfil = Perfil.DOCENTE),
                    Usuario(nombre = "Carlos Soto", correo = "cra@marcelapaz.cl", clave = "cra123", perfil = Perfil.ENCARGADO_CRA),
                    Usuario(nombre = "María Pérez", correo = "jefatura@marcelapaz.cl", clave = "jefatura123", perfil = Perfil.JEFATURA)
                )
            )
        }
        if (equipoDao.contar() == 0) {
            equipoDao.insertarTodos(
                listOf(
                    Equipo("NB-001", "Notebook", "Lenovo"),
                    Equipo("NB-002", "Notebook", "HP"),
                    Equipo("TB-001", "Tablet", "Samsung"),
                    Equipo("PR-001", "Proyector", "Epson"),
                    Equipo("PR-002", "Proyector", "BenQ"),
                    Equipo("HD-001", "Cable HDMI", "Genérico")
                )
            )
        }
    }

    init {
        viewModelScope.launch { equipoDao.observarTodos().collect { equipos = it } }
        viewModelScope.launch { prestamoDao.observarTodos().collect { prestamos = it } }
        viewModelScope.launch { favoritoDao.observarTodos().collect { favoritos = it } }
    }

    // ---------- Sesión ----------
    fun iniciarSesion(correo: String, clave: String, alTerminar: (String?) -> Unit) {
        viewModelScope.launch {
            semilla.join()
            val u = usuarioDao.iniciarSesion(correo.trim().lowercase(), clave)
            if (u == null) {
                alTerminar("Correo o contraseña incorrectos")
            } else {
                usuario = u
                alTerminar(null)
            }
        }
    }

    fun cerrarSesion() {
        usuario = null
    }

    // ---------- Consultas ----------
    fun equipoLibre(equipoId: String, fecha: String, bloque: String): Boolean =
        ReglasPrestamo.equipoLibre(equipos.firstOrNull { it.id == equipoId }, prestamos, fecha, bloque)

    fun reservaActiva(equipoId: String, fecha: String, bloque: String): Prestamo? =
        prestamos.firstOrNull {
            ReglasPrestamo.esActivo(it) && it.equipoId == equipoId && it.fecha == fecha && it.bloque == bloque
        }

    fun tieneReservas(equipoId: String, fecha: String): Boolean =
        prestamos.any { ReglasPrestamo.esActivo(it) && it.equipoId == equipoId && it.fecha == fecha }

    fun docenteOcupado(docente: String, fecha: String, bloque: String): Boolean =
        ReglasPrestamo.docenteOcupado(docente, prestamos, fecha, bloque)

    fun historialDe(equipoId: String): List<Prestamo> =
        prestamos.filter { it.equipoId == equipoId }.sortedByDescending { it.id }

    // ---------- Favoritos (docente) ----------
    fun esFavorito(equipoId: String): Boolean {
        val u = usuario ?: return false
        return favoritos.any { it.usuarioId == u.id && it.equipoId == equipoId }
    }

    fun alternarFavorito(equipoId: String) {
        val u = usuario ?: return
        viewModelScope.launch {
            if (esFavorito(equipoId)) favoritoDao.eliminar(u.id, equipoId)
            else favoritoDao.insertar(Favorito(u.id, equipoId))
        }
    }

    // ---------- Reservas y préstamos ----------
    /**
     * Acción opcional de persistencia para poder simular un guardado fallido en pruebas.
     * Por defecto inserta directamente en Room y espera a que termine la escritura.
     */
    var guardarPrestamoOverride: (suspend (Prestamo) -> Unit)? = null

    suspend fun reservar(equipoId: String, curso: String, fecha: String, bloque: String): String? {
        val u = usuario ?: return "Debes iniciar sesión"
        if (u.perfil != Perfil.DOCENTE) return "Solo un docente puede realizar reservas"
        if (CURSOS.none { it.codigo == curso }) return "Elige un curso de la lista"
        if (!equipoLibre(equipoId, fecha, bloque)) return "El equipo no está disponible en ese bloque"
        if (docenteOcupado(u.nombre, fecha, bloque)) return "Ya tienes una reserva en ese bloque"

        val nuevoPrestamo = Prestamo(
            equipoId = equipoId,
            docente = u.nombre,
            curso = curso.trim(),
            fecha = fecha,
            bloque = bloque
        )
        return try {
            val accionGuardar = guardarPrestamoOverride
            if (accionGuardar != null) {
                accionGuardar(nuevoPrestamo)
            } else {
                prestamoDao.insertar(nuevoPrestamo)
            }
            null
        } catch (e: Exception) {
            "No se pudo guardar la reserva: ${e.message ?: "error de escritura"}"
        }
    }

    fun cancelar(id: Int): String? {
        val u = usuario ?: return "Debes iniciar sesión"
        val p = prestamos.firstOrNull { it.id == id } ?: return "Préstamo no encontrado"

        if (p.docente != u.nombre) return "No puedes cancelar una reserva de otro docente"
        if (p.estado != EstadoPrestamo.RESERVADO) return "Solo puedes cancelar reservas pendientes"

        actualizarPrestamo(id) { it.copy(estado = EstadoPrestamo.CANCELADO) }
        return null
    }

    // RETIRO (solo Encargado CRA): solo si el equipo está DISPONIBLE.
    // Espera la escritura transaccional antes de devolver null (éxito).
    suspend fun confirmarRetiro(id: Int): String? {
        val u = usuario ?: return "Debes iniciar sesión"
        if (u.perfil != Perfil.ENCARGADO_CRA) return "Solo el Encargado CRA puede confirmar retiros"
        val p = prestamos.firstOrNull { it.id == id } ?: return "Préstamo no encontrado"
        val eq = equipos.firstOrNull { it.id == p.equipoId } ?: return "Equipo no encontrado"

        if (eq.estado != EstadoEquipo.DISPONIBLE) return "El equipo no está disponible (${eq.estado.etiqueta})"

        val prestamoActualizado = p.copy(estado = EstadoPrestamo.RETIRADO, horaRetiro = ahora())
        val equipoActualizado = eq.copy(estado = EstadoEquipo.PRESTADO)

        return try {
            prestamoDao.procesarMovimiento(prestamoActualizado, equipoActualizado)
            null
        } catch (e: Exception) {
            "No se pudo confirmar el retiro: ${e.message ?: "error de escritura"}"
        }
    }

    // DEVOLUCIÓN (solo Encargado CRA): espera la escritura transaccional antes de confirmar.
    suspend fun registrarDevolucion(id: Int, estado: EstadoDevolucion, observaciones: String): String? {
        val u = usuario ?: return "Debes iniciar sesión"
        if (u.perfil != Perfil.ENCARGADO_CRA) return "Solo el Encargado CRA puede registrar devoluciones"
        val p = prestamos.firstOrNull { it.id == id } ?: return "Préstamo no encontrado"
        val eq = equipos.firstOrNull { it.id == p.equipoId } ?: return "Equipo no encontrado"

        val nuevoEstadoEquipo = if (estado == EstadoDevolucion.BUEN_ESTADO) {
            EstadoEquipo.DISPONIBLE
        } else {
            EstadoEquipo.MANTENCION
        }

        val prestamoActualizado = p.copy(
            estado = EstadoPrestamo.DEVUELTO,
            horaDevolucion = ahora(),
            estadoDevolucion = estado,
            observaciones = observaciones.trim()
        )
        val equipoActualizado = eq.copy(estado = nuevoEstadoEquipo)

        return try {
            prestamoDao.procesarMovimiento(prestamoActualizado, equipoActualizado)
            null
        } catch (e: Exception) {
            "No se pudo registrar la devolución: ${e.message ?: "error de escritura"}"
        }
    }

    // ---------- Inventario (encargado CRA) ----------
    fun agregarEquipo(id: String, tipo: String, marca: String): String? {
        if (id.isBlank() || marca.isBlank()) return "Completa el ID y la marca"
        val idLimpio = id.trim().uppercase()
        if (equipos.any { it.id == idLimpio }) return "Ya existe un equipo con ese ID"
        viewModelScope.launch { equipoDao.insertar(Equipo(idLimpio, tipo, marca.trim())) }
        return null
    }

    fun alternarMantencion(id: String) {
        val eq = equipos.firstOrNull { it.id == id } ?: return
        when (eq.estado) {
            EstadoEquipo.DISPONIBLE -> cambiarEstadoEquipo(id, EstadoEquipo.MANTENCION)
            EstadoEquipo.MANTENCION -> cambiarEstadoEquipo(id, EstadoEquipo.DISPONIBLE)
            EstadoEquipo.PRESTADO -> Unit
        }
    }

    // ---------- Auxiliares ----------
    private fun actualizarPrestamo(id: Int, cambio: (Prestamo) -> Prestamo) {
        val p = prestamos.firstOrNull { it.id == id } ?: return
        viewModelScope.launch { prestamoDao.actualizar(cambio(p)) }
    }

    private fun cambiarEstadoEquipo(id: String, estado: EstadoEquipo) {
        val eq = equipos.firstOrNull { it.id == id } ?: return
        viewModelScope.launch { equipoDao.actualizar(eq.copy(estado = estado)) }
    }

    private fun ahora(): String = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM HH:mm"))
}