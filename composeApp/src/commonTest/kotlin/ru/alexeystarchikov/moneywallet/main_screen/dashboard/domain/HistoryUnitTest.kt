package ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.History.Companion.mutateWith
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class HistoryUnitTest {
    @Test
    fun `mutateWith shifts current to previous when value changes`() {
        val history = History(BigDecimal.fromInt(1), BigDecimal.fromInt(2))
        assertEquals(History(BigDecimal.fromInt(2), BigDecimal.fromInt(3)), history.mutateWith(BigDecimal.fromInt(3)))
    }

    @Test
    fun `mutateWith keeps pending animation when value is unchanged`() {
        val history = History(BigDecimal.fromInt(1), BigDecimal.fromInt(2))
        assertSame(history, history.mutateWith(BigDecimal.parseString("2.0")))
    }

    @Test
    fun `mutateWith with isFirst always resets`() {
        val history = History(BigDecimal.fromInt(1), BigDecimal.fromInt(2))
        assertEquals(History(BigDecimal.fromInt(2), BigDecimal.fromInt(2), true), history.mutateWith(BigDecimal.fromInt(2), true))
    }
}
