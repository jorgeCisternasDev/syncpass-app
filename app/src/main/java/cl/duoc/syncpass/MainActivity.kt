package cl.duoc.syncpass

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import dagger.hilt.android.AndroidEntryPoint
import cl.duoc.syncpass.ui.navigation.SyncPassNavHost
import cl.duoc.syncpass.ui.theme.SyncPassTheme

/**
 * Unica Activity de la aplicacion. Toda la navegacion vive en Compose
 * ([SyncPassNavHost]); la Activity solo hospeda el tema y el grafo.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SyncPassTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    SyncPassNavHost()
                }
            }
        }
    }
}
