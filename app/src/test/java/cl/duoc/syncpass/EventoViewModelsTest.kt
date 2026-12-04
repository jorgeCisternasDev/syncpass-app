package cl.duoc.syncpass

import cl.duoc.syncpass.data.local.AsistenciaEntity
import cl.duoc.syncpass.data.local.EstadoAsistencia
import cl.duoc.syncpass.data.repository.EventoRepository
import cl.duoc.syncpass.data.remote.SesionStore
import cl.duoc.syncpass.data.repository.SincronizacionRepository
import cl.duoc.syncpass.data.repository.UbicacionProvider
import cl.duoc.syncpass.domain.Rol
import cl.duoc.syncpass.soporte.BasePruebas
import cl.duoc.syncpass.soporte.Espera
import cl.duoc.syncpass.soporte.FakeCatalogoApi
import cl.duoc.syncpass.soporte.FakeSyncApi
import cl.duoc.syncpass.soporte.FakeSyncScheduler
import cl.duoc.syncpass.ui.screens.evento.EventoDetalleViewModel
import cl.duoc.syncpass.ui.screens.evento.EventoFormViewModel
import cl.duoc.syncpass.ui.screens.home.HomeViewModel
import cl.duoc.syncpass.ui.screens.proyecto.ProyectoDetalleViewModel
import cl.duoc.syncpass.ui.screens.proyecto.ProyectoFormViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

/** ViewModels de talleres, proyectos y home contra Room en memoria. */
class EventoViewModelsTest : BasePruebas() {

    private lateinit var syncApi: FakeSyncApi
    private lateinit var catalogoApi: FakeCatalogoApi
    private lateinit var repo: EventoRepository

    @Before
    fun preparar() = runBlocking {
        sembrarCatalogoMinimo()
        syncApi = FakeSyncApi()
        catalogoApi = FakeCatalogoApi()
        repo = EventoRepository(
            db = db,
            ubicacion = UbicacionProvider(contexto),
            sincronizacion = SincronizacionRepository(db, syncApi, SesionStore(contexto)),
            syncScheduler = FakeSyncScheduler(),
            catalogoApi = catalogoApi
        )
    }

    private suspend fun encolarPendiente() {
        db.registroDao().guardarAsistencia(
            AsistenciaEntity(
                eventoId = 1L,
                usuarioId = 3L,
                timestamp = 1_000L,
                validado = true,
                sincronizado = false,
                latitud = null,
                longitud = null,
                estado = EstadoAsistencia.PRESENTE
            )
        )
    }

    // --- Home --------------------------------------------------------------

    @Test
    fun `home expone los flujos del catalogo`() = runBlocking {
        val vm = HomeViewModel(repo)
        assertEquals(1, vm.proyectos().first().size)
        assertEquals(2, vm.eventosParaAsistente(3L).first().size)
        assertEquals(0, vm.colaOffline().first().total)
    }

    @Test
    fun `home acredita con el qr del taller y navega a la encuesta`() {
        val vm = HomeViewModel(repo)
        vm.acreditarseConQrDelTaller("SYNCPASS:EVENTO:1", 3L)

        Espera.hasta("mensaje de acreditacion") { vm.mensaje.value != null }
        assertEquals(
            "Acreditacion registrada. Sin ubicacion dentro del radio: queda marcada para revision.",
            vm.mensaje.value
        )
        assertEquals(1L, vm.irAEncuesta.value)
        vm.consumirMensaje()
        vm.consumirNavegacion()
        assertNull(vm.mensaje.value)
        assertNull(vm.irAEncuesta.value)
    }

    @Test
    fun `home avisa cuando ya estaba acreditado`() = runBlocking {
        acreditarPresente(1L, 3L)
        val vm = HomeViewModel(repo)
        vm.acreditarseConQrDelTaller("SYNCPASS:EVENTO:1", 3L)

        Espera.hasta("mensaje") { vm.mensaje.value != null }
        assertEquals("Ya estabas acreditado en este taller.", vm.mensaje.value)
        assertEquals(1L, vm.irAEncuesta.value)
    }

    @Test
    fun `home rechaza qr invalidos y de asistente`() {
        val vm = HomeViewModel(repo)
        vm.acreditarseConQrDelTaller("texto", 3L)
        Espera.hasta("qr invalido") { vm.mensaje.value != null }
        assertEquals("El codigo no es un QR valido de SyncPass.", vm.mensaje.value)

        vm.acreditarseConQrDelTaller("SYNCPASS:ASISTENTE:3", 3L)
        Espera.hasta("qr de asistente") { vm.mensaje.value == "Tu rol no puede acreditarse como asistente." }
    }

    @Test
    fun `home informa evento o asistente inexistente`() {
        val vm = HomeViewModel(repo)
        vm.acreditarseConQrDelTaller("SYNCPASS:EVENTO:99", 3L)
        Espera.hasta("evento inexistente") { vm.mensaje.value != null }
        assertEquals("El taller del QR ya no existe en este dispositivo.", vm.mensaje.value)

        vm.acreditarseConQrDelTaller("SYNCPASS:EVENTO:1", 99L)
        Espera.hasta("asistente inexistente") {
            vm.mensaje.value == "No encontramos tu registro local. Vuelve a iniciar sesion."
        }
    }

    @Test
    fun `home rechaza a un coordinador y avisa sin cupo`() = runBlocking {
        val vm = HomeViewModel(repo)
        vm.acreditarseConQrDelTaller("SYNCPASS:EVENTO:1", 1L)
        Espera.hasta("rol no autorizado") { vm.mensaje.value != null }
        assertEquals("Tu rol no puede acreditarse como asistente.", vm.mensaje.value)

        acreditarPresente(2L, 4L)
        vm.acreditarseConQrDelTaller("SYNCPASS:EVENTO:2", 5L)
        Espera.hasta("sin cupo") { vm.mensaje.value == "El taller alcanzo su cupo maximo." }
    }

    @Test
    fun `home sincroniza y reporta cada resultado`() = runBlocking {
        val vm = HomeViewModel(repo)
        vm.sincronizar()
        Espera.hasta("nada pendiente") { vm.mensaje.value != null }
        assertEquals("No hay registros pendientes.", vm.mensaje.value)

        encolarPendiente()
        vm.sincronizar()
        Espera.hasta("exito") { vm.mensaje.value == "1 registros sincronizados con el servidor." }

        encolarPendiente()
        syncApi.error = IOException("sin red")
        vm.sincronizar()
        Espera.hasta("error") {
            vm.mensaje.value == "Sin conexion. Los registros siguen guardados en el dispositivo."
        }
    }

    // --- Formulario de taller ----------------------------------------------

    @Test
    fun `el formulario de taller nuevo parte con los valores por defecto`() {
        val vm = EventoFormViewModel(repo)
        vm.cargar(proyectoId = 1L, eventoId = 0L)

        assertFalse(vm.estado.value.cargando)
        assertFalse(vm.estado.value.esEdicion)
        assertEquals(1L, vm.estado.value.proyectoId)
        assertEquals("30", vm.estado.value.cuposMax)
        assertEquals("150", vm.estado.value.radioMetros)
    }

    @Test
    fun `el formulario de taller carga la edicion y solo una vez`() {
        val vm = EventoFormViewModel(repo)
        vm.cargar(proyectoId = 0L, eventoId = 1L)

        assertTrue(vm.estado.value.esEdicion)
        assertEquals("Taller Uno", vm.estado.value.nombre)
        assertEquals("2", vm.estado.value.cuposMax)
        assertEquals("-33.5", vm.estado.value.latitud)
        assertEquals("150", vm.estado.value.radioMetros)

        vm.cambiarNombre("Otro nombre")
        vm.cargar(proyectoId = 0L, eventoId = 1L)
        assertEquals("Otro nombre", vm.estado.value.nombre)
    }

    @Test
    fun `el formulario de taller avisa si el evento no existe`() {
        val vm = EventoFormViewModel(repo)
        vm.cargar(proyectoId = 0L, eventoId = 99L)

        assertFalse(vm.estado.value.cargando)
        assertEquals("El taller ya no existe.", vm.estado.value.mensaje)
        vm.consumirMensaje()
        assertNull(vm.estado.value.mensaje)
    }

    @Test
    fun `el formulario de taller valida y guarda`() {
        val vm = EventoFormViewModel(repo)
        vm.cargar(proyectoId = 1L, eventoId = 0L)

        vm.guardar()
        assertTrue(vm.estado.value.errores.isNotEmpty())

        vm.cambiarNombre("Taller Valido")
        vm.cambiarRecinto("Sede Valida")
        vm.cambiarCupos("15")
        vm.cambiarRadio("200")
        vm.cambiarLatitud("-33.5")
        vm.cambiarLongitud("-70.6")
        vm.cambiarFechaHora(System.currentTimeMillis() + 86_400_000L)
        assertTrue(vm.estado.value.errores.isEmpty())
        vm.guardar()

        assertTrue(vm.estado.value.guardado)
    }

    @Test
    fun `el formulario de taller informa si desaparecio al guardar`() = runBlocking {
        val vm = EventoFormViewModel(repo)
        vm.cargar(proyectoId = 0L, eventoId = 1L)
        repo.borrarEvento(1L)
        vm.cambiarNombre("Taller Valido")
        vm.cambiarRecinto("Sede Valida")
        vm.cambiarFechaHora(System.currentTimeMillis() + 86_400_000L)

        vm.guardar()
        assertEquals("El taller ya no existe en el dispositivo.", vm.estado.value.mensaje)
    }

    @Test
    fun `el formulario de taller elimina solo en edicion`() = runBlocking {
        val vm = EventoFormViewModel(repo)
        vm.cargar(proyectoId = 1L, eventoId = 0L)
        vm.eliminar()
        assertFalse(vm.estado.value.eliminado)

        val edicion = EventoFormViewModel(repo)
        edicion.cargar(proyectoId = 0L, eventoId = 1L)
        edicion.eliminar()
        assertTrue(edicion.estado.value.eliminado)

        val inexistente = EventoFormViewModel(repo)
        inexistente.cargar(proyectoId = 0L, eventoId = 2L)
        repo.borrarEvento(2L)
        inexistente.eliminar()
        assertEquals("No se pudo eliminar el taller.", inexistente.estado.value.mensaje)
    }

    // --- Formulario de proyecto --------------------------------------------

    @Test
    fun `el formulario de proyecto carga nuevo y edicion`() {
        val nuevo = ProyectoFormViewModel(repo)
        nuevo.cargar(0L)
        assertFalse(nuevo.estado.value.cargando)
        assertFalse(nuevo.estado.value.esEdicion)

        val edicion = ProyectoFormViewModel(repo)
        edicion.cargar(1L)
        assertTrue(edicion.estado.value.esEdicion)
        assertEquals("Proyecto Uno", edicion.estado.value.titulo)
        assertEquals("Planificado", edicion.estado.value.estado)
    }

    @Test
    fun `el formulario de proyecto carga una sola vez`() {
        val vm = ProyectoFormViewModel(repo)
        vm.cargar(1L)
        vm.cambiarTitulo("Titulo editado")
        vm.cargar(1L)
        assertEquals("Titulo editado", vm.estado.value.titulo)
    }

    @Test
    fun `el formulario de proyecto avisa si no existe`() {
        val vm = ProyectoFormViewModel(repo)
        vm.cargar(99L)
        assertEquals("El proyecto ya no existe.", vm.estado.value.mensaje)
    }

    @Test
    fun `el formulario de proyecto valida y guarda`() {
        val vm = ProyectoFormViewModel(repo)
        vm.cargar(0L)

        vm.guardar()
        assertTrue(vm.estado.value.errores.isNotEmpty())

        vm.cambiarTitulo("Proyecto Nuevo")
        vm.cambiarDescripcion("Descripcion valida del proyecto.")
        vm.cambiarArea("Salud")
        vm.cambiarUnidad("UV 9")
        vm.cambiarEstado("En ejecucion")
        vm.guardar()

        assertTrue(vm.estado.value.guardado)
    }

    @Test
    fun `el formulario de proyecto informa si desaparecio al guardar`() = runBlocking {
        val vm = ProyectoFormViewModel(repo)
        vm.cargar(1L)
        repo.borrarProyecto(1L)

        vm.guardar()
        assertEquals("El proyecto ya no existe en el dispositivo.", vm.estado.value.mensaje)
    }

    @Test
    fun `el formulario de proyecto elimina solo en edicion`() = runBlocking {
        val nuevo = ProyectoFormViewModel(repo)
        nuevo.cargar(0L)
        nuevo.eliminar()
        assertFalse(nuevo.estado.value.eliminado)

        val edicion = ProyectoFormViewModel(repo)
        edicion.cargar(1L)
        edicion.eliminar()
        assertTrue(edicion.estado.value.eliminado)

        val otroId = db.catalogoDao().crearProyecto(
            cl.duoc.syncpass.data.local.ProyectoEntity(
                titulo = "Proyecto Dos",
                descripcion = "Descripcion suficientemente larga.",
                areaTematica = "Salud",
                unidadVecinal = "UV 2",
                fechaInicio = 1_000L,
                fechaTermino = 2_000L,
                estado = "Planificado"
            )
        )
        val inexistente = ProyectoFormViewModel(repo)
        inexistente.cargar(otroId)
        repo.borrarProyecto(otroId)
        inexistente.eliminar()
        assertEquals("No se pudo eliminar el proyecto.", inexistente.estado.value.mensaje)
    }

    // --- Detalle de taller -------------------------------------------------

    @Test
    fun `el detalle de taller expone sus flujos`() = runBlocking {
        val vm = EventoDetalleViewModel(repo)
        assertEquals("Taller Uno", vm.evento(1L).first()?.nombre)
        assertTrue(vm.asistencias(1L).first().isEmpty())
        assertEquals(0, vm.metricas(1L).first().acreditados)
        assertTrue(vm.encuestas(1L).first().isEmpty())
    }

    @Test
    fun `inscribirse informa cada resultado`() {
        val vm = EventoDetalleViewModel(repo)

        vm.inscribirse(99L, 3L)
        Espera.hasta("evento") { vm.mensaje.value != null }
        assertEquals("El taller ya no existe en el dispositivo.", vm.mensaje.value)

        vm.inscribirse(1L, 99L)
        Espera.hasta("asistente") { vm.mensaje.value == "No encontramos tu registro local. Vuelve a iniciar sesion." }

        vm.inscribirse(1L, 1L)
        Espera.hasta("rol") { vm.mensaje.value == "Los coordinadores no se inscriben como asistentes." }

        vm.inscribirse(1L, 3L)
        Espera.hasta("inscrito") {
            vm.mensaje.value == "Inscripcion registrada. El dia del taller te acreditamos al entrar."
        }

        vm.inscribirse(1L, 3L)
        Espera.hasta("ya inscrito") { vm.mensaje.value == "Ya estabas inscrito en este taller." }

        vm.consumirMensaje()
        assertNull(vm.mensaje.value)
    }

    @Test
    fun `inscribirse detecta presente y falta de cupo`() = runBlocking {
        acreditarPresente(1L, 4L)
        val vm = EventoDetalleViewModel(repo)

        vm.inscribirse(1L, 4L)
        Espera.hasta("presente") { vm.mensaje.value == "Ya estas acreditado como presente en este taller." }

        vm.inscribirse(2L, 5L)
        Espera.hasta("inscrito en taller 2") { vm.mensaje.value!!.startsWith("Inscripcion registrada") }

        vm.inscribirse(2L, 4L)
        Espera.hasta("cupo lleno") { vm.mensaje.value == "El taller alcanzo su cupo maximo." }
    }

    @Test
    fun `acreditar con qr informa cada resultado`() {
        val vm = EventoDetalleViewModel(repo)

        vm.acreditarConQr("texto", 1L, Rol.MONITOR)
        Espera.hasta("invalido") { vm.mensaje.value != null }
        assertEquals("El codigo leido no es un QR valido de SyncPass.", vm.mensaje.value)

        vm.acreditarConQr("SYNCPASS:EVENTO:1", 1L, Rol.MONITOR)
        Espera.hasta("qr evento") {
            vm.mensaje.value == "Ese es el QR del taller. Para acreditar necesitas el QR del asistente."
        }

        vm.acreditarConQr("SYNCPASS:ASISTENTE:99", 1L, Rol.MONITOR)
        Espera.hasta("asistente") {
            vm.mensaje.value == "El QR corresponde a un usuario que no esta en este dispositivo."
        }

        vm.acreditarConQr("SYNCPASS:ASISTENTE:1", 1L, Rol.MONITOR)
        Espera.hasta("coordinador") {
            vm.mensaje.value == "Un coordinador no se acredita como asistente de su propio taller."
        }

        vm.acreditarConQr("SYNCPASS:ASISTENTE:3", 99L, Rol.MONITOR)
        Espera.hasta("evento") { vm.mensaje.value == "El taller ya no existe en el dispositivo." }

        vm.acreditarConQr("SYNCPASS:ASISTENTE:3", 1L, Rol.MONITOR)
        Espera.hasta("acreditado") {
            vm.mensaje.value == "Asistente Tres acreditado, pero fuera del radio del recinto: queda para revision."
        }

        vm.acreditarConQr("SYNCPASS:ASISTENTE:3", 1L, Rol.MONITOR)
        Espera.hasta("ya acreditado") {
            vm.mensaje.value == "Asistente Tres ya estaba acreditado en este taller."
        }
    }

    @Test
    fun `acreditar con qr respeta el cupo`() = runBlocking {
        acreditarPresente(2L, 4L)
        val vm = EventoDetalleViewModel(repo)

        vm.acreditarConQr("SYNCPASS:ASISTENTE:5", 2L, Rol.MONITOR)

        Espera.hasta("sin cupo") { vm.mensaje.value == "El taller alcanzo su cupo maximo." }
    }

    // --- Detalle de proyecto -----------------------------------------------

    @Test
    fun `el detalle de proyecto expone proyecto y eventos`() = runBlocking {
        val vm = ProyectoDetalleViewModel(repo)
        assertEquals("Proyecto Uno", vm.proyecto(1L).first()?.titulo)
        assertEquals(2, vm.eventos(1L).first().size)
    }
}
