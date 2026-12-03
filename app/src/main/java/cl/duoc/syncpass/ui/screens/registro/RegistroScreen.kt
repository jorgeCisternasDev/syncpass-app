package cl.duoc.syncpass.ui.screens.registro

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.duoc.syncpass.ui.components.CampoTexto

/**
 * Pantalla de alta: la usa quien se registra desde el login (queda con sesion
 * iniciada) y el monitor que crea la cuenta de un asistente (iniciarSesion = false).
 */
@Composable
fun RegistroScreen(
    iniciarSesion: Boolean = true,
    onVolver: () -> Unit = {},
    viewModel: RegistroViewModel = hiltViewModel()
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp)
        ) {
            TextButton(onClick = onVolver) { Text("← Volver") }

            Text(
                text = if (iniciarSesion) "Crear cuenta" else "Cuenta de asistente",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Con la cuenta se genera un identificador sintetico y el QR personal.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
            )

            CampoTexto(
                valor = estado.nombre,
                onValorCambia = viewModel::cambiarNombre,
                etiqueta = "Nombre",
                tipoTeclado = KeyboardType.Text
            )
            Spacer(Modifier.height(12.dp))
            CampoTexto(
                valor = estado.email,
                onValorCambia = viewModel::cambiarEmail,
                etiqueta = "Correo",
                tipoTeclado = KeyboardType.Email
            )
            Spacer(Modifier.height(12.dp))
            CampoTexto(
                valor = estado.clave,
                onValorCambia = viewModel::cambiarClave,
                etiqueta = "Contrasena (minimo 4)",
                tipoTeclado = KeyboardType.Password
            )

            if (estado.error != null) {
                Text(
                    text = estado.error.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }

            Spacer(Modifier.height(20.dp))
            Button(
                onClick = { viewModel.crear(iniciarSesion) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                enabled = !estado.cargando
            ) {
                if (estado.cargando) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(if (iniciarSesion) "Crear cuenta" else "Crear cuenta de asistente")
                }
            }

            if (estado.creado != null) {
                Spacer(Modifier.height(20.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Cuenta creada · ${estado.creado}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (iniciarSesion) {
                                "Entrando con tu cuenta..."
                            } else {
                                "El asistente ya puede acreditarse con su QR."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
