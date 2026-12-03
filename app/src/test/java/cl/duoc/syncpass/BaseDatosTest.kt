package cl.duoc.syncpass

import cl.duoc.syncpass.data.local.EstadoAsistencia
import cl.duoc.syncpass.data.local.SembradorDemo
import cl.duoc.syncpass.data.local.UsuarioEntity
import cl.duoc.syncpass.soporte.BasePruebas
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Room en memoria: siembra demo y consultas que alimentan las pantallas.
 * Verifica el SQL real de los DAO, no una simulacion.
 */
class BaseDatosTest : BasePruebas() {

    private fun sembrar() = runBlocking { SembradorDemo.sembrarSiCorresponde(db) }

    @Test
    fun `la siembra demo crea usuarios catalogo y una asistencia`() = runBlocking {
        sembrar()

        assertEquals(4, db.usuarioDao().total())
        assertEquals(2, db.catalogoDao().proyectos().first().size)
        assertEquals(3, db.catalogoDao().todosLosEventos().size)
        assertEquals(1, db.registroDao().asistenciasDeEvento(1L).first().size)
        assertEquals(1, db.registroDao().encuestasDeEvento(1L).first().size)
    }

    @Test
    fun `la siembra es idempotente`() = runBlocking {
        sembrar()
        sembrar()
        assertEquals(4, db.usuarioDao().total())
    }

    @Test
    fun `el login demo encuentra usuarios por correo sin distinguir mayusculas`() = runBlocking {
        sembrar()
        val usuarios = db.usuarioDao()

        assertNotNull(usuarios.porEmail("COORDINADOR@syncpass.demo"))
        assertEquals("Camila Rojas (ficticio)", usuarios.porEmail("coordinador@syncpass.demo")?.nombre)
        assertNull(usuarios.porEmail("nadie@syncpass.demo"))
        assertEquals(4, usuarios.maxId())
        assertEquals(1, usuarios.contarPorEmail("monitor@syncpass.demo"))
        assertEquals(4, usuarios.activos().size)
        assertEquals(listOf("Asistente", "Monitor"), usuarios.rolesDe(2L))
    }

    @Test
    fun `un correo repetido no se inserta dos veces`() = runBlocking {
        sembrar()
        val repetido = UsuarioEntity(
            nombre = "Otro",
            email = "coordinador@syncpass.demo",
            claveDemo = "x",
            tipoParticipante = "Vecino",
            identificadorSintetico = "SP-9999"
        )
        assertEquals(-1L, db.usuarioDao().insertar(repetido))
    }

    @Test
    fun `los resumenes de proyecto y evento cuentan correctamente`() = runBlocking {
        sembrar()
        val catalogo = db.catalogoDao()

        val proyectos = catalogo.proyectos().first()
        assertEquals("Huerto comunitario saludable", proyectos.first().titulo)
        assertEquals(2, proyectos.first { it.proyectoId == 1L }.totalEventos)

        val eventos = catalogo.eventosDeProyecto(1L).first()
        assertEquals(2, eventos.size)
        val taller1 = eventos.first { it.eventoId == 1L }
        assertEquals(1, taller1.acreditados)
        assertEquals(1, taller1.inscritos)

        assertEquals("Taller 1: Primeros pasos con el celular", catalogo.eventoDirecto(1L)?.nombre)
        assertNotNull(catalogo.proyectoDirecto(1L))
        assertNull(catalogo.proyectoDirecto(99L))
        assertNull(catalogo.eventoDirecto(99L))
        assertEquals("Alfabetizacion digital para vecinos", catalogo.proyecto(1L).first()?.titulo)
        assertEquals("Jornada de siembra", catalogo.evento(3L).first()?.nombre)
    }

    @Test
    fun `la vista del asistente marca inscrito presente y encuesta`() = runBlocking {
        sembrar()
        val eventos = db.catalogoDao().eventosParaAsistente(3L).first()

        assertEquals(3, eventos.size)
        val taller1 = eventos.first { it.eventoId == 1L }
        assertTrue(taller1.presente)
        assertTrue(taller1.acreditado)
        assertTrue(taller1.inscrito)
        assertTrue(taller1.encuestaRespondida)

        val taller3 = eventos.first { it.eventoId == 3L }
        assertEquals(false, taller3.inscrito)
        assertEquals(false, taller3.presente)
        assertEquals("Huerto comunitario saludable", taller3.proyectoTitulo)
    }

    @Test
    fun `las metricas del evento reflejan asistencias y encuestas`() = runBlocking {
        sembrar()
        val metricas = db.registroDao().metricas(1L).first()

        assertEquals(1, metricas.acreditados)
        assertEquals(1, metricas.inscritos)
        assertEquals(1, metricas.sincronizados)
        assertEquals(0, metricas.pendientes)
        assertEquals(1, metricas.respuestas)
        assertEquals(5.0, metricas.promedioSatisfaccion!!, 0.001)
        assertEquals(100, metricas.completitudEncuestas)
    }

    @Test
    fun `la cola offline lista lo que falta subir`() = runBlocking {
        sembrar()
        val cola = db.registroDao().colaOffline().first()

        assertEquals(1, cola.asistenciasPendientes)
        assertEquals(0, cola.encuestasPendientes)
        assertEquals(1, cola.total)
        assertEquals(1, db.registroDao().asistenciasPendientes().size)
        assertTrue(db.registroDao().encuestasPendientes().isEmpty())
        assertEquals(1, db.registroDao().contarRegistrados(2L))

        db.registroDao().marcarAsistenciaSincronizada(2L, 4L)
        assertEquals(0, db.registroDao().colaOffline().first().total)
    }

    @Test
    fun `guardar y leer una asistencia puntual`() = runBlocking {
        sembrar()
        val registros = db.registroDao()

        val previa = registros.asistencia(2L, 4L)
        assertEquals(EstadoAsistencia.INSCRITO, previa?.estado)

        registros.guardarAsistencia(previa!!.copy(estado = EstadoAsistencia.PRESENTE, validado = true))
        assertEquals(EstadoAsistencia.PRESENTE, registros.asistencia(2L, 4L)?.estado)
        assertNull(registros.asistencia(99L, 99L))
    }

    @Test
    fun `una encuesta nueva se guarda y se marca como sincronizada`() = runBlocking {
        sembrar()
        val registros = db.registroDao()
        val id = registros.guardarEncuesta(
            cl.duoc.syncpass.data.local.EncuestaEntity(
                eventoId = 2L,
                usuarioId = 4L,
                satisfaccion = 4,
                utilidad = 4,
                comentario = "Bien",
                fecha = 1_000L,
                sincronizada = false
            )
        )
        assertTrue(id > 0L)
        assertEquals(1, registros.encuestasPendientes().size)

        registros.marcarEncuestaSincronizada(id)
        assertTrue(registros.encuestasPendientes().isEmpty())
        assertEquals("Bien", registros.encuesta(2L, 4L)?.comentario)
    }

    @Test
    fun `borrar un proyecto arrastra sus eventos`() = runBlocking {
        sembrar()
        val catalogo = db.catalogoDao()
        val proyecto = catalogo.proyectoDirecto(1L)!!

        catalogo.borrarProyecto(proyecto)
        assertNull(catalogo.proyectoDirecto(1L))
        assertEquals(1, catalogo.todosLosEventos().size)
    }
}
