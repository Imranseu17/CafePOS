package com.example.cafepos.domain.model

data class Product(
    val id: String,
    val name: String,
    val category: String, // "BEVERAGE", "FOOD", "BAKERY"
    val basePricePoisha: Long,
    val sizeList: List<ProductSize>,
    val modifierGroupList: List<ModifierGroup>
)
