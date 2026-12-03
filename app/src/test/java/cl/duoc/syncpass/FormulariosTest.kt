package cl.duoc.syncpass

import cl.duoc.syncpass.data.local.MetricasEvento
import cl.duoc.syncpass.domain.DatosEvento
import cl.duoc.syncpass.domain.DatosProyecto
import cl.duoc.syncpass.domain.ValidadorEvento
import cl.duoc.syncpass.domain.ValidadorProyecto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas de los formularios de los dos mantenedores y del indicador de
 * participacion que se muestra al coordinador.
 */
class FormulariosTest {

    private fun proyectoValido() = DatosProyecto(
        titulo = "Huerto comunitario saludable",
        descripcion = "Taller de cultivo urbano y compostaje domiciliario.",
        areaTematica = "Salud",
        unidadVecinal = "UV 8 - Villa Esperanza",
        fechaInicio = 1_000L,
        fechaTermino = 2_000L,
        estado = DatosProyecto.ESTADO_PLANIFICADO
    )

    private fun eventoValido() = DatosEvento(
        proyectoId = 1L,
        nombre = "Jornada de siembra de primavera",
        fechaHora = 10_000L,
        cuposMax = "40",
        recinto = "Plaza Villa Esperanza",
        latitud = "-33.5311",
        longitud = "-70.6113",
        radioMetros = "200"
    )

    @Test
    fun `un proyecto completo pasa la validacion`() {
        assertEquals(emptyList<String>(), ValidadorProyecto.validar(proyectoValido()))
    }

    @Test
    fun `un proyecto con titulo corto se rechaza`() {
        val errores = ValidadorProyecto.validar(proyectoValido().copy(titulo = "Huer"))
        assertTrue(errores.any { it.contains("titulo") })
    }

    @Test
    fun `un proyecto con termino anterior al inicio se rechaza`() {
        val errores = ValidadorProyecto.validar(
            proyectoValido().copy(fechaInicio = 2_000L, fechaTermino = 1_000L)
        )
        assertTrue(errores.any { it.contains("termino") })
    }

    @Test
    fun `un proyecto con estado inventado se rechaza`() {
        val errores = ValidadorProyecto.validar(proyectoValido().copy(estado = "En pausa"))
        assertTrue(errores.any { it.contains("estado") })
    }

    @Test
    fun `un taller completo pasa la validacion`() {
        assertEquals(emptyList<String>(), ValidadorEvento.validar(eventoValido(), ahora = 5_000L))
    }

    @Test
    fun `un taller sin proyecto se rechaza`() {
        val errores = ValidadorEvento.validar(eventoValido().copy(proyectoId = 0L), ahora = 5_000L)
        assertTrue(errores.any { it.contains("proyecto") })
    }

    @Test
    fun `un taller en el pasado se rechaza`() {
        val errores = ValidadorEvento.validar(eventoValido().copy(fechaHora = 1_000L), ahora = 5_000L)
        assertTrue(errores.any { it.contains("futura") })
    }

    @Test
    fun `los cupos deben ser numericos y positivos`() {
        assertTrue(
            ValidadorEvento.validar(eventoValido().copy(cuposMax = "0"), ahora = 5_000L)
                .any { it.contains("cupos") }
        )
        assertTrue(
            ValidadorEvento.validar(eventoValido().copy(cuposMax = "treinta"), ahora = 5_000L)
                .any { it.contains("cupos") }
        )
    }

    @Test
    fun `latitud y longitud van juntas`() {
        val errores = ValidadorEvento.validar(
            eventoValido().copy(latitud = "-33.5", longitud = ""),
            ahora = 5_000L
        )
        assertTrue(errores.any { it.contains("Latitud y longitud") })
    }

    @Test
    fun `una coordenada fuera de rango se rechaza`() {
        val errores = ValidadorEvento.validar(
            eventoValido().copy(latitud = "-120.0"),
            ahora = 5_000L
        )
        assertTrue(errores.any { it.contains("latitud") })
    }

    @Test
    fun `la participacion se calcula sobre los presentes`() {
        val metricas = MetricasEvento(
            acreditados = 40,
            inscritos = 50,
            sincronizados = 10,
            pendientes = 2,
            respuestas = 30,
            promedioSatisfaccion = 4.5
        )
        assertEquals(75, metricas.completitudEncuestas)
    }

    @Test
    fun `sin presentes la participacion es cero`() {
        val metricas = MetricasEvento(
            acreditados = 0,
            inscritos = 5,
            sincronizados = 0,
            pendientes = 0,
            respuestas = 0,
            promedioSatisfaccion = null
        )
        assertEquals(0, metricas.completitudEncuestas)
    }
}
