package com.medialarma.app.data.photo

import java.io.File

/**
 * Fotos de los medicamentos guardadas en el teléfono (almacenamiento interno de la app, nadie más las ve):
 * - `photos/{id}.jpg`: la foto (tomada aquí o descargada de la API).
 * - `photos/{id}.pending`: marca de que la foto aún no se sube; SyncManager la sube y quita la marca.
 */
class PhotoFiles(filesDir: File) {

    private val dir = File(filesDir, "photos")

    fun read(id: String): ByteArray? = photo(id).takeIf { it.exists() }?.readBytes()

    /** Guarda la foto; con [pending] = true queda marcada para subirla. */
    fun write(id: String, jpeg: ByteArray, pending: Boolean) {
        dir.mkdirs()
        // Primero a un temporal y luego se renombra: así nunca queda una foto a medio escribir.
        val tmp = File(dir, "${safe(id)}.tmp")
        tmp.writeBytes(jpeg)
        if (!tmp.renameTo(photo(id))) {
            photo(id).writeBytes(jpeg)
            tmp.delete()
        }
        if (pending) marker(id).createNewFile()
    }

    fun isPending(id: String): Boolean = marker(id).exists()

    fun pendingIds(): List<String> =
        dir.listFiles { f -> f.name.endsWith(PENDING_SUFFIX) }.orEmpty().map { it.name.removeSuffix(PENDING_SUFFIX) }

    fun markUploaded(id: String) {
        marker(id).delete()
    }

    /** Borra la copia descargada (por ejemplo, porque cambió en el servidor); nunca una foto sin subir. */
    fun dropCached(id: String) {
        if (!isPending(id)) photo(id).delete()
    }

    fun delete(id: String) {
        marker(id).delete()
        photo(id).delete()
    }

    fun clear() {
        dir.listFiles().orEmpty().forEach { it.delete() }
    }

    private fun photo(id: String) = File(dir, "${safe(id)}.jpg")
    private fun marker(id: String) = File(dir, "${safe(id)}$PENDING_SUFFIX")

    /** Los ids son UUID; esto evita que un id raro se salga de la carpeta. */
    private fun safe(id: String): String {
        require(id.isNotEmpty() && id.all { it.isLetterOrDigit() || it == '-' }) { "Id de medicamento inválido" }
        return id
    }

    private companion object {
        const val PENDING_SUFFIX = ".pending"
    }
}
