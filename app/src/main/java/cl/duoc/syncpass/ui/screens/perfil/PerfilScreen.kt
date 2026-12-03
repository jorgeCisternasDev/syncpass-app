package cl.duoc.syncpass.ui.screens.perfil

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.duoc.syncpass.data.CodigoQr
import cl.duoc.syncpass.data.local.EstadoCola
import cl.duoc.syncpass.domain.Rol
import cl.duoc.syncpass.domain.SesionActiva
import cl.duoc.syncpass.ui.components.BarraTitulo
import cl.duoc.syncpass.ui.components.DialogoQr
import cl.duoc.syncpass.ui.components.Etiqueta
import cl.duoc.syncpass.ui.components.TarjetaBase

/**
 * Pantalla 6 — Perfil, credencial QR y estado de la cola offline.
 */
@Composable
fun PerfilScreen(
    sesion: SesionActiva,
    onVolver: () -> Unit,
    onCerrarSesion: () -> Unit,
    viewModel: PerfilViewModel = hiltViewModel()
) {
    val messaje by viewModel.mensaje.collectAsStateWithLifecycle()
    val cola by remember { viewModel.colaOffline() }
        .collectAsStateWithLifecycle(initialValue = null)
    var mostrarQr by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { BarraTitulo(titulo = "Mi perfil", onVolver = onVolver) }
    ) { relleno ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(relleno)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.height(88.dp).fillMaxWidth(0.32f)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = sesion.nombre.take(1),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Text(sesion.nombre, style = MaterialTheme.typography.headlineSmall)
            Text(
                text = sesion.email,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Etiqueta(
                texto = Rol.etiqueta(sesion.rol),
                colorFondo = MaterialTheme.colorScheme.primary
            )

            TarjetaBase {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Datos de la cuenta", style = MaterialTheme.typography.titleMedium)
                    Dato("Identificador sintetico", sesion.identificadorSintetico)
                    Dato("Tipo de participante", sesion.tipoParticipante)
                    Dato("Roles asignados", sesion.roles.joinToString(", "))
                }
            }

            TarjetaBase {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Cola offline", style = MaterialTheme.typography.titleMedium)
                    val estado: EstadoCola? = cola
                    Text(
                        text = if (estado == null || estado.total == 0) {
                            "Todo sincronizado."
                        } else {
                            "${estado.asistenciasPendientes} asistencias y " +
                                "${estado.encuestasPendientes} encuestas esperando red."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = viewModel::sincronizar,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Icon(Icons.Rounded.Sync, contentDescription = null)
                        Spacer(Modifier.padding(4.dp))
                        Text("Sincronizar ahora")
                    }
                    if (messaje != null) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = messaje.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = { mostrarQr = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(Icons.Rounded.QrCode2, contentDescription = null)
                Spacer(Modifier.padding(4.dp))
                Text("Mostrar mi QR personal")
            }

            Button(
                onClick = onCerrarSesion,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(Icons.Rounded.Logout, contentDescription = null)
                Spacer(Modifier.padding(4.dp))
                Text("Cerrar sesion")
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (mostrarQr) {
        DialogoQr(
            titulo = "Credencial SyncPass",
            contenido = CodigoQr.deAsistente(sesion.usuarioId),
            descripcion = "${sesion.nombre} · ${sesion.identificadorSintetico}",
            onCerrar = { mostrarQr = false }
        )
    }
}

@Composable
private fun Dato(etiqueta: String, valor: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = valor,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.End
        )
    }
}
