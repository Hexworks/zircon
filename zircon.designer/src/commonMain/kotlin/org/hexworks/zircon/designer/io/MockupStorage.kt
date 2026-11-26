package org.hexworks.zircon.designer.io

/**
 * Where the designer reads and writes files. The app itself is common code without file
 * access, so the launcher supplies this for its platform. Both functions throw when the
 * file cannot be read or written; the app shows the message.
 */
interface MockupStorage {

    fun read(path: String): ByteArray

    fun write(path: String, bytes: ByteArray)
}
