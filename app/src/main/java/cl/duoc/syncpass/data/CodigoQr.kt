package cl.duoc.syncpass.data

/**
 * Formatos de codigo QR de SyncPass.
 *
 * Convencion (RN-11 / RN-12):
 *  - Evento:    `SYNCPASS:EVENTO:{eventoId}`
 *  - Asistente: `SYNCPASS:ASISTENTE:{usuarioId}`
 *
 * El identificador del asistente es sintetico y ficticio: no contiene RUT,
 * nombre ni dato personal real (restriccion del caso).
 */
sealed interface CodigoQr {

    data class Evento(val eventoId: Long) : CodigoQr

    data class Asistente(val usuarioId: Long) : CodigoQr

    companion object {

        const val PREFIJO = "SYNCPASS"
        private const val TIPO_EVENTO = "EVENTO"
        private const val TIPO_ASISTENTE = "ASISTENTE"

        fun deEvento(eventoId: Long): String = "$PREFIJO:$TIPO_EVENTO:$eventoId"

        fun deAsistente(usuarioId: Long): String = "$PREFIJO:$TIPO_ASISTENTE:$usuarioId"

        /**
         * Convierte el texto leido por la camara en un codigo tipado.
         * Devuelve `null` si el texto no respeta el formato, el tipo es desconocido
         * o el identificador no es numerico. Nunca lanza excepciones.
         */
        fun leer(texto: String?): CodigoQr? {
            val limpio = texto?.trim().orEmpty()
            val partes = limpio.split(":")
            if (partes.size != 3) return null
            if (!partes[0].equals(PREFIJO, ignoreCase = true)) return null
            val id = partes[2].toLongOrNull() ?: return null
            if (id <= 0L) return null
            return when (partes[1].uppercase()) {
                TIPO_EVENTO -> Evento(id)
                TIPO_ASISTENTE -> Asistente(id)
                else -> null
            }
        }

        /** Texto legible para depuracion en pantalla. */
        fun describir(codigo: CodigoQr): String = when (codigo) {
            is Evento -> deEvento(codigo.eventoId)
            is Asistente -> deAsistente(codigo.usuarioId)
        }
    }
}
