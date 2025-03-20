package ru.alexeystarchikov.moneywallet

import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import java.io.InputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.CipherOutputStream
import javax.crypto.SecretKey
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

fun String.encrypt(): String = Encryption.encrypt(this)
fun String.decrypt(): String = Encryption.decrypt(this)

@OptIn(ExperimentalEncodingApi::class)
object Encryption {
    const val KEY_DERIVATION_ALGORITHM = "PBKDF2WithHmacSHA1"
    private const val CIPHER_ALGORITHM = "AES/CBC/PKCS7PADDING"
    private const val KEY_LENGTH = 32
    private const val ITERATION_COUNT = 1000
    private val KEY = Base64.decode("0l9mXwgZ8MMRPg1Cc5bFGA+VX0LwkpO9omj86HDfdX4=")
    private val SALT = Base64.decode("0l9mXwgZ8MMRPg1Cc5bFGA==")

    @JvmStatic
    fun encrypt(text: String): String {
        return try {
            val key: SecretKey = SecretKeySpec(KEY, "AES")
            val cipher = Cipher.getInstance(CIPHER_ALGORITHM)
            cipher.init(Cipher.ENCRYPT_MODE, key, IvParameterSpec(SALT))
            val utf8EncryptedData = cipher.doFinal(text.toByteArray())
            Base64.encode(utf8EncryptedData)
        } catch (ex: Exception) {
            ex.printStackTrace()
            text
        }
    }

//    @JvmStatic
//    fun encrypt(inputStream: InputStream): ByteArray? {
//        val cipher: Cipher
//        return try {
//            try {
//                val key: SecretKey = SecretKeySpec(KEY, "AES")
//                cipher = Cipher.getInstance(CIPHER_ALGORITHM)
//                cipher.init(Cipher.ENCRYPT_MODE, key, IvParameterSpec(SALT))
//                val fileData = ByteArray(inputStream.available())
//                var read = 0
//                while (read != fileData.size) {
//                    read += inputStream.read(fileData, read, fileData.size - read)
//                }
//                cipher.doFinal(fileData)
//            } catch (e: OutOfMemoryError) {
//                val properties = hashMapOf(
//                        "InputSize" to inputStream.available().toString()
//                )
//                CrashesHelper.logError(
//                    e,
//                    "Encryption.encrypt(inputStream: InputStream)",
//                    properties
//                )
//                null
//            }
//        } catch (exception: Exception) {
//            exception.printStackTrace()
//            null
//        }
//    }

    @JvmStatic
    fun encrypt(inputStream: InputStream, outputStream: OutputStream): Boolean {
        val cipher: Cipher
        return try {
            try {
                val key: SecretKey = SecretKeySpec(KEY, "AES")
                cipher = Cipher.getInstance(CIPHER_ALGORITHM)
                cipher.init(Cipher.ENCRYPT_MODE, key, IvParameterSpec(SALT))
                val cipherStream = CipherOutputStream(outputStream, cipher)
                val fileData = ByteArray(4096)
                var read: Int
                do {
                    read = inputStream.read(fileData, 0, fileData.size)
                    if (read > 0)
                        cipherStream.write(fileData, 0, read)
                } while (read > 0)
                cipherStream.flush()
                cipherStream.close()
                true
            } catch (e: OutOfMemoryError) {
                val properties = hashMapOf(
                    "InputSize" to inputStream.available().toString()
                )
                CrashesHelper.logError(
                    e,
                    "Encryption.encrypt(inputStream: InputStream)",
                    properties
                )
                false
            }
        } catch (exception: Exception) {
            exception.printStackTrace()
            false
        }
    }

    @JvmStatic
    fun decrypt(encryptedText: String?): String {
        return try {
            if (encryptedText.isNullOrBlank())
                return ""

            val key: SecretKey = SecretKeySpec(KEY, "AES")
            val cipher = Cipher.getInstance(CIPHER_ALGORITHM)
            cipher.init(Cipher.DECRYPT_MODE, key, IvParameterSpec(SALT))
            val utf8DecryptedData = cipher.doFinal(Base64.decode(encryptedText))
            String(utf8DecryptedData, StandardCharsets.UTF_8)
        } catch (ex: Exception) {
            ex.printStackTrace()
            ""
        }
    }

    @JvmStatic
    fun decrypt(inputStream: InputStream, outputStream: OutputStream) {
        decryptStream(inputStream, outputStream, null)
    }

    fun decrypt(inputStream: InputStream, outputStream: OutputStream, progress: Progress?) {
        decryptStream(inputStream, outputStream, progress)
    }

    private fun decryptStream(
        inputStream: InputStream,
        outputStream: OutputStream,
        progress: Progress?
    ) {
        var cipher: Cipher? = null
        try {
            val key: SecretKey = SecretKeySpec(KEY, "AES")
            cipher = Cipher.getInstance(CIPHER_ALGORITHM)
            cipher.init(Cipher.DECRYPT_MODE, key, IvParameterSpec(SALT))
        } catch (exception: Exception) {
            exception.printStackTrace()
        }
        val cipherInputStream = CipherInputStream(inputStream, cipher)
        var read: Int
        val buffer = ByteArray(1024)
        try {
            val length = inputStream.available().toFloat()
            var written = 0
            progress?.onProgress(0f)
            while (cipherInputStream.read(buffer).also { read = it } > 0) {
                outputStream.write(buffer, 0, read)
                written += read
                progress?.onProgress(written / length)
            }
        } catch (exception: Exception) {
            exception.printStackTrace()
        }
    }

    interface Progress {
        fun onProgress(progress: Float)
    }
}
