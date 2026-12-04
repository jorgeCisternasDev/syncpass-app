package cl.duoc.syncpass.data.repository

import android.util.Log
import cl.duoc.syncpass.BuildConfig
import cl.duoc.syncpass.data.CodigoQr
import cl.duoc.syncpass.data.local.AsistenciaConNombre
import cl.duoc.syncpass.data.local.AsistenciaEntity
import cl.duoc.syncpass.data.local.EncuestaConNombre
import cl.duoc.syncpass.data.local.EncuestaEntity
import cl.duoc.syncpass.data.local.EstadoAsistencia
import cl.duoc.syncpass.data.local.EventoEntity
import cl.duoc.syncpass.data.local.EventoParaAsistente
import cl.duoc.syncpass.data.local.EventoResumen
import cl.duoc.syncpass.data.local.EstadoCola
import cl.duoc.syncpass.data.local.MetricasEvento
import cl.duoc.syncpass.data.local.ProyectoEntity
import cl.duoc.syncpass.data.local.ProyectoResumen
import cl.duoc.syncpass.data.local.SyncPassDatabase
import cl.duoc.syncpass.data.local.UsuarioEntity
import cl.duoc.syncpass.data.remote.CatalogoApi
import cl.duoc.syncpass.data.remote.EventoRemoto
import cl.duoc.syncpass.data.remote.ProyectoRemoto
import cl.duoc.syncpass.domain.DatosEvento
import cl.duoc.syncpass.domain.DatosProyecto
import cl.duoc.syncpass.domain.Geo
import cl.duoc.syncpass.domain.Rol
import cl.duoc.syncpass.sync.SyncScheduler
import cl.duoc.syncpass.domain.ValidadorEvento
import cl.duoc.syncpass.domain.ValidadorProyecto
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

sealed interface ResultadoAcreditacion {
    data class Acreditado(val nombre: String, val validadoPorUbicacion: Boolean) : ResultadoAcreditacion
    data class YaAcreditado(val nombre: String) : ResultadoAcreditacion
    data object QrInvalido : ResultadoAcreditacion
    data object QrDeEventoEnPantallaDeAcreditacion : ResultadoAcreditacion
    data object EventoNoEncontrado : ResultadoAcreditacion
    data object AsistenteNoEncontrado : ResultadoAcreditacion
    data object RolNoAutorizado : ResultadoAcreditacion
    data object SinCupo : ResultadoAcreditacion
}

sealed interface ResultadoEncuesta {
    data object Guardada : ResultadoEncuesta
    data object NoAcreditado : ResultadoEncuesta
    data object DatosInvalidos : ResultadoEncuesta
}

/** Resultado comun de los mantenedores de proyecto y taller. */
sealed interface ResultadoGuardado {
    data class Ok(val id: Long) : ResultadoGuardado
    data class Invalido(val errores: List<String>) : ResultadoGuardado
    data object NoEncontrado : ResultadoGuardado
}

sealed interface ResultadoInscripcion {
    data object Inscrito : ResultadoInscripcion
    data object YaInscrito : ResultadoInscripcion
    data object YaPresente : ResultadoInscripcion
    data object SinCupo : ResultadoInscripcion
    data object EventoNoEncontrado : ResultadoInscripcion
    data object AsistenteNoEncontrado : ResultadoInscripcion
    data object RolNoAutorizado : ResultadoInscripcion
}

/**
 * Reglas de negocio del flujo de eventos.
 *
 * RN-02: un coordinador no se inscribe como asistente.
 * RN-03: una sola fila por evento y usuario; la inscripcion pasa a PRESENTE al acreditarse.
 * RN-05: solo se acepta encuesta de quien esta efectivamente PRESENTE.
 * RN-09: el cupo cuenta inscritos y presentes.
 * RN-11/RN-12: el QR de evento y el de asistente no son intercambiables.
 */
@Singleton
class EventoRepository @Inject constructor(
    private val db: SyncPassDatabase,
    private val ubicacion: UbicacionProvider,
    private val sincronizacion: SincronizacionRepository,
    private val syncScheduler: SyncScheduler,
    private val catalogoApi: CatalogoApi
) {

    private val catalogo get() = db.catalogoDao()
    private val registros get() = db.registroDao()
    private val usuarios get() = db.usuarioDao()

    fun proyectos(): Flow<List<ProyectoResumen>> = catalogo.proyectos()

    fun proyectosDelUsuario(): Flow<List<ProyectoResumen>> = catalogo.proyectos()

    fun proyecto(proyectoId: Long): Flow<ProyectoEntity?> = catalogo.proyecto(proyectoId)

    fun eventosDeProyecto(proyectoId: Long): Flow<List<EventoResumen>> =
        catalogo.eventosDeProyecto(proyectoId)

    fun evento(eventoId: Long): Flow<EventoEntity?> = catalogo.evento(eventoId)

    fun eventosParaAsistente(usuarioId: Long): Flow<List<EventoParaAsistente>> =
        catalogo.eventosParaAsistente(usuarioId)

    fun asistencias(eventoId: Long): Flow<List<AsistenciaConNombre>> =
        registros.asistenciasDeEvento(eventoId)

    fun metricas(eventoId: Long): Flow<MetricasEvento> = registros.metricas(eventoId)

    fun encuestas(eventoId: Long): Flow<List<EncuestaConNombre>> = registros.encuestasDeEvento(eventoId)

    fun colaOffline(): Flow<EstadoCola> = registros.colaOffline()

    suspend fun usuario(usuarioId: Long): UsuarioEntity? = usuarios.porId(usuarioId)

    suspend fun rolesDe(usuarioId: Long): List<String> = usuarios.rolesDe(usuarioId)

    suspend fun eventoDirecto(eventoId: Long): EventoEntity? = catalogo.eventoDirecto(eventoId)

    suspend fun proyectoDirecto(proyectoId: Long): ProyectoEntity? =
        catalogo.proyectoDirecto(proyectoId)

    // ---------------------------------------------------------------------
    // Mantenedores: proyectos
    // ---------------------------------------------------------------------

    suspend fun guardarProyecto(
        datos: DatosProyecto,
        proyectoId: Long = 0L
    ): ResultadoGuardado {
        val errores = ValidadorProyecto.validar(datos)
        if (errores.isNotEmpty()) return ResultadoGuardado.Invalido(errores)

        var entidad: ProyectoEntity
        val esNuevo = proyectoId <= 0L

        if (esNuevo) {
            entidad = ProyectoEntity(
                titulo = datos.titulo.trim(),
                descripcion = datos.descripcion.trim(),
                areaTematica = datos.areaTematica.trim(),
                unidadVecinal = datos.unidadVecinal.trim(),
                fechaInicio = datos.fechaInicio,
                fechaTermino = datos.fechaTermino,
                estado = datos.estado
            )
            val id = catalogo.crearProyecto(entidad)
            entidad = entidad.copy(proyectoId = id)
        } else {
            val actual = catalogo.proyectoDirecto(proyectoId)
                ?: return ResultadoGuardado.NoEncontrado
            entidad = actual.copy(
                titulo = datos.titulo.trim(),
                descripcion = datos.descripcion.trim(),
                areaTematica = datos.areaTematica.trim(),
                unidadVecinal = datos.unidadVecinal.trim(),
                fechaInicio = datos.fechaInicio,
                fechaTermino = datos.fechaTermino,
                estado = datos.estado
            )
            catalogo.actualizarProyecto(entidad)
        }

        replicarCatalogo("proyecto ${entidad.proyectoId}") {
            if (esNuevo) catalogoApi.crearProyecto(entidad.aRemoto())
            else catalogoApi.actualizarProyecto(entidad.proyectoId, entidad.aRemoto())
        }
        return ResultadoGuardado.Ok(entidad.proyectoId)
    }

    suspend fun borrarProyecto(proyectoId: Long): Boolean {
        val actual = catalogo.proyectoDirecto(proyectoId) ?: return false
        catalogo.borrarProyecto(actual)
        replicarCatalogo("baja del proyecto $proyectoId") {
            catalogoApi.borrarProyecto(proyectoId)
        }
        return true
    }

    // ---------------------------------------------------------------------
    // Mantenedores: talleres / eventos
    // ---------------------------------------------------------------------

    suspend fun guardarEvento(
        datos: DatosEvento,
        eventoId: Long = 0L
    ): ResultadoGuardado {
        val errores = ValidadorEvento.validar(datos)
        if (errores.isNotEmpty()) return ResultadoGuardado.Invalido(errores)

        val cupos = datos.cuposMax.trim().toInt()
        val radio = datos.radioMetros.trim().toInt()
        val lat = datos.latitud.trim().toDoubleOrNull()
        val lon = datos.longitud.trim().toDoubleOrNull()

        var entidad: EventoEntity
        val esNuevo = eventoId <= 0L

        if (esNuevo) {
            entidad = EventoEntity(
                proyectoId = datos.proyectoId,
                nombre = datos.nombre.trim(),
                fechaHora = datos.fechaHora,
                cuposMax = cupos,
                recinto = datos.recinto.trim(),
                latitud = lat,
                longitud = lon,
                radioMetros = radio
            )
            val id = catalogo.crearEvento(entidad)
            entidad = entidad.copy(eventoId = id)
        } else {
            val actual = catalogo.eventoDirecto(eventoId)
                ?: return ResultadoGuardado.NoEncontrado
            entidad = actual.copy(
                proyectoId = datos.proyectoId,
                nombre = datos.nombre.trim(),
                fechaHora = datos.fechaHora,
                cuposMax = cupos,
                recinto = datos.recinto.trim(),
                latitud = lat,
                longitud = lon,
                radioMetros = radio
            )
            catalogo.actualizarEvento(entidad)
        }

        replicarCatalogo("taller ${entidad.eventoId}") {
            if (esNuevo) catalogoApi.crearEvento(entidad.aRemoto())
            else catalogoApi.actualizarEvento(entidad.eventoId, entidad.aRemoto())
        }
        return ResultadoGuardado.Ok(entidad.eventoId)
    }

    suspend fun borrarEvento(eventoId: Long): Boolean {
        val actual = catalogo.eventoDirecto(eventoId) ?: return false
        catalogo.borrarEvento(actual)
        replicarCatalogo("baja del taller $eventoId") {
            catalogoApi.borrarEvento(eventoId)
        }
        return true
    }

    // ---------------------------------------------------------------------
    // Flujo del asistente: inscripcion previa y acreditacion
    // ---------------------------------------------------------------------

    /** El asistente deja sus datos para un taller antes del dia del evento. */
    suspend fun inscribirse(eventoId: Long, usuarioId: Long): ResultadoInscripcion {
        val evento = catalogo.eventoDirecto(eventoId)
            ?: return ResultadoInscripcion.EventoNoEncontrado
        usuarios.porId(usuarioId) ?: return ResultadoInscripcion.AsistenteNoEncontrado

        if (Rol.desdeNombres(usuarios.rolesDe(usuarioId)) == Rol.COORDINADOR) {
            return ResultadoInscripcion.RolNoAutorizado
        }

        val previa = registros.asistencia(eventoId, usuarioId)
        if (previa != null) {
            return if (previa.estado == EstadoAsistencia.PRESENTE) {
                ResultadoInscripcion.YaPresente
            } else {
                ResultadoInscripcion.YaInscrito
            }
        }
        if (registros.contarRegistrados(eventoId) >= evento.cuposMax) {
            return ResultadoInscripcion.SinCupo
        }

        registros.guardarAsistencia(
            AsistenciaEntity(
                eventoId = eventoId,
                usuarioId = usuarioId,
                timestamp = System.currentTimeMillis(),
                validado = false,
                sincronizado = false,
                latitud = null,
                longitud = null,
                estado = EstadoAsistencia.INSCRITO
            )
        )
        return ResultadoInscripcion.Inscrito
    }

    /**
     * Acredita a un asistente en un evento.
     * Es la operacion que dispara el escaneo del QR personal (monitor/coordinador)
     * o la lectura del QR del evento por parte del asistente.
     */
    suspend fun acreditar(
        eventoId: Long,
        usuarioId: Long,
        rolOperador: Rol
    ): ResultadoAcreditacion {
        val evento = catalogo.eventoDirecto(eventoId) ?: return ResultadoAcreditacion.EventoNoEncontrado
        val usuario = usuarios.porId(usuarioId) ?: return ResultadoAcreditacion.AsistenteNoEncontrado

        // RN-02: quien coordina no se inscribe como asistente.
        val rolesDelAcreditado = usuarios.rolesDe(usuarioId)
        if (Rol.desdeNombres(rolesDelAcreditado) == Rol.COORDINADOR) {
            return ResultadoAcreditacion.RolNoAutorizado
        }

        val previa = registros.asistencia(eventoId, usuarioId)
        if (previa?.estado == EstadoAsistencia.PRESENTE) {
            return ResultadoAcreditacion.YaAcreditado(usuario.nombre)
        }
        if (previa == null && registros.contarRegistrados(eventoId) >= evento.cuposMax) {
            return ResultadoAcreditacion.SinCupo
        }

        val punto = ubicacion.ultimaConocida()
        val validado = Geo.dentroDelRadio(
            latEvento = evento.latitud,
            lonEvento = evento.longitud,
            radioMetros = evento.radioMetros,
            latMarcacion = punto?.latitud,
            lonMarcacion = punto?.longitud
        )

        val asistencia = (previa ?: AsistenciaEntity(
            eventoId = eventoId,
            usuarioId = usuarioId,
            timestamp = 0L,
            validado = false,
            sincronizado = false,
            latitud = null,
            longitud = null
        )).copy(
            timestamp = System.currentTimeMillis(),
            validado = validado,
            sincronizado = false,
            latitud = punto?.latitud,
            longitud = punto?.longitud,
            estado = EstadoAsistencia.PRESENTE
        )
        registros.guardarAsistencia(asistencia)
        // La acreditacion ya esta en Room: se encola la subida para cuando haya red.
        syncScheduler.programar()
        return ResultadoAcreditacion.Acreditado(usuario.nombre, validado)
    }

    /** Procesa el QR que lee el monitor/coordinador en la puerta del recinto. */
    suspend fun acreditarDesdeQr(
        texto: String,
        eventoId: Long,
        rolOperador: Rol
    ): ResultadoAcreditacion {
        if (rolOperador == Rol.ASISTENTE) return ResultadoAcreditacion.RolNoAutorizado
        return when (val codigo = CodigoQr.leer(texto)) {
            is CodigoQr.Asistente -> acreditar(eventoId, codigo.usuarioId, rolOperador)
            is CodigoQr.Evento -> ResultadoAcreditacion.QrDeEventoEnPantallaDeAcreditacion
            null -> ResultadoAcreditacion.QrInvalido
        }
    }

    /**
     * Procesa el QR del evento que escanea el asistente para entrar al taller.
     * Devuelve el eventoId cuando el codigo es valido.
     */
    suspend fun acreditarseConQrDeEvento(
        texto: String,
        usuarioId: Long
    ): Pair<Long?, ResultadoAcreditacion> {
        val codigo = CodigoQr.leer(texto) ?: return null to ResultadoAcreditacion.QrInvalido
        return when (codigo) {
            is CodigoQr.Evento -> {
                val resultado = acreditar(codigo.eventoId, usuarioId, Rol.ASISTENTE)
                codigo.eventoId to resultado
            }
            is CodigoQr.Asistente -> null to ResultadoAcreditacion.RolNoAutorizado
        }
    }

    suspend fun guardarEncuesta(
        eventoId: Long,
        usuarioId: Long,
        satisfaccion: Int,
        utilidad: Int,
        comentario: String?
    ): ResultadoEncuesta {
        if (satisfaccion !in 1..5 || utilidad !in 1..5) return ResultadoEncuesta.DatosInvalidos
        val acreditado = registros.asistencia(eventoId, usuarioId)
        if (acreditado == null || acreditado.estado != EstadoAsistencia.PRESENTE) {
            return ResultadoEncuesta.NoAcreditado
        }

        // RN-05: se conserva el identificador si ya existia una encuesta previa.
        val previa = registros.encuesta(eventoId, usuarioId)
        registros.guardarEncuesta(
            EncuestaEntity(
                encuestaId = previa?.encuestaId ?: 0L,
                eventoId = eventoId,
                usuarioId = acreditado.usuarioId,
                satisfaccion = satisfaccion,
                utilidad = utilidad,
                comentario = comentario?.trim()?.takeIf { it.isNotEmpty() },
                fecha = System.currentTimeMillis(),
                sincronizada = false
            )
        )
        return ResultadoEncuesta.Guardada
    }

    suspend fun sincronizar(): ResultadoSincronizacion = sincronizacion.sincronizar()

    // ---------------------------------------------------------------------
    // Replicacion best-effort del catalogo (solo fuera de MODO_DEMO)
    // ---------------------------------------------------------------------

    private suspend fun replicarCatalogo(descripcion: String, bloque: suspend () -> Unit) {
        if (BuildConfig.MODO_DEMO) return
        try {
            bloque()
        } catch (e: Exception) {
            Log.w(TAG, "Cambio local sin replicar ($descripcion): ${e.message}")
        }
    }

    private fun ProyectoEntity.aRemoto() = ProyectoRemoto(
        proyectoId = proyectoId,
        titulo = titulo,
        descripcion = descripcion,
        areaTematica = areaTematica,
        unidadVecinal = unidadVecinal,
        fechaInicio = fechaInicio,
        fechaTermino = fechaTermino,
        estado = estado
    )

    private fun EventoEntity.aRemoto() = EventoRemoto(
        eventoId = eventoId,
        proyectoId = proyectoId,
        nombre = nombre,
        fechaHora = fechaHora,
        cuposMax = cuposMax,
        recinto = recinto,
        latitud = latitud,
        longitud = longitud,
        radioMetros = radioMetros
    )

    private companion object {
        const val TAG = "EventoRepository"
    }
}
