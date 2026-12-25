package com.example.cafepos.data.remote.model

data class OrderLineDto(
    val productId: String,
    val productName: String,
    val sizeName: String?,
    val unitPricePoisha: Long,
    val lineTotalPoisha: Long,
    val quantity: Int,
    val optionsJson: String
)
