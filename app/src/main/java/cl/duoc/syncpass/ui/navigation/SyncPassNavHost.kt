package cl.duoc.syncpass.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import cl.duoc.syncpass.domain.SesionActiva
import cl.duoc.syncpass.ui.EstadoSesion
import cl.duoc.syncpass.ui.SesionViewModel
import cl.duoc.syncpass.ui.screens.encuesta.EncuestaScreen
import cl.duoc.syncpass.ui.screens.evento.EventoDetalleScreen
import cl.duoc.syncpass.ui.screens.evento.EventoFormScreen
import cl.duoc.syncpass.ui.screens.home.HomeScreen
import cl.duoc.syncpass.ui.screens.login.LoginScreen
import cl.duoc.syncpass.ui.screens.perfil.PerfilScreen
import cl.duoc.syncpass.ui.screens.registro.RegistroScreen
import cl.duoc.syncpass.ui.screens.proyecto.ProyectoDetalleScreen
import cl.duoc.syncpass.ui.screens.proyecto.ProyectoFormScreen

/**
 * Grafo raiz. La sesion decide que se muestra: login o la app autenticada.
 * Asi el login nunca queda en el back stack y el logout lo devuelve limpio.
 */
@Composable
fun SyncPassNavHost(viewModel: SesionViewModel = hiltViewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    when (val actual = estado) {
        is EstadoSesion.Cargando -> PantallaCarga()
        is EstadoSesion.SinSesion -> {
            var mostrarRegistro by remember { mutableStateOf(false) }
            if (mostrarRegistro) {
                RegistroScreen(onVolver = { mostrarRegistro = false })
            } else {
                LoginScreen(onCrearCuenta = { mostrarRegistro = true })
            }
        }
        is EstadoSesion.ConSesion -> GrafoAutenticado(
            sesion = actual.sesion,
            onCerrarSesion = viewModel::cerrarSesion
        )
    }
}

@Composable
private fun GrafoAutenticado(
    sesion: SesionActiva,
    onCerrarSesion: () -> Unit
) {
    val navegador = rememberNavController()

    NavHost(
        navController = navegador,
        startDestination = Destino.PATRON_HOME
    ) {
        composable(Destino.PATRON_HOME) {
            HomeScreen(
                sesion = sesion,
                onAbrirProyecto = { navegador.navigate(Destino.Proyecto(it).ruta()) },
                onAbrirEvento = { navegador.navigate(Destino.Evento(it).ruta()) },
                onAbrirEncuesta = { navegador.navigate(Destino.Encuesta(it).ruta()) },
                onAbrirPerfil = { navegador.navigate(Destino.PATRON_PERFIL) },
                onNuevoProyecto = { navegador.navigate(Destino.ProyectoForm().ruta()) },
                onCrearCuenta = { navegador.navigate(Destino.Registro.ruta()) }
            )
        }

        composable(Destino.PATRON_REGISTRO) {
            RegistroScreen(
                iniciarSesion = false,
                onVolver = { navegador.popBackStack() }
            )
        }

        composable(Destino.PATRON_PERFIL) {
            PerfilScreen(
                sesion = sesion,
                onVolver = { navegador.popBackStack() },
                onCerrarSesion = onCerrarSesion
            )
        }

        composable(
            route = Destino.PATRON_PROYECTO,
            arguments = listOf(navArgument(Destino.ARG_PROYECTO) { type = NavType.LongType })
        ) { entrada ->
            val proyectoId = entrada.arguments?.getLong(Destino.ARG_PROYECTO) ?: 0L
            ProyectoDetalleScreen(
                proyectoId = proyectoId,
                sesion = sesion,
                onVolver = { navegador.popBackStack() },
                onAbrirEvento = { navegador.navigate(Destino.Evento(it).ruta()) },
                onNuevoEvento = {
                    navegador.navigate(Destino.EventoForm(proyectoId).ruta())
                },
                onEditarProyecto = {
                    navegador.navigate(Destino.ProyectoForm(proyectoId).ruta())
                },
                onEditarEvento = { eventoId ->
                    navegador.navigate(Destino.EventoForm(proyectoId, eventoId).ruta())
                }
            )
        }

        composable(
            route = Destino.PATRON_EVENTO,
            arguments = listOf(navArgument(Destino.ARG_EVENTO) { type = NavType.LongType })
        ) { entrada ->
            val eventoId = entrada.arguments?.getLong(Destino.ARG_EVENTO) ?: 0L
            EventoDetalleScreen(
                eventoId = eventoId,
                sesion = sesion,
                onVolver = { navegador.popBackStack() },
                onAbrirEncuesta = { navegador.navigate(Destino.Encuesta(it).ruta()) },
                onEditarEvento = { proyectoId, id ->
                    navegador.navigate(Destino.EventoForm(proyectoId, id).ruta())
                }
            )
        }

        composable(
            route = Destino.PATRON_ENCUESTA,
            arguments = listOf(navArgument(Destino.ARG_EVENTO) { type = NavType.LongType })
        ) { entrada ->
            val eventoId = entrada.arguments?.getLong(Destino.ARG_EVENTO) ?: 0L
            EncuestaScreen(
                eventoId = eventoId,
                sesion = sesion,
                onVolver = { navegador.popBackStack() }
            )
        }

        composable(
            route = Destino.PATRON_PROYECTO_FORM,
            arguments = listOf(navArgument(Destino.ARG_PROYECTO) { type = NavType.LongType })
        ) { entrada ->
            val proyectoId = entrada.arguments?.getLong(Destino.ARG_PROYECTO) ?: 0L
            ProyectoFormScreen(
                proyectoId = proyectoId,
                onVolver = { navegador.popBackStack() },
                onGuardado = { navegador.popBackStack() },
                onEliminado = {
                    navegador.popBackStack(Destino.PATRON_HOME, inclusive = false)
                }
            )
        }

        composable(
            route = Destino.PATRON_EVENTO_FORM,
            arguments = listOf(
                navArgument(Destino.ARG_PROYECTO) { type = NavType.LongType },
                navArgument(Destino.ARG_EVENTO) { type = NavType.LongType }
            )
        ) { entrada ->
            val proyectoId = entrada.arguments?.getLong(Destino.ARG_PROYECTO) ?: 0L
            val eventoId = entrada.arguments?.getLong(Destino.ARG_EVENTO) ?: 0L
            EventoFormScreen(
                proyectoId = proyectoId,
                eventoId = eventoId,
                onVolver = { navegador.popBackStack() },
                onGuardado = { navegador.popBackStack() },
                onEliminado = {
                    val volvio = navegador.popBackStack(
                        Destino.Proyecto(proyectoId).ruta(),
                        inclusive = false
                    )
                    if (!volvio) navegador.popBackStack()
                }
            )
        }
    }
}

@Composable
private fun PantallaCarga() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator()
        Text(
            text = "Preparando SyncPass...",
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(top = 16.dp)
        )
    }
}
