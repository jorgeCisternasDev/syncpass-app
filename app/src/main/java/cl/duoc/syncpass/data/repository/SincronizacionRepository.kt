package cl.duoc.syncpass.data.repository

import android.util.Log
import cl.duoc.syncpass.BuildConfig
import cl.duoc.syncpass.data.local.SyncPassDatabase
import cl.duoc.syncpass.data.remote.AsistenciaRemota
import cl.duoc.syncpass.data.remote.EncuestaRemota
import cl.duoc.syncpass.data.remote.SesionStore
import cl.duoc.syncpass.data.remote.SincronizacionRequest
import cl.duoc.syncpass.data.remote.SyncApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.delay
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

sealed interface ResultadoSincronizacion {
    data object NadaPendiente : ResultadoSincronizacion
    data class Exito(val registros: Int, val simulado: Boolean) : ResultadoSincronizacion
    data class Error(val mensaje: String) : ResultadoSincronizacion
}

/**
 * Subida por lotes de la cola offline.
 *
 * El caso exige que la app funcione 100% sin senal y que sincronice al recuperar
 * la red. Por eso todo registro nace con `sincronizado = false` y solo se marca
 * como enviado cuando el backend confirma (`POST api/sync/lote`).
 *
 * En MODO_DEMO no hay backend: la confirmacion se simula para poder demostrar el
 * flujo completo en la presentacion. La bandera [ResultadoSincronizacion.Exito.simulado]
 * lo deja explicito en la UI.
 */
@Singleton
class SincronizacionRepository @Inject constructor(
    private val db: SyncPassDatabase,
    private val syncApi: SyncApi,
    private val sesionStore: SesionStore
) {

    suspend fun sincronizar(): ResultadoSincronizacion {
        val pendientesAsistencias = db.registroDao().asistenciasPendientes()
        val pendientesEncuestas = db.registroDao().encuestasPendientes()
        val total = pendientesAsistencias.size + pendientesEncuestas.size
        if (total == 0) return ResultadoSincronizacion.NadaPendiente

        val usuarioUuid = sesionStore.usuarioUuid.first()
        val simulado = BuildConfig.MODO_DEMO
        return try {
            if (simulado) {
                delay(700)
            } else {
                syncApi.subirLote(
                    SincronizacionRequest(
                        asistencias = pendientesAsistencias.map {
                            AsistenciaRemota(
                                eventoId = it.eventoId,
                                usuarioId = it.usuarioId,
                                usuarioUuid = usuarioUuid,
                                timestamp = it.timestamp,
                                validado = it.validado,
                                latitud = it.latitud,
                                longitud = it.longitud,
                                estado = it.estado
                            )
                        },
                        encuestas = pendientesEncuestas.map {
                            EncuestaRemota(
                                eventoId = it.eventoId,
                                usuarioId = it.usuarioId,
                                usuarioUuid = usuarioUuid,
                                satisfaccion = it.satisfaccion,
                                utilidad = it.utilidad,
                                comentario = it.comentario,
                                fecha = it.fecha
                            )
                        }
                    )
                )
            }

            pendientesAsistencias.forEach {
                db.registroDao().marcarAsistenciaSincronizada(it.eventoId, it.usuarioId)
            }
            pendientesEncuestas.forEach {
                db.registroDao().marcarEncuestaSincronizada(it.encuestaId)
            }
            ResultadoSincronizacion.Exito(registros = total, simulado = simulado)
        } catch (e: IOException) {
            Log.w(TAG, "Sin red al sincronizar: ${e.message}")
            ResultadoSincronizacion.Error("Sin conexion. Los registros siguen guardados en el dispositivo.")
        } catch (e: Exception) {
            Log.w(TAG, "Error al sincronizar: ${e.message}")
            ResultadoSincronizacion.Error("No se pudo sincronizar. Intenta mas tarde.")
        }
    }

    private companion object {
        const val TAG = "SyncPassSync"
    }
}
