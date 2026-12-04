package cl.duoc.syncpass.data.repository

import android.util.Log
import cl.duoc.syncpass.BuildConfig
import cl.duoc.syncpass.data.local.SembradorDemo
import cl.duoc.syncpass.data.local.SyncPassDatabase
import cl.duoc.syncpass.data.remote.AuthApi
import cl.duoc.syncpass.data.remote.LectorJwt
import cl.duoc.syncpass.data.remote.LoginRequest
import cl.duoc.syncpass.data.remote.SesionStore
import cl.duoc.syncpass.domain.Rol
import cl.duoc.syncpass.domain.SesionActiva
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

sealed interface ResultadoLogin {
    data class Exito(val sesion: SesionActiva) : ResultadoLogin
    data object CredencialesInvalidas : ResultadoLogin
    data object SinRol : ResultadoLogin
    data class ErrorRed(val mensaje: String) : ResultadoLogin
}

/**
 * Resuelve la sesion del usuario.
 *
 * Dos caminos, mismo contrato:
 *  - MODO_DEMO = true  -> valida contra la base local sembrada (sin backend).
 *  - MODO_DEMO = false -> `POST api/auth/login`, guarda tokens y lee los grupos del JWT.
 */
@Singleton
class AuthRepository @Inject constructor(
    private val db: SyncPassDatabase,
    private val authApi: AuthApi,
    private val sesionStore: SesionStore
) {

    private val usuarios get() = db.usuarioDao()

    val sesionActual: Flow<SesionActiva?> = combine(sesionStore.usuarioId, sesionStore.roles) { id, roles ->
        if (id == null) null else construirSesion(id, rolesPreferentes = roles)
    }

    /** Siembra datos demo la primera vez que se abre la app. */
    suspend fun prepararDatosIniciales() {
        SembradorDemo.sembrarSiCorresponde(db)
    }

    suspend fun login(emailIngresado: String, clave: String): ResultadoLogin {
        val email = emailIngresado.trim().lowercase()
        if (email.isEmpty() || clave.isEmpty()) return ResultadoLogin.CredencialesInvalidas

        return if (BuildConfig.MODO_DEMO) {
            loginLocal(email, clave)
        } else {
            loginRemoto(email, clave)
        }
    }

    private suspend fun loginLocal(email: String, clave: String): ResultadoLogin {
        prepararDatosIniciales()
        val usuario = usuarios.porEmail(email) ?: return ResultadoLogin.CredencialesInvalidas
        if (usuario.claveDemo != clave) return ResultadoLogin.CredencialesInvalidas
        val roles = usuarios.rolesDe(usuario.usuarioId)
        val rol = Rol.desdeNombres(roles) ?: return ResultadoLogin.SinRol
        sesionStore.guardarSesion(
            usuarioId = usuario.usuarioId,
            roles = roles,
            accessToken = "token-demo-${usuario.usuarioId}",
            refreshToken = null
        )
        return ResultadoLogin.Exito(
            SesionActiva(
                usuarioId = usuario.usuarioId,
                nombre = usuario.nombre,
                email = usuario.email,
                identificadorSintetico = usuario.identificadorSintetico,
                tipoParticipante = usuario.tipoParticipante,
                rol = rol,
                roles = roles
            )
        )
    }

    private suspend fun loginRemoto(email: String, clave: String): ResultadoLogin {
        return try {
            val respuesta = authApi.login(LoginRequest(email = email, password = clave))
            val grupos = LectorJwt.grupos(respuesta.idToken.orEmpty())
                .ifEmpty { LectorJwt.grupos(respuesta.accessToken.orEmpty()) }
            val rol = Rol.desdeNombres(grupos) ?: return ResultadoLogin.SinRol

            val existente = usuarios.porEmail(email)
            val usuarioId = existente?.usuarioId ?: run {
                val insertado = usuarios.insertar(
                    cl.duoc.syncpass.data.local.UsuarioEntity(
                        nombre = email.substringBefore("@"),
                        email = email,
                        claveDemo = "",
                        tipoParticipante = "Vecino",
                        identificadorSintetico = "SP-${email.hashCode().toUInt()}"
                    )
                )
                // Si el INSERT chocó con un unique devuelve -1: se recupera el existente.
                if (insertado > 0) insertado
                else usuarios.porEmail(email)?.usuarioId
                    ?: return ResultadoLogin.ErrorRed("No se pudo registrar el usuario en el dispositivo.")
            }
            Log.d(TAG, "Login remoto ok: usuarioId=$usuarioId grupos=$grupos")

            val usuarioUuid = LectorJwt.sujeto(respuesta.accessToken.orEmpty())
                ?: LectorJwt.sujeto(respuesta.idToken.orEmpty())
            sesionStore.guardarSesion(
                usuarioId = usuarioId,
                roles = grupos,
                accessToken = respuesta.accessToken,
                refreshToken = respuesta.refreshToken,
                usuarioUuid = usuarioUuid
            )

            val sesion = construirSesion(usuarioId, rol, grupos)
            if (sesion == null) ResultadoLogin.SinRol else ResultadoLogin.Exito(sesion)
        } catch (e: IOException) {
            Log.w(TAG, "Sin conexion al autenticar: ${e.message}")
            ResultadoLogin.ErrorRed("No hay conexion con el servidor. Intenta nuevamente.")
        } catch (e: Exception) {
            Log.w(TAG, "Error de autenticacion: ${e.message}")
            ResultadoLogin.CredencialesInvalidas
        }
    }

    private suspend fun construirSesion(
        usuarioId: Long,
        rolPreferente: Rol? = null,
        rolesPreferentes: List<String>? = null
    ): SesionActiva? {
        val usuario = usuarios.porId(usuarioId) ?: return null
        val roles = rolesPreferentes ?: usuarios.rolesDe(usuarioId)
        val rol = rolPreferente ?: Rol.desdeNombres(roles) ?: return null
        return SesionActiva(
            usuarioId = usuario.usuarioId,
            nombre = usuario.nombre,
            email = usuario.email,
            identificadorSintetico = usuario.identificadorSintetico,
            tipoParticipante = usuario.tipoParticipante,
            rol = rol,
            roles = roles
        )
    }

    suspend fun cerrarSesion() {
        sesionStore.cerrarSesion()
    }

    private companion object {
        const val TAG = "AuthRepository"
    }
}
