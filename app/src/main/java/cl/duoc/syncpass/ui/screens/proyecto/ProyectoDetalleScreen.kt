package cl.duoc.syncpass.ui.screens.proyecto

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.duoc.syncpass.data.local.EventoResumen
import cl.duoc.syncpass.domain.Rol
import cl.duoc.syncpass.domain.SesionActiva
import cl.duoc.syncpass.ui.components.BarraTitulo
import cl.duoc.syncpass.ui.components.EstadoVacio
import cl.duoc.syncpass.ui.components.Etiqueta
import cl.duoc.syncpass.ui.components.TarjetaBase
import cl.duoc.syncpass.util.Formato

/**
 * Pantalla 3 — Proyecto y sus talleres (eventos).
 */
@Composable
fun ProyectoDetalleScreen(
    proyectoId: Long,
    sesion: SesionActiva,
    onVolver: () -> Unit,
    onAbrirEvento: (Long) -> Unit,
    onNuevoEvento: () -> Unit,
    onEditarProyecto: () -> Unit,
    onEditarEvento: (Long) -> Unit,
    viewModel: ProyectoDetalleViewModel = hiltViewModel()
) {
    val flujoProyecto = remember(proyectoId) { viewModel.proyecto(proyectoId) }
    val proyecto by flujoProyecto.collectAsStateWithLifecycle(initialValue = null)
    val flujoEventos = remember(proyectoId) { viewModel.eventos(proyectoId) }
    val eventos by flujoEventos.collectAsStateWithLifecycle(initialValue = emptyList<EventoResumen>())

    Scaffold(
        topBar = {
            BarraTitulo(
                titulo = proyecto?.titulo ?: "Proyecto",
                subtitulo = proyecto?.unidadVecinal,
                onVolver = onVolver,
                acciones = {
                    if (sesion.rol == Rol.COORDINADOR) {
                        IconButton(onClick = onEditarProyecto) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Editar proyecto")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (sesion.rol == Rol.COORDINADOR) {
                ExtendedFloatingActionButton(
                    onClick = onNuevoEvento,
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text("Nuevo taller") }
                )
            }
        }
    ) { relleno ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(relleno),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            proyecto?.let { p ->
                item {
                    TarjetaBase {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Etiqueta(
                                    texto = p.estado,
                                    colorFondo = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.padding(4.dp))
                                Etiqueta(
                                    texto = p.areaTematica,
                                    colorFondo = MaterialTheme.colorScheme.secondary,
                                    colorTexto = MaterialTheme.colorScheme.onSecondary
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = p.descripcion,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "${Formato.fecha(p.fechaInicio)} — ${Formato.fecha(p.fechaTermino)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Talleres programados",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            if (eventos.isEmpty()) {
                item {
                    EstadoVacio(
                        titulo = "Sin talleres",
                        mensaje = "Este proyecto aun no tiene actividades agendadas.",
                        icono = Icons.Rounded.Event
                    )
                }
            }

            items(eventos, key = { it.eventoId }) { evento ->
                TarjetaBase(onClick = { onAbrirEvento(evento.eventoId) }) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = evento.nombre,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f)
                            )
                            if (sesion.rol == Rol.COORDINADOR) {
                                IconButton(onClick = { onEditarEvento(evento.eventoId) }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Editar taller")
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${Formato.fechaHora(evento.fechaHora)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = evento.recinto,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Etiqueta(
                                texto = "${evento.inscritos}/${evento.cuposMax} inscritos",
                                colorFondo = MaterialTheme.colorScheme.tertiary
                            )
                            Etiqueta(
                                texto = "${evento.acreditados} presentes",
                                colorFondo = cl.duoc.syncpass.ui.theme.EstadoPresente
                            )
                        }
                    }
                }
            }
        }
    }
}
