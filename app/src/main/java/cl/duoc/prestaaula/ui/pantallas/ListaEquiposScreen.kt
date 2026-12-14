package cl.duoc.prestaaula.ui.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import cl.duoc.prestaaula.ui.EquiposPracticaViewModel
import cl.duoc.prestaaula.ui.EstadoRemoto
import coil.compose.AsyncImage

@Composable
fun ImagenEquipoConRespaldo(
    imagenUrl: String?,
    descripcion: String,
    modifier: Modifier = Modifier
) {
    var falloImagen by remember(imagenUrl) { mutableStateOf(false) }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (!imagenUrl.isNullOrBlank() && !falloImagen) {
            AsyncImage(
                model = imagenUrl,
                contentDescription = descripcion,
                contentScale = ContentScale.Crop,
                onError = { falloImagen = true },
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(8.dp))
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Devices,
                contentDescription = descripcion,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Composable
fun ListaEquiposScreen(
    viewModel: EquiposPracticaViewModel,
    onEquipoClick: (Int) -> Unit
) {
    val estado by viewModel.lista.collectAsState()
    val categoriaSel by viewModel.categoriaSeleccionada.collectAsState()
    val soloDisponibles by viewModel.soloDisponibles.collectAsState()

    LaunchedEffect(viewModel) {
        if (estado == EstadoRemoto.Inicio) {
            viewModel.cargarLista()
        }
    }

    Column(modifier = Modifier.padding(top = 8.dp)) {
        when (val st = estado) {
            is EstadoRemoto.Cargando -> {
                CircularProgressIndicator()
            }
            is EstadoRemoto.Vacio -> {
                Text("Sin resultados para los filtros seleccionados.")
            }
            is EstadoRemoto.Error -> {
                Text(st.mensaje)
                Spacer(Modifier.height(6.dp))
                Button(onClick = { viewModel.cargarLista(categoriaSel, soloDisponibles) }) {
                    Text("Reintentar")
                }
            }
            is EstadoRemoto.Datos -> {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(st.lista, key = { it.id }) { equipo ->
                        val ubicacionTexto = equipo.ubicacion?.takeIf { it.isNotBlank() } ?: "Ubicación por confirmar"
                        val estadoTexto = if (equipo.disponible) "Disponible" else "No disponible"
                        Card(
                            onClick = { onEquipoClick(equipo.id) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ImagenEquipoConRespaldo(
                                    imagenUrl = equipo.imagenUrl,
                                    descripcion = equipo.nombre,
                                    modifier = Modifier.size(48.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(equipo.nombre, style = MaterialTheme.typography.titleMedium)
                                    val detalleSub = listOf(equipo.codigo, equipo.categoria)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" · ")
                                    if (detalleSub.isNotBlank()) {
                                        Text(detalleSub)
                                    }
                                    Text("$estadoTexto · $ubicacionTexto")
                                }
                            }
                        }
                    }
                }
            }
            else -> {}
        }
    }
}