package com.example.cafepos.domain.pricing

import com.example.cafepos.domain.model.Catalog
import com.example.cafepos.domain.model.OrderLineBreakdown
import com.example.cafepos.domain.model.OrderLineInput
import com.example.cafepos.domain.model.PriceBreakdown
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Calendar
import java.util.TimeZone

fun priceOrder(
    lines: List<OrderLineInput>,
    catalog: Catalog,
    couponCode: String?,
    serverTimeMillis: Long
): PriceBreakdown {
    // 1. Calculate Unit Price & Line Total for each line
    val rawLineTotals = mutableListOf<Long>()
    val lineUnitPrices = mutableListOf<Long>()

    for (line in lines) {
        val base = line.product.basePricePoisha
        val sizePrice = line.selectedSize?.additionalPrice ?: 0L
        val optionsPrice = line.selectedOptions.sumOf { it.option.price * it.quantity }
        val unitPrice = base + sizePrice + optionsPrice
        val lineTotal = unitPrice * line.quantity
        lineUnitPrices.add(unitPrice)
        rawLineTotals.add(lineTotal)
    }

    val grossTotalPoisha = rawLineTotals.sum()

    // 2. P1 Bakery 3-for-2 (whole order)
    val bakeryUnitPrices = mutableListOf<Long>()
    for (line in lines) {
        if (line.product.category.equals("BAKERY", ignoreCase = true)) {
            val base = line.product.basePricePoisha
            val sizePrice = line.selectedSize?.additionalPrice ?: 0L
            val optionsPrice = line.selectedOptions.sumOf { it.option.price * it.quantity }
            val unitPrice = base + sizePrice + optionsPrice
            repeat(line.quantity) {
                bakeryUnitPrices.add(unitPrice)
            }
        }
    }
    bakeryUnitPrices.sort()

    val freeBakeryCount = bakeryUnitPrices.size / 3
    val p1BakeryDiscountPoisha = bakeryUnitPrices.take(freeBakeryCount).sum()

    // 3. P2 Happy hour (15:00:00 up to, but not including, 17:00:00 Asia/Dhaka)
    val dhakaTz = TimeZone.getTimeZone("Asia/Dhaka")
    val cal = Calendar.getInstance(dhakaTz).apply {
        timeInMillis = serverTimeMillis
    }
    val hour = cal.get(Calendar.HOUR_OF_DAY)
    val isHappyHour = (hour == 15 || hour == 16)

    val lineBreakdowns = mutableListOf<OrderLineBreakdown>()
    var p2TotalDiscountPoisha = 0L

    for (i in lines.indices) {
        val line = lines[i]
        val unitPrice = lineUnitPrices[i]
        val lineTotal = rawLineTotals[i]

        val hhDiscount = if (isHappyHour && line.product.category.equals("BEVERAGE", ignoreCase = true)) {
            roundHalfUp(lineTotal * 0.10)
        } else {
            0L
        }

        p2TotalDiscountPoisha += hhDiscount

        lineBreakdowns.add(
            OrderLineBreakdown(
                lineInput = line,
                unitPricePoisha = unitPrice,
                lineTotalPoisha = lineTotal,
                happyHourDiscountPoisha = hhDiscount
            )
        )
    }

    // 4. Subtotal = sum of line totals - P1 - P2
    val subtotalPoisha = grossTotalPoisha - p1BakeryDiscountPoisha - p2TotalDiscountPoisha

    // 5. Order discount (pick max; tie pick T1)
    val t1DiscountPoisha = if (subtotalPoisha >= 100_000L) 8_000L else 0L

    val expiryCal = Calendar.getInstance(dhakaTz).apply {
        clear()
        set(2026, Calendar.DECEMBER, 1, 0, 0, 0)
    }
    val couponExpiry = expiryCal.timeInMillis
    val isCouponValid = couponCode.equals("DEVS10", ignoreCase = true) && (serverTimeMillis < couponExpiry)

    val c1DiscountPoisha = if (isCouponValid) {
        val calculated10Percent = roundHalfUp(subtotalPoisha * 0.10)
        minOf(calculated10Percent, 12_000L)
    } else {
        0L
    }

    val orderDiscountPoisha: Long
    val discountType: String

    if (t1DiscountPoisha == 0L && c1DiscountPoisha == 0L) {
        orderDiscountPoisha = 0L
        discountType = "NONE"
    } else if (c1DiscountPoisha > t1DiscountPoisha) {
        orderDiscountPoisha = c1DiscountPoisha
        discountType = "C1"
    } else {
        orderDiscountPoisha = t1DiscountPoisha
        discountType = "T1"
    }

    // 6. VAT 5% on discounted subtotal
    val discountedSubtotalPoisha = maxOf(0L, subtotalPoisha - orderDiscountPoisha)
    val vatPoisha = roundHalfUp(discountedSubtotalPoisha * 0.05)
    val payablePoisha = discountedSubtotalPoisha + vatPoisha

    // Payable rounded to whole BDT
    val payableBdt = roundPoishaToWholeBdt(payablePoisha)

    return PriceBreakdown(
        lineBreakdowns = lineBreakdowns,
        grossTotalPoisha = grossTotalPoisha,
        p1BakeryDiscountPoisha = p1BakeryDiscountPoisha,
        p2HappyHourDiscountPoisha = p2TotalDiscountPoisha,
        subtotalPoisha = subtotalPoisha,
        discountType = discountType,
        orderDiscountPoisha = orderDiscountPoisha,
        discountedSubtotalPoisha = discountedSubtotalPoisha,
        vatPoisha = vatPoisha,
        payablePoisha = payablePoisha,
        payableBdt = payableBdt
    )
}

fun roundHalfUp(amount: Double): Long {
    return BigDecimal(amount.toString()).setScale(0, RoundingMode.HALF_UP).longValueExact()
}

fun roundPoishaToWholeBdt(poisha: Long): Long {
    return BigDecimal(poisha).divide(BigDecimal(100), 0, RoundingMode.HALF_UP).longValueExact()
}
