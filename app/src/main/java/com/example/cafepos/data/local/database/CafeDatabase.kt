package com.example.cafepos.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.cafepos.data.local.dao.OrderDao
import com.example.cafepos.data.local.dao.ProductDao
import com.example.cafepos.data.local.entity.OrderEntity
import com.example.cafepos.data.local.entity.OrderLineEntity
import com.example.cafepos.data.local.entity.PaymentEntity
import com.example.cafepos.data.local.entity.ProductEntity

@Database(
    entities = [
        OrderEntity::class,
        OrderLineEntity::class,
        PaymentEntity::class,
        ProductEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class CafeDatabase : RoomDatabase() {
    abstract fun orderDao(): OrderDao
    abstract fun productDao(): ProductDao
}
