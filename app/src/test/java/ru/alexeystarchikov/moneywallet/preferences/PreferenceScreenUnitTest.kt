package ru.alexeystarchikov.moneywallet.preferences

import org.junit.jupiter.api.Assertions
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EmptySource
import org.junit.jupiter.params.provider.MethodSource
import org.junit.jupiter.params.provider.ValueSource
import ru.alexeystarchikov.moneywallet.preferences.domain.PreferenceScreen
import java.util.stream.Stream

class PreferenceScreenUnitTest {
    @ParameterizedTest(name = "Should convert PreferenceScreen object to string")
    @MethodSource("stringConvertValues")
    fun shouldConvertToString(input: Pair<PreferenceScreen, String>) {
        val value = input.first.toString()
        Assertions.assertEquals(input.second, value)
    }

    @ParameterizedTest(name = "Should convert string to PreferenceScreen object")
    @MethodSource("objectConvertValues")
    fun shouldConvertFromString(input: Pair<String, PreferenceScreen>) {
        val value = PreferenceScreen.from(input.first)
        Assertions.assertEquals(input.second, value)
    }

    @ParameterizedTest(name = "Should convert string to PreferenceScreen object")
    @EmptySource
    @ValueSource(strings = ["foo", "application", "Application1"])
    fun shouldConvertFromInvalidStringToApplication(input: String) {
        val value = PreferenceScreen.from(input)
        Assertions.assertEquals(PreferenceScreen.Application, value)
    }

    companion object {
        @JvmStatic
        fun stringConvertValues(): Stream<Pair<PreferenceScreen, String>> =
            Stream.of(
                PreferenceScreen.Security to "Security",
                PreferenceScreen.Application to "Application",
                PreferenceScreen.Transactions to "Transactions",
                PreferenceScreen.Shortcuts to "Shortcuts",
                PreferenceScreen.Confirmations to "Confirmations",
                PreferenceScreen.Database to "Database",
                PreferenceScreen.Synchronization to "Synchronization",
                PreferenceScreen.SharedData to "SharedData",
                PreferenceScreen.Notifications to "Notifications",
                PreferenceScreen.AnonymousStatistics to "AnonymousStatistics",
                PreferenceScreen.AppAbout to "AppAbout",
                PreferenceScreen.AppPurchase to "AppPurchase",
            )

        @JvmStatic
        fun objectConvertValues(): Stream<Pair<String, PreferenceScreen>> =
            Stream.of(
                "Security" to PreferenceScreen.Security,
                "Application" to PreferenceScreen.Application,
                "Transactions" to PreferenceScreen.Transactions,
                "Shortcuts" to PreferenceScreen.Shortcuts,
                "Confirmations" to PreferenceScreen.Confirmations,
                "Database" to PreferenceScreen.Database,
                "Synchronization" to PreferenceScreen.Synchronization,
                "SharedData" to PreferenceScreen.SharedData,
                "Notifications" to PreferenceScreen.Notifications,
                "AnonymousStatistics" to PreferenceScreen.AnonymousStatistics,
                "AppAbout" to PreferenceScreen.AppAbout,
                "AppPurchase" to PreferenceScreen.AppPurchase
            )
    }
}
