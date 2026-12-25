package com.example.cafepos

import com.example.cafepos.data.remote.FakeApiServiceImpl
import com.example.cafepos.domain.model.OrderLineInput
import com.example.cafepos.domain.model.SelectedOptionInput
import com.example.cafepos.domain.pricing.priceOrder
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class PricingEngineTest {

    private val catalog = FakeApiServiceImpl.buildAppendixACatalog()
    private val productsMap = catalog.allProduct.associateBy { it.id }
    private val dhakaTz = TimeZone.getTimeZone("Asia/Dhaka")

    private fun parseDhakaTime(year: Int, month: Int, day: Int, hour: Int, min: Int, sec: Int = 0): Long {
        val cal = Calendar.getInstance(dhakaTz).apply {
            clear()
            set(year, month - 1, day, hour, min, sec)
        }
        return cal.timeInMillis
    }

    private fun createX(): OrderLineInput {
        val latte = productsMap["latte"]!!
        val large = latte.sizeList.find { it.id == "large" }!!
        val options = listOf(
            SelectedOptionInput(catalog.modifierGroup.flatMap { it.options }.find { it.id == "oat" }!!, 1),
            SelectedOptionInput(catalog.modifierGroup.flatMap { it.options }.find { it.id == "extra_shot" }!!, 1),
            SelectedOptionInput(catalog.modifierGroup.flatMap { it.options }.find { it.id == "vanilla" }!!, 1)
        )
        return OrderLineInput(latte, large, options, 1)
    }

    private fun createY(): OrderLineInput {
        val americano = productsMap["americano"]!!
        val regular = americano.sizeList.find { it.id == "regular" }!!
        val options = listOf(
            SelectedOptionInput(catalog.modifierGroup.flatMap { it.options }.find { it.id == "extra_shot" }!!, 2),
            SelectedOptionInput(catalog.modifierGroup.flatMap { it.options }.find { it.id == "caramel" }!!, 1)
        )
        return OrderLineInput(americano, regular, options, 1)
    }

    private fun createZ(): OrderLineInput {
        val icedTea = productsMap["iced_tea"]!!
        val large = icedTea.sizeList.find { it.id == "large" }!!
        val options = listOf(
            SelectedOptionInput(catalog.modifierGroup.flatMap { it.options }.find { it.id == "vanilla" }!!, 1)
        )
        return OrderLineInput(icedTea, large, options, 1)
    }

    @Test
    fun testTC05_UnitPricesX_Y_Z() {
        val time = parseDhakaTime(2026, 11, 20, 10, 0)
        val breakdownX = priceOrder(listOf(createX()), catalog, null, time)
        val breakdownY = priceOrder(listOf(createY()), catalog, null, time)
        val breakdownZ = priceOrder(listOf(createZ()), catalog, null, time)

        assertEquals(41000L, breakdownX.lineBreakdowns[0].unitPricePoisha)
        assertEquals(31000L, breakdownY.lineBreakdowns[0].unitPricePoisha)
        assertEquals(18000L, breakdownZ.lineBreakdowns[0].unitPricePoisha)
    }

    @Test
    fun testTC06_OrderTC06_HappyHourAndCoupon() {
        val time = parseDhakaTime(2026, 11, 20, 15, 30)

        val x2 = createX().copy(quantity = 2)
        val croissant2 = OrderLineInput(productsMap["croissant"]!!, null, emptyList(), 2)
        val brownie2 = OrderLineInput(productsMap["brownie"]!!, null, emptyList(), 2)

        val breakdown = priceOrder(listOf(x2, croissant2, brownie2), catalog, "DEVS10", time)

        assertEquals(12000L, breakdown.p1BakeryDiscountPoisha) // 120.00 BDT
        assertEquals(8200L, breakdown.p2HappyHourDiscountPoisha) // 82.00 BDT
        assertEquals(115800L, breakdown.subtotalPoisha) // 1,158.00 BDT
        assertEquals("C1", breakdown.discountType)
        assertEquals(11580L, breakdown.orderDiscountPoisha) // 115.80 BDT
        assertEquals(5211L, breakdown.vatPoisha) // 52.11 BDT
        assertEquals(1094L, breakdown.payableBdt) // 1,094 BDT
    }

    @Test
    fun testTC07_OrderTC07_At1700NoHappyHour() {
        val time = parseDhakaTime(2026, 11, 20, 17, 0, 0)

        val x2 = createX().copy(quantity = 2)
        val croissant2 = OrderLineInput(productsMap["croissant"]!!, null, emptyList(), 2)
        val brownie2 = OrderLineInput(productsMap["brownie"]!!, null, emptyList(), 2)

        val breakdown = priceOrder(listOf(x2, croissant2, brownie2), catalog, "DEVS10", time)

        assertEquals(0L, breakdown.p2HappyHourDiscountPoisha)
        assertEquals(124000L, breakdown.subtotalPoisha)
        assertEquals(12000L, breakdown.orderDiscountPoisha) // capped at 120 BDT
        assertEquals(5600L, breakdown.vatPoisha)
        assertEquals(1176L, breakdown.payableBdt)
    }

    @Test
    fun testTC08_OrderTC08_ExpiredCouponOn1Dec() {
        val time = parseDhakaTime(2026, 12, 1, 15, 30)

        val x2 = createX().copy(quantity = 2)
        val croissant2 = OrderLineInput(productsMap["croissant"]!!, null, emptyList(), 2)
        val brownie2 = OrderLineInput(productsMap["brownie"]!!, null, emptyList(), 2)

        val breakdown = priceOrder(listOf(x2, croissant2, brownie2), catalog, "DEVS10", time)

        assertEquals("T1", breakdown.discountType)
        assertEquals(8000L, breakdown.orderDiscountPoisha) // T1 80 BDT
        assertEquals(5390L, breakdown.vatPoisha)
        assertEquals(1132L, breakdown.payableBdt)
    }

    @Test
    fun testTC09_DeviceClockMismatchServerTimeControls() {
        // Server time is 20 Nov 15:30 despite device clock being 19 Nov 09:00
        val serverTime = parseDhakaTime(2026, 11, 20, 15, 30)

        val x2 = createX().copy(quantity = 2)
        val croissant2 = OrderLineInput(productsMap["croissant"]!!, null, emptyList(), 2)
        val brownie2 = OrderLineInput(productsMap["brownie"]!!, null, emptyList(), 2)

        val breakdown = priceOrder(listOf(x2, croissant2, brownie2), catalog, "DEVS10", serverTime)

        assertEquals(1094L, breakdown.payableBdt)
    }

    @Test
    fun printAnswersForQ1ToQ6() {
        println("=== APPENDIX B CALCULATION ANSWERS ===")

        fun parseTime(h: Int, m: Int) = parseDhakaTime(2026, 11, 20, h, m)

        // O1
        val o1 = priceOrder(
            listOf(
                OrderLineInput(productsMap["americano"]!!, productsMap["americano"]!!.sizeList.find { it.id == "regular" }, emptyList(), 1),
                OrderLineInput(productsMap["croissant"]!!, null, emptyList(), 1)
            ),
            catalog, null, parseTime(8, 40)
        )
        println("O1 Payable: ${o1.payableBdt} BDT (${o1.payablePoisha} poisha)")

        // O2
        val latteOptions = listOf(SelectedOptionInput(catalog.modifierGroup.flatMap { it.options }.find { it.id == "oat" }!!, 1))
        val o2 = priceOrder(
            listOf(
                OrderLineInput(productsMap["latte"]!!, productsMap["latte"]!!.sizeList.find { it.id == "large" }, latteOptions, 2),
                OrderLineInput(productsMap["brownie"]!!, null, emptyList(), 3)
            ),
            catalog, null, parseTime(15, 10)
        )
        println("O2 Payable: ${o2.payableBdt} BDT (${o2.payablePoisha} poisha)")

        // O3
        val o3 = priceOrder(
            listOf(
                OrderLineInput(productsMap["iced_tea"]!!, productsMap["iced_tea"]!!.sizeList.find { it.id == "large" }, emptyList(), 3),
                OrderLineInput(productsMap["chicken_sandwich"]!!, null, emptyList(), 2)
            ),
            catalog, "DEVS10", parseTime(16, 59)
        )
        println("O3 Payable: ${o3.payableBdt} BDT (${o3.payablePoisha} poisha)")

        // O4
        val o4Options = listOf(
            SelectedOptionInput(catalog.modifierGroup.flatMap { it.options }.find { it.id == "oat" }!!, 1),
            SelectedOptionInput(catalog.modifierGroup.flatMap { it.options }.find { it.id == "extra_shot" }!!, 2),
            SelectedOptionInput(catalog.modifierGroup.flatMap { it.options }.find { it.id == "hazelnut" }!!, 1)
        )
        val o4 = priceOrder(
            listOf(
                OrderLineInput(productsMap["americano"]!!, productsMap["americano"]!!.sizeList.find { it.id == "large" }, o4Options, 1),
                OrderLineInput(productsMap["veg_wrap"]!!, null, emptyList(), 2),
                OrderLineInput(productsMap["brownie"]!!, null, emptyList(), 1),
                OrderLineInput(productsMap["croissant"]!!, null, emptyList(), 2)
            ),
            catalog, null, parseTime(17, 0)
        )
        println("O4 Payable: ${o4.payableBdt} BDT (${o4.payablePoisha} poisha)")

        // O5
        val almondOpt = listOf(SelectedOptionInput(catalog.modifierGroup.flatMap { it.options }.find { it.id == "almond" }!!, 1))
        val o5 = priceOrder(
            listOf(
                OrderLineInput(productsMap["latte"]!!, productsMap["latte"]!!.sizeList.find { it.id == "regular" }, almondOpt, 1),
                OrderLineInput(productsMap["veg_wrap"]!!, null, emptyList(), 1)
            ),
            catalog, "DEVS10", parseTime(11, 20)
        )
        println("O5 Payable: ${o5.payableBdt} BDT (${o5.payablePoisha} poisha)")

        // O6
        val o6 = priceOrder(
            listOf(
                OrderLineInput(productsMap["croissant"]!!, null, emptyList(), 6),
                OrderLineInput(productsMap["americano"]!!, productsMap["americano"]!!.sizeList.find { it.id == "regular" }, emptyList(), 2)
            ),
            catalog, null, parseTime(15, 45)
        )
        println("O6 Payable: ${o6.payableBdt} BDT (${o6.payablePoisha} poisha)")

        val totalDayPayable = o1.payableBdt + o2.payableBdt + o3.payableBdt + o4.payableBdt + o5.payableBdt + o6.payableBdt
        println("Total Day Payable (O1-O6): $totalDayPayable BDT")
    }
}
