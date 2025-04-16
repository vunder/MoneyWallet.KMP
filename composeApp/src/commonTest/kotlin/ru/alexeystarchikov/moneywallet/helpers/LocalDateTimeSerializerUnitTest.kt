package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.json.Json
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.LicenseStatusResponse
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.PurchaseStore
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.Validity
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class LocalDateTimeSerializerUnitTest {
    @Test
    fun `should parse value`() {
        listOf(
            "2023-06-18T19:30:52.0000000Z" to LocalDateTime(2023, 6, 18, 19, 30, 52),
            "2024-02-12T21:38:22.7980000Z" to LocalDateTime(2024, 2, 12, 21, 38, 22, 798000000),
            "2023-06-18T19:30:52.123456789Z" to LocalDateTime(2023, 6, 18, 19, 30, 52, 123456789),
            "2025-12-31T23:00:00.0000000+00:00" to LocalDateTime(2025, 12, 31, 23, 0, 0)
        ).forEach { (dateString, expected) ->
            val result = Json.decodeFromString<LicenseStatusResponse>(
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

            assertEquals(
                expected,
                result.expiresOn,
                "Expect path \"${dateString}\" to $expected, but got ${result.expiresOn}"
            )
        }
    }

    @Test
    fun `should serialize`() {
        val result = Json.encodeToString(
            LicenseStatusResponse(
                Uuid.new(),
                "",
                expiresOn = LocalDateTime(2025, 3, 15, 9, 45, 56, 827),
                false,
                PurchaseStore.Gift,
                false,
                false,
                false,
                Validity.Valid
            )
        )

        assertContains(result, "2025-03-15T09:45:56.000000827Z")
    }
}