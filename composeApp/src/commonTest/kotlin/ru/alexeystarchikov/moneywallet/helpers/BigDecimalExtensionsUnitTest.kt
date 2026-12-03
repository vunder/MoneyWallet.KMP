package ru.alexeystarchikov.moneywallet.helpers

import kotlin.test.*
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import ru.alexeystarchikov.moneywallet.extensions.max
import ru.alexeystarchikov.moneywallet.extensions.min
import ru.alexeystarchikov.moneywallet.extensions.roundBy
import ru.alexeystarchikov.moneywallet.extensions.stripTrailingZeros
import ru.alexeystarchikov.moneywallet.extensions.sumBigDecimal

class BigDecimalExtensionsUnitTest {
    @Test
    fun `roundBy should strip zeros`() {
        val value = BigDecimal.fromDouble(23.400000001)
        val result = value.roundBy(2)
        assertEquals("23.4", result.toStringExpanded())
    }

    @Test
    fun `roundBy should round zeros`() {
        val value = BigDecimal.fromDouble(23.423)
        val result = value.roundBy(2)
        assertEquals("23.42", result.toPlainString())
    }

    @Test
    fun `sumBigDecimal should sum all items`() {
        val list = listOf(
            BigDecimal.fromInt(10),
            BigDecimal.fromDouble(5.7),
            BigDecimal.fromInt(-3),
            BigDecimal.fromDouble(0.0),
            BigDecimal.fromDouble(2.5),
        )

        assertEquals(BigDecimal.fromDouble(15.2), list.sumBigDecimal { it })
    }

    @Test
    fun `min should return minimal`() {
        val a = BigDecimal.fromDouble(17.3)
        val b = BigDecimal.fromDouble(17.2)

        assertEquals(b, a.min(b))
        assertEquals(b, b.min(a))
    }

    @Test
    fun `max should return maximal`() {
        val a = BigDecimal.fromDouble(17.3)
        val b = BigDecimal.fromDouble(17.2)

        assertEquals(a, a.max(b))
        assertEquals(a, b.max(a))
    }

    @Test
    fun `stripTrailingZeros should do nothing with integer from int`() {
        val value = BigDecimal.fromInt(12300)

        val result = value.stripTrailingZeros()

        assertEquals(12300, result.intValue())
        assertEquals("12300", result.toPlainString())
    }

    @Test
    fun `stripTrailingZeros should do nothing with integer from double`() {
        val value = BigDecimal.fromDouble(12300.0)

        val result = value.stripTrailingZeros()

        assertEquals(12300, result.intValue())
        assertEquals("12300", result.toPlainString())
    }

    @Test
    fun `stripTrailingZeros should strip zeros`() {
        val value = BigDecimal.fromDouble(12.300)

        val result = value.stripTrailingZeros()

        assertEquals(12.3, result.doubleValue(false))
        assertEquals("12.3", result.toPlainString())
    }

    @Test
    fun `stripTrailingZeros should do nothing`() {
        val value = BigDecimal.fromDouble(12.3)

        val result = value.stripTrailingZeros()

        assertEquals(12.3, result.doubleValue(false))
        assertEquals("12.3", result.toPlainString())
    }

    @Test
    fun `stripTrailingZeros should do string small number`() {
        val value = BigDecimal.fromDouble(23.400000001).scale(3, RoundingMode.ROUND_HALF_AWAY_FROM_ZERO)

        val result = value.stripTrailingZeros()

        assertEquals(23.4, result.doubleValue(false))
        assertEquals("23.4", result.toPlainString())
    }
}
