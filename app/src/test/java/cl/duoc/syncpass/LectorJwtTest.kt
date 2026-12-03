package cl.duoc.syncpass

import cl.duoc.syncpass.data.remote.LectorJwt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Base64

/**
 * El cliente no valida la firma: solo lee los claims para decidir el home.
 * Estas pruebas cubren el parseo base64url y la extraccion de grupos.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LectorJwtTest {

    private fun jwt(payload: String): String {
        val codificador = Base64.getUrlEncoder().withoutPadding()
        val cabecera = codificador.encodeToString("""{"alg":"none","typ":"JWT"}""".toByteArray())
        val cuerpo = codificador.encodeToString(payload.toByteArray())
        return "$cabecera.$cuerpo.firma"
    }

    @Test
    fun `lee los claims del payload`() {
        val claims = LectorJwt.claims(jwt("""{"sub":"abc","email":"a@b.cl"}"""))
        assertEquals("abc", claims?.get("sub"))
        assertEquals("a@b.cl", claims?.get("email"))
    }

    @Test
    fun `extrae los grupos desde cognito groups`() {
        val token = jwt("""{"cognito:groups":["Coordinador","Monitor"]}""")
        assertEquals(listOf("Coordinador", "Monitor"), LectorJwt.grupos(token))
    }

    @Test
    fun `acepta el claim groups como alternativa`() {
        assertEquals(listOf("Asistente"), LectorJwt.grupos(jwt("""{"groups":"Asistente"}""")))
        assertEquals(
            listOf("Monitor", "Asistente"),
            LectorJwt.grupos(jwt("""{"groups":"Monitor, Asistente"}"""))
        )
    }

    @Test
    fun `sin grupos devuelve lista vacia`() {
        assertTrue(LectorJwt.grupos(jwt("""{"sub":"abc"}""")).isEmpty())
        assertTrue(LectorJwt.grupos(jwt("""{"cognito:groups":[]}""")).isEmpty())
    }

    @Test
    fun `un token malformado no lanza excepciones`() {
        assertNull(LectorJwt.claims("sin-puntos"))
        assertNull(LectorJwt.claims(""))
        assertNull(LectorJwt.claims("a.%%%.c"))
        assertTrue(LectorJwt.grupos("sin-puntos").isEmpty())
    }
}
