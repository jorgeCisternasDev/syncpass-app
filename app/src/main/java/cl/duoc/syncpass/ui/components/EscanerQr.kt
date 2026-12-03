package cl.duoc.syncpass.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

/**
 * Escaner de QR con CameraX + ML Kit.
 *
 * - Pide permiso de camara en caliente.
 * - Detecta el primer codigo valido y detiene el analisis para no acreditar dos veces.
 * - Si no hay camara o permiso, siempre queda el ingreso manual como respaldo.
 */
@Composable
fun DialogoEscaner(
    titulo: String,
    onCodigo: (String) -> Unit,
    onCerrar: () -> Unit
) {
    val contexto = LocalContext.current
    var permisoConcedido by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(contexto, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val lanzador = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { concedido -> permisoConcedido = concedido }

    LaunchedEffect(Unit) {
        if (!permisoConcedido) lanzador.launch(Manifest.permission.CAMERA)
    }

    Dialog(
        onDismissRequest = onCerrar,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                modifier = Modifier.padding(16.dp)
            )
            if (permisoConcedido) {
                VistaCamara(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(420.dp)
                        .padding(horizontal = 16.dp),
                    onCodigo = onCodigo
                )
            } else {
                Text(
                    text = "Sin permiso de camara. Puedes ingresar el codigo a mano.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White,
                    modifier = Modifier.padding(24.dp)
                )
            }
            TextButton(onClick = onCerrar, modifier = Modifier.padding(16.dp)) {
                Text("Cancelar", color = Color.White)
            }
        }
    }
}

@androidx.annotation.OptIn(ExperimentalGetImage::class)
@Composable
private fun VistaCamara(
    modifier: Modifier = Modifier,
    onCodigo: (String) -> Unit
) {
    val contexto = LocalContext.current
    val cicloVida = LocalLifecycleOwner.current
    val ejecutor = remember { Executors.newSingleThreadExecutor() }
    val escaner = remember { BarcodeScanning.getClient() }
    var yaLeido by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            escaner.close()
            ejecutor.shutdown()
        }
    }

    Box(modifier = modifier.background(Color.Black, RoundedCornerShape(16.dp))) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val vista = PreviewView(ctx).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
                val proveedorFuturo = ProcessCameraProvider.getInstance(ctx)
                proveedorFuturo.addListener({
                    val proveedor = proveedorFuturo.get()
                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(vista.surfaceProvider)
                    }
                    val analisis = ImageAnalysis.Builder()
                        .setTargetResolution(Size(1280, 720))
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()

                    analisis.setAnalyzer(ejecutor) { imagen ->
                        val media = imagen.image
                        if (media == null) {
                            imagen.close()
                            return@setAnalyzer
                        }
                        val entrada = InputImage.fromMediaImage(
                            media,
                            imagen.imageInfo.rotationDegrees
                        )
                        escaner.process(entrada)
                            .addOnSuccessListener { codigos ->
                                if (!yaLeido) {
                                    codigos.firstOrNull { it.format == Barcode.FORMAT_QR_CODE }
                                        ?.rawValue
                                        ?.let { valor ->
                                            yaLeido = true
                                            onCodigo(valor)
                                        }
                                }
                            }
                            .addOnCompleteListener { imagen.close() }
                    }

                    proveedor.unbindAll()
                    proveedor.bindToLifecycle(
                        cicloVida,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analisis
                    )
                }, ContextCompat.getMainExecutor(ctx))
                vista
            }
        )
    }
}

@Composable
fun BotonEscanear(
    texto: String,
    onAbrir: () -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true
) {
    Button(
        onClick = onAbrir,
        modifier = modifier.fillMaxWidth(),
        enabled = habilitado
    ) {
        Text(texto)
    }
}
