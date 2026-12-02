package com.mukii.bank.mobile.ui

import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class FormatTest {

    private val us = Locale.US

    @Test
    fun `formats balances as currency`() {
        assertEquals("$5,309.01", Money.format("5309.01", "USD", us))
        assertEquals("-$42.10", Money.format("-42.10", "USD", us))
    }

    @Test
    fun `keeps every cent on amounts a Double would round`() {
        // 12345678901234.99 has more significant digits than a Double holds.
        assertEquals("$12,345,678,901,234.99", Money.format("12345678901234.99", "USD", us))
    }

    @Test
    fun `signed amounts spell out the sign`() {
        assertEquals("-$12.50", Money.formatSigned("-12.50", "USD", us))
        assertEquals("+$1,000.00", Money.formatSigned("1000.00", "USD", us))
    }

    @Test
    fun `an unknown currency code shows the number and the code`() {
        assertEquals("5.00 XXQ", Money.format("5", "XXQ", us))
    }

    @Test
    fun `text that is not a number is shown unchanged`() {
        assertEquals("n/a", Money.format("n/a", "USD", us))
    }

    @Test
    fun `labels for account types and statuses`() {
        assertEquals("Checking", Labels.accountType("CHECKING"))
        assertEquals("Credit card", Labels.accountType("CREDIT_CARD"))
        assertEquals("Brokerage cash", Labels.accountType("BROKERAGE_CASH"))
        assertEquals("Frozen", Labels.status("FROZEN"))
    }

    @Test
    fun `dates are shown in the phone's time zone`() {
        assertEquals("Nov 2, 2026", Labels.date("2026-11-02T14:23:00Z", us, ZoneOffset.UTC))
        // 2am UTC on Nov 2 is still Nov 1 in New York.
        assertEquals("Nov 1, 2026", Labels.date("2026-11-02T02:00:00Z", us, ZoneId.of("America/New_York")))
        assertEquals("not-a-date", Labels.date("not-a-date", us, ZoneOffset.UTC))
    }
}
