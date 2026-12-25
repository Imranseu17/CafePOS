package com.example.cafepos.presentation.customization

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.cafepos.domain.model.Catalog
import com.example.cafepos.domain.model.Product
import com.example.cafepos.domain.model.ProductSize
import com.example.cafepos.domain.model.SelectedOptionInput
import kotlin.collections.set

@Composable
fun CustomizationDialog(
    product: Product,
    catalog: Catalog,
    onDismiss: () -> Unit,
    onValidate: (ProductSize?, Map<String, Int>, Int) -> List<com.example.cafepos.domain.validation.ValidationError>,
    onAddToCart: (ProductSize?, List<SelectedOptionInput>, Int) -> Unit
) {
    var selectedSize by remember { mutableStateOf(product.sizeList.firstOrNull()) }
    val selectedOptionsMap = remember { mutableStateMapOf<String, Int>() }
    var quantity by remember { mutableIntStateOf(1) }

    val violations = onValidate(selectedSize, selectedOptionsMap, quantity)

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            shape = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("Customize ${product.name}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(12.dp))

                // Size Selection
                if (product.sizeList.isNotEmpty()) {
                    Text("Select Size:", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(4.dp))
                    product.sizeList.forEach { size ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                        ) {
                            RadioButton(
                                selected = selectedSize == size,
                                onClick = { selectedSize = size }
                            )
                            Text("${size.name} (+${size.additionalPrice / 100} BDT)", fontWeight = FontWeight.Medium)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Modifier Groups
                val applicableGroups = product.modifierGroupList
                if (applicableGroups.isNotEmpty()) {
                    Text("Options:", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyColumn(modifier = Modifier.height(180.dp)) {
                        items(applicableGroups) { group ->
                            Text(group.name, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 4.dp))
                            group.options.forEach { opt ->
                                val currentQty = selectedOptionsMap[opt.id] ?: 0
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${opt.name} (+${opt.price / 100} BDT)")
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Button(
                                            onClick = {
                                                if (currentQty > 0) {
                                                    selectedOptionsMap[opt.id] = currentQty - 1
                                                }
                                            },
                                            shape = RoundedCornerShape(8.dp)
                                        ) { Text("-") }
                                        Text(" $currentQty ", fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp))
                                        Button(
                                            onClick = {
                                                selectedOptionsMap[opt.id] = currentQty + 1
                                            },
                                            shape = RoundedCornerShape(8.dp)
                                        ) { Text("+") }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Quantity
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Quantity:", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = { if (quantity > 1) quantity-- },
                            shape = RoundedCornerShape(8.dp)
                        ) { Text("-") }
                        Text(" $quantity ", fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp))
                        Button(
                            onClick = { quantity++ },
                            shape = RoundedCornerShape(8.dp)
                        ) { Text("+") }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Validation errors
                if (violations.isNotEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            violations.forEach { err ->
                                Text("• ${err.message}", color = Color.Red, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val optionsList = selectedOptionsMap.filter { it.value > 0 }.map { (id, qty) ->
                                val opt = catalog.modifierGroup.flatMap { g -> g.options }.find { o -> o.id == id }!!
                                SelectedOptionInput(opt, qty)
                            }
                            onAddToCart(selectedSize, optionsList, quantity)
                        },
                        enabled = violations.isEmpty(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Add to Order")
                    }
                }
            }
        }
    }
}