package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.LicenseStatusResponse
import kotlin.test.Test

class LocalDateTimeSerializerUnitTest {
    @Test
    fun `should parse value`() {
        val values = listOf(
            "2023-06-18T19:30:52.0000000Z",
            "2024-02-12T21:38:22.7980000Z",
            "2025-12-31T23:00:00.0000000+00:00"
        )
        values.forEach { dateString ->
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