package cl.duoc.syncpass.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

private const val TAMANO_QR = 640

/**
 * Genera la imagen del QR. ZXing devuelve una matriz de modulos; se pinta a mano
 * para no depender de recursos graficos externos.
 */
fun generarBitmapQr(texto: String): Bitmap {
    val pistas = mapOf(
        EncodeHintType.CHARACTER_SET to "UTF-8",
        EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
        EncodeHintType.MARGIN to 1
    )
    val matriz = QRCodeWriter().encode(texto, BarcodeFormat.QR_CODE, TAMANO_QR, TAMANO_QR, pistas)
    val bitmap = Bitmap.createBitmap(matriz.width, matriz.height, Bitmap.Config.ARGB_8888)
    for (x in 0 until matriz.width) {
        for (y in 0 until matriz.height) {
            bitmap.setPixel(
                x,
                y,
                if (matriz.get(x, y)) android.graphics.Color.BLACK else android.graphics.Color.WHITE
            )
        }
    }
    return bitmap
}

/**
 * Dialogo de QR. Muestra la imagen y ademas el contenido en texto:
 * asi el codigo se puede transcribir a mano si la camara falla.
 */
@Composable
fun DialogoQr(
    titulo: String,
    contenido: String,
    descripcion: String?,
    onCerrar: () -> Unit
) {
    val bitmap = remember(contenido) { generarBitmapQr(contenido) }
    Dialog(onDismissRequest = onCerrar) {
        Column(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = titulo, style = MaterialTheme.typography.titleLarge)
            if (descripcion != null) {
                Text(
                    text = descripcion,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Codigo QR: $contenido",
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .background(Color.White, RoundedCornerShape(12.dp))
                    .padding(8.dp)
            )
            Text(
                text = contenido,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(onClick = onCerrar, modifier = Modifier.fillMaxWidth()) {
                Text("Cerrar")
            }
        }
    }
}
