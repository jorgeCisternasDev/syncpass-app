package cl.duoc.syncpass.ui.screens.home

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import cl.duoc.syncpass.data.local.EventoParaAsistente
import cl.duoc.syncpass.data.local.ProyectoResumen
import cl.duoc.syncpass.domain.Rol
import cl.duoc.syncpass.domain.SesionActiva
import cl.duoc.syncpass.ui.components.BarraInferior
import cl.duoc.syncpass.ui.components.BarraTitulo
import cl.duoc.syncpass.ui.components.DialogoEntradaManual
import cl.duoc.syncpass.ui.components.DialogoEscaner
import cl.duoc.syncpass.ui.components.DialogoQr
import cl.duoc.syncpass.ui.components.EstadoVacio
import cl.duoc.syncpass.ui.components.Etiqueta
import cl.duoc.syncpass.ui.components.TarjetaBase
import cl.duoc.syncpass.data.CodigoQr
import cl.duoc.syncpass.util.Formato

/**
 * Pantalla 2 — Home por rol.
 *  - Coordinador: proyectos comunitarios y sus talleres.
 *  - Monitor: los mismos proyectos, con acceso directo a acreditar en puerta.
 *  - Asistente: sus talleres y el escaneo del QR del evento.
 */
@Composable
fun HomeScreen(
    sesion: SesionActiva,
    onAbrirProyecto: (Long) -> Unit,
    onAbrirEvento: (Long) -> Unit,
    onAbrirEncuesta: (Long) -> Unit,
    onAbrirPerfil: () -> Unit,
    onNuevoProyecto: () -> Unit,
    onCrearCuenta: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val mensaje by viewModel.mensaje.collectAsStateWithLifecycle()
    val irAEncuesta by viewModel.irAEncuesta.collectAsStateWithLifecycle()
    val cola by remember { viewModel.colaOffline() }
        .collectAsStateWithLifecycle(initialValue = null)

    var dialogoQrPropio by remember { mutableStateOf(false) }
    var dialogoEscaner by remember { mutableStateOf(false) }
    var dialogoManual by remember { mutableStateOf(false) }

    LaunchedEffect(irAEncuesta) {
        irAEncuesta?.let {
            viewModel.consumirNavegacion()
            onAbrirEncuesta(it)
        }
    }

    val esOperador = sesion.rol != Rol.ASISTENTE

    Scaffold(
        topBar = {
            BarraTitulo(
                titulo = "Hola, ${sesion.nombre.substringBefore(" (")}",
                subtitulo = Rol.etiqueta(sesion.rol)
            )
        },
        bottomBar = {
            BarraInferior(
                rutaActual = "home",
                onInicio = {},
                onPerfil = onAbrirPerfil
            )
        },
        floatingActionButton = {
            if (sesion.rol == Rol.COORDINADOR) {
                ExtendedFloatingActionButton(
                    onClick = onNuevoProyecto,
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text("Nuevo proyecto") }
                )
            }
        }
    ) { relleno ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(relleno)
        ) {
            if (mensaje != null) {
                AvisoMensaje(texto = mensaje.orEmpty(), onCerrar = viewModel::consumirMensaje)
            }
            if (cola != null && cola!!.total > 0) {
                AvisoCola(
                    pendientes = cola!!.total,
                    onSincronizar = viewModel::sincronizar
                )
            }

            if (esOperador) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    OutlinedButton(
                        onClick = onCrearCuenta,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Groups, contentDescription = null)
                        Spacer(Modifier.padding(4.dp))
                        Text("Crear cuenta de asistente")
                    }
                }
                val flujo = remember { viewModel.proyectos() }
                val proyectos by flujo.collectAsStateWithLifecycle(initialValue = emptyList<ProyectoResumen>())
                ListaProyectos(
                    proyectos = proyectos,
                    onAbrirProyecto = onAbrirProyecto
                )
            } else {
                val flujo = remember(sesion.usuarioId) {
                    viewModel.eventosParaAsistente(sesion.usuarioId)
                }
                val eventos by flujo.collectAsStateWithLifecycle(initialValue = emptyList<EventoParaAsistente>())

                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { dialogoEscaner = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.QrCodeScanner, contentDescription = null)
                            Spacer(Modifier.padding(4.dp))
                            Text("Escanear QR")
                        }
                        OutlinedButton(
                            onClick = { dialogoQrPropio = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.QrCode2, contentDescription = null)
                            Spacer(Modifier.padding(4.dp))
                            Text("Mi QR")
                        }
                    }
                    TextButton(onClick = { dialogoManual = true }) {
                        Text("Ingresar codigo a mano")
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (eventos.isEmpty()) {
                        item {
                            EstadoVacio(
                                titulo = "Aun no hay talleres",
                                mensaje = "Cuando el equipo publique una actividad aparecera aqui.",
                                icono = Icons.Rounded.Event
                            )
                        }
                    }
                    items(eventos, key = { it.eventoId }) { evento ->
                        TarjetaTaller(
                            evento = evento,
                            onClick = { onAbrirEvento(evento.eventoId) }
                        )
                    }
                }
            }
        }
    }

    if (dialogoEscaner) {
        DialogoEscaner(
            titulo = "Escanea el QR del taller",
            onCodigo = { codigo ->
                dialogoEscaner = false
                viewModel.acreditarseConQrDelTaller(codigo, sesion.usuarioId)
            },
            onCerrar = { dialogoEscaner = false }
        )
    }
    if (dialogoManual) {
        DialogoEntradaManual(
            titulo = "Codigo manual",
            ayuda = "Escribe el contenido del QR del taller (SYNCPASS:EVENTO:id).",
            onAceptar = { codigo ->
                dialogoManual = false
                viewModel.acreditarseConQrDelTaller(codigo, sesion.usuarioId)
            },
            onCerrar = { dialogoManual = false }
        )
    }
    if (dialogoQrPropio) {
        DialogoQr(
            titulo = "Mi credencial",
            contenido = CodigoQr.deAsistente(sesion.usuarioId),
            descripcion = "${sesion.nombre} · ${sesion.identificadorSintetico}",
            onCerrar = { dialogoQrPropio = false }
        )
    }
}

@Composable
private fun ListaProyectos(
    proyectos: List<ProyectoResumen>,
    onAbrirProyecto: (Long) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (proyectos.isEmpty()) {
            item {
                EstadoVacio(
                    titulo = "Sin proyectos",
                    mensaje = "Todavia no hay proyectos comunitarios cargados.",
                    icono = Icons.Rounded.Groups
                )
            }
        }
        items(proyectos, key = { it.proyectoId }) { proyecto ->
            TarjetaBase(onClick = { onAbrirProyecto(proyecto.proyectoId) }) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = proyecto.titulo,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Etiqueta(
                            texto = proyecto.estado,
                            colorFondo = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = proyecto.descripcion,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Etiqueta(
                            texto = proyecto.areaTematica,
                            colorFondo = MaterialTheme.colorScheme.secondary,
                            colorTexto = MaterialTheme.colorScheme.onSecondary
                        )
                        Text(
                            text = "${proyecto.totalEventos} talleres",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = proyecto.unidadVecinal,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun TarjetaTaller(
    evento: EventoParaAsistente,
    onClick: () -> Unit
) {
    TarjetaBase(onClick = onClick) {
        Column {
            Text(text = evento.nombre, style = MaterialTheme.typography.titleMedium)
            Text(
                text = evento.proyectoTitulo,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "${Formato.fechaHora(evento.fechaHora)} · ${evento.recinto}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    evento.presente -> Etiqueta(
                        texto = "PRESENTE",
                        colorFondo = cl.duoc.syncpass.ui.theme.EstadoPresente
                    )
                    evento.inscrito -> Etiqueta(
                        texto = "INSCRITO",
                        colorFondo = cl.duoc.syncpass.ui.theme.EstadoInscrito
                    )
                    else -> Etiqueta(
                        texto = "PENDIENTE",
                        colorFondo = cl.duoc.syncpass.ui.theme.EstadoPendiente
                    )
                }
                if (evento.encuestaRespondida) {
                    Etiqueta(
                        texto = "Encuesta enviada",
                        colorFondo = cl.duoc.syncpass.ui.theme.EstadoSincronizado
                    )
                }
            }
        }
    }
}

@Composable
private fun AvisoMensaje(texto: String, onCerrar: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null)
            Spacer(Modifier.padding(4.dp))
            Text(
                text = texto,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onCerrar) { Text("OK") }
        }
    }
}

@Composable
private fun AvisoCola(pendientes: Int, onSincronizar: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.CloudOff, contentDescription = null)
            Spacer(Modifier.padding(4.dp))
            Text(
                text = "$pendientes registros sin subir",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onSincronizar) { Text("Sincronizar") }
        }
    }
}
