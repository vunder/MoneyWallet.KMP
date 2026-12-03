package ru.alexeystarchikov.moneywallet.dataImport

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.sizeOf
import kotlinx.cinterop.usePinned
import platform.zlib.Z_OK
import platform.zlib.Z_STREAM_END
import platform.zlib.inflate
import platform.zlib.inflateEnd
import platform.zlib.inflateInit2_
import platform.zlib.z_stream
import platform.zlib.zlibVersion
import platform.zlib.Z_FINISH

@OptIn(ExperimentalForeignApi::class)
internal actual fun inflateRaw(data: ByteArray, uncompressedSize: Int): ByteArray {
    val out = ByteArray(uncompressedSize)
    if (uncompressedSize == 0) return out
    memScoped {
        val stream = alloc<z_stream>()
        stream.zalloc = null; stream.zfree = null; stream.opaque = null // zlib reads these; alloc is not zeroed
        // -15 window bits = raw deflate, as stored in zip entries
        require(inflateInit2_(stream.ptr, -15, zlibVersion(), sizeOf<z_stream>().toInt()) == Z_OK) { "zlib init failed" }
        try {
            data.usePinned { input ->
                out.usePinned { output ->
                    stream.next_in = input.addressOf(0).reinterpret()
                    stream.avail_in = data.size.toUInt()
                    stream.next_out = output.addressOf(0).reinterpret()
                    stream.avail_out = uncompressedSize.toUInt()
                    val result = inflate(stream.ptr, Z_FINISH)
                    require(result == Z_STREAM_END) { "Corrupt deflate data ($result)" }
                }
            }
        } finally {
            inflateEnd(stream.ptr)
        }
    }
    return out
}
