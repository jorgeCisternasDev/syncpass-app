package cl.duoc.syncpass.ui.screens.evento

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.syncpass.data.repository.EventoRepository
import cl.duoc.syncpass.data.repository.ResultadoAcreditacion
import cl.duoc.syncpass.data.repository.ResultadoInscripcion
import cl.duoc.syncpass.domain.Rol
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class EventoDetalleViewModel @Inject constructor(
    private val repo: EventoRepository
) : ViewModel() {

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje.asStateFlow()

    fun evento(eventoId: Long) = repo.evento(eventoId)

    fun asistencias(eventoId: Long) = repo.asistencias(eventoId)

    fun metricas(eventoId: Long) = repo.metricas(eventoId)

    fun encuestas(eventoId: Long) = repo.encuestas(eventoId)

    fun consumirMensaje() {
        _mensaje.value = null
    }

    /** El asistente se inscribe antes del dia del taller. */
    fun inscribirse(eventoId: Long, usuarioId: Long) {
        viewModelScope.launch {
            _mensaje.value = when (repo.inscribirse(eventoId, usuarioId)) {
                ResultadoInscripcion.Inscrito ->
                    "Inscripcion registrada. El dia del taller te acreditamos al entrar."
                ResultadoInscripcion.YaInscrito ->
                    "Ya estabas inscrito en este taller."
                ResultadoInscripcion.YaPresente ->
                    "Ya estas acreditado como presente en este taller."
                ResultadoInscripcion.SinCupo ->
                    "El taller alcanzo su cupo maximo."
                ResultadoInscripcion.EventoNoEncontrado ->
                    "El taller ya no existe en el dispositivo."
                ResultadoInscripcion.AsistenteNoEncontrado ->
                    "No encontramos tu registro local. Vuelve a iniciar sesion."
                ResultadoInscripcion.RolNoAutorizado ->
                    "Los coordinadores no se inscriben como asistentes."
            }
        }
    }

    /** Acredita leyendo el QR personal del asistente (monitor o coordinador en la puerta). */
    fun acreditarConQr(texto: String, eventoId: Long, rol: Rol) {
        viewModelScope.launch {
            _mensaje.value = when (val resultado = repo.acreditarDesdeQr(texto, eventoId, rol)) {
                is ResultadoAcreditacion.Acreditado -> if (resultado.validadoPorUbicacion) {
                    "${resultado.nombre} acreditado como presente."
                } else {
                    "${resultado.nombre} acreditado, pero fuera del radio del recinto: queda para revision."
                }
                is ResultadoAcreditacion.YaAcreditado ->
                    "${resultado.nombre} ya estaba acreditado en este taller."
                ResultadoAcreditacion.QrInvalido ->
                    "El codigo leido no es un QR valido de SyncPass."
                ResultadoAcreditacion.QrDeEventoEnPantallaDeAcreditacion ->
                    "Ese es el QR del taller. Para acreditar necesitas el QR del asistente."
                ResultadoAcreditacion.EventoNoEncontrado -> "El taller ya no existe en el dispositivo."
                ResultadoAcreditacion.AsistenteNoEncontrado ->
                    "El QR corresponde a un usuario que no esta en este dispositivo."
                ResultadoAcreditacion.RolNoAutorizado ->
                    "Un coordinador no se acredita como asistente de su propio taller."
                ResultadoAcreditacion.SinCupo -> "El taller alcanzo su cupo maximo."
            }
        }
    }
}
