package ru.alexeystarchikov.moneywallet

import kotlin.test.Test
import kotlin.test.assertEquals

class EncryptionUnitTest { //    @Test
    @Test
    fun encrypt_String() {
        assertEquals(
            "kkf/HRWjKfcaFNHQ316oUg==",
            Encryption.encrypt("text string"),
            "Encrypting 'sample 1'"
        )
        assertEquals(
            "8Zqay77/4u1j2YTJ5tTGTNANOo29Ft9WW+oH64RRD34=",
            Encryption.encrypt("some text string"),
            "Encrypting 'sample 1'"
        )
        assertEquals(
            "8YHMfJZRi91uD9qUfIDxoNXqEBsCwJzyOcYK/R9pTjRmRJWMmkdrqnxgWs+KbYlJ6xA8dTVr8CozJTlSg0jn6BJmm9AfMOxPD0tHafH5RjUpvEjjMsiKH0HBccDVKeGe1t9Qjhx8Ti3dx544N+BqfkB5/mop/dnFVoWNIK2u78UTk/BkIQQrTParaIhvmZi1/vP7d/q4mChCqBS38wlj3SKDwM+/AdwUOKHRf8fEsbyQDI/V+B8ZXxTJi+otejQRB/CgG07hthBr2FGP4KWA8tG9UapF8+kk6nUSGdEH6iqYF1L409Nkox6ap7+lWIL8/WX2LxVn+HG4OSJVgfpNQA==",
            Encryption.encrypt("As your app expands, you might find it necessary to fetch data from a server, interact with the device's sensors, access local storage, or render complex user interfaces. The versatility of your app demands a comprehensive testing strategy."),
            "Encrypting 'sample 3'"
        )
    }

    @Test
    fun decrypt_String() {
        assertEquals("Try this one", Encryption.decrypt("F0Gvd2yQKTay8g5fsrM/Pg=="))
        assertEquals(
            "System.Diagnostics.Debug.WriteLine(\"1:\" + Encryption.Encrypt(\"Try this one\"));",
            Encryption.decrypt("/bQVY8+LmDsiedEI4nb3Gc3LyJ+LHypS9a5aVHelzrevSvoq1MaFlaffTWOTLLytScjSn4owW5WpRiCLmECI1FGUrcEZxefPo0042DRS/j4=")
        )
        assertEquals(":)", Encryption.decrypt("scamXpOUkMOP8pNL0/N/Iw=="))
    }
}