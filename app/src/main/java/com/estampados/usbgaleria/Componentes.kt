package com.estampados.usbgaleria

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ---------------------------------------------------------------------------
// Colores y tema
// ---------------------------------------------------------------------------

val Fondo = Color(0xFF0B0D12)
val Superficie = Color(0xFF171A23)
val SuperficieAlta = Color(0xFF232733)
val Violeta = Color(0xFF8B5CF6)
val Rosa = Color(0xFFEC4899)
val TextoSuave = Color(0xFF9CA3AF)
val GradientePrincipal = Brush.horizontalGradient(listOf(Violeta, Rosa))

@Composable
fun TemaEstampados(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Violeta,
            onPrimary = Color.White,
            secondary = Rosa,
            background = Fondo,
            surface = Fondo,
            onSurface = Color.White,
            surfaceVariant = Superficie,
        ),
        content = content,
    )
}

// ---------------------------------------------------------------------------
// Botones
// ---------------------------------------------------------------------------

/** Botón principal tipo píldora con degradado violeta → rosa. */
@Composable
fun BotonGradiente(
    texto: String,
    icono: ImageVector?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .height(56.dp)
            .clip(RoundedCornerShape(50))
            .background(GradientePrincipal)
            .clickable(onClick = onClick)
            .padding(horizontal = 26.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icono != null) {
            Icon(icono, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
        }
        Text(texto, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1)
    }
}

/** Botón secundario oscuro con borde suave. */
@Composable
fun BotonSecundario(
    texto: String,
    icono: ImageVector?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val forma = RoundedCornerShape(50)
    Row(
        modifier
            .height(56.dp)
            .clip(forma)
            .background(SuperficieAlta)
            .border(1.dp, Color.White.copy(alpha = 0.10f), forma)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icono != null) {
            Icon(icono, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(texto, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1)
    }
}

/** Botón redondo solo con ícono (cerrar, volver…). */
@Composable
fun BotonCircular(
    icono: ImageVector,
    descripcion: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(SuperficieAlta)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icono, contentDescription = descripcion, tint = Color.White)
    }
}

/** Opción seleccionable tipo "chip" (ej. 5 s, 10 s). */
@Composable
fun Opcion(texto: String, seleccionada: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (seleccionada) GradientePrincipal else SolidColor(SuperficieAlta))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        Text(texto, color = Color.White, fontWeight = if (seleccionada) FontWeight.Bold else FontWeight.Normal)
    }
}

// ---------------------------------------------------------------------------
// Cuadro de búsqueda
// ---------------------------------------------------------------------------

@Composable
fun BarraBusqueda(
    texto: String,
    onTexto: (String) -> Unit,
    onBuscar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val forma = RoundedCornerShape(50)
    TextField(
        value = texto,
        onValueChange = onTexto,
        modifier = modifier
            .height(64.dp)
            .border(1.5.dp, GradientePrincipal, forma),
        shape = forma,
        placeholder = { Text("Escribe el nombre del diseño…", color = TextoSuave, fontSize = 17.sp) },
        leadingIcon = {
            Icon(Icons.Filled.Search, contentDescription = null, tint = Rosa, modifier = Modifier.size(26.dp))
        },
        trailingIcon = {
            if (texto.isNotEmpty()) {
                IconButton(onClick = { onTexto("") }) {
                    Box(
                        Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(SuperficieAlta),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Borrar", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            }
        },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Superficie,
            unfocusedContainerColor = Superficie,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            cursorColor = Rosa,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
        ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onBuscar() }),
    )
}

// ---------------------------------------------------------------------------
// Acceso oculto al panel de administrador
// ---------------------------------------------------------------------------

/**
 * Zona invisible en la esquina superior izquierda.
 * Hay que tocarla 5 veces seguidas (en menos de 3 segundos) para pedir el PIN.
 */
@Composable
fun EsquinaSecreta(modifier: Modifier = Modifier, onAbrir: () -> Unit) {
    val abrir by rememberUpdatedState(onAbrir)
    var toques by remember { mutableIntStateOf(0) }
    var primerToque by remember { mutableLongStateOf(0L) }

    Box(
        modifier
            .size(90.dp)
            .pointerInput(Unit) {
                detectTapGestures {
                    val ahora = System.currentTimeMillis()
                    if (ahora - primerToque > 3000) {
                        primerToque = ahora
                        toques = 0
                    }
                    toques++
                    if (toques >= 5) {
                        toques = 0
                        abrir()
                    }
                }
            }
    )
}
