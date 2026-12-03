package cl.duoc.syncpass.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.syncpass.data.repository.EventoRepository
import cl.duoc.syncpass.data.repository.ResultadoAcreditacion
import cl.duoc.syncpass.data.repository.ResultadoSincronizacion
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repo: EventoRepository
) : ViewModel() {

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje.asStateFlow()

    private val _irAEncuesta = MutableStateFlow<Long?>(null)
    val irAEncuesta: StateFlow<Long?> = _irAEncuesta.asStateFlow()

    fun proyectos() = repo.proyectos()

    fun eventosParaAsistente(usuarioId: Long) = repo.eventosParaAsistente(usuarioId)

    fun colaOffline() = repo.colaOffline()

    fun consumirMensaje() {
        _mensaje.value = null
    }

    fun consumirNavegacion() {
        _irAEncuesta.value = null
    }

    /** El asistente escanea el QR del taller para acreditarse y pasar directo a la encuesta. */
    fun acreditarseConQrDelTaller(texto: String, usuarioId: Long) {
        viewModelScope.launch {
            val (eventoId, resultado) = repo.acreditarseConQrDeEvento(texto, usuarioId)
            when (resultado) {
                is ResultadoAcreditacion.Acreditado -> {
                    val detalleUbicacion = if (resultado.validadoPorUbicacion) {
                        "Validada por ubicacion."
                    } else {
                        "Sin ubicacion dentro del radio: queda marcada para revision."
                    }
                    _mensaje.value = "Acreditacion registrada. $detalleUbicacion"
                    _irAEncuesta.value = eventoId
                }
                is ResultadoAcreditacion.YaAcreditado -> {
                    _mensaje.value = "Ya estabas acreditado en este taller."
                    _irAEncuesta.value = eventoId
                }
                ResultadoAcreditacion.QrInvalido ->
                    _mensaje.value = "El codigo no es un QR valido de SyncPass."
                ResultadoAcreditacion.QrDeEventoEnPantallaDeAcreditacion ->
                    _mensaje.value = "Ese QR corresponde a un asistente, no a un taller."
                ResultadoAcreditacion.EventoNoEncontrado ->
                    _mensaje.value = "El taller del QR ya no existe en este dispositivo."
                ResultadoAcreditacion.AsistenteNoEncontrado ->
                    _mensaje.value = "No encontramos tu registro local. Vuelve a iniciar sesion."
                ResultadoAcreditacion.RolNoAutorizado ->
                    _mensaje.value = "Tu rol no puede acreditarse como asistente."
                ResultadoAcreditacion.SinCupo ->
                    _mensaje.value = "El taller alcanzo su cupo maximo."
            }
        }
    }

    fun sincronizar() {
        viewModelScope.launch {
            _mensaje.value = when (val resultado = repo.sincronizar()) {
                is ResultadoSincronizacion.NadaPendiente -> "No hay registros pendientes."
                is ResultadoSincronizacion.Exito -> if (resultado.simulado) {
                    "${resultado.registros} registros enviados (simulado, modo demo)."
                } else {
                    "${resultado.registros} registros sincronizados con el servidor."
                }
                is ResultadoSincronizacion.Error -> resultado.mensaje
            }
        }
    }
}
