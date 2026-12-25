package com.example.cafepos.data.remote.model

data class PostOrderResponse(
    val serverOrderNo: String,
    val serverTime: Long,
    val duplicate: Boolean
)
