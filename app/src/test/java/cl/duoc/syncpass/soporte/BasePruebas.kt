package cl.duoc.syncpass.soporte

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import cl.duoc.syncpass.data.local.AsistenciaEntity
import cl.duoc.syncpass.data.local.EstadoAsistencia
import cl.duoc.syncpass.data.local.EventoEntity
import cl.duoc.syncpass.data.local.ProyectoEntity
import cl.duoc.syncpass.data.local.RolEntity
import cl.duoc.syncpass.data.local.SyncPassDatabase
import cl.duoc.syncpass.data.local.UsuarioEntity
import cl.duoc.syncpass.data.local.UsuarioRolCrossRef
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Base comun de las pruebas que tocan Android (Room, DataStore, Log, Base64).
 *
 * Room corre en memoria y con ejecutores directos: una consulta suspendida
 * termina antes de volver, asi las pruebas son deterministas y no dependen de
 * esperas arbitrarias.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
abstract class BasePruebas {

    protected lateinit var contexto: Context
    protected lateinit var db: SyncPassDatabase

    @Before
    fun prepararEntorno() {
        contexto = ApplicationProvider.getApplicationContext()
        Dispatchers.setMain(UnconfinedTestDispatcher())
        db = Room.inMemoryDatabaseBuilder(contexto, SyncPassDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor(Runnable::run)
            .setTransactionExecutor(Runnable::run)
            .build()
    }

    @After
    fun cerrarEntorno() {
        db.close()
        Dispatchers.resetMain()
    }

    /** Catalogo minimo y determinista para las pruebas de repositorios. */
    protected suspend fun sembrarCatalogoMinimo() {
        val usuarios = db.usuarioDao()
        usuarios.insertarRol(RolEntity(rolId = 1, nombreRol = "Coordinador"))
        usuarios.insertarRol(RolEntity(rolId = 2, nombreRol = "Monitor"))
        usuarios.insertarRol(RolEntity(rolId = 3, nombreRol = "Asistente"))

        usuarios.insertar(UsuarioEntity(1, "Coordinadora Uno", "coord@demo.cl", "1234", "Docente", "SP-0001"))
        usuarios.insertar(UsuarioEntity(2, "Monitor Dos", "monitor@demo.cl", "1234", "Estudiante", "SP-0002"))
        usuarios.insertar(UsuarioEntity(3, "Asistente Tres", "asistente@demo.cl", "1234", "Vecino", "SP-0003"))
        usuarios.insertar(UsuarioEntity(4, "Asistente Cuatro", "asistente4@demo.cl", "1234", "Vecino", "SP-0004"))
        usuarios.insertar(UsuarioEntity(5, "Asistente Cinco", "asistente5@demo.cl", "1234", "Vecino", "SP-0005"))

        usuarios.asignarRol(UsuarioRolCrossRef(1, 1))
        usuarios.asignarRol(UsuarioRolCrossRef(2, 2))
        usuarios.asignarRol(UsuarioRolCrossRef(3, 3))
        usuarios.asignarRol(UsuarioRolCrossRef(4, 3))
        usuarios.asignarRol(UsuarioRolCrossRef(5, 3))

        db.catalogoDao().insertarProyecto(
            ProyectoEntity(
                proyectoId = 1,
                titulo = "Proyecto Uno",
                descripcion = "Descripcion suficientemente larga del proyecto.",
                areaTematica = "Tecnologia",
                unidadVecinal = "UV 1",
                fechaInicio = 1_000L,
                fechaTermino = 2_000L,
                estado = "Planificado"
            )
        )
        db.catalogoDao().insertarEvento(
            EventoEntity(
                eventoId = 1,
                proyectoId = 1,
                nombre = "Taller Uno",
                fechaHora = 10_000L,
                cuposMax = 2,
                recinto = "Sede Uno",
                latitud = -33.5,
                longitud = -70.6,
                radioMetros = 150
            )
        )
        db.catalogoDao().insertarEvento(
            EventoEntity(
                eventoId = 2,
                proyectoId = 1,
                nombre = "Taller Dos",
                fechaHora = 20_000L,
                cuposMax = 1,
                recinto = "Sede Dos",
                latitud = null,
                longitud = null,
                radioMetros = 150
            )
        )
    }

    /** Deja a un asistente PRESENTE en el evento indicado. */
    protected suspend fun acreditarPresente(eventoId: Long, usuarioId: Long) {
        db.registroDao().guardarAsistencia(
            AsistenciaEntity(
                eventoId = eventoId,
                usuarioId = usuarioId,
                timestamp = 5_000L,
                validado = true,
                sincronizado = false,
                latitud = null,
                longitud = null,
                estado = EstadoAsistencia.PRESENTE
            )
        )
    }
}
