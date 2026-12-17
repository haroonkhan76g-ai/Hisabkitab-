package com.hisabkitab.app

import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.utilities.AmountParseResult
import com.hisabkitab.app.utilities.CurrencyFormatter
import com.hisabkitab.app.utilities.RupeeParseResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CurrencyFormatterTest {

    @Test
    fun `parse valid whole rupee opening balances and reject decimals`() {
        assertEquals(
            AmountParseResult.Valid(0L),
            CurrencyFormatter.parseMajorToMinorUnits("0")
        )
        assertEquals(
            AmountParseResult.Valid(150000L),
            CurrencyFormatter.parseMajorToMinorUnits("1500")
        )
        assertEquals(
            AmountParseResult.Valid(125000L),
            CurrencyFormatter.parseMajorToMinorUnits("1,250")
        )
        assertTrue(CurrencyFormatter.parseMajorToMinorUnits("250.75") is AmountParseResult.Invalid)
        assertTrue(CurrencyFormatter.parseMajorToMinorUnits("1250.5") is AmountParseResult.Invalid)
    }

    @Test
    fun `parse whole rupees for transactions rejects zero negative decimal and malformed input`() {
        assertEquals(RupeeParseResult.Valid(2500L), CurrencyFormatter.parseWholeRupees("2500"))
        assertEquals(RupeeParseResult.Valid(1250L), CurrencyFormatter.parseWholeRupees("1,250"))

        assertTrue(CurrencyFormatter.parseWholeRupees("") is RupeeParseResult.Invalid)
        assertTrue(CurrencyFormatter.parseWholeRupees("   ") is RupeeParseResult.Invalid)
        assertTrue(CurrencyFormatter.parseWholeRupees("0") is RupeeParseResult.Invalid)
        assertTrue(CurrencyFormatter.parseWholeRupees("-100") is RupeeParseResult.Invalid)
        assertTrue(CurrencyFormatter.parseWholeRupees("12.50") is RupeeParseResult.Invalid)
        assertTrue(CurrencyFormatter.parseWholeRupees("abc") is RupeeParseResult.Invalid)
    }

    @Test
    fun `reject blank negative and malformed opening balances`() {
        assertTrue(CurrencyFormatter.parseMajorToMinorUnits("") is AmountParseResult.Invalid)
        assertTrue(CurrencyFormatter.parseMajorToMinorUnits("   ") is AmountParseResult.Invalid)
        assertTrue(CurrencyFormatter.parseMajorToMinorUnits("-100") is AmountParseResult.Invalid)
        assertTrue(CurrencyFormatter.parseMajorToMinorUnits("12.345") is AmountParseResult.Invalid)
        assertTrue(CurrencyFormatter.parseMajorToMinorUnits("abc") is AmountParseResult.Invalid)
    }

    @Test
    fun `format whole rupees and minor units with Rs symbol and zero decimals`() {
        assertEquals("Rs. 1,250", CurrencyFormatter.formatRupees(1250L, CurrencyOption.PKR))
        assertEquals("-Rs. 500", CurrencyFormatter.formatRupees(-500L, CurrencyOption.PKR))
        assertEquals("+Rs. 1,500", CurrencyFormatter.formatSignedRupees(1500L, true, CurrencyOption.PKR))
        assertEquals("-Rs. 750", CurrencyFormatter.formatSignedRupees(750L, false, CurrencyOption.PKR))
        assertEquals("Rs. 1,250", CurrencyFormatter.formatMinorUnits(125000L, CurrencyOption.PKR))
        assertEquals("0", CurrencyFormatter.formatMinorUnitsForInput(0L))
        assertEquals("1500", CurrencyFormatter.formatMinorUnitsForInput(150000L))
    }
}
