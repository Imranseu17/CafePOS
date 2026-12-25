package com.example.cafepos.presentation.payment

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

@Composable
fun CheckoutDialog(
    payableBdt: Long,
    paymentState: String,
    paymentMessage: String,
    onDismiss: () -> Unit,
    onCashPayment: (Long) -> Unit,
    onCardPayment: (Long) -> Unit,
    onSplitPayment: (Long, Long) -> Unit
) {
    var mode by remember { mutableStateOf("CASH") } // CASH, CARD, SPLIT
    var cashTenderedText by remember { mutableStateOf(payableBdt.toString()) }
    var cardAmountText by remember { mutableStateOf((payableBdt / 2).toString()) }
    var splitCashTenderedText by remember { mutableStateOf((payableBdt - (payableBdt / 2)).toString()) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            shape = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("Checkout", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                Text("Total Payable: $payableBdt BDT", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(16.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { mode = "CASH" },
                        modifier = Modifier.weight(1f),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = if (mode == "CASH") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (mode == "CASH") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) { Text("Cash") }
                    Button(
                        onClick = { mode = "CARD" },
                        modifier = Modifier.weight(1f),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = if (mode == "CARD") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (mode == "CARD") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) { Text("Card") }
                    Button(
                        onClick = { mode = "SPLIT" },
                        modifier = Modifier.weight(1f),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = if (mode == "SPLIT") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (mode == "SPLIT") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) { Text("Split") }
                }

                Spacer(modifier = Modifier.height(16.dp))

                when (mode) {
                    "CASH" -> {
                        OutlinedTextField(
                            value = cashTenderedText,
                            onValueChange = { cashTenderedText = it },
                            label = { Text("Tendered Cash (BDT)") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                    "CARD" -> {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                "Terminal Card Charge: $payableBdt BDT",
                                modifier = Modifier.padding(16.dp),
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                    "SPLIT" -> {
                        OutlinedTextField(
                            value = cardAmountText,
                            onValueChange = { cardAmountText = it },
                            label = { Text("Card Amount (BDT)") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = splitCashTenderedText,
                            onValueChange = { splitCashTenderedText = it },
                            label = { Text("Cash Tendered (BDT)") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (paymentMessage.isNotEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = if (paymentState == "ERROR") Color(0xFFFFEBEE) else Color(0xFFE8F5E9)),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            paymentMessage,
                            modifier = Modifier.padding(12.dp),
                            color = if (paymentState == "ERROR") Color.Red else Color(0xFF2E7D32),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                if (paymentState == "PROCESSING") {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                    Spacer(modifier = Modifier.height(12.dp))
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Close") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            when (mode) {
                                "CASH" -> onCashPayment(cashTenderedText.toLongOrNull() ?: 0L)
                                "CARD" -> onCardPayment(payableBdt)
                                "SPLIT" -> onSplitPayment(
                                    cardAmountText.toLongOrNull() ?: 0L,
                                    splitCashTenderedText.toLongOrNull() ?: 0L
                                )
                            }
                        },
                        enabled = paymentState != "PROCESSING",
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Confirm Pay")
                    }
                }
            }
        }
    }
}