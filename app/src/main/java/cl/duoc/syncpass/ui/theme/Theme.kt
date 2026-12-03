package cl.duoc.syncpass.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val EsquemaClaro = lightColorScheme(
    primary = VerdePetroleo,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFBDEBE3),
    onPrimaryContainer = VerdePetroleo,
    secondary = AmbarAcento,
    onSecondary = Color(0xFF3A2A00),
    secondaryContainer = Color(0xFFFFF1CC),
    onSecondaryContainer = Color(0xFF4A3600),
    tertiary = MentaAcento,
    onTertiary = Color.White,
    background = ArenaFondo,
    onBackground = GrafitoTexto,
    surface = ArenaSuperficie,
    onSurface = GrafitoTexto,
    surfaceVariant = Color(0xFFE3EAE8),
    onSurfaceVariant = GrisTexto,
    error = TerracotaAlerta,
    onError = Color.White
)

private val EsquemaOscuro = darkColorScheme(
    primary = VerdePetroleoClaro,
    onPrimary = MentaOscura,
    primaryContainer = VerdePetroleo,
    onPrimaryContainer = Color.White,
    secondary = AmbarOscuro,
    onSecondary = Color(0xFF3A2A00),
    secondaryContainer = Color(0xFF5C4600),
    onSecondaryContainer = Color(0xFFFFF1CC),
    tertiary = MentaAcento,
    onTertiary = MentaOscura,
    background = FondoOscuro,
    onBackground = TextoOscuro,
    surface = SuperficieOscura,
    onSurface = TextoOscuro,
    surfaceVariant = Color(0xFF26302E),
    onSurfaceVariant = Color(0xFFB7C6C3),
    error = Color(0xFFFFB4A2),
    onError = Color(0xFF5C1900)
)

/**
 * Tema unico de la app. No se usan colores hardcodeados en pantallas:
 * todo consumo de color pasa por [MaterialTheme.colorScheme].
 */
@Composable
fun SyncPassTheme(
    modoOscuro: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val esquema = if (modoOscuro) EsquemaOscuro else EsquemaClaro
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val ventana = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(ventana, view)
                .isAppearanceLightStatusBars = !modoOscuro
        }
    }
    MaterialTheme(
        colorScheme = esquema,
        typography = SyncPassTypography,
        content = content
    )
}
