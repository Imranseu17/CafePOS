package com.example.cafepos.domain.model

data class Catalog(
    val allProduct: List<Product>,
    val modifierGroup: List<ModifierGroup>,
    val rules: List<Rules>,
)
