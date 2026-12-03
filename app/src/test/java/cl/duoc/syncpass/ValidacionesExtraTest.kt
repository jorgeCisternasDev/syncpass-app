package cl.duoc.syncpass

import cl.duoc.syncpass.domain.DatosEvento
import cl.duoc.syncpass.domain.DatosProyecto
import cl.duoc.syncpass.domain.ValidadorEvento
import cl.duoc.syncpass.domain.ValidadorProyecto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ramas de validacion que no cubrian las pruebas originales. */
class ValidacionesExtraTest {

    private fun evento() = DatosEvento(
        proyectoId = 1L,
        nombre = "Taller valido",
        fechaHora = 10_000L,
        cuposMax = "30",
        recinto = "Sede",
        latitud = "",
        longitud = "",
        radioMetros = "150"
    )

    private fun proyecto() = DatosProyecto(
        titulo = "Proyecto valido",
        descripcion = "Descripcion suficientemente larga.",
        areaTematica = "Salud",
        unidadVecinal = "UV 1",
        fechaInicio = 1_000L,
        fechaTermino = 2_000L,
        estado = DatosProyecto.ESTADO_PLANIFICADO
    )

    @Test
    fun `el radio debe quedar entre 50 y 1000 metros`() {
        assertTrue(
            ValidadorEvento.validar(evento().copy(radioMetros = "10"), ahora = 1_000L)
                .any { it.contains("radio") }
        )
        assertTrue(
            ValidadorEvento.validar(evento().copy(radioMetros = "2000"), ahora = 1_000L)
                .any { it.contains("radio") }
        )
        assertTrue(
            ValidadorEvento.validar(evento().copy(radioMetros = "mucho"), ahora = 1_000L)
                .any { it.contains("radio") }
        )
    }

    @Test
    fun `la longitud fuera de rango se rechaza`() {
        val errores = ValidadorEvento.validar(
            evento().copy(latitud = "-33.5", longitud = "-200"),
            ahora = 1_000L
        )
        assertTrue(errores.any { it.contains("longitud") })
    }

    @Test
    fun `el nombre del taller y el recinto son obligatorios`() {
        val errores = ValidadorEvento.validar(
            evento().copy(nombre = "abc", recinto = "  "),
            ahora = 1_000L
        )
        assertTrue(errores.any { it.contains("nombre del taller") })
        assertTrue(errores.any { it.contains("recinto") })
    }

    @Test
    fun `un proyecto sin descripcion area ni unidad se rechaza`() {
        val errores = ValidadorProyecto.validar(
            proyecto().copy(descripcion = "corta", areaTematica = "", unidadVecinal = "")
        )
        assertTrue(errores.any { it.contains("descripcion") })
        assertTrue(errores.any { it.contains("area tematica") })
        assertTrue(errores.any { it.contains("unidad vecinal") })
    }

    @Test
    fun `un proyecto sin fecha de inicio se rechaza`() {
        val errores = ValidadorProyecto.validar(proyecto().copy(fechaInicio = 0L, fechaTermino = 0L))
        assertTrue(errores.any { it.contains("fecha de inicio") })
        assertTrue(errores.any { it.contains("termino") })
    }

    @Test
    fun `un proyecto con titulo demasiado largo se rechaza`() {
        val errores = ValidadorProyecto.validar(proyecto().copy(titulo = "x".repeat(81)))
        assertEquals(1, errores.size)
        assertTrue(errores.single().contains("titulo"))
    }
}
