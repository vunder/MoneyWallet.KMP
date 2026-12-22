package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.io.files.Path
import kotlin.test.Test
import kotlin.test.assertEquals

class PathExtensionsUnitTest {
    @Test
    fun `nameWithoutExtension should drop the folder and the last extension only`() {
        mapOf(
            "2026-12-02-10-20-30.sqlite" to "2026-12-02-10-20-30",
            "export.csv" to "export",
            "my.export.xlsx" to "my.export",
            "export" to "export"
        ).forEach { (name, expected) ->
            assertEquals(expected, Path("folder.d", name).nameWithoutExtension)
        }
    }
}
