package com.example.cafepos.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation

data class OrderWithDetails(
    @Embedded val order: OrderEntity,
    @Relation(parentColumn = "orderId", entityColumn = "orderId") val lines: List<OrderLineEntity>,
    @Relation(parentColumn = "orderId", entityColumn = "orderId") val payments: List<PaymentEntity>
)
