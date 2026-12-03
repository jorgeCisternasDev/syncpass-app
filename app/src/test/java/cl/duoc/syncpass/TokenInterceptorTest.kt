package cl.duoc.syncpass

import cl.duoc.syncpass.data.remote.SesionStore
import cl.duoc.syncpass.data.remote.TokenInterceptor
import cl.duoc.syncpass.soporte.BasePruebas
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.util.concurrent.TimeUnit

/** El interceptor agrega el bearer solo cuando hay token en cache. */
class TokenInterceptorTest : BasePruebas() {

    private lateinit var store: SesionStore

    @Before
    fun crearStore() = runBlocking {
        store = SesionStore(contexto)
        store.cerrarSesion()
    }

    private class CadenaFalsa(private val original: Request) : Interceptor.Chain {
        var enviada: Request? = null

        override fun request(): Request = original
        override fun proceed(request: Request): Response {
            enviada = request
            return Response.Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("ok")
                .body("".toResponseBody(null))
                .build()
        }

        override fun connection() = null
        override fun call(): okhttp3.Call = throw UnsupportedOperationException("no se usa")
        override fun connectTimeoutMillis() = 0
        override fun withConnectTimeout(timeout: Int, unit: TimeUnit) = this
        override fun readTimeoutMillis() = 0
        override fun withReadTimeout(timeout: Int, unit: TimeUnit) = this
        override fun writeTimeoutMillis() = 0
        override fun withWriteTimeout(timeout: Int, unit: TimeUnit) = this
    }

    private fun peticion() = Request.Builder().url("https://syncpass.test/api/proyectos").build()

    @Test
    fun `sin token la peticion pasa intacta`() {
        val cadena = CadenaFalsa(peticion())
        TokenInterceptor(store).intercept(cadena)
        assertNull(cadena.enviada?.header("Authorization"))
    }

    @Test
    fun `con token agrega el encabezado bearer`() = runBlocking {
        store.guardarSesion(1L, listOf("Asistente"), "token-123", null)
        val cadena = CadenaFalsa(peticion())
        TokenInterceptor(store).intercept(cadena)
        assertEquals("Bearer token-123", cadena.enviada?.header("Authorization"))
    }

    @Test
    fun `un token en blanco no agrega encabezado`() = runBlocking {
        store.guardarSesion(1L, listOf("Asistente"), "   ", null)
        val cadena = CadenaFalsa(peticion())
        TokenInterceptor(store).intercept(cadena)
        assertNull(cadena.enviada?.header("Authorization"))
    }
}
