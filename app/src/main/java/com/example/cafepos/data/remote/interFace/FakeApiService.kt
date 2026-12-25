package com.example.cafepos.data.remote.interFace

import com.example.cafepos.data.remote.model.CatalogResponse
import com.example.cafepos.data.remote.model.OrderDto
import com.example.cafepos.data.remote.model.PostOrderResponse

interface FakeApiService {
    suspend fun getCatalog(): CatalogResponse
    suspend fun postOrder(order: OrderDto): PostOrderResponse
    fun currentServerTime(): Long

    // Test Hooks
    fun setServerTime(timeMillis: Long)
    fun setFailureProbability(ioExceptionProb: Double, http500Prob: Double)
    fun bumpCatalogVersion()
    fun disableSimulatedFailures()
}
