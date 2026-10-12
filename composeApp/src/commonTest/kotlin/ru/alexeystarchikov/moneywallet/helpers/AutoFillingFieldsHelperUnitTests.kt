package ru.alexeystarchikov.moneywallet.helpers

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AutoFillingFieldsHelperUnitTests {
    private data class FieldAccess(
        val token: String,
        val getter: (AutoFillingFieldsHelper) -> Boolean,
        val setter: (AutoFillingFieldsHelper, Boolean) -> Unit,
    )

    private val fields = listOf(
        FieldAccess("AllFields", { it.allFields() }, { h, v -> h.setAllFields(v) }),
        FieldAccess("Account", { it.account() }, { h, v -> h.setAccount(v) }),
        FieldAccess("Amount", { it.amount() }, { h, v -> h.setAmount(v) }),
        FieldAccess("Category", { it.category() }, { h, v -> h.setCategory(v) }),
        FieldAccess("Project", { it.project() }, { h, v -> h.setProject(v) }),
        FieldAccess("Contact", { it.contact() }, { h, v -> h.setContact(v) }),
        FieldAccess("Memo", { it.memo() }, { h, v -> h.setMemo(v) }),
        FieldAccess("Splits", { it.splits() }, { h, v -> h.setSplits(v) }),
        FieldAccess("Tags", { it.tags() }, { h, v -> h.setTags(v) }),
    )

    private fun stateTokens(helper: AutoFillingFieldsHelper): Set<String> =
        helper.state.split(",").filter { it.isNotEmpty() }.toSet()

    @Test
    fun `should have all fields true when state is empty`() {
        val helper = AutoFillingFieldsHelper("")
        fields.forEach { assertTrue(it.getter(helper), "expected ${it.token}=true") }
    }

    @Test
    fun `should have all fields true when state is null`() {
        val helper = AutoFillingFieldsHelper(null)
        fields.forEach { assertTrue(it.getter(helper), "expected ${it.token}=true") }
    }

    @Test
    fun `should have all fields false when state has only unknown token`() {
        val helper = AutoFillingFieldsHelper("Unknown")
        fields.forEach { assertFalse(it.getter(helper), "expected ${it.token}=false") }
    }

    @Test
    fun `should have only the listed field true when state has a single token`() {
        fields.forEach { field ->
            val helper = AutoFillingFieldsHelper(field.token)
            fields.forEach { other ->
                val expected = other == field
                assertEquals(expected, other.getter(helper), "token=${field.token}, field=${other.token}")
            }
        }
    }

    @Test
    fun `should have only the listed fields true when state has several tokens`() {
        val helper = AutoFillingFieldsHelper("Amount,Memo,Constact")
        assertTrue(helper.amount())
        assertTrue(helper.memo())
        assertTrue(helper.contact())
        assertFalse(helper.account())
        assertFalse(helper.category())
        assertFalse(helper.project())
        assertFalse(helper.splits())
        assertFalse(helper.tags())
        assertFalse(helper.allFields())
    }

    @Test
    fun `should expose persisted contact token as Constact`() {
        assertTrue(AutoFillingFieldsHelper("Constact").contact())
    }

    @Test
    fun `should expose persisted contact token as Contact`() {
        assertTrue(AutoFillingFieldsHelper("Contact").contact())
    }

    @Test
    fun `should migrate Constact to Contact`() {
        assertEquals("Contact", AutoFillingFieldsHelper("Constact").state)
    }

    @Test
    fun `should have state with all tokens when all fields are true`() {
        val helper = AutoFillingFieldsHelper("")
        assertEquals(fields.map { it.token }.toSet(), stateTokens(helper))
    }

    @Test
    fun `should have empty state when all fields are false`() {
        val helper = AutoFillingFieldsHelper("Unknown")
        assertEquals("", helper.state)
    }

    @Test
    fun `should set each field to true and add its token to state`() {
        fields.forEach { field ->
            val helper = AutoFillingFieldsHelper("Unknown")
            field.setter(helper, true)
            assertTrue(field.getter(helper), "expected ${field.token}=true")
            assertEquals(setOf(field.token), stateTokens(helper))
        }
    }

    @Test
    fun `should set each field to false and remove its token from state`() {
        fields.forEach { field ->
            val helper = AutoFillingFieldsHelper(fields.joinToString(",") { it.token })
            field.setter(helper, false)
            assertFalse(field.getter(helper), "expected ${field.token}=false")
            assertEquals(fields.map { it.token }.toSet() - field.token, stateTokens(helper))
        }
    }

    @Test
    fun `should keep state round-trip when re-created from its own state`() {
        val original = AutoFillingFieldsHelper("Account,Splits,Tags")
        val copy = AutoFillingFieldsHelper(original.state)
        fields.forEach { assertEquals(it.getter(original), it.getter(copy), it.token) }
    }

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
