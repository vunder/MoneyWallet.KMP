package ru.alexeystarchikov.moneywallet.synchronization.data.service

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MacKeychainTest {
    private val sent = mutableListOf<String>()
    private val stored = mutableMapOf<String, String>()

    /** Fake `security -i`: interprets the three commands the keychain sends. */
    private val fake: (String) -> String? = { cmd ->
        sent += cmd
        val p = cmd.split(' ')
        val acct = p[p.indexOf("-a") + 1]
        when (p[0]) {
            "add-generic-password" -> { stored[acct] = p[p.indexOf("-w") + 1]; "" }
            "find-generic-password" -> stored[acct]?.let { "$it\n" }
            "delete-generic-password" -> stored.remove(acct)?.let { "" }
            else -> null
        }
    }
    private val keychain = MacKeychain("svc", fake)

    @Test
    fun setThenGet_roundTrips() {
        keychain.set("refresh", "r1.ab-C_d")
        assertEquals("r1.ab-C_d", keychain.get("refresh"))
        assertTrue(sent.first().startsWith("add-generic-password -U -s svc -a refresh -w "))
    }

    @Test
    fun get_missingItem_returnsNull() {
        assertNull(keychain.get("nothing"))
    }

    @Test
    fun remove_deletesItem() {
        keychain.set("refresh", "r1")
        keychain.remove("refresh")
        assertNull(keychain.get("refresh"))
    }

    @Test
    fun set_rejectsValuesThatCouldInjectCommands() {
        assertFailsWith<IllegalArgumentException> { keychain.set("refresh", "x\ndelete-keychain") }
        assertFailsWith<IllegalArgumentException> { keychain.set("refresh", "a b") }
        assertTrue(sent.isEmpty())
    }

    @Test
    fun set_failsWhenValueDoesNotReadBack() {
        val broken = MacKeychain("svc") { cmd -> if (cmd.startsWith("find")) null else "" }
        assertFailsWith<IllegalStateException> { broken.set("refresh", "r1") }
    }
}
