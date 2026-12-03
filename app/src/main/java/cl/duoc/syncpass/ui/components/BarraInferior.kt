package cl.duoc.syncpass.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import cl.duoc.syncpass.ui.navigation.Destino

/**
 * Navegacion principal. Solo aparece en las pantallas de primer nivel;
 * las secundarias usan el boton volver de la barra de titulo.
 */
@Composable
fun BarraInferior(
    rutaActual: String,
    onInicio: () -> Unit,
    onPerfil: () -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationBar(modifier = modifier) {
        NavigationBarItem(
            selected = rutaActual == Destino.PATRON_HOME,
            onClick = onInicio,
            icon = { Icon(Icons.Rounded.Home, contentDescription = null) },
            label = { Text("Inicio") }
        )
        NavigationBarItem(
            selected = rutaActual == Destino.PATRON_PERFIL,
            onClick = onPerfil,
            icon = { Icon(Icons.Rounded.Person, contentDescription = null) },
            label = { Text("Perfil") }
        )
    }
}
