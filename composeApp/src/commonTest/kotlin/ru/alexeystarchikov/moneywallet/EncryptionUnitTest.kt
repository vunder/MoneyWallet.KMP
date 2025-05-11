package ru.alexeystarchikov.moneywallet

import ru.alexeystarchikov.moneywallet.application.CryptoImpl
import ru.alexeystarchikov.moneywallet.application.getCrypto
import ru.alexeystarchikov.moneywallet.domain.Crypto
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class EncryptionUnitTest {
    private lateinit var crypto: Crypto

    @BeforeTest
    fun setup() {
//        crypto = getCrypto()
        crypto = CryptoImpl()
    }

    @Test
    fun encrypt_String() {
        assertEquals(
            "kkf/HRWjKfcaFNHQ316oUg==",
            crypto.encrypt("text string"),
            "Encrypting 'sample 1'"
        )
        assertEquals(
            "8Zqay77/4u1j2YTJ5tTGTNANOo29Ft9WW+oH64RRD34=",
            crypto.encrypt("some text string"),
            "Encrypting 'sample 1'"
        )
        assertEquals(
            "8YHMfJZRi91uD9qUfIDxoNXqEBsCwJzyOcYK/R9pTjRmRJWMmkdrqnxgWs+KbYlJ6xA8dTVr8CozJTlSg0jn6BJmm9AfMOxPD0tHafH5RjUpvEjjMsiKH0HBccDVKeGe1t9Qjhx8Ti3dx544N+BqfkB5/mop/dnFVoWNIK2u78UTk/BkIQQrTParaIhvmZi1/vP7d/q4mChCqBS38wlj3SKDwM+/AdwUOKHRf8fEsbyQDI/V+B8ZXxTJi+otejQRB/CgG07hthBr2FGP4KWA8tG9UapF8+kk6nUSGdEH6iqYF1L409Nkox6ap7+lWIL8/WX2LxVn+HG4OSJVgfpNQA==",
            crypto.encrypt("As your app expands, you might find it necessary to fetch data from a server, interact with the device's sensors, access local storage, or render complex user interfaces. The versatility of your app demands a comprehensive testing strategy."),
            "Encrypting 'sample 3'"
        )
    }

    @Test
    fun decrypt_String() {
        assertEquals("Try this one", crypto.decrypt("F0Gvd2yQKTay8g5fsrM/Pg=="))
        assertEquals(
            "System.Diagnostics.Debug.WriteLine(\"1:\" + Encryption.Encrypt(\"Try this one\"));",
            crypto.decrypt("/bQVY8+LmDsiedEI4nb3Gc3LyJ+LHypS9a5aVHelzrevSvoq1MaFlaffTWOTLLytScjSn4owW5WpRiCLmECI1FGUrcEZxefPo0042DRS/j4=")
        )
        assertEquals(":)", crypto.decrypt("scamXpOUkMOP8pNL0/N/Iw=="))
    }
}