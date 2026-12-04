package cl.duoc.syncpass.data.remote

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

/**
 * Contratos de la API REST institucional (backend Spring Boot).
 * La app funciona sin backend en MODO_DEMO; estas llamadas son el camino real.
 */

data class LoginRequest(
    val email: String,
    val password: String
)

data class RegistroPublicoRequest(
    val nombre: String,
    val email: String,
    val password: String
)

data class LoginResponse(
    val accessToken: String?,
    val refreshToken: String?,
    val idToken: String?
)

data class ProyectoRemoto(
    val proyectoId: Long = 0L,
    val titulo: String,
    val descripcion: String,
    val areaTematica: String,
    val unidadVecinal: String,
    val fechaInicio: Long,
    val fechaTermino: Long,
    val estado: String
)

data class EventoRemoto(
    val eventoId: Long = 0L,
    val proyectoId: Long,
    val nombre: String,
    val fechaHora: Long,
    val cuposMax: Int,
    val recinto: String,
    val latitud: Double?,
    val longitud: Double?,
    val radioMetros: Int
)

data class AsistenciaRemota(
    val eventoId: Long,
    val usuarioId: Long,
    val usuarioUuid: String? = null,
    val timestamp: Long,
    val validado: Boolean,
    val latitud: Double?,
    val longitud: Double?,
    /** INSCRITO o PRESENTE. El backend decide si la inscripcion viaja en el lote. */
    val estado: String = "PRESENTE"
)

data class EncuestaRemota(
    val eventoId: Long,
    val usuarioId: Long,
    val usuarioUuid: String? = null,
    val satisfaccion: Int,
    val utilidad: Int,
    val comentario: String?,
    val fecha: Long
)

data class SincronizacionRequest(
    val asistencias: List<AsistenciaRemota>,
    val encuestas: List<EncuestaRemota>
)

data class SincronizacionResponse(
    val aceptados: Int = 0
)

interface AuthApi {

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): LoginResponse

    @POST("api/auth/registro-publico")
    suspend fun registroPublico(@Body request: RegistroPublicoRequest): LoginResponse
}

interface SyncApi {

    /** Subida por lotes (batch sync) de la cola offline. */
    @POST("api/sync/lote")
    suspend fun subirLote(@Body request: SincronizacionRequest): SincronizacionResponse
}

/**
 * CRUD completo del catalogo (proyectos y talleres).
 * GET se usa para refrescar; POST/PUT/DELETE para replicar los mantenedores.
 */
interface CatalogoApi {

    @GET("api/proyectos")
    suspend fun proyectos(): List<ProyectoRemoto>

    @POST("api/proyectos")
    suspend fun crearProyecto(@Body proyecto: ProyectoRemoto): ProyectoRemoto

    @PUT("api/proyectos/{id}")
    suspend fun actualizarProyecto(
        @Path("id") proyectoId: Long,
        @Body proyecto: ProyectoRemoto
    ): ProyectoRemoto

    @DELETE("api/proyectos/{id}")
    suspend fun borrarProyecto(@Path("id") proyectoId: Long)

    @GET("api/proyectos/{id}/eventos")
    suspend fun eventos(@Path("id") proyectoId: Long): List<EventoRemoto>

    @POST("api/eventos")
    suspend fun crearEvento(@Body evento: EventoRemoto): EventoRemoto

    @PUT("api/eventos/{id}")
    suspend fun actualizarEvento(
        @Path("id") eventoId: Long,
        @Body evento: EventoRemoto
    ): EventoRemoto

    @DELETE("api/eventos/{id}")
    suspend fun borrarEvento(@Path("id") eventoId: Long)
}
