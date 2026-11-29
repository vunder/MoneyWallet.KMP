package ru.alexeystarchikov.moneywallet.synchronization.data.service

import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Talks to the real login keychain; no-op off macOS. */
class MacKeychainIntegrationTest {
    @Test
    fun realKeychain_roundTrip() {
        if (!MacKeychain.isAvailable) return
        val keychain = MacKeychain("ru.alexeystarchikov.moneywallet.test.${UUID.randomUUID()}")
        try {
            keychain.set("acct", "eyJ.ab-C_d")
            assertEquals("eyJ.ab-C_d", keychain.get("acct"))
            keychain.set("acct", "updated")
            assertEquals("updated", keychain.get("acct"))
        } finally {
            keychain.remove("acct")
        }
        assertNull(keychain.get("acct"))
    }
}
