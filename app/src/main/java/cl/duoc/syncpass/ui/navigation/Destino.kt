package cl.duoc.syncpass.ui.navigation

/**
 * Rutas centralizadas y tipadas. Ninguna pantalla escribe strings de ruta:
 * siempre navega con un [Destino] o con su `ruta()`.
 */
sealed class Destino(val patron: String) {

    data object Home : Destino(PATRON_HOME)

    data object Perfil : Destino(PATRON_PERFIL)

    data object Registro : Destino(PATRON_REGISTRO)

    data class Proyecto(val proyectoId: Long) : Destino(PATRON_PROYECTO) {
        override fun ruta(): String = "proyecto/$proyectoId"
    }

    data class Evento(val eventoId: Long) : Destino(PATRON_EVENTO) {
        override fun ruta(): String = "evento/$eventoId"
    }

    data class Encuesta(val eventoId: Long) : Destino(PATRON_ENCUESTA) {
        override fun ruta(): String = "encuesta/$eventoId"
    }

    /** Mantenedor de proyecto. `proyectoId = 0` abre el formulario en modo creacion. */
    data class ProyectoForm(val proyectoId: Long = 0L) : Destino(PATRON_PROYECTO_FORM) {
        override fun ruta(): String = "proyecto-form/$proyectoId"
    }

    /** Mantenedor de taller. `eventoId = 0` abre el formulario en modo creacion. */
    data class EventoForm(val proyectoId: Long, val eventoId: Long = 0L) : Destino(PATRON_EVENTO_FORM) {
        override fun ruta(): String = "evento-form/$proyectoId/$eventoId"
    }

    open fun ruta(): String = patron

    companion object {

        const val PATRON_HOME = "home"
        const val PATRON_PERFIL = "perfil"
        const val PATRON_REGISTRO = "registro"
        const val PATRON_PROYECTO = "proyecto/{proyectoId}"
        const val PATRON_EVENTO = "evento/{eventoId}"
        const val PATRON_ENCUESTA = "encuesta/{eventoId}"
        const val PATRON_PROYECTO_FORM = "proyecto-form/{proyectoId}"
        const val PATRON_EVENTO_FORM = "evento-form/{proyectoId}/{eventoId}"

        const val ARG_PROYECTO = "proyectoId"
        const val ARG_EVENTO = "eventoId"

        /** Identifica el destino activo sin comparar strings sueltos en las pantallas. */
        fun coincideCon(patron: String?, candidatos: List<String>): Boolean =
            patron != null && candidatos.any { it == patron }
    }
}
