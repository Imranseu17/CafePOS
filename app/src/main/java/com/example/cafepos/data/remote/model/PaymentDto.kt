package com.example.cafepos.data.remote.model

data class PaymentDto(
    val method: String,
    val amountPoisha: Long,
    val tenderedPoisha: Long,
    val changePoisha: Long,
    val cardRef: String?,
    val authCode: String?
)