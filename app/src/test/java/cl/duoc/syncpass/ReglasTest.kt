package cl.duoc.syncpass

import cl.duoc.syncpass.data.CodigoQr
import cl.duoc.syncpass.domain.Geo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas de las dos reglas que no pueden fallar en terreno:
 * lectura de QR y validacion de ubicacion.
 */
class ReglasTest {

    @Test
    fun `lee un qr de evento valido`() {
        val codigo = CodigoQr.leer("SYNCPASS:EVENTO:42")
        assertEquals(CodigoQr.Evento(42), codigo)
    }

    @Test
    fun `lee un qr de asistente valido`() {
        val codigo = CodigoQr.leer("SYNCPASS:ASISTENTE:7")
        assertEquals(CodigoQr.Asistente(7), codigo)
    }

    @Test
    fun `tolera espacios y minusculas`() {
        assertEquals(CodigoQr.Evento(3), CodigoQr.leer("  syncpass:evento:3  "))
    }

    @Test
    fun `rechaza formatos ajenos`() {
        assertNull(CodigoQr.leer("https://duoc.cl"))
        assertNull(CodigoQr.leer("SYNCPASS:EVENTO"))
        assertNull(CodigoQr.leer("SYNCPASS:EVENTO:abc"))
        assertNull(CodigoQr.leer("OTRO:EVENTO:1"))
        assertNull(CodigoQr.leer(null))
    }

    @Test
    fun `genera y vuelve a leer el mismo identificador`() {
        val texto = CodigoQr.deEvento(15)
        assertEquals("SYNCPASS:EVENTO:15", texto)
        assertEquals(CodigoQr.Evento(15), CodigoQr.leer(texto))
    }

    @Test
    fun `valida ubicacion dentro del radio`() {
        val distancia = Geo.distanciaMetros(-33.5220, -70.5980, -33.5220, -70.5980)
        assertTrue(distancia < 1.0)
        assertTrue(
            Geo.dentroDelRadio(-33.5220, -70.5980, 150, -33.5220, -70.5980)
        )
    }

    @Test
    fun `marca fuera de radio cuando la distancia supera el limite`() {
        // ~1,1 km al sur del recinto
        assertFalse(
            Geo.dentroDelRadio(-33.5220, -70.5980, 150, -33.5320, -70.5980)
        )
    }

    @Test
    fun `sin ubicacion no se puede validar`() {
        assertFalse(Geo.dentroDelRadio(-33.5220, -70.5980, 150, null, null))
    }
}
