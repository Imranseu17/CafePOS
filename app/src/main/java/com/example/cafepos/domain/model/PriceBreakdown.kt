package com.example.cafepos.domain.model

data class PriceBreakdown(
    val lineBreakdowns: List<OrderLineBreakdown>,
    val grossTotalPoisha: Long,
    val p1BakeryDiscountPoisha: Long,
    val p2HappyHourDiscountPoisha: Long,
    val subtotalPoisha: Long,
    val discountType: String, // "NONE", "T1", "C1"
    val orderDiscountPoisha: Long,
    val discountedSubtotalPoisha: Long,
    val vatPoisha: Long,
    val payablePoisha: Long,
    val payableBdt: Long
)
