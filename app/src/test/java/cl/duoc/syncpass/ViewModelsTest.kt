package cl.duoc.syncpass

import androidx.work.testing.WorkManagerTestInitHelper
import cl.duoc.syncpass.data.local.AsistenciaEntity
import cl.duoc.syncpass.data.local.EstadoAsistencia
import cl.duoc.syncpass.data.remote.LoginResponse
import cl.duoc.syncpass.data.remote.SesionStore
import cl.duoc.syncpass.data.repository.AuthRepository
import cl.duoc.syncpass.data.repository.EventoRepository
import cl.duoc.syncpass.data.repository.RegistroRepository
import cl.duoc.syncpass.data.repository.SincronizacionRepository
import cl.duoc.syncpass.data.repository.UbicacionProvider
import cl.duoc.syncpass.soporte.BasePruebas
import cl.duoc.syncpass.soporte.Espera
import cl.duoc.syncpass.soporte.FakeAuthApi
import cl.duoc.syncpass.soporte.FakeCatalogoApi
import cl.duoc.syncpass.soporte.FakeSyncApi
import cl.duoc.syncpass.soporte.FakeSyncScheduler
import cl.duoc.syncpass.ui.EstadoSesion
import cl.duoc.syncpass.ui.SesionViewModel
import cl.duoc.syncpass.ui.screens.encuesta.EncuestaViewModel
import cl.duoc.syncpass.ui.screens.login.LoginViewModel
import cl.duoc.syncpass.ui.screens.perfil.PerfilViewModel
import cl.duoc.syncpass.ui.screens.registro.RegistroViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.util.Base64

/** ViewModels de sesion, login, registro, perfil y encuesta. */
class ViewModelsTest : BasePruebas() {

    private lateinit var store: SesionStore
    private lateinit var auth: AuthRepository
    private lateinit var registro: RegistroRepository
    private lateinit var eventos: EventoRepository
    private lateinit var apiAuth: FakeAuthApi
    private lateinit var syncApi: FakeSyncApi

    private fun token(vararg grupos: String): String {
        val gruposJson = grupos.joinToString(",") { "\"" + it + "\"" }
        val payload = "{\"cognito:groups\":[" + gruposJson + "]}"
        val codificador = Base64.getUrlEncoder().withoutPadding()
        return codificador.encodeToString("{}".toByteArray()) + "." +
            codificador.encodeToString(payload.toByteArray()) + ".firma"
    }

    @Before
    fun preparar() = runBlocking {
        sembrarCatalogoMinimo()
        WorkManagerTestInitHelper.initializeTestWorkManager(contexto)
        store = SesionStore(contexto)
        store.cerrarSesion()
        apiAuth = FakeAuthApi()
        syncApi = FakeSyncApi()
        auth = AuthRepository(db, apiAuth, store)
        registro = RegistroRepository(db, store, apiAuth)
        eventos = EventoRepository(
            db = db,
            ubicacion = UbicacionProvider(contexto),
            sincronizacion = SincronizacionRepository(db, syncApi, store),
            syncScheduler = FakeSyncScheduler(),
            catalogoApi = FakeCatalogoApi()
        )
    }

    // --- Sesion ------------------------------------------------------------

    @Test
    fun `sin sesion guardada el estado es sin sesion`() {
        val vm = SesionViewModel(auth)
        Espera.hasta("estado SinSesion") { vm.estado.value is EstadoSesion.SinSesion }
    }

    @Test
    fun `con sesion guardada el estado trae la sesion activa`() = runBlocking {
        store.guardarSesion(1L, listOf("Coordinador"), "token", null)

        val vm = SesionViewModel(auth)
        Espera.hasta("estado ConSesion") { vm.estado.value is EstadoSesion.ConSesion }
        val sesion = (vm.estado.value as EstadoSesion.ConSesion).sesion
        assertEquals("Coordinadora Uno", sesion.nombre)
    }

    @Test
    fun `cerrar sesion vuelve al estado sin sesion`() = runBlocking {
        store.guardarSesion(1L, listOf("Coordinador"), "token", null)
        val vm = SesionViewModel(auth)
        Espera.hasta("estado ConSesion") { vm.estado.value is EstadoSesion.ConSesion }

        vm.cerrarSesion()
        Espera.hasta("estado SinSesion") { vm.estado.value is EstadoSesion.SinSesion }
    }

    // --- Login -------------------------------------------------------------

    @Test
    fun `login avisa cuando faltan datos`() {
        val vm = LoginViewModel(auth)
        vm.ingresar()
        assertEquals("Ingresa tu correo y contrasena.", vm.estado.value.error)
    }

    @Test
    fun `login exitoso limpia el error`() = runBlocking {
        apiAuth.respuesta = LoginResponse(token("Coordinador"), null, null)
        val vm = LoginViewModel(auth)
        vm.cambiarEmail("coord@demo.cl")
        vm.cambiarClave("1234")

        vm.ingresar()

        Espera.hasta("login terminado") { !vm.estado.value.cargando }
        assertNull(vm.estado.value.error)
        assertEquals("coord@demo.cl", vm.estado.value.email)
    }

    @Test
    fun `login con credenciales invalidas muestra el error`() = runBlocking {
        apiAuth.error = IllegalStateException("401")
        val vm = LoginViewModel(auth)
        vm.cambiarEmail("coord@demo.cl")
        vm.cambiarClave("mala")

        vm.ingresar()

        Espera.hasta("login terminado") { !vm.estado.value.cargando }
        assertEquals("Correo o contrasena incorrectos.", vm.estado.value.error)
    }

    @Test
    fun `login sin rol muestra el mensaje de cuenta sin rol`() = runBlocking {
        apiAuth.respuesta = LoginResponse(token(), null, null)
        val vm = LoginViewModel(auth)
        vm.cambiarEmail("coord@demo.cl")
        vm.cambiarClave("1234")

        vm.ingresar()

        Espera.hasta("login terminado") { !vm.estado.value.cargando }
        assertEquals("Tu cuenta no tiene un rol habilitado en SyncPass.", vm.estado.value.error)
    }

    @Test
    fun `login sin red muestra el mensaje de conexion`() = runBlocking {
        apiAuth.error = IOException("sin red")
        val vm = LoginViewModel(auth)
        vm.cambiarEmail("coord@demo.cl")
        vm.cambiarClave("1234")

        vm.ingresar()

        Espera.hasta("login terminado") { !vm.estado.value.cargando }
        assertEquals("No hay conexion con el servidor. Intenta nuevamente.", vm.estado.value.error)
    }

    @Test
    fun `cambiar un campo del login limpia el error previo`() {
        val vm = LoginViewModel(auth)
        vm.ingresar()
        assertTrue(vm.estado.value.error != null)

        vm.cambiarEmail("a@b.cl")
        assertNull(vm.estado.value.error)
    }

    // --- Registro ----------------------------------------------------------

    @Test
    fun `registro exitoso entrega el identificador`() = runBlocking {
        val vm = RegistroViewModel(registro)
        vm.cambiarNombre("Nueva Persona")
        vm.cambiarEmail("nueva@demo.cl")
        vm.cambiarClave("clave1")

        vm.crear(iniciarSesion = true)

        Espera.hasta("registro terminado") { !vm.estado.value.cargando }
        assertEquals("SP-0006", vm.estado.value.creado)
        assertNull(vm.estado.value.error)
    }

    @Test
    fun `registro con correo duplicado muestra el error`() = runBlocking {
        val vm = RegistroViewModel(registro)
        vm.cambiarNombre("Otra Persona")
        vm.cambiarEmail("coord@demo.cl")
        vm.cambiarClave("clave1")

        vm.crear(iniciarSesion = true)

        Espera.hasta("registro terminado") { !vm.estado.value.cargando }
        assertEquals("Ese correo ya tiene cuenta.", vm.estado.value.error)
    }

    @Test
    fun `registro traduce el motivo del dato invalido`() = runBlocking {
        val vm = RegistroViewModel(registro)
        vm.cambiarNombre("A")
        vm.crear(iniciarSesion = false)
        Espera.hasta("nombre invalido") { !vm.estado.value.cargando }
        assertEquals("Escribe tu nombre.", vm.estado.value.error)

        vm.cambiarNombre("Ana")
        vm.cambiarEmail("correo")
        vm.cambiarClave("clave1")
        vm.crear(iniciarSesion = false)
        Espera.hasta("email invalido") { vm.estado.value.error == "Correo invalido." }

        vm.cambiarEmail("ana@demo.cl")
        vm.cambiarClave("12")
        vm.crear(iniciarSesion = false)
        Espera.hasta("clave invalida") { vm.estado.value.error == "La contrasena necesita al menos 4 caracteres." }
    }

    @Test
    fun `cambiar un campo del registro limpia el error`() {
        val vm = RegistroViewModel(registro)
        vm.crear(iniciarSesion = false)
        Espera.hasta("error de nombre") { vm.estado.value.error != null }
        vm.cambiarNombre("Nombre Valido")
        assertNull(vm.estado.value.error)
    }

    // --- Perfil ------------------------------------------------------------

    @Test
    fun `perfil sincroniza y avisa cuando no hay pendientes`() {
        val vm = PerfilViewModel(eventos)
        vm.sincronizar()
        Espera.hasta("mensaje de sincronizacion") { vm.mensaje.value != null }
        assertEquals("No hay registros pendientes.", vm.mensaje.value)
        vm.consumirMensaje()
        assertNull(vm.mensaje.value)
    }

    @Test
    fun `perfil informa los registros sincronizados`() = runBlocking {
        encolarPendiente()
        val vm = PerfilViewModel(eventos)

        vm.sincronizar()

        Espera.hasta("mensaje de sincronizacion") { vm.mensaje.value != null }
        assertEquals("1 registros sincronizados.", vm.mensaje.value)
        assertEquals(0, vm.colaOffline().first().total)
    }

    @Test
    fun `perfil informa el error de sincronizacion`() = runBlocking {
        encolarPendiente()
        syncApi.error = IOException("sin red")
        val vm = PerfilViewModel(eventos)

        vm.sincronizar()

        Espera.hasta("mensaje de error") { vm.mensaje.value != null }
        assertEquals("Sin conexion. Los registros siguen guardados en el dispositivo.", vm.mensaje.value)
    }

    // --- Encuesta ----------------------------------------------------------

    @Test
    fun `la encuesta cambia sus valores y limpia el error`() {
        val vm = EncuestaViewModel(contexto, eventos)
        vm.cambiarSatisfaccion(0)
        vm.guardar(1L, 3L)
        Espera.hasta("error de notas") { vm.estado.value.error != null }
        assertEquals("Las valoraciones deben estar entre 1 y 5.", vm.estado.value.error)

        vm.cambiarSatisfaccion(4)
        vm.cambiarUtilidad(3)
        vm.cambiarComentario("Buen taller")
        assertNull(vm.estado.value.error)
        assertEquals(4, vm.estado.value.satisfaccion)
        assertEquals(3, vm.estado.value.utilidad)
        assertEquals("Buen taller", vm.estado.value.comentario)
    }

    @Test
    fun `la encuesta exige estar acreditado`() {
        val vm = EncuestaViewModel(contexto, eventos)
        vm.guardar(1L, 3L)
        Espera.hasta("error de acreditacion") { vm.estado.value.error != null }
        assertEquals("Primero debes estar acreditado en el taller.", vm.estado.value.error)
    }

    @Test
    fun `la encuesta guardada programa la sincronizacion`() = runBlocking {
        acreditarPresente(1L, 3L)
        val vm = EncuestaViewModel(contexto, eventos)

        vm.guardar(1L, 3L)

        Espera.hasta("encuesta guardada") { vm.estado.value.guardada }
        assertFalse(vm.estado.value.guardando)
        assertNull(vm.estado.value.error)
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
}
