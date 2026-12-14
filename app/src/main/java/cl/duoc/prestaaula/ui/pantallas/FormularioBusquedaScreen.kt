package cl.duoc.prestaaula.ui.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.duoc.prestaaula.ui.EquiposPracticaViewModel

private val CATEGORIAS_API = listOf(
    "Todas" to null,
    "Computación" to "computacion",
    "Proyección" to "proyeccion",
    "Audio" to "audio",
    "Tablets" to "tablets",
    "Conectividad" to "conectividad",
    "Robótica" to "robotica",
    "Accesorios" to "accesorios"
)

@Composable
fun FormularioBusquedaScreen(viewModel: EquiposPracticaViewModel) {
    var texto by rememberSaveable { mutableStateOf("") }
    val categoriaSel by viewModel.categoriaSeleccionada.collectAsState()
    val soloDisponibles by viewModel.soloDisponibles.collectAsState()

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(CATEGORIAS_API) { (etiqueta, valor) ->
                FilterChip(
                    selected = categoriaSel == valor,
                    onClick = {
                        viewModel.actualizarFiltros(valor, soloDisponibles)
                        viewModel.buscar(texto, soloDisponibles, valor)
                    },
                    label = { Text(etiqueta) }
                )
            }
        }

        TextField(
            value = texto,
            onValueChange = { texto = it },
            label = { Text("Buscar equipo por nombre o código") },
            modifier = Modifier.fillMaxWidth()
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = soloDisponibles,
                onCheckedChange = { marcado ->
                    viewModel.actualizarFiltros(categoriaSel, marcado)
                    viewModel.buscar(texto, marcado, categoriaSel)
                }
            )
            Text("Solo disponibles", modifier = Modifier.padding(end = 12.dp))
            Button(onClick = { viewModel.buscar(texto, soloDisponibles, categoriaSel) }) {
                Text("Buscar")
            }
        }
    }
}