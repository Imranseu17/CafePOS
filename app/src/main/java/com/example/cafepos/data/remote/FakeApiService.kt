package com.example.cafepos.data.remote

import com.example.cafepos.data.remote.interFace.FakeApiService
import com.example.cafepos.data.remote.model.CatalogResponse
import com.example.cafepos.data.remote.model.OrderDto
import com.example.cafepos.data.remote.model.PostOrderResponse
import com.example.cafepos.domain.model.Catalog
import com.example.cafepos.domain.model.ModifierGroup
import com.example.cafepos.domain.model.ModifierOption
import com.example.cafepos.domain.model.Product
import com.example.cafepos.domain.model.ProductSize
import com.example.cafepos.domain.model.Rules
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton


@Singleton
class FakeApiServiceImpl @Inject constructor() : FakeApiService {

    private val catalogVersion = AtomicInteger(1)
    private val serverOrderSequence = AtomicInteger(1000)

    // Server time offset relative to System.currentTimeMillis() (default 150s ahead)
    private val timeOffsetMs = AtomicLong(150_000L)
    private var explicitFixedServerTime: Long? = null

    // In-memory server database mapping clientId -> serverOrderNo
    private val savedOrders = ConcurrentHashMap<String, String>()

    private var ioExceptionProbability = 0.20
    private var http500Probability = 0.10
    private var simulateFailures = true
    private var simulateLatency = true

    override fun currentServerTime(): Long {
        val fixed = explicitFixedServerTime
        return fixed ?: (System.currentTimeMillis() + timeOffsetMs.get())
    }

    override suspend fun getCatalog(): CatalogResponse {
        simulateNetworkConditions(isPost = false)
        val now = currentServerTime()
        val cat = buildAppendixACatalog(catalogVersion.get())
        return CatalogResponse(
            version = catalogVersion.get(),
            serverTime = now,
            catalog = cat
        )
    }

    override suspend fun postOrder(order: OrderDto): PostOrderResponse {
        simulateNetworkConditions(isPost = true, orderClientId = order.clientId)

        val now = currentServerTime()
        val existingOrderNo = savedOrders[order.clientId]

        if (existingOrderNo != null) {
            return PostOrderResponse(
                serverOrderNo = existingOrderNo,
                serverTime = now,
                duplicate = true
            )
        }

        val newOrderNo = "SERVER-ORD-${serverOrderSequence.incrementAndGet()}"
        savedOrders[order.clientId] = newOrderNo

        // Check if this call triggers HTTP 500 *after* saving
        if (simulateFailures && Math.random() < http500Probability) {
            throw IOException("HTTP 500 Internal Server Error")
        }

        return PostOrderResponse(
            serverOrderNo = newOrderNo,
            serverTime = now,
            duplicate = false
        )
    }

    private suspend fun simulateNetworkConditions(isPost: Boolean, orderClientId: String? = null) {
        if (simulateLatency) {
            val delayMs = (300..2000).random().toLong()
            kotlinx.coroutines.delay(delayMs)
        }

        if (simulateFailures) {
            if (Math.random() < ioExceptionProbability) {
                throw IOException("Simulated Network Connection Failure (IOException)")
            }
        }
    }

    override fun setServerTime(timeMillis: Long) {
        explicitFixedServerTime = timeMillis
        timeOffsetMs.set(timeMillis - System.currentTimeMillis())
    }

    override fun setFailureProbability(ioExceptionProb: Double, http500Prob: Double) {
        this.ioExceptionProbability = ioExceptionProb
        this.http500Probability = http500Prob
    }

    override fun bumpCatalogVersion() {
        catalogVersion.incrementAndGet()
    }

    override fun disableSimulatedFailures() {
        simulateFailures = false
        simulateLatency = false
        ioExceptionProbability = 0.0
        http500Probability = 0.0
    }

    companion object {
        fun buildAppendixACatalog(version: Int = 1): Catalog {
            val milkGroup = ModifierGroup(
                id = "milk",
                name = "Milk",
                max = 1,
                maxDistinct = 1,
                maxPerOption = 1,
                options = listOf(
                    ModifierOption("oat", "Oat", 6000L, "milk"),
                    ModifierOption("almond", "Almond", 7000L, "milk")
                )
            )

            val shotsGroup = ModifierGroup(
                id = "shots",
                name = "Shots",
                max = 2,
                maxDistinct = 1,
                maxPerOption = 2,
                options = listOf(
                    ModifierOption("extra_shot", "Extra shot", 5000L, "shots")
                )
            )

            val syrupGroup = ModifierGroup(
                id = "syrup",
                name = "Syrup",
                max = 3,
                maxDistinct = 2,
                maxPerOption = 1,
                options = listOf(
                    ModifierOption("vanilla", "Vanilla", 3000L, "syrup"),
                    ModifierOption("caramel", "Caramel", 3000L, "syrup"),
                    ModifierOption("hazelnut", "Hazelnut", 3500L, "syrup")
                )
            )

            val modifierGroups = listOf(milkGroup, shotsGroup, syrupGroup)

            val latteBase = if (version >= 2) 24000L else 22000L

            val products = listOf(
                Product(
                    id = "americano",
                    name = "Americano",
                    category = "BEVERAGE",
                    basePricePoisha = 18000L,
                    sizeList = listOf(
                        ProductSize("regular", "americano", "Regular", 0L),
                        ProductSize("large", "americano", "Large", 4000L)
                    ),
                    modifierGroupList = listOf(milkGroup, shotsGroup, syrupGroup)
                ),
                Product(
                    id = "latte",
                    name = "Latte",
                    category = "BEVERAGE",
                    basePricePoisha = latteBase,
                    sizeList = listOf(
                        ProductSize("regular", "latte", "Regular", 0L),
                        ProductSize("large", "latte", "Large", 5000L)
                    ),
                    modifierGroupList = listOf(milkGroup, shotsGroup, syrupGroup)
                ),
                Product(
                    id = "iced_tea",
                    name = "Iced Tea",
                    category = "BEVERAGE",
                    basePricePoisha = 12000L,
                    sizeList = listOf(
                        ProductSize("regular", "iced_tea", "Regular", 0L),
                        ProductSize("large", "iced_tea", "Large", 3000L)
                    ),
                    modifierGroupList = listOf(syrupGroup)
                ),
                Product(
                    id = "chicken_sandwich",
                    name = "Chicken Sandwich",
                    category = "FOOD",
                    basePricePoisha = 32000L,
                    sizeList = emptyList(),
                    modifierGroupList = emptyList()
                ),
                Product(
                    id = "veg_wrap",
                    name = "Veg Wrap",
                    category = "FOOD",
                    basePricePoisha = 26000L,
                    sizeList = emptyList(),
                    modifierGroupList = emptyList()
                ),
                Product(
                    id = "croissant",
                    name = "Croissant",
                    category = "BAKERY",
                    basePricePoisha = 15000L,
                    sizeList = emptyList(),
                    modifierGroupList = emptyList()
                ),
                Product(
                    id = "brownie",
                    name = "Brownie",
                    category = "BAKERY",
                    basePricePoisha = 12000L,
                    sizeList = emptyList(),
                    modifierGroupList = emptyList()
                )
            )

            val rules = listOf(
                Rules("R1", "requires", "hazelnut", listOf("oat", "almond")),
                Rules("R2", "excludes", "almond", listOf("caramel"))
            )

            return Catalog(
                allProduct = products,
                modifierGroup = modifierGroups,
                rules = rules
            )
        }
    }
}
