package cl.duoc.syncpass.soporte

import org.junit.Assert.fail

/** Espera acotada para flujos que pasan por DataStore (IO real). */
object Espera {

    fun hasta(descripcion: String, limiteMs: Long = 5_000, condicion: () -> Boolean) {
        val limite = System.currentTimeMillis() + limiteMs
        while (System.currentTimeMillis() < limite) {
            if (condicion()) return
            Thread.sleep(10)
        }
        fail("No se cumplio en " + limiteMs + " ms: " + descripcion)
    }
}
