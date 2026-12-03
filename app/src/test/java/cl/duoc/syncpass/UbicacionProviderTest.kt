package cl.duoc.syncpass

import android.Manifest
import android.app.Application
import android.location.Location
import android.location.LocationManager
import cl.duoc.syncpass.data.repository.UbicacionProvider
import cl.duoc.syncpass.soporte.BasePruebas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.robolectric.Shadows.shadowOf

/** Ubicacion referencial: permisos, proveedores y ultima posicion conocida. */
class UbicacionProviderTest : BasePruebas() {

    private val app: Application get() = contexto as Application

    private fun habilitarGpsCon(latitud: Double, longitud: Double) {
        shadowOf(app).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION)
        val gestor = contexto.getSystemService(LocationManager::class.java)
        val shadow = shadowOf(gestor)
        shadow.setProviderEnabled(LocationManager.GPS_PROVIDER, true)
        val ubicacion = Location(LocationManager.GPS_PROVIDER).apply {
            latitude = latitud
            longitude = longitud
        }
        shadow.setLastKnownLocation(LocationManager.GPS_PROVIDER, ubicacion)
    }

    @Test
    fun `sin permisos no hay ubicacion`() {
        shadowOf(app).denyPermissions(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        assertNull(UbicacionProvider(contexto).ultimaConocida())
    }

    @Test
    fun `con permiso y gps devuelve la ultima coordenada`() {
        habilitarGpsCon(-33.5, -70.6)
        val coordenada = UbicacionProvider(contexto).ultimaConocida()
        assertNotNull(coordenada)
        assertEquals(-33.5, coordenada!!.latitud, 0.0001)
        assertEquals(-70.6, coordenada.longitud, 0.0001)
    }

    @Test
    fun `con permiso pero sin proveedor activo no hay ubicacion`() {
        shadowOf(app).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION)
        val gestor = contexto.getSystemService(LocationManager::class.java)
        shadowOf(gestor).setProviderEnabled(LocationManager.GPS_PROVIDER, false)
        assertNull(UbicacionProvider(contexto).ultimaConocida())
    }
}
