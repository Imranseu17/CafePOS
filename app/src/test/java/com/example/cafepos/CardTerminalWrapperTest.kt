package com.example.cafepos

import com.devsstream.terminal.LegacyCardTerminal
import com.example.cafepos.payment.terminal.CardPaymentResult
import com.example.cafepos.payment.terminal.CardTerminalWrapper
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CardTerminalWrapperTest {

    private val terminal = LegacyCardTerminal()
    private val wrapper = CardTerminalWrapper(terminal)

    @Test
    fun testTC11_CardAmount1013Declined() = runBlocking {
        // tail == 13 -> Declined
        val amountPoisha = 101300L
        val ref = "REF-TEST-1013"

        val result = wrapper.chargeCard(amountPoisha, ref)

        assertTrue(result is CardPaymentResult.Declined)
        assertEquals("INSUFFICIENT_FUNDS", (result as CardPaymentResult.Declined).reason)
        assertEquals(1, terminal.attempts(ref))
    }

    @Test
    fun testTC12_CardAmount1077LostCallbackTimeoutResolution() = runBlocking {
        // tail == 77 -> callback is lost, status set to APPROVED in terminal
        val amountPoisha = 107700L
        val ref = "REF-TEST-1077"

        val result = wrapper.chargeCard(amountPoisha, ref)

        assertTrue(result is CardPaymentResult.Approved)
        assertEquals(1, terminal.attempts(ref))
    }

    @Test
    fun testTC13_CardAmount1055DuplicateCallbackHandledOnce() = runBlocking {
        // tail == 55 -> callback dispatched twice
        val amountPoisha = 105500L
        val ref = "REF-TEST-1055"

        val result = wrapper.chargeCard(amountPoisha, ref)

        assertTrue(result is CardPaymentResult.Approved)
        assertEquals(1, terminal.attempts(ref))
    }

    @Test
    fun testTC10_SplitPaymentCard600Cash500() = runBlocking {
        val payablePoisha = 109400L // 1,094 BDT
        val cardAmountPoisha = 60000L // 600 BDT
        val cashTenderedPoisha = 50000L // 500 BDT

        val ref = "REF-SPLIT-1094"
        val cardResult = wrapper.chargeCard(cardAmountPoisha, ref)

        assertTrue(cardResult is CardPaymentResult.Approved)

        val remainingCashPoisha = payablePoisha - cardAmountPoisha // 49400 poisha (494 BDT)
        val changePoisha = cashTenderedPoisha - remainingCashPoisha // 600 poisha (6 BDT change)

        assertEquals(600L, changePoisha)
    }
}
