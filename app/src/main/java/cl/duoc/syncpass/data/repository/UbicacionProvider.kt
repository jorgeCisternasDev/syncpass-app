package cl.duoc.syncpass.data.repository

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

data class Coordenada(val latitud: Double, val longitud: Double)

/**
 * Ubicacion referencial del dispositivo.
 *
 * Solo se usa para verificar que la marcacion ocurra dentro del radio del recinto.
 * No se persiste historial ni se identifica a la persona; la coordenada viaja
 * junto al registro de asistencia, igual que en el caso.
 */
@Singleton
class UbicacionProvider @Inject constructor(
    @ApplicationContext private val context: Context
) {

    @SuppressLint("MissingPermission")
    fun ultimaConocida(): Coordenada? {
        val permisoFino = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val permisoGrueso = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!permisoFino && !permisoGrueso) return null

        return try {
            val gestor = context.getSystemService(LocationManager::class.java) ?: return null
            val proveedores = listOf(
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
            )
            proveedores.asSequence()
                .mapNotNull { proveedor ->
                    if (gestor.isProviderEnabled(proveedor)) gestor.getLastKnownLocation(proveedor) else null
                }
                .firstOrNull()
                ?.let { Coordenada(it.latitude, it.longitude) }
        } catch (_: SecurityException) {
            null
        } catch (_: Exception) {
            null
        }
    }
}
