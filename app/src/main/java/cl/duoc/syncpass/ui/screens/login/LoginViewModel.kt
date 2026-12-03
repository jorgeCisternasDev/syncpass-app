package cl.duoc.syncpass.ui.screens.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.syncpass.data.repository.AuthRepository
import cl.duoc.syncpass.data.repository.ResultadoLogin
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EstadoLogin(
    val email: String = "",
    val clave: String = "",
    val cargando: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val auth: AuthRepository
) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoLogin())
    val estado: StateFlow<EstadoLogin> = _estado.asStateFlow()

    fun cambiarEmail(valor: String) {
        _estado.value = _estado.value.copy(email = valor, error = null)
    }

    fun cambiarClave(valor: String) {
        _estado.value = _estado.value.copy(clave = valor, error = null)
    }

    fun ingresar() {
        val actual = _estado.value
        if (actual.email.isBlank() || actual.clave.isBlank()) {
            _estado.value = actual.copy(error = "Ingresa tu correo y contrasena.")
            return
        }
        if (actual.cargando) return
        _estado.value = actual.copy(cargando = true, error = null)
        viewModelScope.launch {
            when (val resultado = auth.login(actual.email, actual.clave)) {
                is ResultadoLogin.Exito ->
                    _estado.value = _estado.value.copy(cargando = false, error = null)
                is ResultadoLogin.CredencialesInvalidas ->
                    _estado.value = _estado.value.copy(
                        cargando = false,
                        error = "Correo o contrasena incorrectos."
                    )
                is ResultadoLogin.SinRol ->
                    _estado.value = _estado.value.copy(
                        cargando = false,
                        error = "Tu cuenta no tiene un rol habilitado en SyncPass."
                    )
                is ResultadoLogin.ErrorRed ->
                    _estado.value = _estado.value.copy(cargando = false, error = resultado.mensaje)
            }
        }
    }
}
