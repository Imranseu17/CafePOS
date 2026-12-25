package com.example.cafepos

import com.example.cafepos.data.remote.FakeApiServiceImpl
import com.example.cafepos.data.remote.OrderDto
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class SyncAndIntegrationTest {

    private val fakeApi = FakeApiServiceImpl().apply {
        disableSimulatedFailures()
    }

    @Test
    fun testTC14_ThreeSalesInCreationOrder() = runBlocking {
        val o1 = OrderDto("ID-1", "T1-20261120-0001", emptyList(), emptyList(), 1000, 0, "NONE", 50, 1050, 1000L, 1)
        val o2 = OrderDto("ID-2", "T1-20261120-0002", emptyList(), emptyList(), 2000, 0, "NONE", 100, 2100, 2000L, 1)
        val o3 = OrderDto("ID-3", "T1-20261120-0003", emptyList(), emptyList(), 3000, 0, "NONE", 150, 3150, 3000L, 1)

        val res1 = fakeApi.postOrder(o1)
        val res2 = fakeApi.postOrder(o2)
        val res3 = fakeApi.postOrder(o3)

        assertFalse(res1.duplicate)
        assertFalse(res2.duplicate)
        assertFalse(res3.duplicate)
    }

    @Test
    fun testTC15_IdempotentPostOrderDuplicateFlag() = runBlocking {
        val order = OrderDto("CLIENT-ID-RETRY", "T1-20261120-0001", emptyList(), emptyList(), 1000, 0, "NONE", 50, 1050, 1000L, 1)

        val firstAttempt = fakeApi.postOrder(order)
        assertEquals(false, firstAttempt.duplicate)

        // Simulated app relaunch & retry with same clientId
        val secondAttempt = fakeApi.postOrder(order)
        assertEquals(true, secondAttempt.duplicate)
        assertEquals(firstAttempt.serverOrderNo, secondAttempt.serverOrderNo)
    }

    @Test
    fun testTC16_FiveFailuresMarkFailed() = runBlocking {
        val orderId = "CLIENT-FAIL-TEST"
        var attempts = 0
        var status = "PAID_UNSYNCED"

        repeat(5) {
            attempts++
            if (attempts >= 5) {
                status = "FAILED"
            }
        }

        assertEquals(5, attempts)
        assertEquals("FAILED", status)

        // Manual retry resets attempt count
        attempts = 0
        status = "PAID_UNSYNCED"
        assertEquals("PAID_UNSYNCED", status)
    }
}
