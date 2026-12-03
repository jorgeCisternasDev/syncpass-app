package cl.duoc.syncpass.domain

/** Roles funcionales de SyncPass. La prioridad de desambiguacion es el orden de declaracion. */
enum class Rol {
    COORDINADOR,
    MONITOR,
    ASISTENTE;

    companion object {

        /**
         * RN-10: si el usuario tiene mas de un rol se prioriza el de mayor alcance.
         * RN-13: un rol desconocido no habilita el ingreso.
         */
        fun desdeNombres(nombres: List<String>): Rol? {
            val normalizados = nombres.map { it.trim().lowercase() }
            return when {
                normalizados.any { it.contains("coordina") } -> COORDINADOR
                normalizados.any { it.contains("monitor") } ||
                    normalizados.any { it.contains("voluntar") } -> MONITOR
                normalizados.any { it.contains("asistente") } ||
                    normalizados.any { it.contains("beneficiar") } -> ASISTENTE
                else -> null
            }
        }

        fun desdeNombre(nombre: String): Rol? = desdeNombres(listOf(nombre))

        val etiqueta: (Rol) -> String = { rol ->
            when (rol) {
                COORDINADOR -> "Coordinador/a de proyecto"
                MONITOR -> "Monitor/a voluntario"
                ASISTENTE -> "Asistente comunitario"
            }
        }
    }
}

/** Sesion resuelta para la UI: quien esta operando la app y con que alcance. */
data class SesionActiva(
    val usuarioId: Long,
    val nombre: String,
    val email: String,
    val identificadorSintetico: String,
    val tipoParticipante: String,
    val rol: Rol,
    val roles: List<String>
)
