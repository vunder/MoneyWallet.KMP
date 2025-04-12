package ru.alexeystarchikov.moneywallet.preferences

import ru.alexeystarchikov.moneywallet.preferences.domain.PreferenceScreen
import kotlin.test.Test
import kotlin.test.assertEquals

class PreferenceScreenUnitTest {
    @Test
    fun `should convert PreferenceScreen object to string`() {
        stringConvertValues().forEach { input ->
            val value = input.first.toString()
            assertEquals(input.second, value)
        }
    }

    @Test
    fun `should convert string to PreferenceScreen object`() {
        objectConvertValues().forEach { input ->
            val value = PreferenceScreen.from(input.first)
            assertEquals(input.second, value)
        }
    }

    @Test
    fun `should convert string to PreferenceScreen object with invalid object`() {
        listOf("foo", "application", "Application1").forEach { input ->
            val value = PreferenceScreen.from(input)
            assertEquals(PreferenceScreen.Application, value)
        }
    }

    companion object {
        fun stringConvertValues() = listOf(
            PreferenceScreen.Security to "Security",
            PreferenceScreen.Application to "Application",
            PreferenceScreen.Transactions to "Transactions",
            PreferenceScreen.Shortcuts to "Shortcuts",
            PreferenceScreen.Confirmations to "Confirmations",
            PreferenceScreen.Database to "Database",
            PreferenceScreen.Synchronization to "Synchronization",
            PreferenceScreen.Notifications to "Notifications",
            PreferenceScreen.Analytics to "Analytics",
            PreferenceScreen.AppAbout to "AppAbout"
        )

        fun objectConvertValues() = listOf(
            "Security" to PreferenceScreen.Security,
            "Application" to PreferenceScreen.Application,
            "Transactions" to PreferenceScreen.Transactions,
            "Shortcuts" to PreferenceScreen.Shortcuts,
            "Confirmations" to PreferenceScreen.Confirmations,
            "Database" to PreferenceScreen.Database,
            "Synchronization" to PreferenceScreen.Synchronization,
            "Notifications" to PreferenceScreen.Notifications,
            "Analytics" to PreferenceScreen.Analytics,
            "AppAbout" to PreferenceScreen.AppAbout
        )
    }
}
