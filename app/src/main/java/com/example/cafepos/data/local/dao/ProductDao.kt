package com.example.cafepos.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.cafepos.data.local.entity.ProductEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query("SELECT * FROM products")
    fun getAllProducts() : Flow<List<ProductEntity>>
    @Insert
    suspend fun insertProduct(product: ProductEntity)
}