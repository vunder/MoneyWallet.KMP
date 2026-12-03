package ru.alexeystarchikov.moneywallet.dataImport

import kotlin.io.encoding.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ZipReaderTest {
    // python zipfile: a/deflated.txt (deflate) = "hello " * 50 + "Ж", stored.txt (stored) = "plain"
    private val zip = Base64.decode("UEsDBBQAAAAIAAAAIQB+l2tzDwAAAC4BAAAOAAAAYS9kZWZsYXRlZC50eHTLSM3JyVfIGCWJIC9MAwBQSwMEFAAAAAAAAAAhAM9iIBkFAAAABQAAAAoAAABzdG9yZWQudHh0cGxhaW5QSwECFAMUAAAACAAAACEAfpdrcw8AAAAuAQAADgAAAAAAAAAAAAAAgAEAAAAAYS9kZWZsYXRlZC50eHRQSwECFAMUAAAAAAAAACEAz2IgGQUAAAAFAAAACgAAAAAAAAAAAAAAgAE7AAAAc3RvcmVkLnR4dFBLBQYAAAAAAgACAHQAAABoAAAAAAA=")

    @Test
    fun readsDeflatedAndStoredEntries() {
        val entries = readZipEntries(zip)

        assertEquals("hello ".repeat(50) + "Ж", entries["a/deflated.txt"]?.decodeToString())
        assertEquals("plain", entries["stored.txt"]?.decodeToString())
    }

    @Test
    fun rejectsNonZip() {
        assertFailsWith<IllegalArgumentException> { readZipEntries("not a zip".encodeToByteArray()) }
    }
}
