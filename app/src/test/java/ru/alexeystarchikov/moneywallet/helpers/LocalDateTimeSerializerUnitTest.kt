package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.LicenseStatusResponse

class LocalDateTimeSerializerUnitTest {
    @ParameterizedTest
    @ValueSource(strings = ["2023-06-18T19:30:52.0000000Z", "2024-02-12T21:38:22.7980000Z", "2025-12-31T23:00:00.0000000+00:00"])
    fun `should parse value`(dateString: String) {
        Assertions.assertDoesNotThrow {
            Json.decodeFromString<LicenseStatusResponse?>(
                """
{
  "id": "0febaee1-b2a6-4f21-8f19-4ee155d1dc34",
  "expiresOn": "$dateString",
  "userId": "user1",
  "isActive": true,
  "purchaseStore": "Developer",
  "isValid": true,
  "isFree": false,
  "hadFree": false,
  "validity": "Valid"
}
                """
            )
        }
    }
}