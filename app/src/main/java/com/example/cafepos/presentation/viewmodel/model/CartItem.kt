package com.example.cafepos.presentation.viewmodel.model

import com.example.cafepos.domain.model.Product
import com.example.cafepos.domain.model.ProductSize
import com.example.cafepos.domain.model.SelectedOptionInput
import java.util.UUID

data class CartItem (
    val cartItemId: String = UUID.randomUUID().toString(),
    val product: Product,
    val selectedSize: ProductSize?,
    val selectedOptions: List<SelectedOptionInput>,
    val quantity: Int
)