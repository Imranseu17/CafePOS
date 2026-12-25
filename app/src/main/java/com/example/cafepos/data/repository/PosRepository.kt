package com.example.cafepos.data.repository

import com.example.cafepos.data.local.ServerTimeManager
import com.example.cafepos.data.local.dao.OrderDao
import com.example.cafepos.data.local.entity.OrderEntity
import com.example.cafepos.data.local.entity.OrderLineEntity
import com.example.cafepos.data.local.entity.OrderWithDetails
import com.example.cafepos.data.local.entity.PaymentEntity
import com.example.cafepos.data.remote.FakeApiServiceImpl
import com.example.cafepos.data.remote.interFace.FakeApiService
import com.example.cafepos.data.remote.model.OrderDto
import com.example.cafepos.data.remote.model.OrderLineDto
import com.example.cafepos.data.remote.model.PaymentDto
import com.example.cafepos.data.repository.model.PaymentInfo
import com.example.cafepos.domain.model.Catalog
import com.example.cafepos.domain.model.OrderLineInput
import com.example.cafepos.domain.model.SelectedOptionInput
import com.example.cafepos.domain.pricing.priceOrder
import com.google.gson.Gson
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PosRepository @Inject constructor(
    private val orderDao: OrderDao,
    private val fakeApiService: FakeApiService,
    private val serverTimeManager: ServerTimeManager
) {
    private val gson = Gson()
    private val dhakaTz = TimeZone.getTimeZone("Asia/Dhaka")

    suspend fun getCatalog(): Catalog {
        val response = fakeApiService.getCatalog()
        serverTimeManager.saveServerTimeOffset(response.serverTime)
        return response.catalog
    }

    fun currentServerTime(): Long {
        return serverTimeManager.currentServerTime()
    }

    fun getAllOrders(): Flow<List<OrderWithDetails>> {
        return orderDao.getAllOrdersWithDetails()
    }

    fun getOrdersForDate(dateStr: String): Flow<List<OrderWithDetails>> {
        return orderDao.getOrdersForDate(dateStr)
    }

    fun getUnsyncedOrdersFlow(): Flow<List<OrderWithDetails>> {
        return orderDao.getUnsyncedOrdersFlow()
    }

    suspend fun getUnsyncedOrders(): List<OrderWithDetails> {
        return orderDao.getUnsyncedOrders()
    }

    suspend fun createAndSaveOrder(
        lines: List<OrderLineInput>,
        catalog: Catalog,
        couponCode: String?,
        payments: List<PaymentInfo>,
        explicitServerTime: Long? = null,
        explicitOrderId: String? = null
    ): OrderWithDetails {
        val serverTime = explicitServerTime ?: currentServerTime()
        val priceBreakdown = priceOrder(lines, catalog, couponCode, serverTime)

        val orderId = explicitOrderId ?: UUID.randomUUID().toString()

        val sdf = SimpleDateFormat("yyyyMMdd", Locale.US).apply {
            timeZone = dhakaTz
        }
        val dateStr = sdf.format(Date(serverTime))

        val todayCount = orderDao.getCountForDate(dateStr)
        val seqNo = todayCount + 1
        val receiptNo = String.format(Locale.US, "T1-%s-%04d", dateStr, seqNo)

        val orderEntity = OrderEntity(
            orderId = orderId,
            receiptNo = receiptNo,
            subtotalPoisha = priceBreakdown.subtotalPoisha,
            p1BakeryDiscountPoisha = priceBreakdown.p1BakeryDiscountPoisha,
            p2HappyHourDiscountPoisha = priceBreakdown.p2HappyHourDiscountPoisha,
            orderDiscountPoisha = priceBreakdown.orderDiscountPoisha,
            discountType = priceBreakdown.discountType,
            vatPoisha = priceBreakdown.vatPoisha,
            payablePoisha = priceBreakdown.payablePoisha,
            status = "PAID_UNSYNCED",
            createdAtServerTime = serverTime,
            serverDateStr = dateStr,
            catalogVersion = 1,
            syncAttempts = 0
        )

        val lineEntities = priceBreakdown.lineBreakdowns.map { lineBrk ->
            val optionsJson = gson.toJson(lineBrk.lineInput.selectedOptions.map {
                mapOf(
                    "id" to it.option.id,
                    "name" to it.option.name,
                    "price" to it.option.price,
                    "quantity" to it.quantity
                )
            })

            OrderLineEntity(
                orderId = orderId,
                productId = lineBrk.lineInput.product.id,
                productName = lineBrk.lineInput.product.name,
                category = lineBrk.lineInput.product.category,
                sizeName = lineBrk.lineInput.selectedSize?.name,
                unitPricePoisha = lineBrk.unitPricePoisha,
                lineTotalPoisha = lineBrk.lineTotalPoisha,
                quantity = lineBrk.lineInput.quantity,
                optionsJson = optionsJson
            )
        }

        val paymentEntities = payments.map { p ->
            PaymentEntity(
                orderId = orderId,
                method = p.method,
                amountPoisha = p.amountPoisha,
                tenderedPoisha = p.tenderedPoisha,
                changePoisha = p.changePoisha,
                cardRef = p.cardRef,
                authCode = p.authCode
            )
        }

        orderDao.insertCompleteOrder(orderEntity, lineEntities, paymentEntities)

        return OrderWithDetails(orderEntity, lineEntities, paymentEntities)
    }

    suspend fun syncSingleOrder(orderWithDetails: OrderWithDetails): Boolean {
        val order = orderWithDetails.order

        val orderDto = OrderDto(
            clientId = order.orderId,
            receiptNo = order.receiptNo,
            lines = orderWithDetails.lines.map { l ->
                OrderLineDto(
                    productId = l.productId,
                    productName = l.productName,
                    sizeName = l.sizeName,
                    unitPricePoisha = l.unitPricePoisha,
                    lineTotalPoisha = l.lineTotalPoisha,
                    quantity = l.quantity,
                    optionsJson = l.optionsJson
                )
            },
            payments = orderWithDetails.payments.map { p ->
                PaymentDto(
                    method = p.method,
                    amountPoisha = p.amountPoisha,
                    tenderedPoisha = p.tenderedPoisha,
                    changePoisha = p.changePoisha,
                    cardRef = p.cardRef,
                    authCode = p.authCode
                )
            },
            subtotalPoisha = order.subtotalPoisha,
            discountPoisha = order.orderDiscountPoisha,
            discountType = order.discountType,
            vatPoisha = order.vatPoisha,
            payablePoisha = order.payablePoisha,
            createdAtServerTime = order.createdAtServerTime,
            catalogVersion = order.catalogVersion
        )

        val newAttempts = order.syncAttempts + 1

        return try {
            val response = fakeApiService.postOrder(orderDto)
            orderDao.updateOrderStatus(
                orderId = order.orderId,
                status = "SYNCED",
                serverOrderNo = response.serverOrderNo,
                syncAttempts = newAttempts
            )
            true
        } catch (_: Exception) {
            val newStatus = if (newAttempts >= 5) "FAILED" else "PAID_UNSYNCED"
            orderDao.updateSyncAttempts(
                orderId = order.orderId,
                syncAttempts = newAttempts,
                status = newStatus
            )
            false
        }
    }

    suspend fun retryFailedOrder(orderId: String) {
        orderDao.updateSyncAttempts(orderId = orderId, syncAttempts = 0, status = "PAID_UNSYNCED")
        val unsynced = orderDao.getUnsyncedOrders().find { it.order.orderId == orderId }
        if (unsynced != null) {
            syncSingleOrder(unsynced)
        }
    }

    suspend fun seedAppendixBOrders() {
        val catalog = FakeApiServiceImpl.buildAppendixACatalog()
        val productsMap = catalog.allProduct.associateBy { it.id }

        // Date: 20 November 2026 (Asia/Dhaka)
        fun parseTime(hour: Int, min: Int): Long {
            val cal = Calendar.getInstance(dhakaTz).apply {
                clear()
                set(2026, Calendar.NOVEMBER, 20, hour, min, 0)
            }
            return cal.timeInMillis
        }

        // Check if already seeded
        val existing = orderDao.getCountForDate("20261120")
        if (existing > 0) return

        // O1: 08:40 Americano Regular x1; Croissant x1. Cash
        val o1Lines = listOf(
            OrderLineInput(
                product = productsMap["americano"]!!,
                selectedSize = productsMap["americano"]!!.sizeList.find { it.id == "regular" },
                selectedOptions = emptyList(),
                quantity = 1
            ),
            OrderLineInput(
                product = productsMap["croissant"]!!,
                selectedSize = null,
                selectedOptions = emptyList(),
                quantity = 1
            )
        )
        val o1Breakdown = priceOrder(o1Lines, catalog, null, parseTime(8, 40))
        createAndSaveOrder(
            lines = o1Lines,
            catalog = catalog,
            couponCode = null,
            payments = listOf(
                PaymentInfo("CASH", o1Breakdown.payablePoisha, o1Breakdown.payablePoisha, 0L)
            ),
            explicitServerTime = parseTime(8, 40),
            explicitOrderId = "O1-CLIENT-ID"
        )

        // O2: 15:10 Latte Large + Oat x2; Brownie x3. Card
        val latteOptions = listOf(
            SelectedOptionInput(
                catalog.modifierGroup.flatMap { it.options }.find { it.id == "oat" }!!, 1
            )
        )
        val o2Lines = listOf(
            OrderLineInput(
                product = productsMap["latte"]!!,
                selectedSize = productsMap["latte"]!!.sizeList.find { it.id == "large" },
                selectedOptions = latteOptions,
                quantity = 2
            ),
            OrderLineInput(
                product = productsMap["brownie"]!!,
                selectedSize = null,
                selectedOptions = emptyList(),
                quantity = 3
            )
        )
        val o2Breakdown = priceOrder(o2Lines, catalog, null, parseTime(15, 10))
        createAndSaveOrder(
            lines = o2Lines,
            catalog = catalog,
            couponCode = null,
            payments = listOf(
                PaymentInfo("CARD", o2Breakdown.payablePoisha, o2Breakdown.payablePoisha, 0L, cardRef = "REF-O2", authCode = "AUTH-O2")
            ),
            explicitServerTime = parseTime(15, 10),
            explicitOrderId = "O2-CLIENT-ID"
        )

        // O3: 16:59 Iced Tea Large x3; Chicken Sandwich x2. Coupon: DEVS10. Payment: Card 500, rest Cash
        val o3Lines = listOf(
            OrderLineInput(
                product = productsMap["iced_tea"]!!,
                selectedSize = productsMap["iced_tea"]!!.sizeList.find { it.id == "large" },
                selectedOptions = emptyList(),
                quantity = 3
            ),
            OrderLineInput(
                product = productsMap["chicken_sandwich"]!!,
                selectedSize = null,
                selectedOptions = emptyList(),
                quantity = 2
            )
        )
        val o3Breakdown = priceOrder(o3Lines, catalog, "DEVS10", parseTime(16, 59))
        val card500Poisha = 50000L
        val restCashPoisha = maxOf(0L, o3Breakdown.payablePoisha - card500Poisha)
        createAndSaveOrder(
            lines = o3Lines,
            catalog = catalog,
            couponCode = "DEVS10",
            payments = listOf(
                PaymentInfo("CARD", card500Poisha, card500Poisha, 0L, cardRef = "REF-O3", authCode = "AUTH-O3"),
                PaymentInfo("CASH", restCashPoisha, restCashPoisha, 0L)
            ),
            explicitServerTime = parseTime(16, 59),
            explicitOrderId = "O3-CLIENT-ID"
        )

        // O4: 17:00 Americano Large + Oat + Extra shot x2 + Hazelnut x1; Veg Wrap x2; Brownie x1; Croissant x2. Card
        val o4Options = listOf(
            SelectedOptionInput(catalog.modifierGroup.flatMap { it.options }.find { it.id == "oat" }!!, 1),
            SelectedOptionInput(catalog.modifierGroup.flatMap { it.options }.find { it.id == "extra_shot" }!!, 2),
            SelectedOptionInput(catalog.modifierGroup.flatMap { it.options }.find { it.id == "hazelnut" }!!, 1)
        )
        val o4Lines = listOf(
            OrderLineInput(
                product = productsMap["americano"]!!,
                selectedSize = productsMap["americano"]!!.sizeList.find { it.id == "large" },
                selectedOptions = o4Options,
                quantity = 1
            ),
            OrderLineInput(
                product = productsMap["veg_wrap"]!!,
                selectedSize = null,
                selectedOptions = emptyList(),
                quantity = 2
            ),
            OrderLineInput(
                product = productsMap["brownie"]!!,
                selectedSize = null,
                selectedOptions = emptyList(),
                quantity = 1
            ),
            OrderLineInput(
                product = productsMap["croissant"]!!,
                selectedSize = null,
                selectedOptions = emptyList(),
                quantity = 2
            )
        )
        val o4Breakdown = priceOrder(o4Lines, catalog, null, parseTime(17, 0))
        createAndSaveOrder(
            lines = o4Lines,
            catalog = catalog,
            couponCode = null,
            payments = listOf(
                PaymentInfo("CARD", o4Breakdown.payablePoisha, o4Breakdown.payablePoisha, 0L, cardRef = "REF-O4", authCode = "AUTH-O4")
            ),
            explicitServerTime = parseTime(17, 0),
            explicitOrderId = "O4-CLIENT-ID"
        )

        // O5: 11:20 Latte Regular + Almond x1; Veg Wrap x1. Coupon: DEVS10. Cash
        val almondOption = listOf(
            SelectedOptionInput(catalog.modifierGroup.flatMap { it.options }.find { it.id == "almond" }!!, 1)
        )
        val o5Lines = listOf(
            OrderLineInput(
                product = productsMap["latte"]!!,
                selectedSize = productsMap["latte"]!!.sizeList.find { it.id == "regular" },
                selectedOptions = almondOption,
                quantity = 1
            ),
            OrderLineInput(
                product = productsMap["veg_wrap"]!!,
                selectedSize = null,
                selectedOptions = emptyList(),
                quantity = 1
            )
        )
        val o5Breakdown = priceOrder(o5Lines, catalog, "DEVS10", parseTime(11, 20))
        createAndSaveOrder(
            lines = o5Lines,
            catalog = catalog,
            couponCode = "DEVS10",
            payments = listOf(
                PaymentInfo("CASH", o5Breakdown.payablePoisha, o5Breakdown.payablePoisha, 0L)
            ),
            explicitServerTime = parseTime(11, 20),
            explicitOrderId = "O5-CLIENT-ID"
        )

        // O6: 15:45 Croissant x6; Americano Regular x2. Cash
        val o6Lines = listOf(
            OrderLineInput(
                product = productsMap["croissant"]!!,
                selectedSize = null,
                selectedOptions = emptyList(),
                quantity = 6
            ),
            OrderLineInput(
                product = productsMap["americano"]!!,
                selectedSize = productsMap["americano"]!!.sizeList.find { it.id == "regular" },
                selectedOptions = emptyList(),
                quantity = 2
            )
        )
        val o6Breakdown = priceOrder(o6Lines, catalog, null, parseTime(15, 45))
        createAndSaveOrder(
            lines = o6Lines,
            catalog = catalog,
            couponCode = null,
            payments = listOf(
                PaymentInfo("CASH", o6Breakdown.payablePoisha, o6Breakdown.payablePoisha, 0L)
            ),
            explicitServerTime = parseTime(15, 45),
            explicitOrderId = "O6-CLIENT-ID"
        )
    }
}
