package com.example.cafepos.data.repository

import com.example.cafepos.data.local.dao.ProductDao
import com.example.cafepos.data.local.entity.ProductEntity
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class ProductRepository @Inject constructor (
        private val productDao: ProductDao
    ) {


    fun getAllProducts() : Flow<List<ProductEntity>>{
        return productDao.getAllProducts();
    }

    suspend fun insertProduct(product: ProductEntity){
        productDao.insertProduct(product)
    }
}
