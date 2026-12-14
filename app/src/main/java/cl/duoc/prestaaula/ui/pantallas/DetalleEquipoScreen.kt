package cl.duoc.prestaaula.ui.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.duoc.prestaaula.ui.EquiposPracticaViewModel
import cl.duoc.prestaaula.ui.EstadoRemoto

@Composable
fun DetalleEquipoScreen(viewModel: EquiposPracticaViewModel, idEquipo: Int) {
    val detalle by viewModel.detalle.collectAsState()

    LaunchedEffect(idEquipo) {
        viewModel.abrirDetalle(idEquipo)
    }

    Column(
        modifier = Modifier.padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        when (val st = detalle) {
            is EstadoRemoto.Cargando -> CircularProgressIndicator()
            is EstadoRemoto.Error -> Text(st.mensaje)
            is EstadoRemoto.Detalle -> {
                val equipo = st.equipo
                ImagenEquipoConRespaldo(
                    imagenUrl = equipo.imagenUrl,
                    descripcion = equipo.nombre,
                    modifier = Modifier.size(96.dp)
                )
                Text(equipo.nombre, style = MaterialTheme.typography.titleLarge)
                if (equipo.codigo.isNotBlank()) Text("Código: ${equipo.codigo}")
                if (equipo.categoria.isNotBlank()) Text("Categoría: ${equipo.categoria}")
                Text("Disponible: ${if (equipo.disponible) "Sí" else "No"}")
                Text("Ubicación: ${equipo.ubicacion?.takeIf { it.isNotBlank() } ?: "Ubicación por confirmar"}")
                equipo.descripcion?.takeIf { it.isNotBlank() }?.let {
                    Text("Descripción: $it")
                }
            }
            else -> {}
        }
    }
}