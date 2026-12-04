package cl.duoc.syncpass.data.remote

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "syncpass_sesion")

/**
 * Persistencia de la sesion (tokens JWT + usuario activo).
 *
 * Guardar el usuario activo en disco es lo que permite el auto-login al reabrir
 * la app: la UI no depende de estado en memoria.
 */
@Singleton
class SesionStore @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private object Claves {
        val USUARIO_ID = stringPreferencesKey("usuario_id")
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val ROLES = stringPreferencesKey("roles")
        val USUARIO_UUID = stringPreferencesKey("usuario_uuid")
    }

    /** Cache en memoria para que el interceptor HTTP no bloquee el hilo de red. */
    @Volatile
    var accessTokenCache: String? = null
        private set

    val usuarioId: Flow<Long?> = context.dataStore.data.map { prefs ->
        prefs[Claves.USUARIO_ID]?.toLongOrNull()
    }

    val usuarioUuid: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[Claves.USUARIO_UUID]
    }

    val roles: Flow<List<String>> = context.dataStore.data.map { prefs ->
        prefs[Claves.ROLES].orEmpty()
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    suspend fun usuarioIdActual(): Long? = usuarioId.first()

    suspend fun usuarioUuidActual(): String? = usuarioUuid.first()

    suspend fun guardarSesion(
        usuarioId: Long,
        roles: List<String>,
        accessToken: String?,
        refreshToken: String?,
        usuarioUuid: String? = null
    ) {
        accessTokenCache = accessToken
        context.dataStore.edit { prefs ->
            prefs[Claves.USUARIO_ID] = usuarioId.toString()
            prefs[Claves.ROLES] = roles.joinToString(",")
            if (accessToken != null) prefs[Claves.ACCESS_TOKEN] = accessToken
            if (refreshToken != null) prefs[Claves.REFRESH_TOKEN] = refreshToken
            if (usuarioUuid != null) prefs[Claves.USUARIO_UUID] = usuarioUuid
            else prefs.remove(Claves.USUARIO_UUID)
        }
    }

    suspend fun cerrarSesion() {
        accessTokenCache = null
        context.dataStore.edit { it.clear() }
    }
}
