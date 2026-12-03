package cl.duoc.syncpass

import cl.duoc.syncpass.data.CodigoQr
import cl.duoc.syncpass.data.local.EstadoCola
import cl.duoc.syncpass.data.local.EventoParaAsistente
import cl.duoc.syncpass.domain.Geo
import cl.duoc.syncpass.domain.Rol
import cl.duoc.syncpass.util.Formato
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.TimeZone

/**
 * Reglas puras que no dependen de Android: formato de fechas, prioridad de
 * roles, lectura de QR y proyecciones de la cola offline.
 */
class ReglasNegocioTest {

    private lateinit var zonaOriginal: TimeZone

    @Before
    fun fijarZonaHoraria() {
        zonaOriginal = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("America/Santiago"))
    }

    @After
    fun restaurarZonaHoraria() {
        TimeZone.setDefault(zonaOriginal)
    }

    private fun instanteLocal(anio: Int, mes: Int, dia: Int, hora: Int, minuto: Int): Long =
        LocalDateTime.of(anio, mes, dia, hora, minuto)
            .atZone(ZoneId.of("America/Santiago"))
            .toInstant()
            .toEpochMilli()

    // --- Formato -----------------------------------------------------------

    @Test
    fun `fecha y hora usan el formato local chileno`() {
        val ms = instanteLocal(2026, 5, 15, 12, 34)
        val texto = Formato.fechaHora(ms)
        assertTrue(texto.contains("15"))
        assertTrue(texto.contains("12:34"))
        assertTrue(texto.contains("·"))
        assertEquals("12:34", Formato.hora(ms))
    }

    @Test
    fun `la fecha corta incluye dia mes y anio`() {
        val texto = Formato.fecha(instanteLocal(2026, 5, 15, 0, 0))
        assertTrue(texto.startsWith("15 "))
        assertTrue(texto.endsWith("2026"))
    }

    @Test
    fun `promedio sin datos y con datos`() {
        assertEquals("Sin datos", Formato.promedio(null))
        val conDatos = Formato.promedio(4.0)
        assertTrue(conDatos.contains("4"))
        assertTrue(conDatos.endsWith("/ 5"))
    }

    @Test
    fun `porcentaje agrega el signo`() {
        assertEquals("75%", Formato.porcentaje(75))
        assertEquals("0%", Formato.porcentaje(0))
    }

    @Test
    fun `el selector utc vuelve a la medianoche local`() {
        val medianoche = instanteLocal(2026, 5, 15, 0, 0)
        val utc = Formato.aSelectorUtc(medianoche)
        assertEquals(medianoche, Formato.desdeSelectorUtc(utc))
        assertEquals(0, Formato.horaDe(medianoche))
        assertEquals(0, Formato.minutoDe(medianoche))
    }

    @Test
    fun `conHora combina la fecha con la hora elegida`() {
        val medianoche = instanteLocal(2026, 5, 15, 0, 0)
        val combinada = Formato.conHora(medianoche, 18, 45)
        assertEquals(18, Formato.horaDe(combinada))
        assertEquals(45, Formato.minutoDe(combinada))
        assertTrue(Formato.fecha(combinada).startsWith("15 "))
    }

    // --- Roles -------------------------------------------------------------

    @Test
    fun `el rol de mayor alcance gana cuando hay varios`() {
        assertEquals(Rol.COORDINADOR, Rol.desdeNombres(listOf("Monitor", "Coordinador")))
        assertEquals(Rol.MONITOR, Rol.desdeNombres(listOf("Asistente", "Monitor")))
    }

    @Test
    fun `monitor y voluntario se reconocen`() {
        assertEquals(Rol.MONITOR, Rol.desdeNombres(listOf("Monitor")))
        assertEquals(Rol.MONITOR, Rol.desdeNombres(listOf("Voluntario")))
    }

    @Test
    fun `asistente y beneficiario se reconocen`() {
        assertEquals(Rol.ASISTENTE, Rol.desdeNombres(listOf("Asistente")))
        assertEquals(Rol.ASISTENTE, Rol.desdeNombres(listOf("Beneficiario")))
    }

    @Test
    fun `los nombres se normalizan antes de comparar`() {
        assertEquals(Rol.COORDINADOR, Rol.desdeNombres(listOf("  COORDINADORA  ")))
        assertEquals(Rol.MONITOR, Rol.desdeNombre("Monitor/a"))
    }

    @Test
    fun `un rol desconocido no habilita el ingreso`() {
        assertNull(Rol.desdeNombres(emptyList()))
        assertNull(Rol.desdeNombres(listOf("Invitado", "Prensa")))
        assertNull(Rol.desdeNombre(""))
    }

    @Test
    fun `cada rol tiene etiqueta legible`() {
        assertTrue(Rol.etiqueta(Rol.COORDINADOR).contains("Coordinador"))
        assertTrue(Rol.etiqueta(Rol.MONITOR).contains("Monitor"))
        assertTrue(Rol.etiqueta(Rol.ASISTENTE).contains("Asistente"))
    }

    // --- QR ----------------------------------------------------------------

    @Test
    fun `el qr de asistente se genera y se describe`() {
        assertEquals("SYNCPASS:ASISTENTE:5", CodigoQr.deAsistente(5))
        assertEquals("SYNCPASS:EVENTO:2", CodigoQr.describir(CodigoQr.Evento(2)))
        assertEquals("SYNCPASS:ASISTENTE:3", CodigoQr.describir(CodigoQr.Asistente(3)))
    }

    @Test
    fun `el qr rechaza identificadores no positivos y tipos desconocidos`() {
        assertNull(CodigoQr.leer("SYNCPASS:EVENTO:0"))
        assertNull(CodigoQr.leer("SYNCPASS:EVENTO:-4"))
        assertNull(CodigoQr.leer("SYNCPASS:OTRO:1"))
        assertNull(CodigoQr.leer("SYNCPASS:ASISTENTE:1:extra"))
    }

    // --- Proyecciones ------------------------------------------------------

    @Test
    fun `la cola offline suma asistencias y encuestas`() {
        assertEquals(5, EstadoCola(asistenciasPendientes = 2, encuestasPendientes = 3).total)
        assertEquals(0, EstadoCola(0, 0).total)
    }

    @Test
    fun `para el asistente acreditado equivale a presente`() {
        val evento = EventoParaAsistente(
            eventoId = 1,
            nombre = "Taller",
            fechaHora = 10L,
            recinto = "Sede",
            proyectoTitulo = "Proyecto",
            inscrito = true,
            presente = true,
            encuestaRespondida = false
        )
        assertTrue(evento.acreditado)
        assertFalse(evento.copy(presente = false).acreditado)
    }

    // --- Geo ---------------------------------------------------------------

    @Test
    fun `sin coordenada de evento no se restringe la marcacion`() {
        assertTrue(Geo.dentroDelRadio(null, null, 150, -33.5, -70.6))
        assertTrue(Geo.dentroDelRadio(-33.5, null, 150, -33.5, -70.6))
    }

    @Test
    fun `un grado de latitud ronda los 111 kilometros`() {
        val distancia = Geo.distanciaMetros(0.0, 0.0, 1.0, 0.0)
        assertTrue(distancia in 110_000.0..112_000.0)
    }
}
