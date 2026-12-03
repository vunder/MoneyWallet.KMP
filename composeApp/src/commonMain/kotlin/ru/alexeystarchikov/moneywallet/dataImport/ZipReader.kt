package ru.alexeystarchikov.moneywallet.dataImport

/** Inflates raw DEFLATE data (no zlib header) of a known uncompressed size. */
internal expect fun inflateRaw(data: ByteArray, uncompressedSize: Int): ByteArray

/**
 * Reads all entries of a zip archive held in memory, by path.
 * shortcut: no ZIP64 or encryption, fine for spreadsheets under 4 GB; upgrade if such files show up.
 */
internal fun readZipEntries(zip: ByteArray): Map<String, ByteArray> {
    fun u16(at: Int) = (zip[at].toInt() and 0xFF) or ((zip[at + 1].toInt() and 0xFF) shl 8)
    fun u32(at: Int) = u16(at).toLong() or (u16(at + 2).toLong() shl 16)

    val eocd = (zip.size - 22 downTo maxOf(0, zip.size - 22 - 0xFFFF)).firstOrNull { u32(it) == 0x06054b50L }
    require(eocd != null) { "Not a zip archive" }
    var at = u32(eocd + 16).toInt()
    return buildMap {
        repeat(u16(eocd + 10)) {
            require(u32(at) == 0x02014b50L) { "Corrupt zip central directory" }
            val method = u16(at + 10)
            val compressedSize = u32(at + 20).toInt()
            val size = u32(at + 24).toInt()
            val nameLength = u16(at + 28)
            val name = zip.decodeToString(at + 46, at + 46 + nameLength)
            val local = u32(at + 42).toInt()
            val start = local + 30 + u16(local + 26) + u16(local + 28)
            val data = zip.copyOfRange(start, start + compressedSize)
            put(name, when (method) {
                0 -> data
                8 -> inflateRaw(data, size)
                else -> throw IllegalArgumentException("Unsupported zip compression $method for $name")
            })
            at += 46 + nameLength + u16(at + 30) + u16(at + 32)
        }
    }
}
