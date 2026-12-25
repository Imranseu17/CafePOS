package com.example.cafepos.domain.model

data class Selection(
    val productId : String,
    val sizeId : String?,
    val modifierSelections : List<SelectedModifier>,
    val quantity : Int
)
