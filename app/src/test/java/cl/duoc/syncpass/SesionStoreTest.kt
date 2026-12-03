package cl.duoc.syncpass

import cl.duoc.syncpass.data.remote.SesionStore
import cl.duoc.syncpass.soporte.BasePruebas
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/** Persistencia de la sesion y cache del token que usa el interceptor HTTP. */
class SesionStoreTest : BasePruebas() {

    private lateinit var store: SesionStore

    @Before
    fun crearStore() = runBlocking {
        store = SesionStore(contexto)
        // El DataStore puede sobrevivir entre metodos del mismo sandbox:
        // se parte siempre de una sesion limpia.
        store.cerrarSesion()
    }

    @Test
    fun `sin sesion no hay usuario ni roles`() = runBlocking {
        assertNull(store.usuarioIdActual())
        assertEquals(emptyList<String>(), store.roles.first())
        assertNull(store.accessTokenCache)
    }

    @Test
    fun `guardar sesion persiste usuario roles y token`() = runBlocking {
        store.guardarSesion(
            usuarioId = 7L,
            roles = listOf("Coordinador", "Monitor"),
            accessToken = "token-abc",
            refreshToken = "refresh-abc"
        )

        assertEquals(7L, store.usuarioIdActual())
        assertEquals(listOf("Coordinador", "Monitor"), store.roles.first())
        assertEquals("token-abc", store.accessTokenCache)
    }

    @Test
    fun `guardar sin tokens conserva el cache vacio`() = runBlocking {
        store.guardarSesion(usuarioId = 2L, roles = listOf("Asistente"), accessToken = null, refreshToken = null)
        assertNull(store.accessTokenCache)
        assertEquals(2L, store.usuarioIdActual())
    }

    @Test
    fun `cerrar sesion borra todo`() = runBlocking {
        store.guardarSesion(1L, listOf("Monitor"), "token", "refresh")
        store.cerrarSesion()

        assertNull(store.usuarioIdActual())
        assertEquals(emptyList<String>(), store.roles.first())
        assertNull(store.accessTokenCache)
    }
}
