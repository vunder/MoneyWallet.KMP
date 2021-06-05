package ru.alexeystarchikov.moneywallet.dotmim.sync

import android.util.Base64
import androidx.preference.PreferenceManager
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.encodeToJsonElement
import org.junit.Assert
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.ArgumentMatchers
import org.mockito.ArgumentMatchers.anyInt
import org.mockito.ArgumentMatchers.anyString
import org.mockito.Mockito
import org.powermock.api.mockito.PowerMockito
import org.powermock.core.classloader.annotations.PrepareForTest
import org.powermock.modules.junit4.PowerMockRunner
import ru.alexeystarchikov.moneywallet.BuildConfig
import java.util.*

@RunWith(PowerMockRunner::class)
@PrepareForTest(Base64::class)
class PrimitiveSerializerUnitTest {
    @Test
    fun `should return ByteArray for base64`() {
        val data = arrayOf<Byte>(1, 2, 3, 4, 5, 6, 7, 8, 9, 10).toByteArray()
        val input = "AQIDBAUGBwgJCg=="
        val decoderMock = Mockito.mock(JsonDecoder::class.java)
        val element = Json.encodeToJsonElement(input)
        Mockito.`when`(decoderMock.decodeJsonElement()).thenReturn(element)

        PowerMockito.mockStatic(Base64::class.java)
        Mockito.`when`(Base64.decode(anyString(), anyInt())).thenReturn(data)

        val result = PrimitiveSerializer.deserialize(decoderMock)
        Assert.assertTrue(result is ByteArray)
        Assert.assertEquals(data, result)
    }

    @Test
    fun `should return UUID for guid in lower-case`() {
        val uuid = UUID.randomUUID()
        val decoderMock = Mockito.mock(JsonDecoder::class.java)
        val element = Json.encodeToJsonElement(uuid.toString().lowercase())
        Mockito.`when`(decoderMock.decodeJsonElement()).thenReturn(element)

        val result = PrimitiveSerializer.deserialize(decoderMock)
        Assert.assertTrue(result is UUID)
        Assert.assertEquals(uuid, result)
    }

    @Test
    fun `should return UUID for guid in upper-case`() {
        val uuid = UUID.randomUUID()
        val decoderMock = Mockito.mock(JsonDecoder::class.java)
        val element = Json.encodeToJsonElement(uuid.toString().uppercase())
        Mockito.`when`(decoderMock.decodeJsonElement()).thenReturn(element)

        val result = PrimitiveSerializer.deserialize(decoderMock)
        Assert.assertTrue(result is UUID)
        Assert.assertEquals(uuid, result)
    }

    @Test
    fun `should return Boolean=true`() {
        val decoderMock = Mockito.mock(JsonDecoder::class.java)
        val element = Json.encodeToJsonElement(true)
        Mockito.`when`(decoderMock.decodeJsonElement()).thenReturn(element)

        val result = PrimitiveSerializer.deserialize(decoderMock)
        Assert.assertTrue(result is Boolean)
        Assert.assertTrue(result as Boolean)
    }

    @Test
    fun `should return Boolean=false`() {
        val decoderMock = Mockito.mock(JsonDecoder::class.java)
        val element = Json.encodeToJsonElement(false)
        Mockito.`when`(decoderMock.decodeJsonElement()).thenReturn(element)

        val result = PrimitiveSerializer.deserialize(decoderMock)
        Assert.assertTrue(result is Boolean)
        Assert.assertFalse(result as Boolean)
    }

    @Test
    fun `should return Int`() {
        val decoderMock = Mockito.mock(JsonDecoder::class.java)
        val element = Json.encodeToJsonElement(14)
        Mockito.`when`(decoderMock.decodeJsonElement()).thenReturn(element)

        val result = PrimitiveSerializer.deserialize(decoderMock)
        Assert.assertTrue(result is Int)
        Assert.assertEquals(14, result)
    }

//    @Test
//    fun `should return Long`() {
//        val decoderMock = Mockito.mock(JsonDecoder::class.java)
//        val element = Json.encodeToJsonElement(14L)
//        Mockito.`when`(decoderMock.decodeJsonElement()).thenReturn(element)
//
//        val result = PrimitiveSerializer.deserialize(decoderMock)
//        Assert.assertTrue(result is Long)
//        Assert.assertEquals(14L, result)
//    }

    @Test
    fun `should return Double`() {
        val decoderMock = Mockito.mock(JsonDecoder::class.java)
        val element = Json.encodeToJsonElement(2.6)
        Mockito.`when`(decoderMock.decodeJsonElement()).thenReturn(element)

        val result = PrimitiveSerializer.deserialize(decoderMock)
        Assert.assertTrue(result is Double)
        Assert.assertEquals(2.6, result)
    }

//    @Test
//    fun `should return Float`() {
//        val decoderMock = Mockito.mock(JsonDecoder::class.java)
//        val element = Json.encodeToJsonElement(2.6f)
//        Mockito.`when`(decoderMock.decodeJsonElement()).thenReturn(element)
//
//        val result = PrimitiveSerializer.deserialize(decoderMock)
//        Assert.assertTrue(result is Float)
//        Assert.assertEquals(2.6f, result)
//    }

    @Test
    fun `should return String`() {
        val decoderMock = Mockito.mock(JsonDecoder::class.java)
        val element = Json.encodeToJsonElement("Foo")
        Mockito.`when`(decoderMock.decodeJsonElement()).thenReturn(element)

        val result = PrimitiveSerializer.deserialize(decoderMock)
        Assert.assertTrue(result is String)
        Assert.assertEquals("Foo", result)
    }
}
