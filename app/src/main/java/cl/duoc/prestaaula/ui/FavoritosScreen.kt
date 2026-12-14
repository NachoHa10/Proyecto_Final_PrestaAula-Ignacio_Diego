package cl.duoc.prestaaula.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.duoc.prestaaula.viewmodel.PrestaAulaViewModel


/**
 * Pantalla de favoritos del docente: muestra solo los equipos que marcó con la estrella.
 * Reutiliza TarjetaEquipo (la misma del inventario), así que desde aquí también se puede quitar un favorito.
 */
@Composable
fun FavoritosScreen(
    vm: PrestaAulaViewModel,
    onEquipo: (String) -> Unit
) {
    val tema = temaDePerfil(vm.usuario?.perfil)

    // derivedStateOf: la lista se recalcula solo cuando cambian los equipos o los favoritos.
    val equiposFavoritos by remember {
        derivedStateOf { vm.equipos.filter { vm.esFavorito(it.id) } }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Spacer(Modifier.height(4.dp))

        EncabezadoPantalla(
            icono = Icons.Rounded.Star,
            titulo = "Mis favoritos",
            tema = tema,
            subtitulo = "${equiposFavoritos.size} equipo(s)"
        )

        if (equiposFavoritos.isEmpty()) {
            TarjetaVidrio {
                Text(
                    "Aún no tienes favoritos. En la pestaña Equipos, toca la estrella de un equipo para agregarlo.",
                    color = TextoSuave,
                    fontSize = 14.sp
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 140.dp),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(equiposFavoritos, key = { it.id }) { eq ->
                    TarjetaEquipo(
                        eq = eq,
                        esDocente = true,
                        esFavorito = true,
                        onFavorito = { vm.alternarFavorito(eq.id) },
                        onClick = { onEquipo(eq.id) }
                    )
                }
            }
        }
    }
}