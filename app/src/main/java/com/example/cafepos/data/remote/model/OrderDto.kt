package com.example.cafepos.data.remote.model


data class OrderDto(
    val clientId: String,
    val receiptNo: String,
    val lines: List<OrderLineDto>,
    val payments: List<PaymentDto>,
    val subtotalPoisha: Long,
    val discountPoisha: Long,
    val discountType: String,
    val vatPoisha: Long,
    val payablePoisha: Long,
    val createdAtServerTime: Long,
    val catalogVersion: Int
)
