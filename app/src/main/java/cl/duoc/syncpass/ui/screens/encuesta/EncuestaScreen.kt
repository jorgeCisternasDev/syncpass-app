package cl.duoc.syncpass.ui.screens.encuesta

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.duoc.syncpass.domain.SesionActiva
import cl.duoc.syncpass.ui.components.BarraTitulo
import cl.duoc.syncpass.ui.components.CampoTexto
import cl.duoc.syncpass.ui.components.SelectorEstrellas
import cl.duoc.syncpass.ui.components.TarjetaBase

/**
 * Pantalla 5 — Encuesta de valoracion (1 a 5 + comentario).
 * Se responde en terreno, apenas termina la actividad: es el punto que el caso
 * mide (subir la tasa de respuesta sobre el 65%).
 */
@Composable
fun EncuestaScreen(
    eventoId: Long,
    sesion: SesionActiva,
    onVolver: () -> Unit,
    viewModel: EncuestaViewModel = hiltViewModel()
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    LaunchedEffect(estado.guardada) {
        if (estado.guardada) onVolver()
    }

    Scaffold(
        topBar = {
            BarraTitulo(
                titulo = "Valora el taller",
                subtitulo = "Se guarda en el dispositivo al instante",
                onVolver = onVolver
            )
        }
    ) { relleno ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(relleno)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            TarjetaBase {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        text = "Tu opinion se envia cuando el equipo recupere senal.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SelectorEstrellas(
                        valor = estado.satisfaccion,
                        onCambia = viewModel::cambiarSatisfaccion,
                        etiqueta = "Satisfaccion general"
                    )
                    SelectorEstrellas(
                        valor = estado.utilidad,
                        onCambia = viewModel::cambiarUtilidad,
                        etiqueta = "Utilidad del taller"
                    )
                    CampoTexto(
                        valor = estado.comentario,
                        onValorCambia = viewModel::cambiarComentario,
                        etiqueta = "Comentario (opcional)",
                        lineas = 3
                    )
                }
            }

            if (estado.error != null) {
                Text(
                    text = estado.error.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = { viewModel.guardar(eventoId, sesion.usuarioId) },
                enabled = !estado.guardando,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(if (estado.guardando) "Guardando..." else "Guardar valoracion")
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
