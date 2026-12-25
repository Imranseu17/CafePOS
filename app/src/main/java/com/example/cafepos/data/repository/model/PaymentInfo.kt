package com.example.cafepos.data.repository.model

data class PaymentInfo(
    val method: String, // "CASH", "CARD"
    val amountPoisha: Long,
    val tenderedPoisha: Long,
    val changePoisha: Long,
    val cardRef: String? = null,
    val authCode: String? = null
)
