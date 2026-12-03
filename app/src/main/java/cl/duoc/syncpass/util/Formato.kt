package cl.duoc.syncpass.util

import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

object Formato {

    private val locale = Locale.forLanguageTag("es-CL")
    private val fechaHora = DateTimeFormatter.ofPattern("EEE dd MMM · HH:mm", locale)
    private val soloHora = DateTimeFormatter.ofPattern("HH:mm", locale)
    private val soloFecha = DateTimeFormatter.ofPattern("dd MMM yyyy", locale)

    private fun zoned(ms: Long) = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault())

    fun fechaHora(ms: Long): String = zoned(ms).format(fechaHora)

    fun hora(ms: Long): String = zoned(ms).format(soloHora)

    fun fecha(ms: Long): String = zoned(ms).format(soloFecha)

    fun promedio(valor: Double?): String =
        if (valor == null) "Sin datos" else String.format(locale, "%.1f / 5", valor)

    fun porcentaje(valor: Int): String = "$valor%"

    // --- Puente entre los selectores de Material 3 (que trabajan en UTC) y la hora local ---

    /** Fecha local -> milisegundos UTC que espera DatePicker. */
    fun aSelectorUtc(ms: Long): Long =
        zoned(ms).toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    /** Seleccion de DatePicker (UTC) -> medianoche local. */
    fun desdeSelectorUtc(msUtc: Long): Long =
        Instant.ofEpochMilli(msUtc)
            .atZone(ZoneOffset.UTC)
            .toLocalDate()
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

    fun horaDe(ms: Long): Int = zoned(ms).hour

    fun minutoDe(ms: Long): Int = zoned(ms).minute

    /** Combina una fecha local con la hora/minuto elegidos. */
    fun conHora(fechaMs: Long, hora: Int, minuto: Int): Long =
        zoned(fechaMs)
            .toLocalDate()
            .atTime(hora, minuto)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
}
