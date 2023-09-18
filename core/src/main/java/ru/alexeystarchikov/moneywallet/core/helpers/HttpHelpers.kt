package ru.alexeystarchikov.moneywallet.core.helpers

import okhttp3.Request
import okhttp3.ResponseBody
import okio.Buffer
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets

//fun RequestBody.readString(): String {
//    val buffer = Buffer()
//    this.writeTo(buffer)
//
//    return buffer.readUtf8()
//}

fun Request.readBodyString(): String {
    val copy = this.newBuilder().build()
    val buffer = Buffer()
    copy.body?.writeTo(buffer)

    return buffer.readUtf8()
}

fun ResponseBody.readString(): String {
    val source = this.source()
    source.request(Long.MAX_VALUE) // Buffer the entire body.
    val contentType = this.contentType()
    val charset: Charset = contentType?.charset(StandardCharsets.UTF_8) ?: StandardCharsets.UTF_8

    return source.buffer.clone().readString(charset)
}

fun ResponseBody.readByteArray(): ByteArray {
    val source = this.source()
    source.request(Long.MAX_VALUE) // Buffer the entire body.

    return source.buffer.clone().readByteArray()
}
