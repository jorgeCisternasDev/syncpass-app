package cl.duoc.syncpass.soporte

import cl.duoc.syncpass.data.remote.AsistenciaRemota
import cl.duoc.syncpass.data.remote.AuthApi
import cl.duoc.syncpass.data.remote.CatalogoApi
import cl.duoc.syncpass.data.remote.EventoRemoto
import cl.duoc.syncpass.data.remote.LoginRequest
import cl.duoc.syncpass.data.remote.LoginResponse
import cl.duoc.syncpass.data.remote.RegistroPublicoRequest
import cl.duoc.syncpass.data.remote.ProyectoRemoto
import cl.duoc.syncpass.data.remote.SincronizacionRequest
import cl.duoc.syncpass.data.remote.SincronizacionResponse
import cl.duoc.syncpass.data.remote.SyncApi
import cl.duoc.syncpass.sync.SyncScheduler

/**
 * Dobles de las APIs de red. No hay backend en las pruebas unitarias: lo que se
 * verifica es la logica de la app, no la red.
 */

class FakeAuthApi : AuthApi {
    var respuesta: LoginResponse = LoginResponse(null, null, null)
    var error: Throwable? = null
    var peticiones: MutableList<LoginRequest> = mutableListOf()

    var respuestaRegistro: LoginResponse = LoginResponse(
        accessToken = tokenDemo("uuid-demo"),
        refreshToken = "refresh-demo",
        idToken = tokenDemo("uuid-demo")
    )
    var errorRegistro: Throwable? = null
    var registros: MutableList<RegistroPublicoRequest> = mutableListOf()

    override suspend fun login(request: LoginRequest): LoginResponse {
        peticiones += request
        error?.let { throw it }
        return respuesta
    }

    override suspend fun registroPublico(request: RegistroPublicoRequest): LoginResponse {
        registros += request
        errorRegistro?.let { throw it }
        return respuestaRegistro
    }
}

private fun tokenDemo(sub: String): String {
    val codificador = java.util.Base64.getUrlEncoder().withoutPadding()
    val payload = "{\"sub\":\"" + sub + "\",\"groups\":[\"Asistente\"]}"
    return codificador.encodeToString("{}".toByteArray()) + "." +
        codificador.encodeToString(payload.toByteArray()) + ".firma"
}

class FakeSyncApi : SyncApi {
    var respuesta: SincronizacionResponse = SincronizacionResponse(aceptados = 0)
    var error: Throwable? = null
    var lotes: MutableList<SincronizacionRequest> = mutableListOf()

    override suspend fun subirLote(request: SincronizacionRequest): SincronizacionResponse {
        lotes += request
        error?.let { throw it }
        return respuesta
    }
}

class FakeCatalogoApi : CatalogoApi {
    val llamadas = mutableListOf<String>()
    var error: Throwable? = null

    private fun registrar(nombre: String) {
        llamadas += nombre
        error?.let { throw it }
    }

    override suspend fun proyectos(): List<ProyectoRemoto> {
        registrar("proyectos")
        return emptyList()
    }

    override suspend fun crearProyecto(proyecto: ProyectoRemoto): ProyectoRemoto {
        registrar("crearProyecto")
        return proyecto
    }

    override suspend fun actualizarProyecto(proyectoId: Long, proyecto: ProyectoRemoto): ProyectoRemoto {
        registrar("actualizarProyecto")
        return proyecto
    }

    override suspend fun borrarProyecto(proyectoId: Long) {
        registrar("borrarProyecto")
    }

    override suspend fun eventos(proyectoId: Long): List<EventoRemoto> {
        registrar("eventos")
        return emptyList()
    }

    override suspend fun crearEvento(evento: EventoRemoto): EventoRemoto {
        registrar("crearEvento")
        return evento
    }

    override suspend fun actualizarEvento(eventoId: Long, evento: EventoRemoto): EventoRemoto {
        registrar("actualizarEvento")
        return evento
    }

    override suspend fun borrarEvento(eventoId: Long) {
        registrar("borrarEvento")
    }
}

/** Asistencias que el fake recibe, por si una prueba necesita inspeccionarlas. */
fun SincronizacionRequest.asistenciasRecibidas(): List<AsistenciaRemota> = asistencias


/** Registra cuantas veces la logica pidio sincronizar, sin tocar WorkManager. */
class FakeSyncScheduler : SyncScheduler {
    var programados = 0
    override fun programar() {
        programados += 1
    }
}
