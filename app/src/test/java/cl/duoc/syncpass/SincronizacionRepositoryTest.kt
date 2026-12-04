package cl.duoc.syncpass

import cl.duoc.syncpass.data.local.AsistenciaEntity
import cl.duoc.syncpass.data.local.EncuestaEntity
import cl.duoc.syncpass.data.local.EstadoAsistencia
import cl.duoc.syncpass.data.remote.SesionStore
import cl.duoc.syncpass.data.repository.ResultadoSincronizacion
import cl.duoc.syncpass.data.repository.SincronizacionRepository
import cl.duoc.syncpass.soporte.BasePruebas
import cl.duoc.syncpass.soporte.FakeSyncApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

/** Subida por lotes de la cola offline: exito, sin red y error del servidor. */
class SincronizacionRepositoryTest : BasePruebas() {

    private lateinit var api: FakeSyncApi
    private lateinit var repo: SincronizacionRepository

    @Before
    fun preparar() {
        api = FakeSyncApi()
        repo = SincronizacionRepository(db, api, SesionStore(contexto))
    }

    private suspend fun encolarPendientes() {
        db.registroDao().guardarAsistencia(
            AsistenciaEntity(
                eventoId = 1L,
                usuarioId = 3L,
                timestamp = 1_000L,
                validado = true,
                sincronizado = false,
                latitud = -33.5,
                longitud = -70.6,
                estado = EstadoAsistencia.PRESENTE
            )
        )
        db.registroDao().guardarEncuesta(
            EncuestaEntity(
                eventoId = 1L,
                usuarioId = 3L,
                satisfaccion = 5,
                utilidad = 4,
                comentario = "Bien",
                fecha = 2_000L,
                sincronizada = false
            )
        )
    }

    @Test
    fun `sin pendientes no se llama a la api`() = runBlocking {
        assertEquals(ResultadoSincronizacion.NadaPendiente, repo.sincronizar())
        assertTrue(api.lotes.isEmpty())
    }

    @Test
    fun `el lote envia asistencias y encuestas y las marca sincronizadas`() = runBlocking {
        sembrarCatalogoMinimo()
        encolarPendientes()

        val resultado = repo.sincronizar()

        assertEquals(ResultadoSincronizacion.Exito(registros = 2, simulado = false), resultado)
        val lote = api.lotes.single()
        assertEquals(1, lote.asistencias.size)
        assertEquals(1, lote.encuestas.size)
        assertEquals(1L, lote.asistencias.single().eventoId)
        assertEquals(3L, lote.asistencias.single().usuarioId)
        assertEquals(EstadoAsistencia.PRESENTE, lote.asistencias.single().estado)
        assertEquals(5, lote.encuestas.single().satisfaccion)
        assertEquals(0, db.registroDao().colaOffline().first().total)
    }

    @Test
    fun `sin red los registros siguen pendientes`() = runBlocking {
        sembrarCatalogoMinimo()
        encolarPendientes()
        api.error = IOException("sin red")

        val resultado = repo.sincronizar()

        assertEquals(
            ResultadoSincronizacion.Error("Sin conexion. Los registros siguen guardados en el dispositivo."),
            resultado
        )
        assertEquals(2, db.registroDao().colaOffline().first().total)
    }

    @Test
    fun `un error del servidor informa reintento`() = runBlocking {
        sembrarCatalogoMinimo()
        encolarPendientes()
        api.error = IllegalStateException("500")

        val resultado = repo.sincronizar()

        assertEquals(
            ResultadoSincronizacion.Error("No se pudo sincronizar. Intenta mas tarde."),
            resultado
        )
        assertEquals(2, db.registroDao().colaOffline().first().total)
    }
}
