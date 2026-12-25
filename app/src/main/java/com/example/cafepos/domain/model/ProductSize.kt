package com.example.cafepos.domain.model

data class ProductSize(
    val id: String,
    val productId: String,
    val name : String,
    val additionalPrice: Long
)
