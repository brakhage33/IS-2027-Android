package es.uniovi.amigos

import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Path

// URL base del backend, la que te da ngrok al ejecutar "ngrok http 80".
// OJO: cambia cada vez que relanzas ngrok, y DEBE terminar en "/".
private const val BASE_URL = "https://ragged-fondly-placard.ngrok-free.dev/"

/**
 * Un amigo tal y como lo devuelve GET /api/amigos.
 * El backend manda tambien "device", pero Gson ignora los campos
 * del JSON que no esten declarados aqui.
 */
data class Amigo(
    val id: Int,
    val name: String?,
    val lati: Double,
    val longi: Double
)

/** Cuerpo del PUT que envia una posicion nueva. */
data class LocationPayload(
    val lati: Double,
    val longi: Double
)

/** Metodos de la API REST del backend "amigos". */
interface AmigosApiService {
    @GET("api/amigos")
    suspend fun getAmigos(): Response<List<Amigo>>

    @GET("api/amigo/byName/{name}")
    suspend fun getAmigoByName(
        @Path("name") name: String
    ): Response<Amigo>

    @PUT("api/amigo/{id}")
    suspend fun updateAmigoPosition(
        @Path("id") amigoId: Int,
        @Body payload: LocationPayload
    ): Response<Amigo>
}

/** Cliente Retrofit unico para toda la aplicacion. */
object RetrofitClient {
    val api: AmigosApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AmigosApiService::class.java)
    }
}
