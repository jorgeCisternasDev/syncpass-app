package cl.duoc.syncpass

import cl.duoc.syncpass.data.remote.LoginResponse
import cl.duoc.syncpass.data.remote.SesionStore
import cl.duoc.syncpass.data.repository.AuthRepository
import cl.duoc.syncpass.data.repository.ResultadoLogin
import cl.duoc.syncpass.domain.Rol
import cl.duoc.syncpass.soporte.BasePruebas
import cl.duoc.syncpass.soporte.FakeAuthApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.util.Base64

/**
 * Login contra la API (MODO_DEMO = false en este build): grupos del JWT,
 * creacion local del usuario y manejo de errores de red.
 */
class AuthRepositoryTest : BasePruebas() {

    private lateinit var api: FakeAuthApi
    private lateinit var store: SesionStore
    private lateinit var repo: AuthRepository

    private fun token(vararg grupos: String): String {
        val gruposJson = grupos.joinToString(",") { "\"" + it + "\"" }
        val payload = if (grupos.isEmpty()) {
            "{\"sub\":\"sin-grupos\"}"
        } else {
            "{\"cognito:groups\":[" + gruposJson + "]}"
        }
        val codificador = Base64.getUrlEncoder().withoutPadding()
        return codificador.encodeToString("{\"alg\":\"none\"}".toByteArray()) +
            "." + codificador.encodeToString(payload.toByteArray()) +
            ".firma"
    }

    @Before
    fun preparar() = runBlocking {
        sembrarCatalogoMinimo()
        api = FakeAuthApi()
        store = SesionStore(contexto)
        store.cerrarSesion()
        repo = AuthRepository(db, api, store)
    }

    @Test
    fun `sin correo o clave no se llama a la api`() = runBlocking {
        assertEquals(ResultadoLogin.CredencialesInvalidas, repo.login("", "1234"))
        assertEquals(ResultadoLogin.CredencialesInvalidas, repo.login("a@b.cl", ""))
        assertTrue(api.peticiones.isEmpty())
    }

    @Test
    fun `login remoto exitoso usa el usuario existente y sus grupos`() = runBlocking {
        api.respuesta = LoginResponse(
            accessToken = token("Coordinador"),
            refreshToken = "refresh-1",
            idToken = null
        )

        val resultado = repo.login("  COORD@demo.cl  ", "1234")

        assertTrue(resultado is ResultadoLogin.Exito)
        val sesion = (resultado as ResultadoLogin.Exito).sesion
        assertEquals(1L, sesion.usuarioId)
        assertEquals("Coordinadora Uno", sesion.nombre)
        assertEquals(Rol.COORDINADOR, sesion.rol)
        assertEquals(listOf("Coordinador"), sesion.roles)
        assertEquals(1L, store.usuarioIdActual())
        assertEquals(token("Coordinador"), store.accessTokenCache)
        assertEquals("coord@demo.cl", api.peticiones.single().email)
    }

    @Test
    fun `login remoto crea el usuario si no existe en el dispositivo`() = runBlocking {
        api.respuesta = LoginResponse(accessToken = token("Asistente"), refreshToken = null, idToken = null)

        val resultado = repo.login("nuevo@demo.cl", "1234")

        assertTrue(resultado is ResultadoLogin.Exito)
        val sesion = (resultado as ResultadoLogin.Exito).sesion
        assertEquals(6L, sesion.usuarioId)
        assertEquals("nuevo", sesion.nombre)
        assertEquals(Rol.ASISTENTE, sesion.rol)
        assertEquals(6L, db.usuarioDao().porEmail("nuevo@demo.cl")?.usuarioId)
    }

    @Test
    fun `el idToken se usa cuando el accessToken no trae grupos`() = runBlocking {
        api.respuesta = LoginResponse(
            accessToken = token(),
            refreshToken = null,
            idToken = token("Monitor")
        )

        val resultado = repo.login("monitor@demo.cl", "1234")
        assertTrue(resultado is ResultadoLogin.Exito)
        assertEquals(Rol.MONITOR, (resultado as ResultadoLogin.Exito).sesion.rol)
    }

    @Test
    fun `sin grupos el login queda sin rol`() = runBlocking {
        api.respuesta = LoginResponse(accessToken = token(), refreshToken = null, idToken = null)

        assertEquals(ResultadoLogin.SinRol, repo.login("vecino@demo.cl", "1234"))
        assertNull(store.usuarioIdActual())
    }

    @Test
    fun `un problema de red se informa como error de conexion`() = runBlocking {
        api.error = IOException("timeout")

        val resultado = repo.login("coord@demo.cl", "1234")
        assertEquals(
            ResultadoLogin.ErrorRed("No hay conexion con el servidor. Intenta nuevamente."),
            resultado
        )
    }

    @Test
    fun `un error inesperado se trata como credenciales invalidas`() = runBlocking {
        api.error = IllegalStateException("respuesta rara")

        assertEquals(ResultadoLogin.CredencialesInvalidas, repo.login("coord@demo.cl", "1234"))
    }

    @Test
    fun `la sesion actual se construye desde lo persistido`() = runBlocking {
        store.guardarSesion(1L, listOf("Coordinador"), "token", null)

        val sesion = repo.sesionActual.first { it != null }
        assertEquals("Coordinadora Uno", sesion?.nombre)
        assertEquals(Rol.COORDINADOR, sesion?.rol)

        repo.cerrarSesion()
        assertNull(repo.sesionActual.first())
    }

    @Test
    fun `una sesion sin usuario en la base no se resuelve`() = runBlocking {
        store.guardarSesion(99L, listOf("Asistente"), "token", null)
        assertNull(repo.sesionActual.first())
    }

    @Test
    fun `preparar datos iniciales no duplica la siembra`() = runBlocking {
        repo.prepararDatosIniciales()
        assertEquals(5, db.usuarioDao().total())
    }
}
