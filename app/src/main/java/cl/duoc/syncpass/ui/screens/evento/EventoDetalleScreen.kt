package cl.duoc.syncpass.ui.screens.evento

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.duoc.syncpass.data.CodigoQr
import cl.duoc.syncpass.data.local.AsistenciaConNombre
import cl.duoc.syncpass.data.local.EncuestaConNombre
import cl.duoc.syncpass.data.local.EstadoAsistencia
import cl.duoc.syncpass.data.local.EventoEntity
import cl.duoc.syncpass.data.local.MetricasEvento
import cl.duoc.syncpass.domain.Rol
import cl.duoc.syncpass.domain.SesionActiva
import cl.duoc.syncpass.ui.components.BarraTitulo
import cl.duoc.syncpass.ui.components.DialogoEntradaManual
import cl.duoc.syncpass.ui.components.DialogoEscaner
import cl.duoc.syncpass.ui.components.DialogoQr
import cl.duoc.syncpass.ui.components.EstadoVacio
import cl.duoc.syncpass.ui.components.Etiqueta
import cl.duoc.syncpass.ui.components.TarjetaBase
import cl.duoc.syncpass.ui.theme.EstadoInscrito
import cl.duoc.syncpass.ui.theme.EstadoPendiente
import cl.duoc.syncpass.ui.theme.EstadoPresente
import cl.duoc.syncpass.ui.theme.EstadoSincronizado
import cl.duoc.syncpass.util.Formato

/**
 * Pantalla 4 — Detalle del taller.
 * Es la misma pantalla para ambos flujos: cambia lo que puede hacer cada rol.
 */
@Composable
fun EventoDetalleScreen(
    eventoId: Long,
    sesion: SesionActiva,
    onVolver: () -> Unit,
    onAbrirEncuesta: (Long) -> Unit,
    onEditarEvento: (Long, Long) -> Unit,
    viewModel: EventoDetalleViewModel = hiltViewModel()
) {
    val evento by remember(eventoId) { viewModel.evento(eventoId) }
        .collectAsStateWithLifecycle(initialValue = null)
    val asistencias by remember(eventoId) { viewModel.asistencias(eventoId) }
        .collectAsStateWithLifecycle(initialValue = emptyList<AsistenciaConNombre>())
    val metricas by remember(eventoId) { viewModel.metricas(eventoId) }
        .collectAsStateWithLifecycle(initialValue = null)
    val encuestas by remember(eventoId) { viewModel.encuestas(eventoId) }
        .collectAsStateWithLifecycle(initialValue = emptyList<EncuestaConNombre>())
    val mensaje by viewModel.mensaje.collectAsStateWithLifecycle()

    var mostrarQr by remember { mutableStateOf(false) }
    var escanear by remember { mutableStateOf(false) }
    var manual by remember { mutableStateOf(false) }

    val esOperador = sesion.rol != Rol.ASISTENTE
    val propia = asistencias.firstOrNull { it.usuarioId == sesion.usuarioId }
    val presente = propia?.estado == EstadoAsistencia.PRESENTE
    val inscrito = propia != null

    Scaffold(
        topBar = {
            BarraTitulo(
                titulo = evento?.nombre ?: "Taller",
                subtitulo = evento?.let { Formato.fechaHora(it.fechaHora) },
                onVolver = onVolver,
                acciones = {
                    if (sesion.rol == Rol.COORDINADOR) {
                        IconButton(
                            enabled = evento != null,
                            onClick = { evento?.let { onEditarEvento(it.proyectoId, eventoId) } }
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Editar taller")
                        }
                    }
                }
            )
        }
    ) { relleno ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(relleno),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (mensaje != null) {
                item {
                    TarjetaBase {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                            Spacer(Modifier.padding(4.dp))
                            Text(
                                text = mensaje.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = viewModel::consumirMensaje) { Text("OK") }
                        }
                    }
                }
            }

            evento?.let { ev ->
                item { ResumenEvento(ev) }
            }

            item {
                if (esOperador) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { mostrarQr = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            Icon(Icons.Rounded.QrCode2, contentDescription = null)
                            Spacer(Modifier.padding(4.dp))
                            Text("Mostrar QR del taller")
                        }
                        Button(
                            onClick = { escanear = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            Icon(Icons.Rounded.QrCodeScanner, contentDescription = null)
                            Spacer(Modifier.padding(4.dp))
                            Text("Acreditar escaneando QR")
                        }
                        TextButton(onClick = { manual = true }) {
                            Text("Ingresar codigo a mano")
                        }
                    }
                } else {
                    CajaAsistente(
                        inscrito = inscrito,
                        presente = presente,
                        onInscribirse = { viewModel.inscribirse(eventoId, sesion.usuarioId) },
                        onAbrirEncuesta = { onAbrirEncuesta(eventoId) }
                    )
                }
            }

            metricas?.let { m ->
                item { PanelMetricas(m) }
            }

            item {
                Text(
                    text = "Inscritos y acreditados (${asistencias.size})",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (asistencias.isEmpty()) {
                item {
                    EstadoVacio(
                        titulo = "Aun no hay personas",
                        mensaje = "Los asistentes pueden inscribirse desde su app o acreditarse con el QR en la entrada.",
                        icono = Icons.Rounded.HowToReg
                    )
                }
            }

            items(asistencias, key = { it.usuarioId }) { asistencia ->
                FilaAsistencia(asistencia)
            }

            if (esOperador && encuestas.isNotEmpty()) {
                item {
                    Text(
                        text = "Encuestas de valoracion (${encuestas.size})",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                items(encuestas, key = { it.encuestaId }) { encuesta ->
                    FilaEncuesta(encuesta)
                }
            }
        }
    }

    if (mostrarQr) {
        DialogoQr(
            titulo = "QR del taller",
            contenido = CodigoQr.deEvento(eventoId),
            descripcion = evento?.nombre,
            onCerrar = { mostrarQr = false }
        )
    }
    if (escanear) {
        DialogoEscaner(
            titulo = "Escanea el QR del asistente",
            onCodigo = { codigo ->
                escanear = false
                viewModel.acreditarConQr(codigo, eventoId, sesion.rol)
            },
            onCerrar = { escanear = false }
        )
    }
    if (manual) {
        DialogoEntradaManual(
            titulo = "Codigo manual",
            ayuda = "Escribe el contenido del QR del asistente (SYNCPASS:ASISTENTE:id).",
            onAceptar = { codigo ->
                manual = false
                viewModel.acreditarConQr(codigo, eventoId, sesion.rol)
            },
            onCerrar = { manual = false }
        )
    }
}

@Composable
private fun ResumenEvento(evento: EventoEntity) {
    TarjetaBase {
        Column {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Etiqueta(
                    texto = "${evento.cuposMax} cupos",
                    colorFondo = MaterialTheme.colorScheme.primary
                )
                Etiqueta(
                    texto = "\u00B1${evento.radioMetros} m",
                    colorFondo = MaterialTheme.colorScheme.tertiary
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = evento.recinto,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = "Referencia: ${evento.latitud ?: "-"}, ${evento.longitud ?: "-"}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CajaAsistente(
    inscrito: Boolean,
    presente: Boolean,
    onInscribirse: () -> Unit,
    onAbrirEncuesta: () -> Unit
) {
    TarjetaBase {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    presente -> Etiqueta(texto = "PRESENTE", colorFondo = EstadoPresente)
                    inscrito -> Etiqueta(texto = "INSCRITO", colorFondo = EstadoInscrito)
                    else -> Etiqueta(texto = "PENDIENTE", colorFondo = EstadoPendiente)
                }
            }
            Text(
                text = when {
                    presente -> "Ya estas acreditado en este taller. Puedes dejar tu valoracion."
                    inscrito -> "Estas inscrito. El dia del taller escanea el QR en la entrada para acreditarte."
                    else -> "Inscribete para reservar tu cupo o escanea el QR del taller el dia del evento."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!presente) {
                Button(
                    onClick = onInscribirse,
                    enabled = !inscrito,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text(if (inscrito) "Ya estas inscrito" else "Inscribirme en el taller")
                }
            }
            Button(
                onClick = onAbrirEncuesta,
                enabled = presente,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Responder encuesta")
            }
        }
    }
}

@Composable
private fun PanelMetricas(metricas: MetricasEvento) {
    TarjetaBase {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Indicadores del taller", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Etiqueta(
                    texto = "${metricas.inscritos} inscritos",
                    colorFondo = MaterialTheme.colorScheme.tertiary
                )
                Etiqueta(
                    texto = "${metricas.acreditados} presentes",
                    colorFondo = MaterialTheme.colorScheme.primary
                )
                Etiqueta(
                    texto = "${metricas.respuestas} encuestas",
                    colorFondo = EstadoSincronizado
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Etiqueta(
                    texto = "Participacion ${Formato.porcentaje(metricas.completitudEncuestas)}",
                    colorFondo = EstadoPresente
                )
                Etiqueta(
                    texto = "Satisfaccion ${Formato.promedio(metricas.promedioSatisfaccion)}",
                    colorFondo = MaterialTheme.colorScheme.secondary,
                    colorTexto = MaterialTheme.colorScheme.onSecondary
                )
                if (metricas.pendientes > 0) {
                    Etiqueta(
                        texto = "${metricas.pendientes} por sincronizar",
                        colorFondo = EstadoPendiente
                    )
                }
            }
        }
    }
}

@Composable
private fun FilaAsistencia(asistencia: AsistenciaConNombre) {
    TarjetaBase {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(asistencia.nombre, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${asistencia.identificadorSintetico} · ${asistencia.tipoParticipante}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (asistencia.estado == EstadoAsistencia.PRESENTE) {
                        "Marcado ${Formato.hora(asistencia.timestamp)}"
                    } else {
                        "Inscrito ${Formato.fecha(asistencia.timestamp)}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                if (asistencia.estado == EstadoAsistencia.PRESENTE) {
                    Etiqueta(
                        texto = if (asistencia.validado) "VALIDADO" else "A REVISAR",
                        colorFondo = if (asistencia.validado) EstadoPresente else EstadoPendiente
                    )
                } else {
                    Etiqueta(texto = "INSCRITO", colorFondo = EstadoInscrito)
                }
                Spacer(Modifier.height(4.dp))
                Etiqueta(
                    texto = if (asistencia.sincronizado) "Sincronizado" else "Local",
                    colorFondo = if (asistencia.sincronizado) EstadoSincronizado
                    else MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}

@Composable
private fun FilaEncuesta(encuesta: EncuestaConNombre) {
    TarjetaBase {
        Column {
            Text(encuesta.nombre, style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Satisfaccion ${encuesta.satisfaccion}/5 · Utilidad ${encuesta.utilidad}/5",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!encuesta.comentario.isNullOrBlank()) {
                Text(
                    text = "\u201C${encuesta.comentario}\u201D",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }
}
