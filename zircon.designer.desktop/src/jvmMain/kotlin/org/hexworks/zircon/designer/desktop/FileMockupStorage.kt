package org.hexworks.zircon.designer.desktop

import org.hexworks.zircon.designer.io.MockupStorage
import java.io.File

/**
 * Reads and writes the designer's files on disk. A relative path is resolved against
 * [baseDirectory], the directory the designer was started in.
 */
class FileMockupStorage(private val baseDirectory: File = File("").absoluteFile) : MockupStorage {

    override fun read(path: String): ByteArray = resolve(path).readBytes()

    override fun write(path: String, bytes: ByteArray) {
        val file = resolve(path)
        file.parentFile?.mkdirs()
        file.writeBytes(bytes)
    }

    private fun resolve(path: String): File {
        val file = File(path)
        return if (file.isAbsolute) file else File(baseDirectory, path)
    }
}
