package com.example.cafepos.domain.model

data class OrderLineBreakdown(
    val lineInput: OrderLineInput,
    val unitPricePoisha: Long,
    val lineTotalPoisha: Long,
    val happyHourDiscountPoisha: Long
)
