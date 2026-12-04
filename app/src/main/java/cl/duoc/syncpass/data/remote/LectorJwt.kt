package cl.duoc.syncpass.data.remote

import android.util.Base64
import org.json.JSONObject

/**
 * Lectura local de los claims del idToken. La firma la valida el servidor;
 * el cliente solo usa los grupos (roles) para decidir el home.
 */
object LectorJwt {

    fun claims(idToken: String): Map<String, Any?>? = try {
        val partes = idToken.split(".")
        if (partes.size < 2) {
            null
        } else {
            // Los JWT usan base64url sin relleno: Android exige los '=' para decodificar.
            val sinRelleno = partes[1]
            val relleno = "=".repeat((4 - sinRelleno.length % 4) % 4)
            val payload = Base64.decode(sinRelleno + relleno, Base64.URL_SAFE or Base64.NO_WRAP)
            val json = JSONObject(String(payload, Charsets.UTF_8))
            buildMap {
                json.keys().forEach { clave -> put(clave, json.opt(clave)) }
            }
        }
    } catch (_: Exception) {
        null
    }

    /** Sujeto (UUID) del token: identidad del usuario en el servidor. */
    fun sujeto(token: String): String? =
        claims(token)?.get("sub")?.toString()?.takeIf { it.isNotBlank() }

    /**
     * Extrae los grupos del claim `cognito:groups` (o `groups` como alternativa).
     * Devuelve lista vacia si no hay grupos.
     */
    fun grupos(idToken: String): List<String> {
        val claims = claims(idToken) ?: return emptyList()
        val crudo = claims["cognito:groups"] ?: claims["groups"] ?: return emptyList()
        val texto = crudo.toString().trim().removePrefix("[").removeSuffix("]")
        return texto.split(",")
            .map { it.trim().trim('"') }
            .filter { it.isNotEmpty() }
    }
}
