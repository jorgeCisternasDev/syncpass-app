package cl.duoc.syncpass.data.local

/**
 * Proyecciones de lectura para la UI. No son tablas: son resultados de consulta.
 */

data class AsistenciaConNombre(
    val usuarioId: Long,
    val nombre: String,
    val identificadorSintetico: String,
    val tipoParticipante: String,
    val timestamp: Long,
    val validado: Boolean,
    val sincronizado: Boolean,
    val estado: String
)

data class MetricasEvento(
    /** Personas que ya estan dentro del recinto (estado PRESENTE). */
    val acreditados: Int,
    /** Personas registradas por la app, esten o no acreditadas. */
    val inscritos: Int,
    val sincronizados: Int,
    val pendientes: Int,
    val respuestas: Int,
    val promedioSatisfaccion: Double?
) {
    /** Que porcentaje de los presentes alcanzo a responder la encuesta. */
    val completitudEncuestas: Int
        get() = if (acreditados == 0) 0 else (respuestas * 100) / acreditados
}

data class ProyectoResumen(
    val proyectoId: Long,
    val titulo: String,
    val descripcion: String,
    val areaTematica: String,
    val unidadVecinal: String,
    val fechaInicio: Long,
    val fechaTermino: Long,
    val estado: String,
    val totalEventos: Int
)

data class EventoResumen(
    val eventoId: Long,
    val proyectoId: Long,
    val nombre: String,
    val fechaHora: Long,
    val recinto: String,
    val cuposMax: Int,
    val acreditados: Int,
    val inscritos: Int
)

data class EventoParaAsistente(
    val eventoId: Long,
    val nombre: String,
    val fechaHora: Long,
    val recinto: String,
    val proyectoTitulo: String,
    /** Ya dejo sus datos en la app para este taller. */
    val inscrito: Boolean,
    /** Ya fue acreditado en la puerta. */
    val presente: Boolean,
    val encuestaRespondida: Boolean
) {
    /** Compatibilidad con la UI anterior: acreditado = presente. */
    val acreditado: Boolean get() = presente
}

data class EncuestaConNombre(
    val encuestaId: Long,
    val usuarioId: Long,
    val nombre: String,
    val satisfaccion: Int,
    val utilidad: Int,
    val comentario: String?,
    val fecha: Long,
    val sincronizada: Boolean
)

/** Resumen de la cola offline para la pantalla de perfil. */
data class EstadoCola(
    val asistenciasPendientes: Int,
    val encuestasPendientes: Int
) {
    val total: Int get() = asistenciasPendientes + encuestasPendientes
}
