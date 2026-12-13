package com.estampados.usbgaleria

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import java.text.Normalizer
import java.util.Locale

/** Una imagen encontrada en la memoria USB. */
data class Foto(
    val nombre: String,   // nombre sin extensión, para mostrar
    val archivo: String,  // nombre completo del archivo
    val carpeta: String,  // carpeta dentro de la memoria ("" si está en la raíz)
    val uri: Uri,
) {
    /** Texto normalizado (sin tildes, minúsculas) para buscar por nombre y carpeta. */
    val clave: String = normalizar("$carpeta $archivo")
}

/** Quita tildes y pasa a minúsculas: "Diseño Fútbol" -> "diseno futbol". */
fun normalizar(texto: String): String =
    Normalizer.normalize(texto, Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .lowercase(Locale.ROOT)

/** Filtra las fotos: todas las palabras escritas deben aparecer en el nombre o carpeta. */
fun List<Foto>.buscar(consulta: String): List<Foto> {
    val palabras = normalizar(consulta)
        .split(Regex("[\\s_\\-.]+"))
        .filter { it.isNotBlank() }
    if (palabras.isEmpty()) return this
    return filter { foto -> palabras.all { foto.clave.contains(it) } }
}

/** Lee todas las imágenes de la memoria USB (incluye subcarpetas). */
object UsbFotos {

    private val EXTENSIONES = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif")
    private const val PROFUNDIDAD_MAXIMA = 12

    fun cargar(context: Context, memoria: Uri): List<Foto> {
        val resultado = mutableListOf<Foto>()
        val raiz = DocumentsContract.getTreeDocumentId(memoria)
        recorrer(context.contentResolver, memoria, raiz, "", resultado, 0)
        return resultado.sortedWith(compareBy({ normalizar(it.carpeta) }, { normalizar(it.archivo) }))
    }

    private fun recorrer(
        cr: ContentResolver,
        memoria: Uri,
        carpetaId: String,
        ruta: String,
        salida: MutableList<Foto>,
        nivel: Int,
    ) {
        if (nivel > PROFUNDIDAD_MAXIMA) return
        val hijos = DocumentsContract.buildChildDocumentsUriUsingTree(memoria, carpetaId)
        val columnas = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
        )
        val cursor = cr.query(hijos, columnas, null, null, null)
            ?: throw IllegalStateException("No se pudo leer la memoria USB")

        cursor.use { c ->
            while (c.moveToNext()) {
                val id = c.getString(0) ?: continue
                val nombre = c.getString(1) ?: continue
                val tipo = c.getString(2) ?: ""
                if (nombre.startsWith(".")) continue // archivos ocultos / basura de macOS

                if (tipo == DocumentsContract.Document.MIME_TYPE_DIR) {
                    if (nombre.equals("System Volume Information", ignoreCase = true)) continue
                    val subRuta = if (ruta.isEmpty()) nombre else "$ruta/$nombre"
                    recorrer(cr, memoria, id, subRuta, salida, nivel + 1)
                } else {
                    val ext = nombre.substringAfterLast('.', "").lowercase(Locale.ROOT)
                    if (tipo.startsWith("image/") || ext in EXTENSIONES) {
                        salida += Foto(
                            nombre = nombre.substringBeforeLast('.'),
                            archivo = nombre,
                            carpeta = ruta,
                            uri = DocumentsContract.buildDocumentUriUsingTree(memoria, id),
                        )
                    }
                }
            }
        }
    }
}
