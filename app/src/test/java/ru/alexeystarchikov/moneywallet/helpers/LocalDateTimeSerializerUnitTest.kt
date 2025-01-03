package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test
import ru.alexeystarchikov.moneywallet.synchronization.domain.entity.LicenseStatusResponse

class LocalDateTimeSerializerUnitTest {

    @Test
    fun `should parse legacy value`() {
        Assertions.assertDoesNotThrow {
            Json.decodeFromString<LicenseStatusResponse?>(
                """
{
  "id": "0febaee1-b2a6-4f21-8f19-4ee155d1dc34",
  "expiresOn": "2024-02-12T21:38:22.7980000Z",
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