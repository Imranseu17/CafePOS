package com.example.cafepos.presentation.viewmodel.model

data class SalesSummaryUiState(
    val dateStr: String = "20261120",
    val totalPayableBdt: Long = 0,
    val totalOrdersCount: Int = 0,
    val topItemName: String = "-",
    val topItemUnitsCount: Int = 0,
    val cashTotalPoisha: Long = 0,
    val cardTotalPoisha: Long = 0,
    val unsyncedCount: Int = 0
)
