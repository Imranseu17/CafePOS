package com.example.cafepos.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "orders",
    indices = [Index("serverDateStr"), Index("status")]
)
data class OrderEntity(
    @PrimaryKey
    val orderId: String,
    val receiptNo: String,
    val subtotalPoisha: Long,
    val p1BakeryDiscountPoisha: Long,
    val p2HappyHourDiscountPoisha: Long,
    val orderDiscountPoisha: Long,
    val discountType: String,
    val vatPoisha: Long,
    val payablePoisha: Long,
    val status: String, // "PAID_UNSYNCED", "SYNCING", "SYNCED", "FAILED"
    val createdAtServerTime: Long,
    val serverDateStr: String, // "YYYYMMDD"
    val catalogVersion: Int,
    val syncAttempts: Int = 0,
    val serverOrderNo: String? = null
)
