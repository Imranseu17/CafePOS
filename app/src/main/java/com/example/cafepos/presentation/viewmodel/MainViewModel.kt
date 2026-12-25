package com.example.cafepos.presentation.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cafepos.data.local.entity.OrderWithDetails
import com.example.cafepos.data.repository.PosRepository
import com.example.cafepos.data.repository.model.PaymentInfo
import com.example.cafepos.domain.model.Catalog
import com.example.cafepos.domain.model.OrderLineInput
import com.example.cafepos.domain.model.PriceBreakdown
import com.example.cafepos.domain.model.Product
import com.example.cafepos.domain.model.ProductSize
import com.example.cafepos.domain.model.SelectedModifier
import com.example.cafepos.domain.model.SelectedOptionInput
import com.example.cafepos.domain.model.Selection
import com.example.cafepos.domain.validation.ValidationError
import com.example.cafepos.domain.pricing.priceOrder
import com.example.cafepos.domain.validation.validate
import com.example.cafepos.payment.terminal.CardPaymentResult
import com.example.cafepos.payment.terminal.CardTerminalWrapper
import com.example.cafepos.presentation.viewmodel.model.CartItem
import com.example.cafepos.presentation.viewmodel.model.SalesSummaryUiState
import com.example.cafepos.worker.OrderSyncWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.TimeZone
import java.util.UUID
import javax.inject.Inject
import kotlin.collections.map


@HiltViewModel
class MainViewModel @Inject constructor(
    private val posRepository: PosRepository,
    private val cardTerminalWrapper: CardTerminalWrapper,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _catalog = MutableStateFlow<Catalog?>(null)
    val catalog: StateFlow<Catalog?> = _catalog.asStateFlow()

    private val _cartItems = MutableStateFlow<List<CartItem>>(emptyList())
    val cartItems: StateFlow<List<CartItem>> = _cartItems.asStateFlow()

    private val _couponCode = MutableStateFlow<String?>("")
    val couponCode: StateFlow<String?> = _couponCode.asStateFlow()

    private val _paymentState = MutableStateFlow<String>("IDLE") // IDLE, PROCESSING, SUCCESS, ERROR
    val paymentState: StateFlow<String> = _paymentState.asStateFlow()

    private val _paymentMessage = MutableStateFlow<String>("")
    val paymentMessage: StateFlow<String> = _paymentMessage.asStateFlow()

    private val _lastCompletedReceipt = MutableStateFlow<String?>(null)
    val lastCompletedReceipt: StateFlow<String?> = _lastCompletedReceipt.asStateFlow()

    val allOrders: StateFlow<List<OrderWithDetails>> =
        posRepository.getAllOrders().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val dhakaTz = TimeZone.getTimeZone("Asia/Dhaka")

    init {
        viewModelScope.launch {
            posRepository.seedAppendixBOrders()
            loadCatalog()
        }
    }

    fun loadCatalog() {
        viewModelScope.launch {
            try {
                val cat = posRepository.getCatalog()
                _catalog.value = cat
            } catch (_: Exception) {
            }
        }
    }

    fun setCouponCode(code: String?) {
        _couponCode.value = code
    }

    fun addToCart(
        product: Product,
        size: ProductSize?,
        options: List<SelectedOptionInput>,
        quantity: Int
    ) {
        val newItem = CartItem(
            product = product,
            selectedSize = size,
            selectedOptions = options,
            quantity = quantity
        )
        _cartItems.value = _cartItems.value + newItem
    }

    fun removeFromCart(cartItemId: String) {
        _cartItems.value = _cartItems.value.filter { it.cartItemId != cartItemId }
    }

    fun clearCart() {
        _cartItems.value = emptyList()
        _couponCode.value = ""
        _paymentState.value = "IDLE"
        _paymentMessage.value = ""
    }

    fun calculateCurrentPriceBreakdown(): PriceBreakdown? {
        val cat = _catalog.value ?: return null
        val lines = _cartItems.value.map { item ->
            OrderLineInput(
                product = item.product,
                selectedSize = item.selectedSize,
                selectedOptions = item.selectedOptions,
                quantity = item.quantity
            )
        }
        val serverTime = posRepository.currentServerTime()
        return priceOrder(lines, cat, _couponCode.value, serverTime)
    }

    fun validateCustomization(
        product: Product,
        size: ProductSize?,
        selectedOptionsMap: Map<String, Int>,
        quantity: Int
    ): List<ValidationError> {
        val cat = _catalog.value ?: return emptyList<ValidationError>()
        val modifierSelections = selectedOptionsMap.map { (id, qty) -> SelectedModifier(id, qty) }
        val selection = Selection(
            productId = product.id,
            sizeId = size?.id,
            modifierSelections = modifierSelections,
            quantity = quantity
        )
        return validate(selection, product, cat)
    }

    fun processCashPayment(tenderedBdt: Long) {
        val breakdown = calculateCurrentPriceBreakdown() ?: return
        val cat = _catalog.value ?: return
        val payablePoisha = breakdown.payablePoisha
        val tenderedPoisha = tenderedBdt * 100

        if (tenderedPoisha < payablePoisha) {
            _paymentState.value = "ERROR"
            _paymentMessage.value = "Tendered cash is less than total payable!"
            return
        }

        val changePoisha = tenderedPoisha - payablePoisha
        val paymentInfo = PaymentInfo(
            method = "CASH",
            amountPoisha = payablePoisha,
            tenderedPoisha = tenderedPoisha,
            changePoisha = changePoisha
        )

        saveOrderAndTriggerSync(listOf(paymentInfo), cat)
    }

    fun processCardPayment(cardAmountBdt: Long) {
        val breakdown = calculateCurrentPriceBreakdown() ?: return
        val cat = _catalog.value ?: return
        val cardAmountPoisha = cardAmountBdt * 100

        _paymentState.value = "PROCESSING"
        _paymentMessage.value = "Processing card charge..."

        viewModelScope.launch {
            val orderId = UUID.randomUUID().toString()
            val cardRef = "REF-$orderId-1"
            val result = cardTerminalWrapper.chargeCard(cardAmountPoisha, cardRef)

            when (result) {
                is CardPaymentResult.Approved -> {
                    val paymentInfo = PaymentInfo(
                        method = "CARD",
                        amountPoisha = cardAmountPoisha,
                        tenderedPoisha = cardAmountPoisha,
                        changePoisha = 0L,
                        cardRef = cardRef,
                        authCode = result.authCode
                    )
                    saveOrderAndTriggerSync(listOf(paymentInfo), cat, explicitOrderId = orderId)
                }
                is CardPaymentResult.Declined -> {
                    _paymentState.value = "ERROR"
                    _paymentMessage.value = "Card Declined: ${result.reason}"
                }
                is CardPaymentResult.Unknown -> {
                    _paymentState.value = "ERROR"
                    _paymentMessage.value = "Card Status Unknown: ${result.reason}"
                }
            }
        }
    }

    fun processSplitPayment(cardAmountBdt: Long, cashTenderedBdt: Long) {
        val breakdown = calculateCurrentPriceBreakdown() ?: return
        val cat = _catalog.value ?: return
        val payablePoisha = breakdown.payablePoisha
        val cardAmountPoisha = cardAmountBdt * 100

        if (cardAmountPoisha >= payablePoisha) {
            _paymentState.value = "ERROR"
            _paymentMessage.value = "Card amount in split payment must be less than total payable!"
            return
        }

        val remainingCashPoisha = payablePoisha - cardAmountPoisha
        val cashTenderedPoisha = cashTenderedBdt * 100

        if (cashTenderedPoisha < remainingCashPoisha) {
            _paymentState.value = "ERROR"
            _paymentMessage.value = "Tendered cash is insufficient for remaining amount!"
            return
        }

        _paymentState.value = "PROCESSING"
        _paymentMessage.value = "Processing card charge for split payment..."

        viewModelScope.launch {
            val orderId = UUID.randomUUID().toString()
            val cardRef = "REF-$orderId-1"
            val cardResult = cardTerminalWrapper.chargeCard(cardAmountPoisha, cardRef)

            when (cardResult) {
                is CardPaymentResult.Approved -> {
                    val cashChangePoisha = cashTenderedPoisha - remainingCashPoisha
                    val cardPayment = PaymentInfo(
                        method = "CARD",
                        amountPoisha = cardAmountPoisha,
                        tenderedPoisha = cardAmountPoisha,
                        changePoisha = 0L,
                        cardRef = cardRef,
                        authCode = cardResult.authCode
                    )
                    val cashPayment = PaymentInfo(
                        method = "CASH",
                        amountPoisha = remainingCashPoisha,
                        tenderedPoisha = cashTenderedPoisha,
                        changePoisha = cashChangePoisha
                    )

                    saveOrderAndTriggerSync(listOf(cardPayment, cashPayment), cat, explicitOrderId = orderId)
                }
                is CardPaymentResult.Declined -> {
                    _paymentState.value = "ERROR"
                    _paymentMessage.value = "Card Declined! No cash collected. Reason: ${cardResult.reason}"
                }
                is CardPaymentResult.Unknown -> {
                    _paymentState.value = "ERROR"
                    _paymentMessage.value = "Card Status Unknown. Reason: ${cardResult.reason}"
                }
            }
        }
    }

    private fun saveOrderAndTriggerSync(
        payments: List<PaymentInfo>,
        catalog: Catalog,
        explicitOrderId: String? = null
    ) {
        viewModelScope.launch {
            try {
                val lines = _cartItems.value.map { item ->
                    OrderLineInput(
                        product = item.product,
                        selectedSize = item.selectedSize,
                        selectedOptions = item.selectedOptions,
                        quantity = item.quantity
                    )
                }

                val savedOrder = posRepository.createAndSaveOrder(
                    lines = lines,
                    catalog = catalog,
                    couponCode = _couponCode.value,
                    payments = payments,
                    explicitOrderId = explicitOrderId
                )

                _lastCompletedReceipt.value = savedOrder.order.receiptNo
                _paymentState.value = "SUCCESS"
                _paymentMessage.value = "Order Saved! Receipt: ${savedOrder.order.receiptNo}"

                // Clear cart after payment
                _cartItems.value = emptyList()
                _couponCode.value = ""

                // Enqueue WorkManager sync
                OrderSyncWorker.enqueue(context)
            } catch (e: Exception) {
                _paymentState.value = "ERROR"
                _paymentMessage.value = "Failed to save order: ${e.message}"
            }
        }
    }

    fun retryOrderSync(orderId: String) {
        viewModelScope.launch {
            posRepository.retryFailedOrder(orderId)
            OrderSyncWorker.enqueue(context)
        }
    }

    fun computeSalesSummaryForDate(dateStr: String, orders: List<OrderWithDetails>): SalesSummaryUiState {
        val daysOrders = orders.filter { it.order.serverDateStr == dateStr }

        var totalPayablePoisha = 0L
        var cashTotalPoisha = 0L
        var cardTotalPoisha = 0L
        val itemUnitsMap = mutableMapOf<String, Int>()

        for (ord in daysOrders) {
            totalPayablePoisha += ord.order.payablePoisha

            for (p in ord.payments) {
                if (p.method == "CASH") {
                    cashTotalPoisha += p.amountPoisha
                } else if (p.method == "CARD") {
                    cardTotalPoisha += p.amountPoisha
                }
            }

            for (l in ord.lines) {
                val current = itemUnitsMap.getOrDefault(l.productName, 0)
                itemUnitsMap[l.productName] = current + l.quantity
            }
        }

        val topEntry = itemUnitsMap.maxByOrNull { it.value }

        val unsyncedCount = daysOrders.count { it.order.status != "SYNCED" }

        return SalesSummaryUiState(
            dateStr = dateStr,
            totalPayableBdt = totalPayablePoisha / 100,
            totalOrdersCount = daysOrders.size,
            topItemName = topEntry?.key ?: "-",
            topItemUnitsCount = topEntry?.value ?: 0,
            cashTotalPoisha = cashTotalPoisha,
            cardTotalPoisha = cardTotalPoisha,
            unsyncedCount = unsyncedCount
        )
    }
}
