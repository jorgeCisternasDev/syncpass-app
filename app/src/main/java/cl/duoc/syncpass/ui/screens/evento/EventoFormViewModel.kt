package cl.duoc.syncpass.ui.screens.evento

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.syncpass.data.repository.EventoRepository
import cl.duoc.syncpass.data.repository.ResultadoGuardado
import cl.duoc.syncpass.domain.DatosEvento
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

data class EventoFormUiState(
    val cargando: Boolean = true,
    val eventoId: Long = 0L,
    val proyectoId: Long = 0L,
    val nombre: String = "",
    val fechaHora: Long = manana10(),
    val cuposMax: String = "30",
    val recinto: String = "",
    val latitud: String = "",
    val longitud: String = "",
    val radioMetros: String = "150",
    val errores: List<String> = emptyList(),
    val mensaje: String? = null,
    val guardado: Boolean = false,
    val eliminado: Boolean = false
) {
    val esEdicion: Boolean get() = eventoId > 0L

    fun aDatos() = DatosEvento(
        proyectoId = proyectoId,
        nombre = nombre,
        fechaHora = fechaHora,
        cuposMax = cuposMax,
        recinto = recinto,
        latitud = latitud,
        longitud = longitud,
        radioMetros = radioMetros
    )

    companion object {
        fun manana10(): Long = LocalDate.now()
            .plusDays(1)
            .atTime(10, 0)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
    }
}

/** Formulario de taller: crea y edita la actividad (mantenedor 2). */
@HiltViewModel
class EventoFormViewModel @Inject constructor(
    private val repo: EventoRepository
) : ViewModel() {

    private val _estado = MutableStateFlow(EventoFormUiState())
    val estado: StateFlow<EventoFormUiState> = _estado.asStateFlow()

    private var cargado = false

    fun cargar(proyectoId: Long, eventoId: Long) {
        if (cargado) return
        cargado = true

        if (eventoId <= 0L) {
            _estado.update { it.copy(cargando = false, proyectoId = proyectoId) }
            return
        }
        viewModelScope.launch {
            val evento = repo.eventoDirecto(eventoId)
            _estado.update {
                if (evento == null) {
                    it.copy(cargando = false, mensaje = "El taller ya no existe.")
                } else {
                    it.copy(
                        cargando = false,
                        eventoId = evento.eventoId,
                        proyectoId = evento.proyectoId,
                        nombre = evento.nombre,
                        fechaHora = evento.fechaHora,
                        cuposMax = evento.cuposMax.toString(),
                        recinto = evento.recinto,
                        latitud = evento.latitud?.toString().orEmpty(),
                        longitud = evento.longitud?.toString().orEmpty(),
                        radioMetros = evento.radioMetros.toString()
                    )
                }
            }
        }
    }

    fun cambiarNombre(valor: String) = _estado.update { it.copy(nombre = valor, errores = emptyList()) }

    fun cambiarFechaHora(valor: Long) = _estado.update { it.copy(fechaHora = valor, errores = emptyList()) }

    fun cambiarCupos(valor: String) = _estado.update { it.copy(cuposMax = valor, errores = emptyList()) }

    fun cambiarRecinto(valor: String) = _estado.update { it.copy(recinto = valor, errores = emptyList()) }

    fun cambiarLatitud(valor: String) = _estado.update { it.copy(latitud = valor, errores = emptyList()) }

    fun cambiarLongitud(valor: String) = _estado.update { it.copy(longitud = valor, errores = emptyList()) }

    fun cambiarRadio(valor: String) = _estado.update { it.copy(radioMetros = valor, errores = emptyList()) }

    fun consumirMensaje() = _estado.update { it.copy(mensaje = null) }

    fun guardar() {
        val actual = _estado.value
        viewModelScope.launch {
            when (val resultado = repo.guardarEvento(actual.aDatos(), actual.eventoId)) {
                is ResultadoGuardado.Ok -> _estado.update { it.copy(guardado = true) }
                is ResultadoGuardado.Invalido -> _estado.update { it.copy(errores = resultado.errores) }
                ResultadoGuardado.NoEncontrado ->
                    _estado.update { it.copy(mensaje = "El taller ya no existe en el dispositivo.") }
            }
        }
    }

    fun eliminar() {
        val actual = _estado.value
        if (!actual.esEdicion) return
        viewModelScope.launch {
            if (repo.borrarEvento(actual.eventoId)) {
                _estado.update { it.copy(eliminado = true) }
            } else {
                _estado.update { it.copy(mensaje = "No se pudo eliminar el taller.") }
            }
        }
    }
}
