package com.dinex.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyTest {
    @Test fun parsesBrazilianDecimal() { assertEquals(12590L, Money.parseCents("125,90")) }
    @Test fun parsesThousands() { assertEquals(123456L, Money.parseCents("1.234,56")) }
    @Test fun rejectsInvalidValue() { assertNull(Money.parseCents("abc")) }
    @Test fun calculatesPercentageSafely() { assertEquals(50, Money.percent(500, 1000)); assertEquals(0, Money.percent(1, 0)) }
}
