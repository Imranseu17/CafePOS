package com.example.cafepos.domain.model

data class ModifierGroup(
    val id: String,
    val name : String,
    val max: Int,
    val maxDistinct: Int,
    val maxPerOption: Int,
    val options : List<ModifierOption>
)
