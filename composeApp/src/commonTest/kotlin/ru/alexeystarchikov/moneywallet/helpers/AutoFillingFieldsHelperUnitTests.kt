package ru.alexeystarchikov.moneywallet.helpers

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AutoFillingFieldsHelperUnitTests {
    @Test
    fun `should have tags=true when state is empty`() {
        assertTrue(AutoFillingFieldsHelper("").tags())
    }

    @Test
    fun `should have tags=true when have only Tags`() {
        assertTrue(AutoFillingFieldsHelper("Tags").tags())
    }

    @Test
    fun `should have tags=true when have Tags`() {
        assertTrue(AutoFillingFieldsHelper("Amount,Tags").tags())
    }

    @Test
    fun `should have tags=false when have AllFields`() {
        assertFalse(AutoFillingFieldsHelper("AllFields").tags())
    }

    @Test
    fun `should have tags=false when do not have Tags`() {
        assertFalse(AutoFillingFieldsHelper("Account").tags())
    }

    @Test
    fun `should have tags=true and add Tags when setting its value`() {
        val helper = AutoFillingFieldsHelper("Account")
        helper.setTags(true)
        assertTrue(helper.tags())
        assertEquals("Account,Tags", helper.state)
    }

    @Test
    fun `should have tags=false and remove Tags when resetting its value`() {
        val helper = AutoFillingFieldsHelper("Account,Tags")
        helper.setTags(false)
        assertFalse(helper.tags())
        assertEquals("Account", helper.state)
    }
}
