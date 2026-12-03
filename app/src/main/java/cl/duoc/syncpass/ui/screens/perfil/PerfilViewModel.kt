package cl.duoc.syncpass.ui.screens.perfil

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.syncpass.data.repository.EventoRepository
import cl.duoc.syncpass.data.repository.ResultadoSincronizacion
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PerfilViewModel @Inject constructor(
    private val repo: EventoRepository
) : ViewModel() {

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje.asStateFlow()

    fun colaOffline() = repo.colaOffline()

    fun consumirMensaje() {
        _mensaje.value = null
    }

    fun sincronizar() {
        viewModelScope.launch {
            _mensaje.value = when (val resultado = repo.sincronizar()) {
                is ResultadoSincronizacion.NadaPendiente -> "No hay registros pendientes."
                is ResultadoSincronizacion.Exito -> if (resultado.simulado) {
                    "${resultado.registros} registros enviados (simulado, modo demo)."
                } else {
                    "${resultado.registros} registros sincronizados."
                }
                is ResultadoSincronizacion.Error -> resultado.mensaje
            }
        }
    }
}
