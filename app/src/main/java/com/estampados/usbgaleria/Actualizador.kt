package com.estampados.usbgaleria

import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Una versión nueva publicada en GitHub. */
data class Actualizacion(val version: String, val urlApk: String)

/** Estado de la búsqueda/descarga de actualizaciones (para el panel). */
data class EstadoActualizacion(
    val buscando: Boolean = false,
    val disponible: Actualizacion? = null,
    val progreso: Float? = null,      // 0..1 mientras descarga
    val archivo: File? = null,        // APK descargado, listo para instalar
    val mensaje: String? = null,
)

/**
 * Revisa los "Releases" de GitHub. Para publicar una versión:
 * crear un release con etiqueta vX.Y (igual a versionName) y adjuntar el .apk.
 */
object Actualizador {

    private const val API = "https://api.github.com/repos/bayroncorrea/EstampadosUSB/releases/latest"

    /** Devuelve la actualización si en GitHub hay una versión más nueva que [versionActual]. */
    fun buscar(versionActual: String): Actualizacion? {
        val con = (URL(API).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "EstampadosUSB")
        }
        try {
            if (con.responseCode != 200) throw IOException("GitHub respondió ${con.responseCode}")
            val json = JSONObject(con.inputStream.bufferedReader().use { it.readText() })
            val etiqueta = json.optString("tag_name")
            val archivos = json.optJSONArray("assets") ?: return null
            var url: String? = null
            for (i in 0 until archivos.length()) {
                val a = archivos.getJSONObject(i)
                if (a.optString("name").endsWith(".apk", ignoreCase = true)) {
                    url = a.optString("browser_download_url")
                    break
                }
            }
            if (url.isNullOrEmpty()) return null
            return if (esMasNueva(etiqueta, versionActual)) {
                Actualizacion(etiqueta.trimStart('v', 'V'), url)
            } else {
                null
            }
        } finally {
            con.disconnect()
        }
    }

    /** Compara "v1.2" con "1.1" número por número. */
    fun esMasNueva(nueva: String, actual: String): Boolean {
        val a = numeros(nueva)
        val b = numeros(actual)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    private fun numeros(v: String): List<Int> =
        Regex("\\d+").findAll(v).map { it.value.toIntOrNull() ?: 0 }.toList()
}
