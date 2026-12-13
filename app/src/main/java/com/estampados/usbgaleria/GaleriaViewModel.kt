package com.estampados.usbgaleria

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

/** Efectos de paso entre una imagen y la siguiente. */
enum class Transicion(val etiqueta: String) {
    DESLIZAR("Deslizar"),
    DESVANECER("Desvanecer"),
    ZOOM("Zoom"),
    CUBO("Cubo 3D"),
    PROFUNDIDAD("Profundidad"),
    VOLTEAR("Voltear"),
    ALEATORIA("Aleatoria"),
}

/** Opciones que solo cambia el administrador. */
data class Ajustes(
    val intervaloSeg: Int = 4,
    val mostrarNombre: Boolean = false,
    val aleatorio: Boolean = false,
    val transicion: Transicion = Transicion.DESLIZAR,
    val duracionTransicionMs: Int = 900,
    // Pantalla del local
    val inactividadSeg: Int = 45,
    val modoKiosco: Boolean = false,
    // Datos del negocio
    val mostrarNegocio: Boolean = true,
    val mostrarContacto: Boolean = true,
    val mostrarQr: Boolean = true,
    val nombreNegocio: String = "",
    val whatsapp: String = "",
    val infoExtra: String = "",
    val logo: String? = null, // ruta del logo copiado dentro de la app
    val tamanoLogo: Int = 48, // en dp
    // Pedidos
    val tallas: List<String> = TALLAS_INICIALES,
)

val TALLAS_INICIALES = listOf("S", "M", "L", "XL", "XXL")

data class EstadoGaleria(
    val memoria: Uri? = null,
    val cargando: Boolean = false,
    val fotos: List<Foto> = emptyList(),
    val mensaje: String? = null,
)

class GaleriaViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = app.getSharedPreferences("config", Context.MODE_PRIVATE)

    private val _estado = MutableStateFlow(
        EstadoGaleria(memoria = prefs.getString(CLAVE_MEMORIA, null)?.let(Uri::parse))
    )
    val estado = _estado.asStateFlow()

    private var trabajo: Job? = null

    // ---------------- Ajustes del administrador ----------------

    private val _ajustes = MutableStateFlow(
        Ajustes(
            intervaloSeg = prefs.getInt("intervalo", 4),
            mostrarNombre = prefs.getBoolean("mostrar_nombre_v2", false),
            aleatorio = prefs.getBoolean("aleatorio", false),
            transicion = runCatching {
                Transicion.valueOf(prefs.getString("transicion", null) ?: Transicion.DESLIZAR.name)
            }.getOrDefault(Transicion.DESLIZAR),
            duracionTransicionMs = prefs.getInt("duracion_transicion", 900),
            inactividadSeg = prefs.getInt("inactividad", 45),
            modoKiosco = prefs.getBoolean("modo_kiosco", false),
            mostrarNegocio = prefs.getBoolean("mostrar_negocio", true),
            mostrarContacto = prefs.getBoolean("mostrar_contacto", true),
            mostrarQr = prefs.getBoolean("mostrar_qr", true),
            nombreNegocio = prefs.getString("nombre_negocio", "") ?: "",
            whatsapp = prefs.getString("whatsapp", "") ?: "",
            infoExtra = prefs.getString("info_extra", "") ?: "",
            logo = prefs.getString("logo", null)?.takeIf { File(it).exists() },
            tamanoLogo = prefs.getInt("tamano_logo", 48),
            tallas = prefs.getString("tallas", null)
                ?.split("|")?.filter { it.isNotBlank() }
                ?: TALLAS_INICIALES,
        )
    )
    val ajustes = _ajustes.asStateFlow()

    fun guardarAjustes(a: Ajustes) {
        _ajustes.value = a
        prefs.edit()
            .putInt("intervalo", a.intervaloSeg)
            .putBoolean("mostrar_nombre_v2", a.mostrarNombre)
            .putBoolean("aleatorio", a.aleatorio)
            .putString("transicion", a.transicion.name)
            .putInt("duracion_transicion", a.duracionTransicionMs)
            .putInt("inactividad", a.inactividadSeg)
            .putBoolean("modo_kiosco", a.modoKiosco)
            .putBoolean("mostrar_negocio", a.mostrarNegocio)
            .putBoolean("mostrar_contacto", a.mostrarContacto)
            .putBoolean("mostrar_qr", a.mostrarQr)
            .putString("nombre_negocio", a.nombreNegocio)
            .putString("whatsapp", a.whatsapp)
            .putString("info_extra", a.infoExtra)
            .putString("logo", a.logo)
            .putInt("tamano_logo", a.tamanoLogo)
            .putString("tallas", a.tallas.joinToString("|"))
            .apply()
    }

    /** Copia el logo dentro de la app, así no depende de la USB ni de la galería. */
    fun guardarLogo(uri: Uri) {
        viewModelScope.launch {
            val ruta = withContext(Dispatchers.IO) {
                val app = getApplication<Application>()
                val destino = File(app.filesDir, "logo_${System.currentTimeMillis()}")
                try {
                    val entrada = app.contentResolver.openInputStream(uri) ?: return@withContext null
                    entrada.use { e -> destino.outputStream().use { s -> e.copyTo(s) } }
                    app.filesDir.listFiles()
                        ?.filter { it.name.startsWith("logo_") && it.name != destino.name }
                        ?.forEach { it.delete() }
                    destino.absolutePath
                } catch (e: Exception) {
                    null
                }
            }
            if (ruta != null) guardarAjustes(_ajustes.value.copy(logo = ruta))
        }
    }

    // ---------------- Numeración de pedidos ----------------

    /** Número que tendrá el próximo pedido. */
    fun proximoNumeroPedido(): Int = prefs.getInt("num_pedido", 1)

    /** Devuelve el número para este pedido y deja listo el siguiente. */
    fun tomarNumeroPedido(): Int {
        val numero = proximoNumeroPedido()
        prefs.edit().putInt("num_pedido", numero + 1).apply()
        return numero
    }

    fun reiniciarNumeracion() {
        prefs.edit().putInt("num_pedido", 1).apply()
    }

    fun quitarLogo() {
        _ajustes.value.logo?.let { File(it).delete() }
        guardarAjustes(_ajustes.value.copy(logo = null))
    }

    fun pinValido(pin: String): Boolean =
        hash(pin) == (prefs.getString("pin", null) ?: hash(PIN_INICIAL))

    fun cambiarPin(pin: String) {
        prefs.edit().putString("pin", hash(pin)).apply()
    }

    private fun hash(texto: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest("estampados:$texto".toByteArray())
            .joinToString("") { "%02x".format(it) }

    // ---------------- Actualizaciones ----------------

    private val _actualizacion = MutableStateFlow(EstadoActualizacion())
    val actualizacion = _actualizacion.asStateFlow()

    /** Pregunta a GitHub si hay una versión nueva. */
    fun buscarActualizacion(manual: Boolean = true) {
        if (_actualizacion.value.buscando || _actualizacion.value.progreso != null) return
        viewModelScope.launch {
            _actualizacion.update { it.copy(buscando = true, mensaje = null) }
            try {
                val nueva = withContext(Dispatchers.IO) { Actualizador.buscar(BuildConfig.VERSION_NAME) }
                _actualizacion.update {
                    it.copy(
                        buscando = false,
                        disponible = nueva,
                        archivo = if (nueva == null) null else it.archivo,
                        mensaje = if (nueva == null && manual) "Ya tienes la última versión." else null,
                    )
                }
            } catch (e: Exception) {
                _actualizacion.update {
                    it.copy(buscando = false, mensaje = if (manual) "No se pudo revisar (¿hay internet?)." else null)
                }
            }
        }
    }

    /** Descarga la versión nueva; al terminar queda lista para instalar. */
    fun descargarActualizacion() {
        val nueva = _actualizacion.value.disponible ?: return
        if (_actualizacion.value.progreso != null) return
        viewModelScope.launch {
            _actualizacion.update { it.copy(progreso = 0f, mensaje = null, archivo = null) }
            try {
                val archivo = withContext(Dispatchers.IO) {
                    Actualizador.descargar(getApplication(), nueva.urlApk) { p ->
                        _actualizacion.update { it.copy(progreso = p) }
                    }
                }
                _actualizacion.update { it.copy(progreso = null, archivo = archivo) }
            } catch (e: Exception) {
                _actualizacion.update { it.copy(progreso = null, mensaje = "La descarga falló. Intenta otra vez.") }
            }
        }
    }

    init {
        if (_estado.value.memoria != null) cargar()
        // Revisa actualizaciones al abrir y luego cada 6 horas
        viewModelScope.launch {
            delay(5_000)
            while (true) {
                buscarActualizacion(manual = false)
                delay(6 * 60 * 60 * 1000L)
            }
        }
    }

    /** El usuario eligió la memoria USB en el selector de Android. */
    fun usarMemoria(uri: Uri) {
        prefs.edit().putString(CLAVE_MEMORIA, uri.toString()).apply()
        _estado.update { it.copy(memoria = uri, fotos = emptyList(), mensaje = null) }
        cargar()
    }

    /**
     * Lee las fotos de la memoria. Si se acaba de conectar/desconectar algo,
     * espera un poco a que Android la monte y reintenta varias veces.
     */
    fun cargar(esperarMontaje: Boolean = false) {
        val memoria = _estado.value.memoria ?: return
        trabajo?.cancel()
        trabajo = viewModelScope.launch {
            _estado.update { it.copy(cargando = true, mensaje = null) }
            if (esperarMontaje) delay(2500)

            repeat(4) {
                try {
                    val fotos = withContext(Dispatchers.IO) {
                        UsbFotos.cargar(getApplication(), memoria)
                    }
                    _estado.update {
                        it.copy(
                            cargando = false,
                            fotos = fotos,
                            mensaje = if (fotos.isEmpty()) "No encontré imágenes en esta memoria." else null,
                        )
                    }
                    return@launch
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    delay(1500)
                }
            }

            _estado.update {
                it.copy(
                    cargando = false,
                    fotos = emptyList(),
                    mensaje = "No puedo leer la memoria USB. Revisa que esté conectada " +
                        "o elígela de nuevo (si es otra memoria, hay que elegirla otra vez).",
                )
            }
        }
    }

    /** Al volver a la app: si no hay fotos, intenta leer otra vez. */
    fun recargarSiHaceFalta() {
        val s = _estado.value
        if (s.memoria != null && s.fotos.isEmpty() && !s.cargando) cargar()
    }

    private companion object {
        const val CLAVE_MEMORIA = "memoria_usb"
        const val PIN_INICIAL = "1234"
    }
}
