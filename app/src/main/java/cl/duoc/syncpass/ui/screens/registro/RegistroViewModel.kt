package cl.duoc.syncpass.ui.screens.registro

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.syncpass.data.repository.RegistroRepository
import cl.duoc.syncpass.data.repository.ResultadoRegistro
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EstadoRegistro(
    val nombre: String = "",
    val email: String = "",
    val clave: String = "",
    val cargando: Boolean = false,
    val error: String? = null,
    val creado: String? = null
)

@HiltViewModel
class RegistroViewModel @Inject constructor(
    private val registro: RegistroRepository
) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoRegistro())
    val estado: StateFlow<EstadoRegistro> = _estado.asStateFlow()

    fun cambiarNombre(valor: String) {
        _estado.value = _estado.value.copy(nombre = valor, error = null)
    }

    fun cambiarEmail(valor: String) {
        _estado.value = _estado.value.copy(email = valor, error = null)
    }

    fun cambiarClave(valor: String) {
        _estado.value = _estado.value.copy(clave = valor, error = null)
    }

    fun crear(iniciarSesion: Boolean) {
        val actual = _estado.value
        if (actual.cargando) return
        _estado.value = actual.copy(cargando = true, error = null)
        viewModelScope.launch {
            when (val r = registro.crearCuenta(
                nombre = actual.nombre,
                emailIngresado = actual.email,
                clave = actual.clave,
                iniciarSesion = iniciarSesion
            )) {
                is ResultadoRegistro.Exito ->
                    _estado.value = _estado.value.copy(cargando = false, creado = r.identificador)
                is ResultadoRegistro.EmailDuplicado ->
                    _estado.value = _estado.value.copy(cargando = false, error = "Ese correo ya tiene cuenta.")
                is ResultadoRegistro.DatosInvalidos ->
                    _estado.value = _estado.value.copy(
                        cargando = false,
                        error = when (r.motivo) {
                            "nombre" -> "Escribe tu nombre."
                            "email" -> "Correo invalido."
                            else -> "La contrasena necesita al menos 4 caracteres."
                        }
                    )
                is ResultadoRegistro.ErrorRed ->
                    _estado.value = _estado.value.copy(cargando = false, error = r.mensaje)
            }
        }
    }
}
