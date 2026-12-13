package com.estampados.usbgaleria

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest

/** Máximo de líneas por pedido (para que el QR se pueda leer bien). */
const val MAX_LINEAS_PEDIDO = 10

/** Una línea del pedido: un diseño en una talla y cantidad. */
data class ItemPedido(val foto: Foto, val talla: String, val cantidad: Int)

/** Pedido ya terminado, listo para enviarse por WhatsApp. */
data class PedidoListo(val numero: Int, val mensaje: String, val enlace: String)

fun numeroPedidoTexto(numero: Int) = "#" + numero.toString().padStart(3, '0')

/** Agrega al pedido; si ya existe el mismo diseño y talla, suma la cantidad. */
fun MutableList<ItemPedido>.agregar(item: ItemPedido) {
    val i = indexOfFirst { it.foto.uri == item.foto.uri && it.talla == item.talla }
    if (i >= 0) this[i] = this[i].copy(cantidad = (this[i].cantidad + item.cantidad).coerceAtMost(99))
    else if (size < MAX_LINEAS_PEDIDO) add(item)
}

/** Texto que llega por WhatsApp. */
fun mensajePedido(numero: Int, items: List<ItemPedido>, nombre: String): String = buildString {
    appendLine("*Pedido ${numeroPedidoTexto(numero)}* - Camisetas negras")
    appendLine()
    items.forEachIndexed { i, item ->
        appendLine("${i + 1}. ${item.foto.nombre}")
        appendLine("   Talla ${item.talla} x ${item.cantidad}")
        appendLine("   Archivo: ${item.foto.archivo}")
    }
    appendLine()
    append("Total: ${items.sumOf { it.cantidad }} camiseta(s)")
    if (nombre.isNotBlank()) {
        appendLine()
        append("Nombre: ${nombre.trim()}")
    }
}

// ---------------------------------------------------------------------------
// Botón del carrito
// ---------------------------------------------------------------------------

@Composable
fun BotonPedido(cantidad: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .height(56.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.White)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.ShoppingCart, contentDescription = null, tint = Fondo, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(8.dp))
        Text("Mi pedido", color = Fondo, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(GradientePrincipal),
            contentAlignment = Alignment.Center,
        ) {
            Text("$cantidad", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }
}

// ---------------------------------------------------------------------------
// Elegir talla y cantidad
// ---------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DialogoAgregar(
    foto: Foto,
    tallas: List<String>,
    onAgregar: (talla: String, cantidad: Int) -> Unit,
    onCancelar: () -> Unit,
) {
    var talla by remember { mutableStateOf<String?>(null) }
    var cantidad by remember { mutableIntStateOf(1) }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xCC000000))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onCancelar,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .safeDrawingPadding()
                .padding(20.dp)
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(Superficie)
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(28.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Agregar al pedido", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        foto.nombre,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextoSuave,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BotonCircular(Icons.Filled.Close, "Cancelar", onCancelar)
            }

            Text("Talla", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (tallas.isEmpty()) {
                Text("No hay tallas configuradas. Pide ayuda en el mostrador.", color = Color(0xFFFCA5A5))
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    tallas.forEach { t ->
                        val elegida = t == talla
                        Box(
                            Modifier
                                .size(width = 76.dp, height = 56.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (elegida) GradientePrincipal else androidx.compose.ui.graphics.SolidColor(SuperficieAlta))
                                .clickable { talla = t },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(t, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        }
                    }
                }
            }

            Text("Cantidad", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                BotonSigno("−") { if (cantidad > 1) cantidad-- }
                Text(
                    "$cantidad",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(72.dp),
                )
                BotonSigno("+") { if (cantidad < 99) cantidad++ }
            }

            val listo = talla != null
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(if (listo) GradientePrincipal else androidx.compose.ui.graphics.SolidColor(SuperficieAlta))
                    .clickable(enabled = listo) { talla?.let { onAgregar(it, cantidad) } }
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (listo) "Agregar al pedido" else "Escoge una talla",
                    color = if (listo) Color.White else TextoSuave,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                )
            }
        }
    }
}

@Composable
private fun BotonSigno(signo: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(SuperficieAlta)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(signo, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
    }
}

// ---------------------------------------------------------------------------
// Revisar el pedido
// ---------------------------------------------------------------------------

@Composable
fun PantallaPedido(
    items: List<ItemPedido>,
    nombre: String,
    onNombre: (String) -> Unit,
    whatsappConfigurado: Boolean,
    onQuitar: (Int) -> Unit,
    onSeguir: () -> Unit,
    onFinalizar: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Fondo)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BotonCircular(Icons.AutoMirrored.Filled.ArrowBack, "Seguir buscando", onSeguir)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Mi pedido", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "${items.sumOf { it.cantidad }} camiseta(s) negra(s)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextoSuave,
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))

                if (items.isEmpty()) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Tu pedido está vacío", style = MaterialTheme.typography.titleMedium, color = TextoSuave)
                    }
                } else {
                    LazyColumn(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        itemsIndexed(items) { i, item ->
                            FilaPedido(item) { onQuitar(i) }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { onNombre(it.take(40)) },
                    label = { Text("Tu nombre (opcional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Violeta,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
                        focusedLabelColor = Rosa,
                        unfocusedLabelColor = TextoSuave,
                        cursorColor = Rosa,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!whatsappConfigurado) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Falta configurar el WhatsApp del negocio en el panel de administrador.",
                        color = Color(0xFFFCA5A5),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(
                Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BotonSecundario("Seguir buscando", Icons.Filled.Add, onSeguir, Modifier.weight(1f))
                if (items.isNotEmpty() && whatsappConfigurado) {
                    BotonGradiente("Finalizar pedido", Icons.Filled.Check, onFinalizar, Modifier.weight(1.2f))
                }
            }
        }
    }
}

@Composable
private fun FilaPedido(item: ItemPedido, onQuitar: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Superficie)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(ColorCamisetaNegra),
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current).data(item.foto.uri).size(300).build(),
                contentDescription = item.foto.nombre,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp),
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                item.foto.nombre,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "Talla ${item.talla}  ·  Cantidad ${item.cantidad}",
                style = MaterialTheme.typography.bodyMedium,
                color = TextoSuave,
            )
        }
        BotonCircular(Icons.Filled.Close, "Quitar", onQuitar)
    }
}

// ---------------------------------------------------------------------------
// Pedido terminado: QR para enviarlo por WhatsApp
// ---------------------------------------------------------------------------

@Composable
fun PantallaPedidoListo(
    pedido: PedidoListo,
    onEnviarDesdeAqui: () -> Unit,
    onTerminar: () -> Unit,
) {
    val qr = remember(pedido.enlace) { generarQr(pedido.enlace, 700) }

    Box(
        Modifier
            .fillMaxSize()
            .background(Fondo)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text("¡Pedido listo!", style = MaterialTheme.typography.titleLarge, color = Rosa, fontWeight = FontWeight.Bold)
            Text(
                "Pedido ${numeroPedidoTexto(pedido.numero)}",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(20.dp))

            Image(
                bitmap = qr,
                contentDescription = "Código QR del pedido",
                filterQuality = FilterQuality.None,
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White)
                    .padding(12.dp),
            )
            Spacer(Modifier.height(20.dp))

            Column(
                Modifier.widthIn(max = 520.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Paso("1", "Escanea el código con la cámara de tu celular")
                Paso("2", "Se abre WhatsApp con tu pedido ya escrito")
                Paso("3", "Toca «Enviar» y listo, te confirmamos por ahí")
            }
            Spacer(Modifier.height(24.dp))

            Row(
                Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BotonSecundario("Enviar desde aquí", null, onEnviarDesdeAqui, Modifier.weight(1f))
                BotonGradiente("Terminar", Icons.Filled.Check, onTerminar, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Paso(numero: String, texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(GradientePrincipal),
            contentAlignment = Alignment.Center,
        ) {
            Text(numero, color = Color.White, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(12.dp))
        Text(texto, style = MaterialTheme.typography.bodyLarge)
    }
}
