package cl.duoc.syncpass.ui.screens.proyecto

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.syncpass.data.repository.EventoRepository
import cl.duoc.syncpass.data.repository.ResultadoGuardado
import cl.duoc.syncpass.domain.DatosProyecto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

data class ProyectoFormUiState(
    val cargando: Boolean = true,
    val proyectoId: Long = 0L,
    val titulo: String = "",
    val descripcion: String = "",
    val areaTematica: String = "",
    val unidadVecinal: String = "",
    val fechaInicio: Long = medianoche(0),
    val fechaTermino: Long = medianoche(30),
    val estado: String = DatosProyecto.ESTADO_PLANIFICADO,
    val errores: List<String> = emptyList(),
    val mensaje: String? = null,
    val guardado: Boolean = false,
    val eliminado: Boolean = false
) {
    val esEdicion: Boolean get() = proyectoId > 0L

    fun aDatos() = DatosProyecto(
        titulo = titulo,
        descripcion = descripcion,
        areaTematica = areaTematica,
        unidadVecinal = unidadVecinal,
        fechaInicio = fechaInicio,
        fechaTermino = fechaTermino,
        estado = estado
    )

    companion object {
        fun medianoche(diasDesdeHoy: Long): Long = LocalDate.now()
            .plusDays(diasDesdeHoy)
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
    }
}

/** Formulario de proyecto: crea y edita la ficha (mantenedor 1). */
@HiltViewModel
class ProyectoFormViewModel @Inject constructor(
    private val repo: EventoRepository
) : ViewModel() {

    private val _estado = MutableStateFlow(ProyectoFormUiState())
    val estado: StateFlow<ProyectoFormUiState> = _estado.asStateFlow()

    private var cargado = false

    fun cargar(proyectoId: Long) {
        if (cargado) return
        cargado = true
        if (proyectoId <= 0L) {
            _estado.update { it.copy(cargando = false) }
            return
        }
        viewModelScope.launch {
            val proyecto = repo.proyectoDirecto(proyectoId)
            _estado.update {
                if (proyecto == null) {
                    it.copy(cargando = false, mensaje = "El proyecto ya no existe.")
                } else {
                    it.copy(
                        cargando = false,
                        proyectoId = proyecto.proyectoId,
                        titulo = proyecto.titulo,
                        descripcion = proyecto.descripcion,
                        areaTematica = proyecto.areaTematica,
                        unidadVecinal = proyecto.unidadVecinal,
                        fechaInicio = proyecto.fechaInicio,
                        fechaTermino = proyecto.fechaTermino,
                        estado = proyecto.estado
                    )
                }
            }
        }
    }

    fun cambiarTitulo(valor: String) = _estado.update { it.copy(titulo = valor, errores = emptyList()) }

    fun cambiarDescripcion(valor: String) = _estado.update { it.copy(descripcion = valor, errores = emptyList()) }

    fun cambiarArea(valor: String) = _estado.update { it.copy(areaTematica = valor, errores = emptyList()) }

    fun cambiarUnidad(valor: String) = _estado.update { it.copy(unidadVecinal = valor, errores = emptyList()) }

    fun cambiarFechaInicio(valor: Long) = _estado.update { it.copy(fechaInicio = valor, errores = emptyList()) }

    fun cambiarFechaTermino(valor: Long) = _estado.update { it.copy(fechaTermino = valor, errores = emptyList()) }

    fun cambiarEstado(valor: String) = _estado.update { it.copy(estado = valor, errores = emptyList()) }

    fun consumirMensaje() = _estado.update { it.copy(mensaje = null) }

    fun guardar() {
        val actual = _estado.value
        viewModelScope.launch {
            when (val resultado = repo.guardarProyecto(actual.aDatos(), actual.proyectoId)) {
                is ResultadoGuardado.Ok -> _estado.update { it.copy(guardado = true) }
                is ResultadoGuardado.Invalido -> _estado.update { it.copy(errores = resultado.errores) }
                ResultadoGuardado.NoEncontrado ->
                    _estado.update { it.copy(mensaje = "El proyecto ya no existe en el dispositivo.") }
            }
        }
    }

    fun eliminar() {
        val actual = _estado.value
        if (!actual.esEdicion) return
        viewModelScope.launch {
            if (repo.borrarProyecto(actual.proyectoId)) {
                _estado.update { it.copy(eliminado = true) }
            } else {
                _estado.update { it.copy(mensaje = "No se pudo eliminar el proyecto.") }
            }
        }
    }
}
