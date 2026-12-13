package com.estampados.usbgaleria

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import java.io.File
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.abs
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun App(
    vm: GaleriaViewModel,
    acciones: AccionesSistema,
) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val ajustes by vm.ajustes.collectAsStateWithLifecycle()
    val actualizacion by vm.actualizacion.collectAsStateWithLifecycle()
    var pidiendoPin by remember { mutableStateOf(false) }
    var enAdmin by remember { mutableStateOf(false) }

    // Momento del último toque o tecla, para volver solo al carrusel
    var ultimaActividad by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val registrarActividad = { ultimaActividad = System.currentTimeMillis() }

    // En modo kiosco el botón "atrás" no saca de la app
    BackHandler(enabled = ajustes.modoKiosco) { }

    // PIN y panel se cierran solos si nadie los usa
    LaunchedEffect(pidiendoPin, enAdmin) {
        while (pidiendoPin || enAdmin) {
            delay(1000)
            val limite = if (enAdmin) 120_000L else 30_000L
            if (System.currentTimeMillis() - ultimaActividad > limite) {
                pidiendoPin = false
                enAdmin = false
            }
        }
    }

    Surface(Modifier.fillMaxSize(), color = Fondo, contentColor = Color.White) {
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent(PointerEventPass.Initial)
                            ultimaActividad = System.currentTimeMillis()
                        }
                    }
                }
        ) {
            when {
                estado.fotos.isNotEmpty() -> key(estado.fotos) {
                    Galeria(
                        fotos = estado.fotos,
                        ajustes = ajustes,
                        pausado = pidiendoPin || enAdmin,
                        ultimaActividad = { ultimaActividad },
                        registrarActividad = registrarActividad,
                        tomarNumeroPedido = vm::tomarNumeroPedido,
                        onAbrirEnlace = acciones.abrirEnlace,
                        onAccesoOculto = { pidiendoPin = true },
                    )
                }

                estado.cargando -> PantallaCargando()

                else -> PantallaConectar(
                    hayMemoriaGuardada = estado.memoria != null,
                    mensaje = estado.mensaje,
                    onElegirMemoria = acciones.elegirMemoria,
                    onReintentar = { vm.cargar() },
                    onAccesoOculto = { pidiendoPin = true },
                )
            }

            // Puntito discreto en la esquina secreta: hay una versión nueva
            if (actualizacion.disponible != null && !enAdmin) {
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .safeDrawingPadding()
                        .padding(10.dp)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(Rosa)
                )
            }

            AnimatedVisibility(visible = pidiendoPin, enter = fadeIn(), exit = fadeOut()) {
                PantallaPin(
                    validar = vm::pinValido,
                    onCorrecto = {
                        pidiendoPin = false
                        enAdmin = true
                    },
                    onCancelar = { pidiendoPin = false },
                )
            }

            AnimatedVisibility(
                visible = enAdmin,
                enter = fadeIn() + slideInVertically { it / 8 },
                exit = fadeOut(),
            ) {
                PantallaAdmin(
                    ajustes = ajustes,
                    totalFotos = estado.fotos.size,
                    onAjustes = {
                        registrarActividad()
                        vm.guardarAjustes(it)
                    },
                    onRecargar = { vm.cargar() },
                    onCambiarMemoria = acciones.elegirMemoria,
                    onCambiarPin = vm::cambiarPin,
                    onElegirLogo = acciones.elegirLogo,
                    onQuitarLogo = vm::quitarLogo,
                    onElegirAppInicio = acciones.elegirAppInicio,
                    onAbrirAjustesAndroid = acciones.abrirAjustesAndroid,
                    proximoNumeroPedido = vm.proximoNumeroPedido(),
                    onReiniciarNumeracion = vm::reiniciarNumeracion,
                    actualizacion = actualizacion,
                    onBuscarActualizacion = { vm.buscarActualizacion() },
                    onDescargarActualizacion = vm::descargarActualizacion,
                    onInstalarActualizacion = acciones.instalarApk,
                    onCerrar = { enAdmin = false },
                )
            }
        }
    }

    BackHandler(enabled = pidiendoPin) { pidiendoPin = false }
    BackHandler(enabled = enAdmin) { enAdmin = false }
}

// ---------------------------------------------------------------------------
// Galería: carrusel + buscador + diseño elegido
// ---------------------------------------------------------------------------

@Composable
private fun Galeria(
    fotos: List<Foto>,
    ajustes: Ajustes,
    pausado: Boolean,
    ultimaActividad: () -> Long,
    registrarActividad: () -> Unit,
    tomarNumeroPedido: () -> Int,
    onAbrirEnlace: (String) -> Unit,
    onAccesoOculto: () -> Unit,
) {
    val orden = remember(fotos, ajustes.aleatorio) {
        if (ajustes.aleatorio) fotos.shuffled() else fotos
    }
    val n = orden.size
    // Muchas páginas virtuales para que el carrusel sea "infinito"
    val totalPaginas = if (n > 1) n * 10_000 else 1
    val paginaInicial = if (n > 1) (totalPaginas / 2) - (totalPaginas / 2) % n else 0
    val pager = rememberPagerState(initialPage = paginaInicial) { totalPaginas }

    var buscando by rememberSaveable { mutableStateOf(false) }
    var texto by rememberSaveable { mutableStateOf("") }
    var elegida by remember { mutableStateOf<Foto?>(null) }
    // Resultados de la búsqueda con los que se abrió el diseño (para deslizar entre ellos)
    var resultadosElegidos by remember { mutableStateOf<List<Foto>>(emptyList()) }
    var indiceElegido by remember { mutableIntStateOf(0) }

    // Pedido del cliente actual
    val pedido = remember { mutableStateListOf<ItemPedido>() }
    var nombreCliente by remember { mutableStateOf("") }
    var viendoPedido by remember { mutableStateOf(false) }
    var pedidoListo by remember { mutableStateOf<PedidoListo?>(null) }
    var ultimoPedidoListo by remember { mutableStateOf<PedidoListo?>(null) }
    var aviso by remember { mutableStateOf<String?>(null) }

    val progreso = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val enCarrusel = !buscando && elegida == null && !viendoPedido && pedidoListo == null
    val detenido = !enCarrusel || pausado || n < 2

    /** Deja todo listo para el siguiente cliente. */
    fun reiniciarTodo() {
        elegida = null
        buscando = false
        texto = ""
        viendoPedido = false
        pedidoListo = null
        pedido.clear()
        nombreCliente = ""
    }

    // Si nadie toca la pantalla, vuelve solo al carrusel y borra el pedido a medias
    LaunchedEffect(buscando, elegida != null, viendoPedido, pedidoListo != null, pedido.size, ajustes.inactividadSeg) {
        while (!enCarrusel || pedido.isNotEmpty()) {
            delay(1000)
            // En la pantalla del QR se da más tiempo para escanear
            val limiteSeg = if (pedidoListo != null) maxOf(ajustes.inactividadSeg, 90) else ajustes.inactividadSeg
            if (System.currentTimeMillis() - ultimaActividad() > limiteSeg * 1000L) reiniciarTodo()
        }
    }

    // Aviso corto de "agregado"
    LaunchedEffect(aviso) {
        if (aviso != null) {
            delay(2200)
            aviso = null
        }
    }

    // Transición que se usa en el próximo cambio (si es "Aleatoria", se sortea cada vez)
    val transicionActual = remember(pager.settledPage, ajustes.transicion) {
        if (ajustes.transicion == Transicion.ALEATORIA) {
            Transicion.entries.filter { it != Transicion.ALEATORIA }.random()
        } else {
            ajustes.transicion
        }
    }

    // Avance automático con barra de progreso
    LaunchedEffect(pager.settledPage, detenido, ajustes.intervaloSeg, ajustes.duracionTransicionMs) {
        progreso.snapTo(0f)
        if (detenido) return@LaunchedEffect
        progreso.animateTo(1f, tween(ajustes.intervaloSeg * 1000, easing = LinearEasing))
        pager.animateScrollToPage(
            pager.currentPage + 1,
            animationSpec = tween(ajustes.duracionTransicionMs, easing = FastOutSlowInEasing),
        )
    }

    val cantidadPedido = pedido.sumOf { it.cantidad }

    Box(Modifier.fillMaxSize()) {
        Carrusel(
            fotos = orden,
            pager = pager,
            progreso = { progreso.value },
            transicion = transicionActual,
            ajustes = ajustes,
            mostrarNombre = ajustes.mostrarNombre,
            mostrarControles = enCarrusel,
            cantidadPedido = cantidadPedido,
            onVerPedido = { viendoPedido = true },
            onBuscar = { buscando = true },
            onAccesoOculto = onAccesoOculto,
        )

        AnimatedVisibility(
            visible = buscando,
            enter = fadeIn(tween(250)) + slideInVertically(tween(300)) { it / 10 },
            exit = fadeOut(tween(200)),
        ) {
            PantallaBuscar(
                fotos = fotos,
                texto = texto,
                onTexto = {
                    texto = it
                    registrarActividad()
                },
                cantidadPedido = cantidadPedido,
                onVerPedido = { viendoPedido = true },
                onElegir = { foto ->
                    val lista = fotos.buscar(texto)
                    resultadosElegidos = lista
                    indiceElegido = lista.indexOf(foto).coerceAtLeast(0)
                    elegida = foto
                    // Deja el carrusel parado en ese diseño
                    val indice = orden.indexOf(foto)
                    if (indice >= 0 && n > 1) {
                        val base = pager.currentPage - pager.currentPage % n
                        scope.launch { pager.scrollToPage(base + indice) }
                    }
                },
                onCerrar = { buscando = false },
            )
        }

        AnimatedVisibility(
            visible = elegida != null,
            enter = fadeIn() + scaleIn(initialScale = 0.96f),
            exit = fadeOut(),
        ) {
            if (resultadosElegidos.isNotEmpty()) {
                key(resultadosElegidos, indiceElegido) {
                    PantallaDiseno(
                        fotos = resultadosElegidos,
                        inicial = indiceElegido,
                        tallas = ajustes.tallas,
                        onVolver = { elegida = null },
                        onAgregar = { foto, talla, cantidad ->
                            pedido.agregar(ItemPedido(foto, talla, cantidad))
                            aviso = "Agregado: ${foto.nombre} · Talla $talla"
                            elegida = null
                            buscando = true
                        },
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = viendoPedido,
            enter = fadeIn() + slideInVertically { it / 8 },
            exit = fadeOut(),
        ) {
            PantallaPedido(
                items = pedido,
                nombre = nombreCliente,
                onNombre = {
                    nombreCliente = it
                    registrarActividad()
                },
                whatsappConfigurado = ajustes.whatsapp.count { it.isDigit() } >= 8,
                onQuitar = { i -> if (i in pedido.indices) pedido.removeAt(i) },
                onSeguir = {
                    viendoPedido = false
                    buscando = true
                },
                onFinalizar = {
                    val numero = tomarNumeroPedido()
                    val mensaje = mensajePedido(numero, pedido.toList(), nombreCliente)
                    val listo = PedidoListo(numero, mensaje, enlaceWhatsApp(ajustes.whatsapp, mensaje))
                    ultimoPedidoListo = listo
                    pedidoListo = listo
                    viendoPedido = false
                },
            )
        }

        AnimatedVisibility(
            visible = pedidoListo != null,
            enter = fadeIn() + scaleIn(initialScale = 0.96f),
            exit = fadeOut(),
        ) {
            ultimoPedidoListo?.let { listo ->
                PantallaPedidoListo(
                    pedido = listo,
                    onEnviarDesdeAqui = { onAbrirEnlace(listo.enlace) },
                    onTerminar = { reiniciarTodo() },
                )
            }
        }

        // Aviso "Agregado al pedido"
        AnimatedVisibility(
            visible = aviso != null,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Row(
                Modifier
                    .safeDrawingPadding()
                    .padding(top = 12.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF16A34A))
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(aviso ?: "", color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }

    BackHandler(enabled = buscando && elegida == null && !viendoPedido && pedidoListo == null) { buscando = false }
    BackHandler(enabled = elegida != null) { elegida = null }
    BackHandler(enabled = viendoPedido) { viendoPedido = false }
    BackHandler(enabled = pedidoListo != null) { reiniciarTodo() }
}

@Composable
private fun Carrusel(
    fotos: List<Foto>,
    pager: PagerState,
    progreso: () -> Float,
    transicion: Transicion,
    ajustes: Ajustes,
    mostrarNombre: Boolean,
    mostrarControles: Boolean,
    cantidadPedido: Int,
    onVerPedido: () -> Unit,
    onBuscar: () -> Unit,
    onAccesoOculto: () -> Unit,
) {
    val n = fotos.size
    val contexto = LocalContext.current

    Box(Modifier.fillMaxSize()) {
        HorizontalPager(
            state = pager,
            modifier = Modifier.fillMaxSize(),
            beyondViewportPageCount = 1,
        ) { pagina ->
            val foto = fotos[pagina % n]
            Box(
                Modifier
                    .fillMaxSize()
                    .efectoTransicion(transicion) {
                        // 0 = página en pantalla, -1 = a la izquierda, 1 = a la derecha
                        (pagina - pager.currentPage) - pager.currentPageOffsetFraction
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onBuscar,
                    )
            ) {
                // Fondo difuminado con la misma imagen
                AsyncImage(
                    model = ImageRequest.Builder(contexto).data(foto.uri).size(200).build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(40.dp)
                        .alpha(0.35f),
                )
                AsyncImage(
                    model = foto.uri,
                    contentDescription = foto.nombre,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                )
            }
        }

        if (mostrarControles) {
            BarraProgreso(progreso, Modifier.align(Alignment.TopCenter))

            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xD9000000))))
                    .safeDrawingPadding()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (mostrarNombre) {
                    val actual = fotos[pager.currentPage % n]
                    Text(
                        actual.nombre,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${pager.currentPage % n + 1} de $n",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextoSuave,
                    )
                    Spacer(Modifier.height(16.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BotonGradiente("Buscar diseño", Icons.Filled.Search, onBuscar)
                    if (cantidadPedido > 0) BotonPedido(cantidadPedido, onVerPedido)
                }

                // WhatsApp, horario o redes del negocio
                val contacto = listOfNotNull(
                    ajustes.whatsapp.takeIf { it.isNotBlank() }?.let { "WhatsApp $it" },
                    ajustes.infoExtra.takeIf { it.isNotBlank() },
                ).joinToString("   ·   ")
                if (ajustes.mostrarContacto && contacto.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (ajustes.whatsapp.isNotBlank()) {
                            Icon(Icons.Filled.Phone, contentDescription = null, tint = Rosa, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            contacto,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFD1D5DB),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Logo y nombre del negocio (esquina superior derecha)
            if (ajustes.mostrarNegocio && (ajustes.logo != null || ajustes.nombreNegocio.isNotBlank())) {
                Row(
                    Modifier
                        .align(Alignment.TopEnd)
                        .safeDrawingPadding()
                        .padding(16.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Black.copy(alpha = 0.45f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ajustes.logo?.let { ruta ->
                        AsyncImage(
                            model = File(ruta),
                            contentDescription = "Logo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(ajustes.tamanoLogo.dp)
                                .clip(RoundedCornerShape(12.dp)),
                        )
                    }
                    if (ajustes.logo != null && ajustes.nombreNegocio.isNotBlank()) {
                        Spacer(Modifier.width(10.dp))
                    }
                    if (ajustes.nombreNegocio.isNotBlank()) {
                        Text(
                            ajustes.nombreNegocio,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        EsquinaSecreta(Modifier.align(Alignment.TopStart), onAccesoOculto)
    }
}

/**
 * Aplica el efecto de transición a una página del carrusel.
 * [posicion] va de -1 (saliendo por la izquierda) a 1 (entrando por la derecha).
 */
private fun Modifier.efectoTransicion(transicion: Transicion, posicion: () -> Float): Modifier =
    graphicsLayer {
        val p = posicion().coerceIn(-1f, 1f)
        val a = abs(p)
        when (transicion) {
            Transicion.DESLIZAR, Transicion.ALEATORIA -> Unit

            Transicion.DESVANECER -> {
                translationX = -p * size.width   // se queda en su lugar
                alpha = 1f - a
            }

            Transicion.ZOOM -> {
                val escala = 0.8f + 0.2f * (1f - a)
                scaleX = escala
                scaleY = escala
                alpha = 0.4f + 0.6f * (1f - a)
            }

            Transicion.CUBO -> {
                cameraDistance = 14f * density
                transformOrigin = TransformOrigin(if (p < 0f) 1f else 0f, 0.5f)
                rotationY = 90f * p
            }

            Transicion.PROFUNDIDAD -> {
                if (p > 0f) { // la que entra aparece desde el fondo
                    translationX = -p * size.width
                    alpha = 1f - a
                    val escala = 0.75f + 0.25f * (1f - a)
                    scaleX = escala
                    scaleY = escala
                }
            }

            Transicion.VOLTEAR -> {
                cameraDistance = 14f * density
                translationX = -p * size.width
                rotationY = 180f * p
                alpha = if (a < 0.5f) 1f else 0f
            }
        }
    }

@Composable
private fun BarraProgreso(progreso: () -> Float, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(3.dp)
            .background(Color.White.copy(alpha = 0.08f))
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(progreso().coerceIn(0f, 1f))
                .background(GradientePrincipal)
        )
    }
}

@Composable
private fun PantallaBuscar(
    fotos: List<Foto>,
    texto: String,
    onTexto: (String) -> Unit,
    cantidadPedido: Int,
    onVerPedido: () -> Unit,
    onElegir: (Foto) -> Unit,
    onCerrar: () -> Unit,
) {
    val resultados = remember(fotos, texto) { fotos.buscar(texto) }
    val foco = remember { FocusRequester() }
    val teclado = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        delay(200)
        foco.requestFocus()
    }

    Surface(Modifier.fillMaxSize(), color = Fondo.copy(alpha = 0.97f), contentColor = Color.White) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Buscar diseño",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "${resultados.size} de ${fotos.size} diseños",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextoSuave,
                    )
                }
                if (cantidadPedido > 0) {
                    BotonPedido(cantidadPedido, onVerPedido)
                    Spacer(Modifier.width(12.dp))
                }
                BotonCircular(Icons.Filled.Close, "Cerrar buscador", onCerrar)
            }

            Spacer(Modifier.height(18.dp))

            BarraBusqueda(
                texto = texto,
                onTexto = onTexto,
                onBuscar = { teclado?.hide() },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(foco),
            )

            Spacer(Modifier.height(18.dp))

            if (resultados.isEmpty()) {
                Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = TextoSuave, modifier = Modifier.size(56.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("Sin resultados", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "No hay diseños con “$texto”",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextoSuave,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(160.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(resultados, key = { it.uri.toString() }) { foto ->
                        Miniatura(foto = foto, onClick = {
                            teclado?.hide()
                            onElegir(foto)
                        })
                    }
                }
            }
        }
    }
}

@Composable
private fun Miniatura(foto: Foto, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(0.85f)
            .clip(RoundedCornerShape(22.dp))
            .background(Superficie)
            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(foto.uri)
                .size(500)
                .crossfade(true)
                .build(),
            contentDescription = foto.nombre,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xE6000000))))
                .padding(start = 12.dp, end = 12.dp, top = 28.dp, bottom = 12.dp)
        ) {
            Text(
                foto.nombre,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (foto.carpeta.isNotEmpty()) {
                Text(
                    foto.carpeta,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextoSuave,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun PantallaDiseno(
    fotos: List<Foto>,
    inicial: Int,
    tallas: List<String>,
    onVolver: () -> Unit,
    onAgregar: (foto: Foto, talla: String, cantidad: Int) -> Unit,
) {
    var eligiendoTalla by remember { mutableStateOf(false) }
    val pager = rememberPagerState(initialPage = inicial.coerceIn(0, maxOf(0, fotos.lastIndex))) { fotos.size }
    val scope = rememberCoroutineScope()
    val foto = fotos[pager.currentPage.coerceIn(0, fotos.lastIndex)]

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
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current).data(foto.uri).size(200).build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .blur(50.dp)
                .alpha(0.3f),
        )

        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Encabezado
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BotonCircular(Icons.AutoMirrored.Filled.ArrowBack, "Volver al buscador", onVolver)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (fotos.size > 1) "DISEÑO ${pager.currentPage + 1} DE ${fotos.size}" else "DISEÑO",
                        style = MaterialTheme.typography.labelLarge,
                        color = Rosa,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        foto.nombre,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Diseños del resultado de búsqueda: se deslizan de lado
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 16.dp)
            ) {
                HorizontalPager(
                    state = pager,
                    modifier = Modifier.fillMaxSize(),
                    beyondViewportPageCount = 1,
                ) { pagina ->
                    AsyncImage(
                        model = fotos[pagina].uri,
                        contentDescription = fotos[pagina].nombre,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                if (fotos.size > 1) {
                    if (pager.currentPage > 0) {
                        BotonCircular(
                            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            "Diseño anterior",
                            { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } },
                            Modifier.align(Alignment.CenterStart),
                        )
                    }
                    if (pager.currentPage < fotos.lastIndex) {
                        BotonCircular(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            "Diseño siguiente",
                            { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                            Modifier.align(Alignment.CenterEnd),
                        )
                    }
                }
            }

            if (fotos.size > 1) {
                Text(
                    "Desliza para ver los otros diseños de tu búsqueda",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSuave,
                )
                Spacer(Modifier.height(10.dp))
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth(),
            ) {
                BotonSecundario("Seguir viendo", null, onVolver, Modifier.weight(1f))
                BotonGradiente("Agregar al pedido", Icons.Filled.ShoppingCart, { eligiendoTalla = true }, Modifier.weight(1.3f))
            }
        }

        AnimatedVisibility(visible = eligiendoTalla, enter = fadeIn(), exit = fadeOut()) {
            DialogoAgregar(
                foto = foto,
                tallas = tallas,
                onAgregar = { talla, cantidad ->
                    eligiendoTalla = false
                    onAgregar(foto, talla, cantidad)
                },
                onCancelar = { eligiendoTalla = false },
            )
        }
    }

    BackHandler(enabled = eligiendoTalla) { eligiendoTalla = false }
}

/** Muestra el diseño solo o puesto en la camiseta negra. */
@Composable
private fun ZonaPrevia(
    foto: Foto,
    enCamiseta: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (enCamiseta) {
            CamisetaPrevia(
                foto = foto,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
        } else {
            AsyncImage(
                model = foto.uri,
                contentDescription = foto.nombre,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Pantallas de inicio
// ---------------------------------------------------------------------------

@Composable
private fun PantallaCargando() {
    Column(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator(color = Rosa, trackColor = SuperficieAlta, strokeWidth = 5.dp, modifier = Modifier.size(56.dp))
        Spacer(Modifier.height(20.dp))
        Text("Leyendo diseños de la memoria…", style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun PantallaConectar(
    hayMemoriaGuardada: Boolean,
    mensaje: String?,
    onElegirMemoria: () -> Unit,
    onReintentar: () -> Unit,
    onAccesoOculto: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .size(120.dp)
                    .clip(CircleShape)
                    .background(GradientePrincipal),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = null,
                    modifier = Modifier.size(150.dp),
                )
            }
            Spacer(Modifier.height(24.dp))
            Text(
                "Estampados USB",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "Muestra tus diseños directo desde una memoria",
                style = MaterialTheme.typography.bodyLarge,
                color = TextoSuave,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(28.dp))

            Column(
                Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Superficie)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Paso(1, "Conecta la memoria con un adaptador OTG")
                Paso(2, "Toca «Elegir memoria USB»")
                Paso(3, "Selecciona la memoria y toca «Usar esta carpeta» → «Permitir»")
            }

            if (mensaje != null) {
                Spacer(Modifier.height(16.dp))
                Text(
                    mensaje,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFFCA5A5),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .widthIn(max = 480.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0x33EF4444))
                        .padding(14.dp),
                )
            }

            Spacer(Modifier.height(28.dp))
            BotonGradiente("Elegir memoria USB", null, onElegirMemoria, Modifier.widthIn(min = 260.dp))
            if (hayMemoriaGuardada) {
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onReintentar) {
                    Text("Reintentar con la memoria anterior", color = TextoSuave)
                }
            }
        }

        EsquinaSecreta(Modifier.align(Alignment.TopStart), onAccesoOculto)
    }
}

@Composable
private fun Paso(numero: Int, texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(GradientePrincipal),
            contentAlignment = Alignment.Center,
        ) {
            Text("$numero", fontWeight = FontWeight.Bold, color = Color.White)
        }
        Spacer(Modifier.width(14.dp))
        Text(texto, style = MaterialTheme.typography.bodyLarge)
    }
}
