package cl.duoc.prestaaula.red

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

data class EquipoDto(
    val id: Int = 0,
    val codigo: String = "",
    val nombre: String,
    val categoria: String = "",
    val imagenUrl: String? = null,
    val descripcion: String? = null,
    val disponible: Boolean = true,
    val ubicacion: String? = null
)

data class RespuestaEquiposDto(
    val equipos: List<EquipoDto>
)

interface EquiposApi {
    @GET("equipos")
    suspend fun listarEquipos(
        @Query("categoria") categoria: String? = null,
        @Query("disponible") disponible: Boolean? = null
    ): RespuestaEquiposDto

    @GET("equipos/{id}")
    suspend fun obtenerEquipo(@Path("id") id: Int): EquipoDto
}

object ConexionEduForal {
    private const val BASE_URL = "https://eduforal.com/api/practica/v2/"

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    fun crearApi(baseUrl: String = BASE_URL): EquiposApi =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(EquiposApi::class.java)

    val api: EquiposApi by lazy { crearApi() }
}