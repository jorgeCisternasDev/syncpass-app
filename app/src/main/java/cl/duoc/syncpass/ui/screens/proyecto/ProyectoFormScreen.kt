package cl.duoc.syncpass.ui.screens.proyecto

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.duoc.syncpass.domain.DatosProyecto
import cl.duoc.syncpass.ui.components.BarraTitulo
import cl.duoc.syncpass.ui.components.CampoTexto
import cl.duoc.syncpass.ui.components.DialogoFecha
import cl.duoc.syncpass.ui.components.SelectorFecha
import cl.duoc.syncpass.ui.components.TarjetaBase

/** Mantenedor 1: alta y edicion de proyectos comunitarios. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProyectoFormScreen(
    proyectoId: Long,
    onVolver: () -> Unit,
    onGuardado: () -> Unit,
    onEliminado: () -> Unit,
    viewModel: ProyectoFormViewModel = hiltViewModel()
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    var mostrarInicio by remember { mutableStateOf(false) }
    var mostrarTermino by remember { mutableStateOf(false) }
    var confirmarBorrado by remember { mutableStateOf(false) }

    LaunchedEffect(proyectoId) { viewModel.cargar(proyectoId) }
    LaunchedEffect(estado.guardado) { if (estado.guardado) onGuardado() }
    LaunchedEffect(estado.eliminado) { if (estado.eliminado) onEliminado() }

    if (mostrarInicio) {
        DialogoFecha(
            valor = estado.fechaInicio,
            onAceptar = viewModel::cambiarFechaInicio,
            onCerrar = { mostrarInicio = false }
        )
    }
    if (mostrarTermino) {
        DialogoFecha(
            valor = estado.fechaTermino,
            onAceptar = viewModel::cambiarFechaTermino,
            onCerrar = { mostrarTermino = false }
        )
    }
    if (confirmarBorrado) {
        AlertDialog(
            onDismissRequest = { confirmarBorrado = false },
            title = { Text("Eliminar proyecto") },
            text = {
                Text("Se eliminaran tambien sus talleres, acreditaciones y encuestas. Esta accion no se puede deshacer.")
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmarBorrado = false
                    viewModel.eliminar()
                }) { Text("Eliminar", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmarBorrado = false }) { Text("Cancelar") }
            }
        )
    }

    Scaffold(
        topBar = {
            BarraTitulo(
                titulo = if (estado.esEdicion) "Editar proyecto" else "Nuevo proyecto",
                subtitulo = if (estado.esEdicion) "Mantenedor de proyectos" else "Ficha del proyecto comunitario",
                onVolver = onVolver
            )
        }
    ) { relleno ->
        if (estado.cargando) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(relleno),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) { CircularProgressIndicator() }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(relleno)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (estado.mensaje != null) {
                TarjetaBase {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                        Text(
                            text = estado.mensaje.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = viewModel::consumirMensaje) { Text("OK") }
                    }
                }
            }

            CampoTexto(
                valor = estado.titulo,
                onValorCambia = viewModel::cambiarTitulo,
                etiqueta = "Titulo del proyecto"
            )
            CampoTexto(
                valor = estado.descripcion,
                onValorCambia = viewModel::cambiarDescripcion,
                etiqueta = "Descripcion",
                lineas = 3
            )
            CampoTexto(
                valor = estado.areaTematica,
                onValorCambia = viewModel::cambiarArea,
                etiqueta = "Area tematica (Tecnologia, Salud...)"
            )
            CampoTexto(
                valor = estado.unidadVecinal,
                onValorCambia = viewModel::cambiarUnidad,
                etiqueta = "Unidad vecinal"
            )

            SelectorFecha("Inicio", estado.fechaInicio, onAbrir = { mostrarInicio = true })
            SelectorFecha("Termino", estado.fechaTermino, onAbrir = { mostrarTermino = true })

            Text("Estado", style = MaterialTheme.typography.titleMedium)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DatosProyecto.ESTADOS.forEach { opcion ->
                    FilterChip(
                        selected = estado.estado == opcion,
                        onClick = { viewModel.cambiarEstado(opcion) },
                        label = { Text(opcion) }
                    )
                }
            }

            if (estado.errores.isNotEmpty()) {
                TarjetaBase {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Revisa estos puntos",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        estado.errores.forEach { error ->
                            Text(
                                text = "• $error",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            Button(
                onClick = viewModel::guardar,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) { Text("Guardar proyecto") }

            if (estado.esEdicion) {
                OutlinedButton(
                    onClick = { confirmarBorrado = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null)
                    Text("Eliminar proyecto")
                }
            }
        }
    }
}
