package ru.alexeystarchikov.moneywallet.dataImport

import java.util.zip.Inflater

internal actual fun inflateRaw(data: ByteArray, uncompressedSize: Int): ByteArray {
    val inflater = Inflater(true)
    try {
        inflater.setInput(data)
        val out = ByteArray(uncompressedSize)
        var n = 0
        while (n < uncompressedSize && !inflater.finished()) {
            val read = inflater.inflate(out, n, uncompressedSize - n)
            require(read > 0 || !inflater.needsInput()) { "Truncated deflate data" }
            n += read
        }
        return out
    } finally {
        inflater.end()
    }
}
