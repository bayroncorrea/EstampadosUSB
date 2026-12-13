package com.estampados.usbgaleria

import android.app.ActivityManager
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.usb.UsbManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import java.io.File
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** Acciones que necesitan a Android (abrir selectores, compartir, ajustes). */
class AccionesSistema(
    val elegirMemoria: () -> Unit,
    val elegirLogo: () -> Unit,
    val enviar: (Foto) -> Unit,
    val elegirAppInicio: () -> Unit,
    val abrirAjustesAndroid: () -> Unit,
    val abrirEnlace: (String) -> Unit,
    val instalarApk: (File) -> Unit,
)

class MainActivity : ComponentActivity() {

    private val vm: GaleriaViewModel by viewModels()

    /** Abre el selector de Android para escoger la memoria USB. */
    private val elegirMemoria =
        registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            if (uri != null) {
                try {
                    // Guarda el permiso para no tener que elegirla cada vez
                    contentResolver.takePersistableUriPermission(
                        uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: SecurityException) {
                }
                vm.usarMemoria(uri)
            }
        }

    /** Selector de imagen para el logo del negocio. */
    private val elegirLogo =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) vm.guardarLogo(uri)
        }

    /** Detecta cuando se conecta o quita una memoria USB. */
    private val receptorUsb = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                UsbManager.ACTION_USB_DEVICE_ATTACHED,
                UsbManager.ACTION_USB_DEVICE_DETACHED -> vm.cargar(esperarMontaje = true)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        pantallaCompleta()

        val filtro = IntentFilter().apply {
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
        }
        ContextCompat.registerReceiver(this, receptorUsb, filtro, ContextCompat.RECEIVER_NOT_EXPORTED)

        val acciones = AccionesSistema(
            elegirMemoria = {
                soltarPantalla()
                elegirMemoria.launch(null)
            },
            elegirLogo = {
                soltarPantalla()
                elegirLogo.launch(arrayOf("image/*"))
            },
            enviar = ::enviarDiseno,
            elegirAppInicio = ::abrirElegirAppInicio,
            abrirAjustesAndroid = {
                soltarPantalla()
                abrir(Intent(Settings.ACTION_SETTINGS))
            },
            abrirEnlace = { url ->
                soltarPantalla()
                abrir(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            },
            instalarApk = ::instalarApk,
        )

        setContent {
            val ajustes by vm.ajustes.collectAsStateWithLifecycle()
            LaunchedEffect(ajustes.modoKiosco) { aplicarModoKiosco(ajustes.modoKiosco) }

            TemaEstampados {
                App(vm = vm, acciones = acciones)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == UsbManager.ACTION_USB_DEVICE_ATTACHED) {
            vm.cargar(esperarMontaje = true)
        }
    }

    override fun onResume() {
        super.onResume()
        pantallaCompleta()
        if (vm.ajustes.value.modoKiosco) fijarPantalla()
        vm.recargarSiHaceFalta()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) pantallaCompleta()
    }

    override fun onDestroy() {
        unregisterReceiver(receptorUsb)
        super.onDestroy()
    }

    /** Oculta barras de estado y navegación (modo exhibición). */
    private fun pantallaCompleta() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    // -----------------------------------------------------------------------
    // Modo kiosco
    // -----------------------------------------------------------------------

    /**
     * Activa o desactiva el modo kiosco:
     * - la app aparece como "app de inicio" (se abre sola al encender y con el botón de inicio)
     * - la pantalla queda fijada para que el cliente no salga de la app
     */
    private fun aplicarModoKiosco(activo: Boolean) {
        val estado = if (activo) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        try {
            packageManager.setComponentEnabledSetting(
                ComponentName(this, "com.estampados.usbgaleria.InicioKiosco"),
                estado,
                PackageManager.DONT_KILL_APP,
            )
        } catch (_: Exception) {
        }
        if (activo) fijarPantalla() else soltarPantalla()
    }

    private fun fijarPantalla() {
        val am = getSystemService(ActivityManager::class.java) ?: return
        if (am.lockTaskModeState == ActivityManager.LOCK_TASK_MODE_NONE) {
            try {
                startLockTask()
            } catch (_: Exception) {
            }
        }
    }

    /** Suelta la pantalla un momento para poder abrir otra app (compartir, selectores…). */
    private fun soltarPantalla() {
        val am = getSystemService(ActivityManager::class.java) ?: return
        if (am.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE) {
            try {
                stopLockTask()
            } catch (_: Exception) {
            }
        }
    }

    private fun abrirElegirAppInicio() {
        soltarPantalla()
        try {
            startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
        } catch (_: ActivityNotFoundException) {
            abrir(Intent(Settings.ACTION_SETTINGS))
        }
    }

    private fun abrir(intent: Intent) {
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, "No se pudo abrir", Toast.LENGTH_SHORT).show()
        }
    }

    // -----------------------------------------------------------------------
    // Actualizaciones
    // -----------------------------------------------------------------------

    /** Abre el instalador de Android con el APK descargado. */
    private fun instalarApk(archivo: File) {
        soltarPantalla()
        if (!packageManager.canRequestPackageInstalls()) {
            Toast.makeText(
                this,
                "Activa «Permitir de esta fuente» y vuelve a tocar «Instalar ahora»",
                Toast.LENGTH_LONG,
            ).show()
            abrir(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName"))
            )
            return
        }
        val uri = FileProvider.getUriForFile(this, "$packageName.archivos", archivo)
        val instalar = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        abrir(instalar)
    }

    // -----------------------------------------------------------------------
    // Enviar diseño
    // -----------------------------------------------------------------------

    /** Envía el diseño escogido a otra app (WhatsApp, correo, app de la impresora, etc.). */
    private fun enviarDiseno(foto: Foto) {
        soltarPantalla()
        val tipo = contentResolver.getType(foto.uri) ?: "image/*"
        val envio = Intent(Intent.ACTION_SEND).apply {
            type = tipo
            putExtra(Intent.EXTRA_STREAM, foto.uri)
            putExtra(Intent.EXTRA_TEXT, "Diseño para estampar: ${foto.archivo}")
            clipData = ClipData.newRawUri(foto.archivo, foto.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            startActivity(Intent.createChooser(envio, "Enviar diseño para estampar"))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, "No hay apps para enviar la imagen", Toast.LENGTH_SHORT).show()
        }
    }
}
