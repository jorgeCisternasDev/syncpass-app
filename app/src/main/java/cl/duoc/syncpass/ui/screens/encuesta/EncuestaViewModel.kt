package cl.duoc.syncpass.ui.screens.encuesta

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.syncpass.data.repository.EventoRepository
import cl.duoc.syncpass.data.repository.ResultadoEncuesta
import cl.duoc.syncpass.sync.SyncWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EstadoEncuesta(
    val satisfaccion: Int = 5,
    val utilidad: Int = 5,
    val comentario: String = "",
    val guardando: Boolean = false,
    val error: String? = null,
    val guardada: Boolean = false
)

@HiltViewModel
class EncuestaViewModel @Inject constructor(
    @ApplicationContext private val contexto: Context,
    private val repo: EventoRepository
) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoEncuesta())
    val estado: StateFlow<EstadoEncuesta> = _estado.asStateFlow()

    fun cambiarSatisfaccion(valor: Int) {
        _estado.value = _estado.value.copy(satisfaccion = valor, error = null)
    }

    fun cambiarUtilidad(valor: Int) {
        _estado.value = _estado.value.copy(utilidad = valor, error = null)
    }

    fun cambiarComentario(valor: String) {
        _estado.value = _estado.value.copy(comentario = valor, error = null)
    }

    fun guardar(eventoId: Long, usuarioId: Long) {
        val actual = _estado.value
        if (actual.guardando) return
        _estado.value = actual.copy(guardando = true, error = null)
        viewModelScope.launch {
            when (
                repo.guardarEncuesta(
                    eventoId = eventoId,
                    usuarioId = usuarioId,
                    satisfaccion = actual.satisfaccion,
                    utilidad = actual.utilidad,
                    comentario = actual.comentario
                )
            ) {
                ResultadoEncuesta.Guardada -> {
                    _estado.value = _estado.value.copy(guardando = false, guardada = true)
                    // La encuesta queda en la cola local; el worker la sube al recuperar red.
                    SyncWorker.programar(contexto)
                }
                ResultadoEncuesta.NoAcreditado ->
                    _estado.value = _estado.value.copy(
                        guardando = false,
                        error = "Primero debes estar acreditado en el taller."
                    )
                ResultadoEncuesta.DatosInvalidos ->
                    _estado.value = _estado.value.copy(
                        guardando = false,
                        error = "Las valoraciones deben estar entre 1 y 5."
                    )
            }
        }
    }
}
