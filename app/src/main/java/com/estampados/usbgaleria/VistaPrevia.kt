package com.estampados.usbgaleria

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import coil.compose.AsyncImage
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.net.URLEncoder

/** En el local solo se venden camisetas negras. */
val ColorCamisetaNegra = Color(0xFF1C1C1E)

// ---------------------------------------------------------------------------
// Camiseta con el diseño
// ---------------------------------------------------------------------------

/** Dibuja una camiseta del color elegido con el diseño en el pecho. */
@Composable
fun CamisetaPrevia(foto: Foto, modifier: Modifier = Modifier, color: Color = ColorCamisetaNegra) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val lado = min(maxWidth, maxHeight)
        Box(Modifier.size(lado)) {
            Canvas(Modifier.fillMaxSize()) { dibujarCamiseta(color) }
            // Zona de estampado (pecho)
            AsyncImage(
                model = foto.uri,
                contentDescription = foto.nombre,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .offset(x = lado * 0.32f, y = lado * 0.22f)
                    .size(width = lado * 0.36f, height = lado * 0.40f),
            )
        }
    }
}

private fun DrawScope.dibujarCamiseta(color: Color) {
    val w = size.width / 100f
    val h = size.height / 100f

    val camiseta = Path().apply {
        moveTo(36 * w, 5 * h)      // cuello izquierdo
        lineTo(20 * w, 10 * h)     // hombro
        lineTo(2 * w, 28 * h)      // manga
        lineTo(13 * w, 39 * h)
        lineTo(23 * w, 32 * h)     // axila
        lineTo(23 * w, 96 * h)     // ruedo
        lineTo(77 * w, 96 * h)
        lineTo(77 * w, 32 * h)
        lineTo(87 * w, 39 * h)
        lineTo(98 * w, 28 * h)
        lineTo(80 * w, 10 * h)
        lineTo(64 * w, 5 * h)      // cuello derecho
        quadraticBezierTo(50 * w, 17 * h, 36 * w, 5 * h)
        close()
    }

    val oscura = color.luminance() < 0.3f
    val borde = if (oscura) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.22f)

    // Tela + sombreado suave
    drawPath(camiseta, color)
    drawPath(
        camiseta,
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.10f), Color.Transparent, Color.Black.copy(alpha = 0.18f)),
            startY = 0f,
            endY = size.height,
        ),
    )
    drawPath(camiseta, borde, style = Stroke(width = 0.6f * w))

    // Cuello
    val cuello = Path().apply {
        moveTo(36 * w, 5 * h)
        quadraticBezierTo(50 * w, 17 * h, 64 * w, 5 * h)
    }
    drawPath(cuello, lerp(color, Color.Black, 0.3f), style = Stroke(width = 2.4f * w))

    // Costuras de las mangas
    drawLine(borde, Offset(20 * w, 10 * h), Offset(23 * w, 32 * h), strokeWidth = 0.5f * w)
    drawLine(borde, Offset(80 * w, 10 * h), Offset(77 * w, 32 * h), strokeWidth = 0.5f * w)
}

/** Botones "Diseño" / "En camiseta". */
@Composable
fun SelectorVista(enCamiseta: Boolean, onCambio: (Boolean) -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(SuperficieAlta)
            .padding(4.dp)
    ) {
        Segmento("Diseño", !enCamiseta) { onCambio(false) }
        Segmento("En camiseta", enCamiseta) { onCambio(true) }
    }
}

@Composable
private fun Segmento(texto: String, activo: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (activo) GradientePrincipal else SolidColor(Color.Transparent))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Text(
            texto,
            color = if (activo) Color.White else TextoSuave,
            fontWeight = if (activo) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

// ---------------------------------------------------------------------------
// Código QR de WhatsApp
// ---------------------------------------------------------------------------

/** Enlace wa.me con el mensaje ya escrito. Si el número tiene 8 dígitos se asume Costa Rica (+506). */
fun enlaceWhatsApp(numero: String, mensaje: String): String {
    var digitos = numero.filter { it.isDigit() }
    if (digitos.length == 8) digitos = "506$digitos"
    val texto = URLEncoder.encode(mensaje, "UTF-8").replace("+", "%20")
    return "https://wa.me/$digitos?text=$texto"
}

fun generarQr(texto: String, tam: Int = 512): ImageBitmap {
    val opciones = mapOf(
        EncodeHintType.MARGIN to 1,
        EncodeHintType.CHARACTER_SET to "UTF-8",
    )
    val matriz = QRCodeWriter().encode(texto, BarcodeFormat.QR_CODE, tam, tam, opciones)
    val pixeles = IntArray(tam * tam) { i ->
        if (matriz.get(i % tam, i / tam)) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
    }
    return Bitmap.createBitmap(pixeles, tam, tam, Bitmap.Config.ARGB_8888).asImageBitmap()
}

@Composable
private fun ImagenQr(enlace: String, modifier: Modifier = Modifier) {
    val qr = remember(enlace) { generarQr(enlace) }
    Image(
        bitmap = qr,
        contentDescription = "Código QR para pedir por WhatsApp",
        filterQuality = FilterQuality.None,
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .padding(8.dp),
    )
}

/** Tarjeta vertical con el QR (pantallas horizontales). */
@Composable
fun TarjetaQr(enlace: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(24.dp))
            .background(Superficie)
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(24.dp))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ImagenQr(enlace, Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        Text(
            "Escanea para pedir",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Text(
            "Se abre WhatsApp con este diseño",
            style = MaterialTheme.typography.bodySmall,
            color = TextoSuave,
            textAlign = TextAlign.Center,
        )
    }
}

/** Tarjeta horizontal con el QR (pantallas verticales). */
@Composable
fun TarjetaQrCompacta(enlace: String, modifier: Modifier = Modifier) {
    Row(
        modifier
            .widthIn(max = 480.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Superficie)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ImagenQr(enlace, Modifier.width(104.dp))
        Spacer(Modifier.width(14.dp))
        Column {
            Text(
                "Escanea para pedir por WhatsApp",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "Se abre el chat con este diseño",
                style = MaterialTheme.typography.bodySmall,
                color = TextoSuave,
            )
        }
    }
}
