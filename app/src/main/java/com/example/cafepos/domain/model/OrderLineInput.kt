package com.example.cafepos.domain.model

data class OrderLineInput(
    val product: Product,
    val selectedSize: ProductSize?,
    val selectedOptions: List<SelectedOptionInput>,
    val quantity: Int
)
