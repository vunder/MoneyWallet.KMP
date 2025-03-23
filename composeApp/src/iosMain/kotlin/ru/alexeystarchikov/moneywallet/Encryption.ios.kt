package ru.alexeystarchikov.moneywallet

import kotlinx.io.RawSink
import kotlinx.io.RawSource
import platform.Foundation.NSCalendar
import platform.Foundation.NSDateFormatter
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

@OptIn(ExperimentalEncodingApi::class)
actual object Encryption : IEncryption {
    const val KEY_DERIVATION_ALGORITHM = "PBKDF2WithHmacSHA1"
    private const val CIPHER_ALGORITHM = "AES/CBC/PKCS5PADDING"
    private const val KEY_LENGTH = 32
    private const val ITERATION_COUNT = 1000
    private val KEY = Base64.decode("0l9mXwgZ8MMRPg1Cc5bFGA+VX0LwkpO9omj86HDfdX4=")
    private val SALT = Base64.decode("0l9mXwgZ8MMRPg1Cc5bFGA==")

    override fun encrypt(text: String): String {
        NSCalendar.currentCalendar.firstWeekday
//        TODO("Not implemented")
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

    override fun encrypt(inputStream: RawSource, outputStream: RawSink): Boolean {
        TODO("Not implemented")
//        val cipher: Cipher
//        return try {
//            try {
//                val key: SecretKey = SecretKeySpec(KEY, "AES")
//                cipher = Cipher.getInstance(CIPHER_ALGORITHM)
//                cipher.init(Cipher.ENCRYPT_MODE, key, IvParameterSpec(SALT))
//                val cipherStream = CipherOutputStream(outputStream, cipher)
//                val fileData = ByteArray(4096)
//                var read: Int
//                do {
//                    read = inputStream.read(fileData, 0, fileData.size)
//                    if (read > 0)
//                        cipherStream.write(fileData, 0, read)
//                } while (read > 0)
//                cipherStream.flush()
//                cipherStream.close()
//                true
//            } catch (e: OutOfMemoryError) {
//                val properties = hashMapOf(
//                    "InputSize" to inputStream.available().toString()
//                )
//                CrashesHelper.logError(
//                    e,
//                    "Encryption.encrypt(inputStream: InputStream)",
//                    properties
//                )
//                false
//            }
//        } catch (exception: Exception) {
//            exception.printStackTrace()
//            false
//        }
    }

    override fun decrypt(encryptedText: String?): String {
//        TODO("Not implemented")
        return try {
            if (encryptedText.isNullOrBlank())
                return ""

            val key: SecretKey = SecretKeySpec(KEY, "AES")
            val cipher = Cipher.getInstance(CIPHER_ALGORITHM)
            cipher.init(Cipher.DECRYPT_MODE, key, IvParameterSpec(SALT))
            val utf8DecryptedData = cipher.doFinal(Base64.decode(encryptedText))
            kotlin.String(utf8DecryptedData, StandardCharsets.UTF_8)
        } catch (ex: Exception) {
            ex.printStackTrace()
            ""
        }
    }

    fun decrypt(inputStream: RawSource, outputStream: RawSink) {
        decryptStream(inputStream, outputStream, null)
    }

    fun decrypt(inputStream: RawSource, outputStream: RawSink, progress: Progress?) {
        decryptStream(inputStream, outputStream, progress)
    }

    private fun decryptStream(
        inputStream: RawSource,
        outputStream: RawSink,
        progress: Progress?
    ) {
        TODO("Not implemented")
//        var cipher: Cipher? = null
//        try {
//            val key: SecretKey = SecretKeySpec(KEY, "AES")
//            cipher = Cipher.getInstance(CIPHER_ALGORITHM)
//            cipher.init(Cipher.DECRYPT_MODE, key, IvParameterSpec(SALT))
//        } catch (exception: Exception) {
//            exception.printStackTrace()
//        }
//        val cipherInputStream = CipherInputStream(inputStream, cipher)
//        var read: Int
//        val buffer = ByteArray(1024)
//        try {
//            val length = inputStream.available().toFloat()
//            var written = 0
//            progress?.onProgress(0f)
//            while (cipherInputStream.read(buffer).also { read = it } > 0) {
//                outputStream.write(buffer, 0, read)
//                written += read
//                progress?.onProgress(written / length)
//            }
//        } catch (exception: Exception) {
//            exception.printStackTrace()
//        }
    }
}
