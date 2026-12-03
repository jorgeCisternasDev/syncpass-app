package cl.duoc.syncpass.data.remote

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Agrega el access token a cada request cuando existe.
 * Se apoya en el cache en memoria de [SesionStore] para no bloquear el hilo de red.
 */
class TokenInterceptor(
    private val sesion: SesionStore
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val token = sesion.accessTokenCache
        val request = if (token.isNullOrBlank()) {
            chain.request()
        } else {
            chain.request().newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        }
        return chain.proceed(request)
    }
}
