package cl.duoc.prestaaula.model.red

import cl.duoc.prestaaula.red.ConexionEduForal
import cl.duoc.prestaaula.ui.EquiposPracticaViewModel
import cl.duoc.prestaaula.ui.EstadoRemoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EquiposPracticaApiTest {

    private lateinit var server: MockWebServer

    @Before
    fun iniciarServidor() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun cerrarServidor() {
        server.shutdown()
    }

    private suspend fun esperarEstadoFinal(
        flow: kotlinx.coroutines.flow.StateFlow<EstadoRemoto>
    ): EstadoRemoto = withContext(Dispatchers.Default) {
        withTimeout(5_000) {
            flow.first { it !is EstadoRemoto.Inicio && it !is EstadoRemoto.Cargando }
        }
    }

    @Test
    fun consultaCatalogoV2ConFiltrosDevuelveDatosYCompruebaRutaYCodigo() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val jsonEjemplo = """
            {
              "equipos": [
                {
                  "id": 8,
                  "codigo": "CRA-008",
                  "nombre": "Proyector portátil HDMI",
                  "categoria": "Proyección",
                  "imagenUrl": "https://eduforal.com/img/cra-008.png",
                  "descripcion": "Proyector portátil para sala",
                  "disponible": true,
                  "ubicacion": ""
                }
              ]
            }
        """.trimIndent()
        server.enqueue(MockResponse().setResponseCode(200).setBody(jsonEjemplo))

        val api = ConexionEduForal.crearApi(server.url("/").toString())
        val viewModel = EquiposPracticaViewModel(api = api, dispatcher = dispatcher)

        val estadosEmitidos = mutableListOf<EstadoRemoto>()
        val job = launch(dispatcher) { viewModel.lista.collect { estadosEmitidos.add(it) } }

        viewModel.cargarLista(categoria = "proyeccion", soloDisponibles = true)
        val estadoFinal = esperarEstadoFinal(viewModel.lista)
        job.cancel()

        val peticion = server.takeRequest()
        assertEquals("/equipos?categoria=proyeccion&disponible=true", peticion.path)

        assertTrue(estadosEmitidos.any { it is EstadoRemoto.Cargando })
        assertTrue(estadoFinal is EstadoRemoto.Datos)
        val primerEquipo = (estadoFinal as EstadoRemoto.Datos).lista.first()
        assertEquals("CRA-008", primerEquipo.codigo)
        assertEquals("Proyector portátil HDMI", primerEquipo.nombre)
        assertEquals("Proyección", primerEquipo.categoria)
        assertTrue(primerEquipo.disponible)
    }

    @Test
    fun respuestaConListaVaciaDistingueSinResultadosDeErrorDeConexion() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"equipos": []}"""))

        val api = ConexionEduForal.crearApi(server.url("/").toString())
        val viewModel = EquiposPracticaViewModel(api = api, dispatcher = dispatcher)

        viewModel.buscar(texto = "Inexistente", soloDisponibles = true, categoria = "computacion")
        val estadoFinal = esperarEstadoFinal(viewModel.lista)

        assertEquals(EstadoRemoto.Vacio, estadoFinal)
        assertEquals("computacion", viewModel.categoriaSeleccionada.value)
        assertTrue(viewModel.soloDisponibles.value)
    }

    @Test
    fun detalleEquipoConError404PasaDeCargaAErrorConservandoFiltros() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        server.enqueue(MockResponse().setResponseCode(404).setBody("""{"error":"No encontrado"}"""))

        val api = ConexionEduForal.crearApi(server.url("/").toString())
        val viewModel = EquiposPracticaViewModel(api = api, dispatcher = dispatcher)
        viewModel.actualizarFiltros(categoria = "proyeccion", soloDisponibles = true)

        val estadosDetalle = mutableListOf<EstadoRemoto>()
        val job = launch(dispatcher) { viewModel.detalle.collect { estadosDetalle.add(it) } }

        viewModel.abrirDetalle(999)
        val estadoFinal = esperarEstadoFinal(viewModel.detalle)
        job.cancel()

        assertTrue(estadosDetalle.any { it is EstadoRemoto.Cargando })
        assertTrue(estadoFinal is EstadoRemoto.Error)
        assertTrue((estadoFinal as EstadoRemoto.Error).mensaje.contains("404"))
        assertEquals("proyeccion", viewModel.categoriaSeleccionada.value)
        assertTrue(viewModel.soloDisponibles.value)
    }

    @Test
    fun falloDeConexionProduceEstadoErrorYConservaCategoriaYDisponibilidad() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val urlCaida = server.url("/").toString()
        server.shutdown()

        val api = ConexionEduForal.crearApi(urlCaida)
        val viewModel = EquiposPracticaViewModel(api = api, dispatcher = dispatcher)

        viewModel.cargarLista(categoria = "computacion", soloDisponibles = true)
        val estadoFinal = esperarEstadoFinal(viewModel.lista)

        assertTrue(estadoFinal is EstadoRemoto.Error)
        assertEquals("computacion", viewModel.categoriaSeleccionada.value)
        assertTrue(viewModel.soloDisponibles.value)
    }
}