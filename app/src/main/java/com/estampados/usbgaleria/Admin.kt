package com.estampados.usbgaleria

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import java.io.File
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

// ---------------------------------------------------------------------------
// Pantalla de PIN
// ---------------------------------------------------------------------------

@Composable
fun PantallaPin(
    validar: (String) -> Boolean,
    onCorrecto: () -> Unit,
    onCancelar: () -> Unit,
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    val sacudida = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    fun entrar() {
        if (validar(pin)) {
            onCorrecto()
        } else {
            error = true
            scope.launch {
                for (x in listOf(22f, -22f, 14f, -14f, 6f, 0f)) sacudida.animateTo(x, tween(45))
                pin = ""
            }
        }
    }

    fun teclear(tecla: String) {
        when (tecla) {
            "borrar" -> pin = pin.dropLast(1)
            "ok" -> if (pin.isNotEmpty()) entrar()
            else -> if (pin.length < 8) {
                pin += tecla
                error = false
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xF50B0D12))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
                .offset { IntOffset(sacudida.value.roundToInt(), 0) },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(GradientePrincipal),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.height(16.dp))
            Text("Acceso de administrador", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                if (error) "PIN incorrecto, intenta otra vez" else "Ingresa tu PIN",
                color = if (error) Color(0xFFFCA5A5) else TextoSuave,
            )
            Spacer(Modifier.height(22.dp))

            // Puntos del PIN
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                repeat(maxOf(4, pin.length)) { i ->
                    Box(
                        Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(
                                if (i < pin.length) GradientePrincipal
                                else SolidColor(Color.White.copy(alpha = 0.15f))
                            )
                    )
                }
            }
            Spacer(Modifier.height(30.dp))

            // Teclado numérico
            val teclas = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "borrar", "0", "ok")
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                teclas.chunked(3).forEach { fila ->
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        fila.forEach { tecla -> Tecla(tecla) { teclear(tecla) } }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            TextButton(onClick = onCancelar) { Text("Cancelar", color = TextoSuave, fontSize = 16.sp) }
        }
    }
}

@Composable
private fun Tecla(tecla: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(74.dp)
            .clip(CircleShape)
            .background(if (tecla == "ok") GradientePrincipal else SolidColor(SuperficieAlta))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        when (tecla) {
            "borrar" -> Icon(Icons.Filled.Clear, contentDescription = "Borrar", tint = Color.White)
            "ok" -> Icon(Icons.Filled.Check, contentDescription = "Entrar", tint = Color.White, modifier = Modifier.size(30.dp))
            else -> Text(tecla, fontSize = 28.sp, fontWeight = FontWeight.Medium, color = Color.White)
        }
    }
}

// ---------------------------------------------------------------------------
// Panel de configuración
// ---------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PantallaAdmin(
    ajustes: Ajustes,
    totalFotos: Int,
    onAjustes: (Ajustes) -> Unit,
    onRecargar: () -> Unit,
    onCambiarMemoria: () -> Unit,
    onCambiarPin: (String) -> Unit,
    onElegirLogo: () -> Unit,
    onQuitarLogo: () -> Unit,
    onElegirAppInicio: () -> Unit,
    onAbrirAjustesAndroid: () -> Unit,
    proximoNumeroPedido: Int,
    onReiniciarNumeracion: () -> Unit,
    actualizacion: EstadoActualizacion,
    onBuscarActualizacion: () -> Unit,
    onDescargarActualizacion: () -> Unit,
    onInstalarActualizacion: (File) -> Unit,
    onCerrar: () -> Unit,
) {
    var proximo by remember { mutableIntStateOf(proximoNumeroPedido) }
    var nuevaTalla by remember { mutableStateOf("") }

    Surface(Modifier.fillMaxSize(), color = Fondo, contentColor = Color.White) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Encabezado
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(GradientePrincipal),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = null, tint = Color.White)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Configuración", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text("Solo para el administrador", style = MaterialTheme.typography.bodySmall, color = TextoSuave)
                    }
                    BotonCircular(Icons.Filled.Close, "Cerrar configuración", onCerrar)
                }

                // Carrusel
                Tarjeta("Carrusel") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Tiempo entre imágenes", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Text(
                            "${ajustes.intervaloSeg} s",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = Rosa,
                        )
                    }
                    Slider(
                        value = ajustes.intervaloSeg.toFloat(),
                        onValueChange = { onAjustes(ajustes.copy(intervaloSeg = it.roundToInt())) },
                        valueRange = 2f..30f,
                        steps = 27,
                        colors = SliderDefaults.colors(
                            thumbColor = Rosa,
                            activeTrackColor = Violeta,
                            inactiveTrackColor = SuperficieAlta,
                            activeTickColor = Color.Transparent,
                            inactiveTickColor = Color.Transparent,
                        ),
                    )
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(3, 5, 8, 10, 15, 20, 30).forEach { s ->
                            Opcion("$s s", ajustes.intervaloSeg == s) {
                                onAjustes(ajustes.copy(intervaloSeg = s))
                            }
                        }
                    }
                    FilaSwitch(
                        titulo = "Mostrar nombre del diseño",
                        detalle = "Nombre y número debajo de la imagen",
                        activo = ajustes.mostrarNombre,
                    ) { onAjustes(ajustes.copy(mostrarNombre = it)) }
                    FilaSwitch(
                        titulo = "Orden aleatorio",
                        detalle = "Mezcla las imágenes del carrusel",
                        activo = ajustes.aleatorio,
                    ) { onAjustes(ajustes.copy(aleatorio = it)) }
                }

                // Transición
                Tarjeta("Transición entre imágenes") {
                    Text("Efecto", style = MaterialTheme.typography.bodyLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Transicion.entries.forEach { t ->
                            Opcion(t.etiqueta, ajustes.transicion == t) {
                                onAjustes(ajustes.copy(transicion = t))
                            }
                        }
                    }
                    Text("Velocidad del efecto", style = MaterialTheme.typography.bodyLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Rápida" to 500, "Normal" to 900, "Lenta" to 1500).forEach { (nombre, ms) ->
                            Opcion(nombre, ajustes.duracionTransicionMs == ms) {
                                onAjustes(ajustes.copy(duracionTransicionMs = ms))
                            }
                        }
                    }
                }

                // Negocio
                Tarjeta("Tu negocio") {
                    FilaSwitch(
                        titulo = "Mostrar logo y nombre",
                        detalle = "Arriba a la derecha del carrusel",
                        activo = ajustes.mostrarNegocio,
                    ) { onAjustes(ajustes.copy(mostrarNegocio = it)) }
                    FilaSwitch(
                        titulo = "Mostrar WhatsApp y horario",
                        detalle = "Abajo del botón «Buscar diseño»",
                        activo = ajustes.mostrarContacto,
                    ) { onAjustes(ajustes.copy(mostrarContacto = it)) }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(SuperficieAlta),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (ajustes.logo != null) {
                                AsyncImage(
                                    model = File(ajustes.logo),
                                    contentDescription = "Logo",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(6.dp),
                                )
                            } else {
                                Text("Logo", color = TextoSuave)
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            BotonSecundario(
                                if (ajustes.logo == null) "Elegir logo" else "Cambiar logo",
                                null,
                                onElegirLogo,
                                Modifier.fillMaxWidth(),
                            )
                            if (ajustes.logo != null) {
                                TextButton(onClick = onQuitarLogo) { Text("Quitar logo", color = TextoSuave) }
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Tamaño del logo", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Text("${ajustes.tamanoLogo}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Rosa)
                    }
                    Slider(
                        value = ajustes.tamanoLogo.toFloat(),
                        onValueChange = { onAjustes(ajustes.copy(tamanoLogo = it.roundToInt())) },
                        valueRange = 24f..160f,
                        colors = SliderDefaults.colors(
                            thumbColor = Rosa,
                            activeTrackColor = Violeta,
                            inactiveTrackColor = SuperficieAlta,
                        ),
                    )
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf("Pequeño" to 36, "Mediano" to 56, "Grande" to 88, "Muy grande" to 128).forEach { (nombre, tam) ->
                            Opcion(nombre, ajustes.tamanoLogo == tam) { onAjustes(ajustes.copy(tamanoLogo = tam)) }
                        }
                    }

                    CampoTexto("Nombre del negocio", ajustes.nombreNegocio) {
                        onAjustes(ajustes.copy(nombreNegocio = it))
                    }
                    CampoTexto("WhatsApp", ajustes.whatsapp, KeyboardType.Phone) {
                        onAjustes(ajustes.copy(whatsapp = it))
                    }
                    CampoTexto("Horario o redes (opcional)", ajustes.infoExtra) {
                        onAjustes(ajustes.copy(infoExtra = it))
                    }
                }

                // Pedidos
                Tarjeta("Pedidos") {
                    Text(
                        "Los pedidos llegan por WhatsApp al número de «Tu negocio». Solo camisetas negras.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSuave,
                    )
                    Text("Tallas disponibles", style = MaterialTheme.typography.bodyLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ajustes.tallas.forEach { t ->
                            ChipTalla(t) { onAjustes(ajustes.copy(tallas = ajustes.tallas - t)) }
                        }
                    }
                    CampoTexto("Nueva talla (ej. 3XL, 10 niño)", nuevaTalla) { nuevaTalla = it.take(12) }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BotonSecundario(
                            "Agregar talla",
                            null,
                            {
                                val t = nuevaTalla.trim()
                                if (t.isNotEmpty() && ajustes.tallas.none { it.equals(t, ignoreCase = true) }) {
                                    onAjustes(ajustes.copy(tallas = ajustes.tallas + t))
                                }
                                nuevaTalla = ""
                            },
                            Modifier.weight(1f),
                        )
                        BotonSecundario(
                            "Restaurar",
                            Icons.Filled.Refresh,
                            { onAjustes(ajustes.copy(tallas = TALLAS_INICIALES)) },
                            Modifier.weight(1f),
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Próximo pedido: ${numeroPedidoTexto(proximo)}",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = {
                            onReiniciarNumeracion()
                            proximo = 1
                        }) { Text("Reiniciar a #001", color = Rosa) }
                    }
                }

                // Pantalla del local
                Tarjeta("Pantalla del local") {
                    Text("Volver al carrusel si nadie toca la pantalla", style = MaterialTheme.typography.bodyLarge)
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(20, 30, 45, 60, 120).forEach { s ->
                            Opcion(if (s < 60) "$s s" else "${s / 60} min", ajustes.inactividadSeg == s) {
                                onAjustes(ajustes.copy(inactividadSeg = s))
                            }
                        }
                    }

                    FilaSwitch(
                        titulo = "Modo kiosco",
                        detalle = "El cliente no puede salir de la app",
                        activo = ajustes.modoKiosco,
                    ) { onAjustes(ajustes.copy(modoKiosco = it)) }

                    if (ajustes.modoKiosco) {
                        Text(
                            "1. Toca «Elegir app de inicio» y escoge Estampados USB. Así se abre sola al encender " +
                                "el equipo y el botón de inicio siempre vuelve aquí.\n" +
                                "2. La pantalla queda fijada. Para mayor seguridad, en Ajustes de Android activa " +
                                "«Fijar aplicaciones» y «Pedir PIN para dejar de fijar».\n" +
                                "3. Para usar el equipo normal, apaga el modo kiosco aquí.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSuave,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            BotonSecundario("Elegir app de inicio", null, onElegirAppInicio, Modifier.weight(1f))
                            BotonSecundario("Ajustes de Android", Icons.Filled.Settings, onAbrirAjustesAndroid, Modifier.weight(1f))
                        }
                    }
                }

                // Actualizaciones
                Tarjeta("Actualizaciones") {
                    Text("Versión instalada: ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyLarge)
                    val nueva = actualizacion.disponible
                    val progreso = actualizacion.progreso
                    val archivo = actualizacion.archivo
                    when {
                        progreso != null -> {
                            Text("Descargando versión ${nueva?.version ?: ""}… ${(progreso * 100).roundToInt()} %")
                            LinearProgressIndicator(
                                progress = { progreso },
                                color = Rosa,
                                trackColor = SuperficieAlta,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        archivo != null -> {
                            Text("Versión ${nueva?.version ?: ""} descargada.", color = Color(0xFF86EFAC))
                            BotonGradiente("Instalar ahora", Icons.Filled.Check, { onInstalarActualizacion(archivo) }, Modifier.fillMaxWidth())
                        }
                        nueva != null -> {
                            Text("¡Hay una versión nueva: ${nueva.version}!", color = Color(0xFF86EFAC), fontWeight = FontWeight.Bold)
                            BotonGradiente("Descargar e instalar", Icons.Filled.Refresh, onDescargarActualizacion, Modifier.fillMaxWidth())
                        }
                        else -> {
                            BotonSecundario(
                                if (actualizacion.buscando) "Buscando…" else "Buscar actualización",
                                Icons.Filled.Refresh,
                                onBuscarActualizacion,
                                Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    actualizacion.mensaje?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = TextoSuave) }
                }

                // Memoria
                Tarjeta("Memoria USB") {
                    Text("$totalFotos diseños cargados", style = MaterialTheme.typography.bodyLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BotonSecundario("Recargar", Icons.Filled.Refresh, onRecargar, Modifier.weight(1f))
                        BotonSecundario("Cambiar memoria", null, onCambiarMemoria, Modifier.weight(1f))
                    }
                }

                // Seguridad
                Tarjeta("Seguridad") {
                    CambiarPin(onCambiarPin)
                }

                Text(
                    "Para volver a entrar aquí: toca 5 veces seguidas la esquina superior izquierda de la pantalla.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSuave,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun Tarjeta(titulo: String, contenido: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Superficie)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            titulo.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = Rosa,
            letterSpacing = 1.5.sp,
        )
        contenido()
    }
}

@Composable
private fun FilaSwitch(titulo: String, detalle: String, activo: Boolean, onCambio: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.bodyLarge)
            Text(detalle, style = MaterialTheme.typography.bodySmall, color = TextoSuave)
        }
        Switch(
            checked = activo,
            onCheckedChange = onCambio,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Violeta,
                uncheckedThumbColor = TextoSuave,
                uncheckedTrackColor = SuperficieAlta,
                uncheckedBorderColor = Color.White.copy(alpha = 0.2f),
            ),
        )
    }
}

@Composable
private fun CambiarPin(onCambiarPin: (String) -> Unit) {
    var nuevo by remember { mutableStateOf("") }
    var repetir by remember { mutableStateOf("") }
    var aviso by remember { mutableStateOf<String?>(null) }
    var exito by remember { mutableStateOf(false) }

    Text("Cambiar PIN (de 4 a 8 números)", style = MaterialTheme.typography.bodyLarge)
    CampoPin("PIN nuevo", nuevo) {
        nuevo = it
        aviso = null
    }
    CampoPin("Repite el PIN", repetir) {
        repetir = it
        aviso = null
    }
    aviso?.let {
        Text(it, color = if (exito) Color(0xFF86EFAC) else Color(0xFFFCA5A5))
    }
    BotonGradiente(
        texto = "Guardar PIN",
        icono = Icons.Filled.Lock,
        onClick = {
            when {
                nuevo.length < 4 -> {
                    exito = false
                    aviso = "El PIN debe tener al menos 4 números"
                }
                nuevo != repetir -> {
                    exito = false
                    aviso = "Los PIN no coinciden"
                }
                else -> {
                    onCambiarPin(nuevo)
                    nuevo = ""
                    repetir = ""
                    exito = true
                    aviso = "PIN actualizado correctamente"
                }
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ChipTalla(talla: String, onQuitar: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(SuperficieAlta)
            .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(talla, color = Color.White, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(6.dp))
        Box(
            Modifier
                .size(28.dp)
                .clip(CircleShape)
                .clickable(onClick = onQuitar),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.Close, contentDescription = "Quitar talla $talla", tint = TextoSuave, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun CampoTexto(
    etiqueta: String,
    valor: String,
    tipoTeclado: KeyboardType = KeyboardType.Text,
    onCambio: (String) -> Unit,
) {
    OutlinedTextField(
        value = valor,
        onValueChange = { onCambio(it.take(60)) },
        label = { Text(etiqueta) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = tipoTeclado),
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
}

@Composable
private fun CampoPin(etiqueta: String, valor: String, onCambio: (String) -> Unit) {
    OutlinedTextField(
        value = valor,
        onValueChange = { onCambio(it.filter(Char::isDigit).take(8)) },
        label = { Text(etiqueta) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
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
}
