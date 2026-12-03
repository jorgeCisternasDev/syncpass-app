package cl.duoc.syncpass.ui.screens.proyecto

import androidx.lifecycle.ViewModel
import cl.duoc.syncpass.data.repository.EventoRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class ProyectoDetalleViewModel @Inject constructor(
    private val repo: EventoRepository
) : ViewModel() {

    fun proyecto(proyectoId: Long) = repo.proyecto(proyectoId)

    fun eventos(proyectoId: Long) = repo.eventosDeProyecto(proyectoId)
}
