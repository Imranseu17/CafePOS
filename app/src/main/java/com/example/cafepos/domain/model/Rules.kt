package com.example.cafepos.domain.model

data class Rules(
    val id: String,
    val type : String,
    val sourceOptionId: String,
    val targetOptionIds : List<String> ,
)
