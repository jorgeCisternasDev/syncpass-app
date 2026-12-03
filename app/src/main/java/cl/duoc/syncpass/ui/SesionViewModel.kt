package cl.duoc.syncpass.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.syncpass.data.repository.AuthRepository
import cl.duoc.syncpass.domain.SesionActiva
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface EstadoSesion {
    data object Cargando : EstadoSesion
    data object SinSesion : EstadoSesion
    data class ConSesion(val sesion: SesionActiva) : EstadoSesion
}

/**
 * Decide que grafo mostrar. Al vivir en el nivel raiz, el login desaparece del
 * back stack en cuanto hay sesion y reaparece solo al cerrarla.
 */
@HiltViewModel
class SesionViewModel @Inject constructor(
    private val auth: AuthRepository
) : ViewModel() {

    private val _estado = MutableStateFlow<EstadoSesion>(EstadoSesion.Cargando)
    val estado: StateFlow<EstadoSesion> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            auth.prepararDatosIniciales()
            auth.sesionActual.collect { sesion ->
                _estado.value = if (sesion == null) EstadoSesion.SinSesion else EstadoSesion.ConSesion(sesion)
            }
        }
    }

    fun cerrarSesion() {
        viewModelScope.launch { auth.cerrarSesion() }
    }
}
