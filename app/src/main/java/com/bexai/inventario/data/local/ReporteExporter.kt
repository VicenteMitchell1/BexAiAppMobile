package com.bexai.inventario.data.local

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File

interface IReporteExporter {
    suspend fun exportarCsv(nombreArchivo: String, contenido: String): Result<String>
}

class MediaStoreReporteExporter(
    private val context: Context
) : IReporteExporter {

    override suspend fun exportarCsv(nombreArchivo: String, contenido: String): Result<String> {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, nombreArchivo)
                    put(MediaStore.MediaColumns.MIME_TYPE, "text/csv")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("No se pudo crear el archivo en MediaStore Downloads")
                resolver.openOutputStream(uri)?.use { stream ->
                    stream.write(contenido.toByteArray(Charsets.UTF_8))
                } ?: throw IllegalStateException("No se pudo abrir flujo de escritura")
                "Downloads/$nombreArchivo"
            } else {
                @Suppress("DEPRECATION")
                val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                if (!downloadsDir.exists()) downloadsDir.mkdirs()
                val archivo = File(downloadsDir, nombreArchivo)
                archivo.writeText(contenido, Charsets.UTF_8)
                archivo.absolutePath
            }
        }
    }
}
