package cl.duoc.syncpass.ui.screens.evento

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.duoc.syncpass.ui.components.BarraTitulo
import cl.duoc.syncpass.ui.components.CampoTexto
import cl.duoc.syncpass.ui.components.DialogoFecha
import cl.duoc.syncpass.ui.components.DialogoHora
import cl.duoc.syncpass.ui.components.SelectorFecha
import cl.duoc.syncpass.ui.components.SelectorHora
import cl.duoc.syncpass.ui.components.TarjetaBase
import cl.duoc.syncpass.util.Formato

/** Mantenedor 2: alta y edicion de talleres (eventos) de un proyecto. */
@Composable
fun EventoFormScreen(
    proyectoId: Long,
    eventoId: Long,
    onVolver: () -> Unit,
    onGuardado: () -> Unit,
    onEliminado: () -> Unit,
    viewModel: EventoFormViewModel = hiltViewModel()
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    var mostrarFecha by remember { mutableStateOf(false) }
    var mostrarHora by remember { mutableStateOf(false) }
    var confirmarBorrado by remember { mutableStateOf(false) }

    LaunchedEffect(proyectoId, eventoId) { viewModel.cargar(proyectoId, eventoId) }
    LaunchedEffect(estado.guardado) { if (estado.guardado) onGuardado() }
    LaunchedEffect(estado.eliminado) { if (estado.eliminado) onEliminado() }

    if (mostrarFecha) {
        DialogoFecha(
            valor = estado.fechaHora,
            onAceptar = { fecha ->
                viewModel.cambiarFechaHora(
                    Formato.conHora(fecha, Formato.horaDe(estado.fechaHora), Formato.minutoDe(estado.fechaHora))
                )
            },
            onCerrar = { mostrarFecha = false }
        )
    }
    if (mostrarHora) {
        DialogoHora(
            valor = estado.fechaHora,
            onAceptar = { hora, minuto ->
                viewModel.cambiarFechaHora(Formato.conHora(estado.fechaHora, hora, minuto))
            },
            onCerrar = { mostrarHora = false }
        )
    }
    if (confirmarBorrado) {
        AlertDialog(
            onDismissRequest = { confirmarBorrado = false },
            title = { Text("Eliminar taller") },
            text = { Text("Se eliminaran sus acreditaciones y encuestas. Esta accion no se puede deshacer.") },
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
                titulo = if (estado.esEdicion) "Editar taller" else "Nuevo taller",
                subtitulo = "Mantenedor de talleres",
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
                valor = estado.nombre,
                onValorCambia = viewModel::cambiarNombre,
                etiqueta = "Nombre del taller"
            )

            SelectorFecha("Fecha", estado.fechaHora, onAbrir = { mostrarFecha = true })
            SelectorHora(estado.fechaHora, onAbrir = { mostrarHora = true })

            CampoTexto(
                valor = estado.cuposMax,
                onValorCambia = viewModel::cambiarCupos,
                etiqueta = "Cupos maximos",
                tipoTeclado = KeyboardType.Number
            )
            CampoTexto(
                valor = estado.recinto,
                onValorCambia = viewModel::cambiarRecinto,
                etiqueta = "Recinto o direccion"
            )

            Text("Ubicacion referencial (opcional)", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CampoTexto(
                    valor = estado.latitud,
                    onValorCambia = viewModel::cambiarLatitud,
                    etiqueta = "Latitud",
                    tipoTeclado = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f)
                )
                CampoTexto(
                    valor = estado.longitud,
                    onValorCambia = viewModel::cambiarLongitud,
                    etiqueta = "Longitud",
                    tipoTeclado = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f)
                )
            }
            CampoTexto(
                valor = estado.radioMetros,
                onValorCambia = viewModel::cambiarRadio,
                etiqueta = "Radio de validacion (metros)",
                tipoTeclado = KeyboardType.Number
            )
            Text(
                text = "Sin coordenadas el taller se registra igual; la acreditacion queda como " +
                    "\"a revisar\" en vez de validada.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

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
            ) { Text("Guardar taller") }

            if (estado.esEdicion) {
                OutlinedButton(
                    onClick = { confirmarBorrado = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null)
                    Text("Eliminar taller")
                }
            }
        }
    }
}
