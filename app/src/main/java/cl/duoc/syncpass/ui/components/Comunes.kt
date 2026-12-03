package cl.duoc.syncpass.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import cl.duoc.syncpass.util.Formato

/**
 * Componentes reutilizables de SyncPass. Las pantallas no repiten estructura:
 * toda tarjeta, etiqueta de estado y campo de texto sale de aqui.
 */

@Composable
fun BarraTitulo(
    titulo: String,
    modifier: Modifier = Modifier,
    subtitulo: String? = null,
    onVolver: (() -> Unit)? = null,
    acciones: @Composable () -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onVolver != null) {
                IconButton(onClick = onVolver, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowBack,
                        contentDescription = "Volver",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(Modifier.width(4.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitulo != null) {
                    Text(
                        text = subtitulo,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            acciones()
        }
    }
}

@Composable
fun Etiqueta(
    texto: String,
    colorFondo: Color,
    modifier: Modifier = Modifier,
    colorTexto: Color = Color.White
) {
    Box(
        modifier = modifier
            .background(colorFondo, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = texto,
            style = MaterialTheme.typography.labelMedium,
            color = colorTexto,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun TarjetaBase(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contenido: @Composable () -> Unit
) {
    val colores = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    )
    if (onClick == null) {
        Card(modifier = modifier.fillMaxWidth(), colors = colores) {
            Box(Modifier.padding(16.dp)) { contenido() }
        }
    } else {
        Card(onClick = onClick, modifier = modifier.fillMaxWidth(), colors = colores) {
            Box(Modifier.padding(16.dp)) { contenido() }
        }
    }
}

@Composable
fun EstadoVacio(
    titulo: String,
    mensaje: String,
    modifier: Modifier = Modifier,
    textoAccion: String? = null,
    onAccion: (() -> Unit)? = null,
    icono: ImageVector? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (icono != null) {
            Icon(
                imageVector = icono,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp)
            )
        }
        Text(
            text = titulo,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = mensaje,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (textoAccion != null && onAccion != null) {
            Button(onClick = onAccion, modifier = Modifier.height(48.dp)) {
                Text(textoAccion)
            }
        }
    }
}

@Composable
fun CampoTexto(
    valor: String,
    onValorCambia: (String) -> Unit,
    etiqueta: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    lineas: Int = 1,
    tipoTeclado: KeyboardType = KeyboardType.Text,
    habilitado: Boolean = true
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onValorCambia,
        label = { Text(etiqueta) },
        modifier = modifier.fillMaxWidth(),
        singleLine = lineas == 1,
        minLines = lineas,
        enabled = habilitado,
        isError = error != null,
        keyboardOptions = KeyboardOptions(keyboardType = tipoTeclado),
        supportingText = if (error != null) {
            { Text(error, color = MaterialTheme.colorScheme.error) }
        } else {
            null
        }
    )
}

@Composable
fun SelectorEstrellas(
    valor: Int,
    onCambia: (Int) -> Unit,
    etiqueta: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            (1..5).forEach { estrella ->
                TextButton(onClick = { onCambia(estrella) }, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = if (estrella <= valor) {
                            androidx.compose.material.icons.Icons.Filled.Star
                        } else {
                            androidx.compose.material.icons.Icons.Filled.StarBorder
                        },
                        contentDescription = "$estrella de 5",
                        tint = if (estrella <= valor) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = "$valor/5",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Boton que muestra una fecha y abre el selector de Material 3. */
@Composable
fun SelectorFecha(
    etiqueta: String,
    valor: Long,
    onAbrir: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onAbrir,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
    ) {
        Icon(Icons.Rounded.CalendarMonth, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("$etiqueta: ${Formato.fecha(valor)}")
    }
}

/** Boton que muestra una hora y abre el selector de Material 3. */
@Composable
fun SelectorHora(
    valor: Long,
    onAbrir: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onAbrir,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
    ) {
        Icon(Icons.Rounded.Schedule, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Hora: ${Formato.hora(valor)}")
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DialogoFecha(
    valor: Long,
    onAceptar: (Long) -> Unit,
    onCerrar: () -> Unit
) {
    val estado = rememberDatePickerState(initialSelectedDateMillis = Formato.aSelectorUtc(valor))
    DatePickerDialog(
        onDismissRequest = onCerrar,
        confirmButton = {
            TextButton(
                onClick = {
                    estado.selectedDateMillis?.let { onAceptar(Formato.desdeSelectorUtc(it)) }
                    onCerrar()
                }
            ) { Text("Aceptar") }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) { Text("Cancelar") }
        }
    ) {
        DatePicker(state = estado)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DialogoHora(
    valor: Long,
    onAceptar: (Int, Int) -> Unit,
    onCerrar: () -> Unit
) {
    val estado = rememberTimePickerState(
        initialHour = Formato.horaDe(valor),
        initialMinute = Formato.minutoDe(valor),
        is24Hour = true
    )
    AlertDialog(
        onDismissRequest = onCerrar,
        confirmButton = {
            TextButton(
                onClick = {
                    onAceptar(estado.hour, estado.minute)
                    onCerrar()
                }
            ) { Text("Aceptar") }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) { Text("Cancelar") }
        },
        text = { TimePicker(state = estado) }
    )
}
