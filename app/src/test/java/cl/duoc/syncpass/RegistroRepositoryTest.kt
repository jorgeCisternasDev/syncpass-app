package cl.duoc.syncpass

import androidx.room.Room
import cl.duoc.syncpass.data.local.SyncPassDatabase
import cl.duoc.syncpass.data.remote.SesionStore
import cl.duoc.syncpass.data.repository.RegistroRepository
import cl.duoc.syncpass.data.repository.ResultadoRegistro
import cl.duoc.syncpass.domain.Rol
import cl.duoc.syncpass.soporte.BasePruebas
import cl.duoc.syncpass.soporte.FakeAuthApi
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Alta de cuentas: validaciones, identificador sintetico y rol asignado. */
class RegistroRepositoryTest : BasePruebas() {

    private lateinit var store: SesionStore
    private lateinit var repo: RegistroRepository
    private lateinit var authApi: FakeAuthApi

    @Before
    fun preparar() = runBlocking {
        sembrarCatalogoMinimo()
        store = SesionStore(contexto)
        store.cerrarSesion()
        authApi = FakeAuthApi()
        repo = RegistroRepository(db, store, authApi)
    }

    @Test
    fun `nombre correo y clave se validan antes de tocar la base`() = runBlocking {
        assertEquals(ResultadoRegistro.DatosInvalidos("nombre"), repo.crearCuenta("A", "a@b.cl", "1234"))
        assertEquals(ResultadoRegistro.DatosInvalidos("email"), repo.crearCuenta("Ana", "correo", "1234"))
        assertEquals(ResultadoRegistro.DatosInvalidos("email"), repo.crearCuenta("Ana", "a@sinpunto", "1234"))
        assertEquals(ResultadoRegistro.DatosInvalidos("clave"), repo.crearCuenta("Ana", "ana@b.cl", "123"))
        assertEquals(5, db.usuarioDao().total())
    }

    @Test
    fun `un correo existente se rechaza sin distinguir mayusculas`() = runBlocking {
        assertEquals(
            ResultadoRegistro.EmailDuplicado,
            repo.crearCuenta("Otra", "  COORD@DEMO.CL ", "1234")
        )
    }

    @Test
    fun `el alta asigna identificador y deja la sesion iniciada`() = runBlocking {
        val resultado = repo.crearCuenta("Nueva Persona", "nueva@demo.cl", "clave1")

        assertEquals(ResultadoRegistro.Exito(6L, "SP-0006"), resultado)
        val usuario = db.usuarioDao().porEmail("nueva@demo.cl")!!
        assertEquals("SP-0006", usuario.identificadorSintetico)
        assertEquals("nueva@demo.cl", usuario.email)
        assertEquals(listOf("Asistente"), db.usuarioDao().rolesDe(6L))
        assertEquals(6L, store.usuarioIdActual())
        assertNotNull(store.accessTokenCache)
        assertEquals("uuid-demo", store.usuarioUuidActual())
    }

    @Test
    fun `sin iniciar sesion no se guarda sesion`() = runBlocking {
        val resultado = repo.crearCuenta("Otra Persona", "otra@demo.cl", "clave1", iniciarSesion = false)

        assertTrue(resultado is ResultadoRegistro.Exito)
        assertNull(store.usuarioIdActual())
    }

    @Test
    fun `el rol solicitado se persiste`() = runBlocking {
        repo.crearCuenta("Monitor Nuevo", "monitor2@demo.cl", "clave1", rol = Rol.MONITOR)
        assertEquals(listOf("Monitor"), db.usuarioDao().rolesDe(6L))

        repo.crearCuenta("Coord Nueva", "coord2@demo.cl", "clave1", rol = Rol.COORDINADOR)
        assertEquals(listOf("Coordinador"), db.usuarioDao().rolesDe(7L))
    }

    @Test
    fun `el alta funciona en una base sin roles previos`() = runBlocking {
        val limpia = Room.inMemoryDatabaseBuilder(contexto, SyncPassDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor(Runnable::run)
            .setTransactionExecutor(Runnable::run)
            .build()
        try {
            val repoLimpio = RegistroRepository(limpia, SesionStore(contexto), FakeAuthApi())
            val resultado = repoLimpio.crearCuenta("Primera Persona", "primera@demo.cl", "clave1", rol = Rol.COORDINADOR)

            assertEquals(ResultadoRegistro.Exito(1L, "SP-0001"), resultado)
            assertEquals(listOf("Coordinador"), limpia.usuarioDao().rolesDe(1L))
        } finally {
            limpia.close()
        }
    }
}
