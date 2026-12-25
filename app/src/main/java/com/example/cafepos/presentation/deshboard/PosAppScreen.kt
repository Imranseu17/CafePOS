package com.example.cafepos.presentation.deshboard

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.cafepos.domain.model.Product
import com.example.cafepos.presentation.cart.CartView
import com.example.cafepos.presentation.cart.SalesSummaryView
import com.example.cafepos.presentation.catalog.CatalogView
import com.example.cafepos.presentation.customization.CustomizationDialog
import com.example.cafepos.presentation.orders.OrdersHistoryView
import com.example.cafepos.presentation.payment.CheckoutDialog
import com.example.cafepos.presentation.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosAppScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    val catalog by viewModel.catalog.collectAsState()
    val cartItems by viewModel.cartItems.collectAsState()
    val couponCode by viewModel.couponCode.collectAsState()
    val paymentState by viewModel.paymentState.collectAsState()
    val paymentMessage by viewModel.paymentMessage.collectAsState()
    val allOrders by viewModel.allOrders.collectAsState()

    var productToCustomize by remember { mutableStateOf<Product?>(null) }
    var showCheckoutDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = androidx.compose.material3.MaterialTheme.colorScheme.surfaceVariant,
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.LocalCafe,
                        contentDescription = null,
                        tint = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text(
                        "Artisan Café POS",
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        style = androidx.compose.material3.MaterialTheme.typography.titleMedium
                    )
                }
            }
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Storefront, contentDescription = "Catalog") },
                    label = { Text("Catalog") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = {
                        if (cartItems.isNotEmpty()) {
                            BadgedBox(
                                badge = {
                                    Badge { Text("${cartItems.size}") }
                                }
                            ) {
                                Icon(Icons.Default.ShoppingCart, contentDescription = "Cart")
                            }
                        } else {
                            Icon(Icons.Default.ShoppingCart, contentDescription = "Cart")
                        }
                    },
                    label = { Text("Cart") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Assessment, contentDescription = "Summary") },
                    label = { Text("Summary") }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.History, contentDescription = "History") },
                    label = { Text("History") }
                )
            }
        },
        modifier = modifier
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> {
                    CatalogView(
                        catalog = catalog,
                        onProductClick = { productToCustomize = it }
                    )
                }
                1 -> {
                    CartView(
                        cartItems = cartItems,
                        couponCode = couponCode,
                        priceBreakdown = viewModel.calculateCurrentPriceBreakdown(),
                        onRemoveCartItem = { viewModel.removeFromCart(it) },
                        onCouponChange = { viewModel.setCouponCode(it) },
                        onCheckoutClick = { showCheckoutDialog = true }
                    )
                }
                2 -> {
                    val summary = viewModel.computeSalesSummaryForDate("20261120", allOrders)
                    SalesSummaryView(summaryState = summary)
                }
                3 -> {
                    OrdersHistoryView(
                        orders = allOrders,
                        onRetrySync = { viewModel.retryOrderSync(it) }
                    )
                }
            }

            productToCustomize?.let { product ->
                CustomizationDialog(
                    product = product,
                    catalog = catalog!!,
                    onDismiss = { productToCustomize = null },
                    onValidate = { size, optionsMap, qty ->
                        viewModel.validateCustomization(product, size, optionsMap, qty)
                    },
                    onAddToCart = { size, options, qty ->
                        viewModel.addToCart(product, size, options, qty)
                        productToCustomize = null
                    }
                )
            }

            if (showCheckoutDialog) {
                val breakdown = viewModel.calculateCurrentPriceBreakdown()
                if (breakdown != null) {
                    CheckoutDialog(
                        payableBdt = breakdown.payableBdt,
                        paymentState = paymentState,
                        paymentMessage = paymentMessage,
                        onDismiss = {
                            showCheckoutDialog = false
                            if (paymentState == "SUCCESS") {
                                viewModel.clearCart()
                            }
                        },
                        onCashPayment = { tendered ->
                            viewModel.processCashPayment(tendered)
                        },
                        onCardPayment = { amount ->
                            viewModel.processCardPayment(amount)
                        },
                        onSplitPayment = { cardAmt, cashTend ->
                            viewModel.processSplitPayment(cardAmt, cashTend)
                        }
                    )
                }
            }
        }
    }
}
