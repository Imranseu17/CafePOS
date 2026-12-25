package com.example.cafepos.domain.validation

data class ValidationError (
    val ruleId : String,
    val message : String,
)