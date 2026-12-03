package cl.duoc.syncpass.domain

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Utilidades de geolocalizacion referencial (sin almacenar datos personales). */
object Geo {

    private const val RADIO_TIERRA_M = 6_371_000.0

    /** Distancia en metros entre dos coordenadas (formula de Haversine). */
    fun distanciaMetros(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return RADIO_TIERRA_M * c
    }

    /**
     * Marca la acreditacion como validada si la ubicacion conocida esta dentro del
     * radio del recinto. Sin ubicacion se registra igual (offline) y queda como
     * "no validada por ubicacion" para revision del monitor.
     */
    fun dentroDelRadio(
        latEvento: Double?,
        lonEvento: Double?,
        radioMetros: Int,
        latMarcacion: Double?,
        lonMarcacion: Double?
    ): Boolean {
        if (latEvento == null || lonEvento == null) return true
        if (latMarcacion == null || lonMarcacion == null) return false
        return distanciaMetros(latEvento, lonEvento, latMarcacion, lonMarcacion) <= radioMetros
    }
}
