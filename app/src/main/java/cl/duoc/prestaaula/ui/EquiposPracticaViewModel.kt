package cl.duoc.prestaaula.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.prestaaula.red.ConexionEduForal
import cl.duoc.prestaaula.red.EquipoDto
import cl.duoc.prestaaula.red.EquiposApi
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException

sealed interface EstadoRemoto {
    object Inicio : EstadoRemoto
    object Cargando : EstadoRemoto
    object Vacio : EstadoRemoto
    data class Datos(val lista: List<EquipoDto>) : EstadoRemoto
    data class Detalle(val equipo: EquipoDto) : EstadoRemoto
    data class Error(val mensaje: String) : EstadoRemoto
}

class EquiposPracticaViewModel(
    private val api: EquiposApi = ConexionEduForal.api,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Main
) : ViewModel() {

    private val _lista = MutableStateFlow<EstadoRemoto>(EstadoRemoto.Inicio)
    val lista: StateFlow<EstadoRemoto> = _lista

    private val _detalle = MutableStateFlow<EstadoRemoto>(EstadoRemoto.Inicio)
    val detalle: StateFlow<EstadoRemoto> = _detalle

    private val _categoriaSeleccionada = MutableStateFlow<String?>(null)
    val categoriaSeleccionada: StateFlow<String?> = _categoriaSeleccionada

    private val _soloDisponibles = MutableStateFlow(false)
    val soloDisponibles: StateFlow<Boolean> = _soloDisponibles

    fun actualizarFiltros(categoria: String?, soloDisponibles: Boolean) {
        _categoriaSeleccionada.value = categoria?.takeIf { it.isNotBlank() }
        _soloDisponibles.value = soloDisponibles
    }

    fun cargarLista(
        categoria: String? = _categoriaSeleccionada.value,
        soloDisponibles: Boolean = _soloDisponibles.value
    ) = viewModelScope.launch(dispatcher) {
        val catNormalizada = categoria?.takeIf { it.isNotBlank() }
        _categoriaSeleccionada.value = catNormalizada
        _soloDisponibles.value = soloDisponibles
        _lista.value = EstadoRemoto.Cargando
        try {
            val dispParam = if (soloDisponibles) true else null
            val resultado = api.listarEquipos(categoria = catNormalizada, disponible = dispParam).equipos
            _lista.value = if (resultado.isEmpty()) EstadoRemoto.Vacio else EstadoRemoto.Datos(resultado)
        } catch (e: HttpException) {
            _lista.value = if (e.code() == 404) {
                EstadoRemoto.Error("Recurso no encontrado (404)")
            } else {
                EstadoRemoto.Error("La consulta falló (${e.code()})")
            }
        } catch (e: Exception) {
            _lista.value = EstadoRemoto.Error("Sin conexión. La consulta falló.")
        }
    }

    fun abrirDetalle(idEquipo: Int) = viewModelScope.launch(dispatcher) {
        _detalle.value = EstadoRemoto.Cargando
        try {
            val equipo = api.obtenerEquipo(idEquipo)
            _detalle.value = EstadoRemoto.Detalle(equipo)
        } catch (e: HttpException) {
            if (e.code() == 404) {
                _detalle.value = EstadoRemoto.Error("Equipo no encontrado (404)")
            } else {
                _detalle.value = EstadoRemoto.Error("Error del servidor (${e.code()})")
            }
        } catch (e: Exception) {
            _detalle.value = EstadoRemoto.Error("Fallo de conexión")
        }
    }

    fun buscar(
        texto: String,
        soloDisponibles: Boolean,
        categoria: String? = _categoriaSeleccionada.value
    ) = viewModelScope.launch(dispatcher) {
        val catNormalizada = categoria?.takeIf { it.isNotBlank() }
        _categoriaSeleccionada.value = catNormalizada
        _soloDisponibles.value = soloDisponibles
        _lista.value = EstadoRemoto.Cargando
        try {
            val dispParam = if (soloDisponibles) true else null
            val respuesta = api.listarEquipos(categoria = catNormalizada, disponible = dispParam).equipos
            val filtrados = respuesta.filter { equipo ->
                val coincideTexto = texto.isBlank() ||
                        equipo.nombre.contains(texto.trim(), ignoreCase = true) ||
                        equipo.codigo.contains(texto.trim(), ignoreCase = true)
                val coincideDisponible = !soloDisponibles || equipo.disponible
                coincideTexto && coincideDisponible
            }
            _lista.value = if (filtrados.isEmpty()) EstadoRemoto.Vacio else EstadoRemoto.Datos(filtrados)
        } catch (e: HttpException) {
            _lista.value = if (e.code() == 404) {
                EstadoRemoto.Error("Recurso no encontrado (404)")
            } else {
                EstadoRemoto.Error("La consulta falló (${e.code()})")
            }
        } catch (e: Exception) {
            _lista.value = EstadoRemoto.Error("Sin conexión. La consulta falló.")
        }
    }
}