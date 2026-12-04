package cl.duoc.syncpass

import android.Manifest
import android.app.Application
import android.location.Location
import android.location.LocationManager
import cl.duoc.syncpass.data.local.EstadoAsistencia
import cl.duoc.syncpass.data.repository.EventoRepository
import cl.duoc.syncpass.data.repository.ResultadoAcreditacion
import cl.duoc.syncpass.data.repository.ResultadoEncuesta
import cl.duoc.syncpass.data.repository.ResultadoGuardado
import cl.duoc.syncpass.data.repository.ResultadoInscripcion
import cl.duoc.syncpass.data.repository.ResultadoSincronizacion
import cl.duoc.syncpass.data.remote.SesionStore
import cl.duoc.syncpass.data.repository.SincronizacionRepository
import cl.duoc.syncpass.data.repository.UbicacionProvider
import cl.duoc.syncpass.domain.DatosEvento
import cl.duoc.syncpass.domain.DatosProyecto
import cl.duoc.syncpass.domain.Rol
import cl.duoc.syncpass.soporte.BasePruebas
import cl.duoc.syncpass.soporte.FakeCatalogoApi
import cl.duoc.syncpass.soporte.FakeSyncApi
import cl.duoc.syncpass.soporte.FakeSyncScheduler
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.robolectric.Shadows.shadowOf

/**
 * Reglas de negocio del flujo de eventos (RN-02, RN-03, RN-05, RN-09, RN-11/12)
 * contra Room en memoria. La red se reemplaza por dobles.
 */
class EventoRepositoryTest : BasePruebas() {

    private lateinit var catalogoApi: FakeCatalogoApi
    private lateinit var syncApi: FakeSyncApi
    private lateinit var repo: EventoRepository

    private fun proyectoValido(titulo: String = "Proyecto Nuevo") = DatosProyecto(
        titulo = titulo,
        descripcion = "Descripcion valida del proyecto nuevo.",
        areaTematica = "Salud",
        unidadVecinal = "UV 9",
        fechaInicio = 1_000L,
        fechaTermino = 5_000L,
        estado = DatosProyecto.ESTADO_PLANIFICADO
    )

    private fun eventoValido(nombre: String = "Taller Nuevo") = DatosEvento(
        proyectoId = 1L,
        nombre = nombre,
        fechaHora = System.currentTimeMillis() + 86_400_000L,
        cuposMax = "10",
        recinto = "Sede Nueva",
        latitud = "-33.5",
        longitud = "-70.6",
        radioMetros = "150"
    )

    @Before
    fun prepararRepositorio() = runBlocking {
        sembrarCatalogoMinimo()
        shadowOf(contexto as Application).denyPermissions(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        catalogoApi = FakeCatalogoApi()
        syncApi = FakeSyncApi()
        repo = EventoRepository(
            db = db,
            ubicacion = UbicacionProvider(contexto),
            sincronizacion = SincronizacionRepository(db, syncApi, SesionStore(contexto)),
            syncScheduler = FakeSyncScheduler(),
            catalogoApi = catalogoApi
        )
    }

    private fun habilitarUbicacion(latitud: Double, longitud: Double) {
        shadowOf(contexto as Application).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION)
        val gestor = contexto.getSystemService(LocationManager::class.java)
        val shadow = shadowOf(gestor)
        shadow.setProviderEnabled(LocationManager.GPS_PROVIDER, true)
        shadow.setLastKnownLocation(
            LocationManager.GPS_PROVIDER,
            Location(LocationManager.GPS_PROVIDER).apply {
                this.latitude = latitud
                this.longitude = longitud
            }
        )
    }

    // --- Consultas ---------------------------------------------------------

    @Test
    fun `los flujos del catalogo exponen los datos sembrados`() = runBlocking {
        assertEquals(1, repo.proyectos().first().size)
        assertEquals(1, repo.proyectosDelUsuario().first().size)
        assertEquals("Proyecto Uno", repo.proyecto(1L).first()?.titulo)
        assertEquals(2, repo.eventosDeProyecto(1L).first().size)
        assertEquals("Taller Uno", repo.evento(1L).first()?.nombre)
        assertEquals(2, repo.eventosParaAsistente(3L).first().size)
        assertTrue(repo.asistencias(1L).first().isEmpty())
        assertEquals(0, repo.metricas(1L).first().acreditados)
        assertTrue(repo.encuestas(1L).first().isEmpty())
        assertEquals(0, repo.colaOffline().first().total)
        assertEquals("Asistente Tres", repo.usuario(3L)?.nombre)
        assertNull(repo.usuario(99L))
        assertEquals(listOf("Coordinador"), repo.rolesDe(1L))
        assertTrue(repo.rolesDe(99L).isEmpty())
        assertEquals("Taller Dos", repo.eventoDirecto(2L)?.nombre)
        assertNull(repo.eventoDirecto(99L))
        assertEquals("Proyecto Uno", repo.proyectoDirecto(1L)?.titulo)
        assertNull(repo.proyectoDirecto(99L))
    }

    // --- Mantenedor de proyectos -------------------------------------------

    @Test
    fun `crear un proyecto valido lo guarda y lo replica`() = runBlocking {
        val resultado = repo.guardarProyecto(proyectoValido())

        assertTrue(resultado is ResultadoGuardado.Ok)
        val id = (resultado as ResultadoGuardado.Ok).id
        assertEquals("Proyecto Nuevo", repo.proyectoDirecto(id)?.titulo)
        assertEquals(listOf("crearProyecto"), catalogoApi.llamadas)
    }

    @Test
    fun `un proyecto invalido no toca la base ni la red`() = runBlocking {
        val resultado = repo.guardarProyecto(DatosProyecto())

        assertTrue(resultado is ResultadoGuardado.Invalido)
        assertTrue((resultado as ResultadoGuardado.Invalido).errores.isNotEmpty())
        assertTrue(catalogoApi.llamadas.isEmpty())
        assertEquals(1, repo.proyectos().first().size)
    }

    @Test
    fun `editar un proyecto actualiza sus campos`() = runBlocking {
        val resultado = repo.guardarProyecto(proyectoValido(titulo = "Proyecto Editado"), proyectoId = 1L)

        assertEquals(ResultadoGuardado.Ok(1L), resultado)
        assertEquals("Proyecto Editado", repo.proyectoDirecto(1L)?.titulo)
        assertEquals(listOf("actualizarProyecto"), catalogoApi.llamadas)
    }

    @Test
    fun `editar un proyecto inexistente devuelve no encontrado`() = runBlocking {
        assertEquals(
            ResultadoGuardado.NoEncontrado,
            repo.guardarProyecto(proyectoValido(), proyectoId = 99L)
        )
    }

    @Test
    fun `borrar un proyecto existente devuelve true`() = runBlocking {
        assertTrue(repo.borrarProyecto(1L))
        assertNull(repo.proyectoDirecto(1L))
        assertEquals(listOf("borrarProyecto"), catalogoApi.llamadas)
        assertFalse(repo.borrarProyecto(99L))
    }

    @Test
    fun `un fallo al replicar no revierte el guardado local`() = runBlocking {
        catalogoApi.error = RuntimeException("backend caido")
        val resultado = repo.guardarProyecto(proyectoValido(titulo = "Proyecto Offline"))

        assertTrue(resultado is ResultadoGuardado.Ok)
        assertNotNull(repo.proyectoDirecto((resultado as ResultadoGuardado.Ok).id))
    }

    // --- Mantenedor de talleres --------------------------------------------

    @Test
    fun `crear un taller valido convierte cupos y coordenadas`() = runBlocking {
        val resultado = repo.guardarEvento(eventoValido())

        assertTrue(resultado is ResultadoGuardado.Ok)
        val evento = repo.eventoDirecto((resultado as ResultadoGuardado.Ok).id)!!
        assertEquals(10, evento.cuposMax)
        assertEquals(-33.5, evento.latitud!!, 0.0001)
        assertEquals(-70.6, evento.longitud!!, 0.0001)
        assertEquals(150, evento.radioMetros)
        assertEquals(listOf("crearEvento"), catalogoApi.llamadas)
    }

    @Test
    fun `un taller invalido no se guarda`() = runBlocking {
        val resultado = repo.guardarEvento(DatosEvento())
        assertTrue(resultado is ResultadoGuardado.Invalido)
        assertEquals(2, repo.eventosDeProyecto(1L).first().size)
    }

    @Test
    fun `editar un taller actualiza y un inexistente no encontrado`() = runBlocking {
        assertEquals(
            ResultadoGuardado.Ok(1L),
            repo.guardarEvento(eventoValido(nombre = "Taller Editado"), eventoId = 1L)
        )
        assertEquals("Taller Editado", repo.eventoDirecto(1L)?.nombre)
        assertEquals(
            ResultadoGuardado.NoEncontrado,
            repo.guardarEvento(eventoValido(), eventoId = 99L)
        )
    }

    @Test
    fun `borrar un taller existente devuelve true`() = runBlocking {
        assertTrue(repo.borrarEvento(1L))
        assertNull(repo.eventoDirecto(1L))
        assertFalse(repo.borrarEvento(99L))
    }

    // --- Inscripcion -------------------------------------------------------

    @Test
    fun `inscribirse valida evento usuario y rol`() = runBlocking {
        assertEquals(ResultadoInscripcion.EventoNoEncontrado, repo.inscribirse(99L, 3L))
        assertEquals(ResultadoInscripcion.AsistenteNoEncontrado, repo.inscribirse(1L, 99L))
        assertEquals(ResultadoInscripcion.RolNoAutorizado, repo.inscribirse(1L, 1L))
    }

    @Test
    fun `inscribirse crea la fila en estado inscrito y no duplica`() = runBlocking {
        assertEquals(ResultadoInscripcion.Inscrito, repo.inscribirse(1L, 3L))
        assertEquals(EstadoAsistencia.INSCRITO, db.registroDao().asistencia(1L, 3L)?.estado)
        assertEquals(ResultadoInscripcion.YaInscrito, repo.inscribirse(1L, 3L))
    }

    @Test
    fun `quien ya esta presente no vuelve a inscribirse`() = runBlocking {
        acreditarPresente(1L, 3L)
        assertEquals(ResultadoInscripcion.YaPresente, repo.inscribirse(1L, 3L))
    }

    @Test
    fun `el cupo cuenta inscritos y presentes`() = runBlocking {
        // El taller 2 tiene cupo 1.
        assertEquals(ResultadoInscripcion.Inscrito, repo.inscribirse(2L, 4L))
        assertEquals(ResultadoInscripcion.SinCupo, repo.inscribirse(2L, 5L))
    }

    // --- Acreditacion ------------------------------------------------------

    @Test
    fun `acreditar valida evento usuario y coordinador`() = runBlocking {
        assertEquals(
            ResultadoAcreditacion.EventoNoEncontrado,
            repo.acreditar(99L, 3L, Rol.MONITOR)
        )
        assertEquals(
            ResultadoAcreditacion.AsistenteNoEncontrado,
            repo.acreditar(1L, 99L, Rol.MONITOR)
        )
        assertEquals(
            ResultadoAcreditacion.RolNoAutorizado,
            repo.acreditar(1L, 1L, Rol.MONITOR)
        )
    }

    @Test
    fun `acreditar sin ubicacion deja el registro para revision`() = runBlocking {
        val resultado = repo.acreditar(1L, 3L, Rol.MONITOR)

        assertEquals(ResultadoAcreditacion.Acreditado("Asistente Tres", false), resultado)
        val asistencia = db.registroDao().asistencia(1L, 3L)!!
        assertEquals(EstadoAsistencia.PRESENTE, asistencia.estado)
        assertFalse(asistencia.validado)
        assertFalse(asistencia.sincronizado)
        assertEquals(ResultadoAcreditacion.YaAcreditado("Asistente Tres"), repo.acreditar(1L, 3L, Rol.MONITOR))
    }

    @Test
    fun `acreditar dentro del radio valida la ubicacion`() = runBlocking {
        habilitarUbicacion(-33.5, -70.6)
        val resultado = repo.acreditar(1L, 3L, Rol.MONITOR)

        assertEquals(ResultadoAcreditacion.Acreditado("Asistente Tres", true), resultado)
        assertTrue(db.registroDao().asistencia(1L, 3L)!!.validado)
    }

    @Test
    fun `acreditar fuera del radio no valida la ubicacion`() = runBlocking {
        habilitarUbicacion(-34.5, -71.6)
        val resultado = repo.acreditar(1L, 3L, Rol.MONITOR)
        assertEquals(ResultadoAcreditacion.Acreditado("Asistente Tres", false), resultado)
    }

    @Test
    fun `acreditar respeta el cupo del taller`() = runBlocking {
        // El taller 2 no tiene coordenadas: por regla, la marcacion no se restringe.
        assertEquals(
            ResultadoAcreditacion.Acreditado("Asistente Cuatro", true),
            repo.acreditar(2L, 4L, Rol.MONITOR)
        )
        assertEquals(ResultadoAcreditacion.SinCupo, repo.acreditar(2L, 5L, Rol.MONITOR))
    }

    @Test
    fun `el qr de asistente acredita y el de evento se rechaza`() = runBlocking {
        assertEquals(
            ResultadoAcreditacion.RolNoAutorizado,
            repo.acreditarDesdeQr("SYNCPASS:ASISTENTE:3", 1L, Rol.ASISTENTE)
        )
        assertEquals(
            ResultadoAcreditacion.QrInvalido,
            repo.acreditarDesdeQr("texto", 1L, Rol.MONITOR)
        )
        assertEquals(
            ResultadoAcreditacion.QrDeEventoEnPantallaDeAcreditacion,
            repo.acreditarDesdeQr("SYNCPASS:EVENTO:1", 1L, Rol.MONITOR)
        )
        assertEquals(
            ResultadoAcreditacion.Acreditado("Asistente Tres", false),
            repo.acreditarDesdeQr("SYNCPASS:ASISTENTE:3", 1L, Rol.MONITOR)
        )
    }

    @Test
    fun `el asistente se acredita escaneando el qr del taller`() = runBlocking {
        assertEquals(null to ResultadoAcreditacion.QrInvalido, repo.acreditarseConQrDeEvento("x", 3L))
        assertEquals(
            null to ResultadoAcreditacion.RolNoAutorizado,
            repo.acreditarseConQrDeEvento("SYNCPASS:ASISTENTE:3", 3L)
        )

        val (eventoId, resultado) = repo.acreditarseConQrDeEvento("SYNCPASS:EVENTO:1", 3L)
        assertEquals(1L, eventoId)
        assertEquals(ResultadoAcreditacion.Acreditado("Asistente Tres", false), resultado)
    }

    // --- Encuestas ---------------------------------------------------------

    @Test
    fun `la encuesta valida las notas`() = runBlocking {
        assertEquals(
            ResultadoEncuesta.DatosInvalidos,
            repo.guardarEncuesta(1L, 3L, satisfaccion = 0, utilidad = 5, comentario = null)
        )
        assertEquals(
            ResultadoEncuesta.DatosInvalidos,
            repo.guardarEncuesta(1L, 3L, satisfaccion = 5, utilidad = 6, comentario = null)
        )
    }

    @Test
    fun `solo responde quien esta presente`() = runBlocking {
        assertEquals(
            ResultadoEncuesta.NoAcreditado,
            repo.guardarEncuesta(1L, 3L, satisfaccion = 5, utilidad = 5, comentario = null)
        )

        db.registroDao().guardarAsistencia(
            cl.duoc.syncpass.data.local.AsistenciaEntity(
                eventoId = 1L,
                usuarioId = 3L,
                timestamp = 1L,
                validado = false,
                sincronizado = false,
                latitud = null,
                longitud = null,
                estado = EstadoAsistencia.INSCRITO
            )
        )
        assertEquals(
            ResultadoEncuesta.NoAcreditado,
            repo.guardarEncuesta(1L, 3L, satisfaccion = 5, utilidad = 5, comentario = null)
        )
    }

    @Test
    fun `una encuesta presente se guarda y se actualiza sin duplicar`() = runBlocking {
        acreditarPresente(1L, 3L)

        assertEquals(
            ResultadoEncuesta.Guardada,
            repo.guardarEncuesta(1L, 3L, satisfaccion = 4, utilidad = 5, comentario = "  Muy bueno  ")
        )
        assertEquals("Muy bueno", repo.encuestas(1L).first().single().comentario)

        assertEquals(
            ResultadoEncuesta.Guardada,
            repo.guardarEncuesta(1L, 3L, satisfaccion = 5, utilidad = 5, comentario = "   ")
        )
        val encuestas = repo.encuestas(1L).first()
        assertEquals(1, encuestas.size)
        assertEquals(5, encuestas.single().satisfaccion)
        assertNull(encuestas.single().comentario)
    }

    @Test
    fun `sincronizar delega en el repositorio de sincronizacion`() = runBlocking {
        assertEquals(ResultadoSincronizacion.NadaPendiente, repo.sincronizar())
    }
}
