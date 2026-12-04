package cl.duoc.syncpass.data.repository

import cl.duoc.syncpass.data.local.RolEntity
import cl.duoc.syncpass.data.local.SembradorDemo
import cl.duoc.syncpass.data.local.SyncPassDatabase
import cl.duoc.syncpass.data.local.UsuarioEntity
import cl.duoc.syncpass.data.local.UsuarioRolCrossRef
import cl.duoc.syncpass.data.remote.AuthApi
import cl.duoc.syncpass.data.remote.LectorJwt
import cl.duoc.syncpass.data.remote.RegistroPublicoRequest
import cl.duoc.syncpass.data.remote.SesionStore
import cl.duoc.syncpass.domain.Rol
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

sealed interface ResultadoRegistro {
    data class Exito(val usuarioId: Long, val identificador: String) : ResultadoRegistro
    data object EmailDuplicado : ResultadoRegistro
    data class DatosInvalidos(val motivo: String) : ResultadoRegistro
    data class ErrorRed(val mensaje: String) : ResultadoRegistro
}

/**
 * Alta real de cuentas: crea el usuario en la API, guarda el JWT y su UUID,
 * y replica la identidad en Room para que la app siga funcionando offline.
 */
@Singleton
class RegistroRepository @Inject constructor(
    private val db: SyncPassDatabase,
    private val sesionStore: SesionStore,
    private val authApi: AuthApi
) {

    private val usuarios get() = db.usuarioDao()

    suspend fun crearCuenta(
        nombre: String,
        emailIngresado: String,
        clave: String,
        tipoParticipante: String = "Vecino",
        rol: Rol = Rol.ASISTENTE,
        iniciarSesion: Boolean = true
    ): ResultadoRegistro {
        val nombreLimpio = nombre.trim()
        val email = emailIngresado.trim().lowercase()
        if (nombreLimpio.length < 2) return ResultadoRegistro.DatosInvalidos("nombre")
        if (!email.contains("@") || !email.substringAfter("@").contains(".")) {
            return ResultadoRegistro.DatosInvalidos("email")
        }
        if (clave.length < 4) return ResultadoRegistro.DatosInvalidos("clave")
        if (usuarios.contarPorEmail(email) > 0) return ResultadoRegistro.EmailDuplicado

        val respuesta = try {
            authApi.registroPublico(
                RegistroPublicoRequest(nombre = nombreLimpio, email = email, password = clave)
            )
        } catch (e: HttpException) {
            return if (e.code() == 409) ResultadoRegistro.EmailDuplicado
            else ResultadoRegistro.ErrorRed("El servidor rechazo el registro (codigo " + e.code() + ").")
        } catch (e: IOException) {
            return ResultadoRegistro.ErrorRed("Sin conexion con el servidor. Intenta nuevamente.")
        } catch (e: Exception) {
            return ResultadoRegistro.ErrorRed("No se pudo registrar la cuenta en el servidor.")
        }

        val usuarioUuid = LectorJwt.sujeto(respuesta.accessToken.orEmpty())
            ?: LectorJwt.sujeto(respuesta.idToken.orEmpty())
            ?: return ResultadoRegistro.ErrorRed("El servidor no devolvio la identidad de la cuenta.")

        asegurarRoles()

        val id = usuarios.maxId() + 1
        val identificador = "SP-%04d".format(id)
        val fila = usuarios.insertar(
            UsuarioEntity(
                usuarioId = id,
                nombre = nombreLimpio,
                email = email,
                claveDemo = clave,
                tipoParticipante = tipoParticipante,
                identificadorSintetico = identificador
            )
        )
        if (fila == -1L) return ResultadoRegistro.EmailDuplicado

        usuarios.asignarRol(UsuarioRolCrossRef(usuarioId = id, rolId = rolIdDe(rol)))

        if (iniciarSesion) {
            sesionStore.guardarSesion(
                usuarioId = id,
                roles = usuarios.rolesDe(id),
                accessToken = respuesta.accessToken,
                refreshToken = respuesta.refreshToken,
                usuarioUuid = usuarioUuid
            )
        }
        return ResultadoRegistro.Exito(id, identificador)
    }

    private suspend fun asegurarRoles() {
        usuarios.insertarRol(RolEntity(rolId = 1, nombreRol = SembradorDemo.ROL_COORDINADOR))
        usuarios.insertarRol(RolEntity(rolId = 2, nombreRol = SembradorDemo.ROL_MONITOR))
        usuarios.insertarRol(RolEntity(rolId = 3, nombreRol = SembradorDemo.ROL_ASISTENTE))
    }

    private fun rolIdDe(rol: Rol): Long = when (rol) {
        Rol.COORDINADOR -> 1L
        Rol.MONITOR -> 2L
        Rol.ASISTENTE -> 3L
    }
}
