package com.example.ui

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.ADDIS_SUBCITIES
import com.example.data.CartItem
import com.example.data.FavoriteItem
import com.example.data.PaymentGatewayStatus
import com.example.data.PaymentMethod
import com.example.data.StoreCatalogSeed
import com.example.data.StoreOrder
import com.example.data.StoreProduct
import com.example.data.formatEtb
import com.example.ui.theme.EthioGreen
import com.example.ui.theme.EthioRed
import com.example.ui.theme.NotoSansEthiopic
import com.example.ui.theme.StoreGold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailSheet(
    product: StoreProduct,
    previewDataUrl: String?,
    isFavorite: Boolean,
    onAddToCart: () -> Unit,
    onToggleFavorite: () -> Unit,
    onGoToShelf: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val decodedBitmap = remember(previewDataUrl) {
        if (previewDataUrl.isNullOrBlank() || !previewDataUrl.startsWith("data:image/")) null
        else try {
            val base64 = previewDataUrl.substringAfter("base64,", "")
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().height(190.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (decodedBitmap != null) {
                        Image(
                            bitmap = decodedBitmap,
                            contentDescription = product.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(180.dp),
                        )
                    } else {
                        Text(
                            text = StoreCatalogSeed.productEmoji(product.modelType, product.categoryId),
                            style = MaterialTheme.typography.displaySmall,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = product.amharicName,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = NotoSansEthiopic),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "${product.weightKg} kg · ${product.stock} in stock",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (!product.description.isNullOrBlank()) {
                Text(
                    text = product.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = formatEtb(product.price),
                    style = MaterialTheme.typography.headlineSmall,
                    color = EthioRed,
                )
                if (product.oldPrice > product.price) {
                    Text(
                        text = formatEtb(product.oldPrice),
                        style = MaterialTheme.typography.bodyLarge.copy(textDecoration = TextDecoration.LineThrough),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        onAddToCart()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StoreGold,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                    ),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("sheet_add_to_cart"),
                ) {
                    Icon(Icons.Rounded.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add to cart")
                }
                OutlinedButton(
                    onClick = {
                        onGoToShelf()
                        onDismiss()
                    },
                    modifier = Modifier.height(48.dp),
                ) {
                    Text("Find in 3D")
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = if (isFavorite) "Remove favorite" else "Save favorite",
                        tint = EthioRed,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AislesSheet(
    onSelectCategory: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Store Aisles", style = MaterialTheme.typography.titleLarge)
            val rows = StoreCatalogSeed.categories.chunked(2)
            rows.forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { cat ->
                        Surface(
                            color = Color(cat.bgHex),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(60.dp)
                                .clickable {
                                    onSelectCategory(cat.id)
                                    onDismiss()
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(cat.emoji, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    text = cat.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(0xFF10204A),
                                    maxLines = 2,
                                )
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartSheet(
    cartItems: List<CartItem>,
    onUpdateQty: (String, Long) -> Unit,
    onGoToCheckout: () -> Unit,
    onDismiss: () -> Unit,
) {
    val subtotal = cartItems.sumOf { it.price * it.quantity }
    val weight = cartItems.sumOf { it.weightKg * it.quantity }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("My Cart (${cartItems.sumOf { it.quantity }})", style = MaterialTheme.typography.titleLarge)
            if (cartItems.isEmpty()) {
                Text(
                    "Your cart is empty. Tap any product in the 3D aisles or Catalog tab to add items.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 20.dp),
                )
            } else {
                cartItems.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${item.amharicName} · ${formatEtb(item.price)}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = NotoSansEthiopic),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onUpdateQty(item.productId, item.quantity - 1) }) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity")
                        }
                        Text("${item.quantity}", style = MaterialTheme.typography.titleMedium)
                        IconButton(onClick = { onUpdateQty(item.productId, item.quantity + 1) }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase quantity")
                        }
                        IconButton(onClick = { onUpdateQty(item.productId, 0) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Remove", tint = EthioRed)
                        }
                    }
                    HorizontalDivider()
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Subtotal · %.1f kg".format(weight), style = MaterialTheme.typography.titleMedium)
                    Text(formatEtb(subtotal), style = MaterialTheme.typography.titleLarge, color = EthioRed)
                }
                Button(
                    onClick = onGoToCheckout,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("proceed_checkout_button"),
                ) {
                    Text("Proceed to Checkout")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutSheet(
    cartItems: List<CartItem>,
    paymentStatuses: List<PaymentGatewayStatus>,
    isProcessing: Boolean,
    onSubmitOrder: (deliveryType: String, area: String, street: String, phone: String, method: PaymentMethod) -> Unit,
    onDismiss: () -> Unit,
) {
    var deliveryType by remember { mutableStateOf("Pickup") }
    var area by remember { mutableStateOf(ADDIS_SUBCITIES.first()) }
    var areaExpanded by remember { mutableStateOf(false) }
    var street by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var selectedMethod by remember { mutableStateOf(PaymentMethod.TELEBIRR) }

    val subtotal = cartItems.sumOf { it.price * it.quantity }
    val fee = if (deliveryType == "Home delivery" && subtotal < 3000.0) 150.0 else 0.0
    val total = subtotal + fee
    val selectedStatus = paymentStatuses.firstOrNull { it.method == selectedMethod }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Checkout · ሂሳብ", style = MaterialTheme.typography.titleLarge.copy(fontFamily = NotoSansEthiopic))

            Text("1. Delivery", style = MaterialTheme.typography.titleMedium)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Pickup" to "🛍️ Take now", "Home delivery" to "🚚 Delivery").forEach { (value, label) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            2.dp,
                            if (deliveryType == value) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        ),
                        color = if (deliveryType == value) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        modifier = Modifier.weight(1f).clickable { deliveryType = value },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        ) {
                            RadioButton(selected = deliveryType == value, onClick = { deliveryType = value })
                            Text(label, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            if (deliveryType == "Home delivery") {
                ExposedDropdownMenuBox(
                    expanded = areaExpanded,
                    onExpandedChange = { areaExpanded = !areaExpanded },
                ) {
                    OutlinedTextField(
                        value = area,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Addis Ababa Subcity") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = areaExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = areaExpanded,
                        onDismissRequest = { areaExpanded = false },
                    ) {
                        ADDIS_SUBCITIES.forEach { city ->
                            DropdownMenuItem(
                                text = { Text(city) },
                                onClick = {
                                    area = city
                                    areaExpanded = false
                                },
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = street,
                    onValueChange = { street = it },
                    label = { Text("Woreda, house number, landmark") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Ethiopian Mobile (09… or +251…)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                Text(
                    "Delivery fee: ETB 150 (free on orders ETB 3,000+).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text("2. Payment Method", style = MaterialTheme.typography.titleMedium)
            paymentStatuses.forEach { status ->
                val active = status.method == selectedMethod
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        if (active) 2.dp else 1.dp,
                        if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    ),
                    color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth().clickable { selectedMethod = status.method },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = active, onClick = { selectedMethod = status.method })
                        Text(status.method.emoji, modifier = Modifier.padding(end = 6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(status.method.displayName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                status.method.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Surface(
                            color = if (status.configured) Color(0xFFDDF5E4) else Color(0xFFFFF3CC),
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                text = if (status.configured) status.modeLabel else "ENV",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (status.configured) EthioGreen else Color(0xFF7A5900),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }

            if (selectedStatus != null) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = selectedStatus.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            HorizontalDivider()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Subtotal", style = MaterialTheme.typography.bodyLarge)
                Text(formatEtb(subtotal), style = MaterialTheme.typography.bodyLarge)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Delivery", style = MaterialTheme.typography.bodyLarge)
                Text(formatEtb(fee), style = MaterialTheme.typography.bodyLarge)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Total", style = MaterialTheme.typography.titleLarge)
                Text(formatEtb(total), style = MaterialTheme.typography.titleLarge, color = EthioRed)
            }

            Button(
                onClick = { onSubmitOrder(deliveryType, area, street, phone, selectedMethod) },
                enabled = !isProcessing && cartItems.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StoreGold,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                ),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("place_order_button"),
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                } else {
                    Text(
                        text = "Pay ${formatEtb(total)} with ${selectedMethod.displayName}",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptSheet(
    receipt: CheckoutFeedback,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Order placed",
                tint = EthioGreen,
                modifier = Modifier.size(54.dp),
            )
            Text("Order Confirmed!", style = MaterialTheme.typography.headlineSmall)
            Text("${receipt.orderNumber} · ${receipt.paymentMethod.displayName}", style = MaterialTheme.typography.titleMedium)
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Total: ${formatEtb(receipt.totalEtb)}", style = MaterialTheme.typography.titleMedium)
                    Text("Payment status: ${receipt.paymentStatus}", style = MaterialTheme.typography.bodyMedium)
                    Text("Reference: ${receipt.reference}", style = MaterialTheme.typography.bodyMedium)
                    Text("Fulfillment: ${receipt.deliveryType} (${receipt.addressSummary})", style = MaterialTheme.typography.bodyMedium)
                }
            }
            Text(receipt.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Text("Continue Shopping · አመሰግናለሁ")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesSheet(
    favorites: List<FavoriteItem>,
    onGoToProduct: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Favorites (${favorites.size})", style = MaterialTheme.typography.titleLarge)
            if (favorites.isEmpty()) {
                Text(
                    "Tap the heart icon on any product to save it here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
            } else {
                favorites.forEach { fav ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(fav.name, style = MaterialTheme.typography.titleMedium)
                            Text(formatEtb(fav.price), style = MaterialTheme.typography.bodyMedium, color = EthioRed)
                        }
                        Button(onClick = { onGoToProduct(fav.productId); onDismiss() }) {
                            Text("View")
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSheet(
    userName: String,
    userEmail: String,
    isAdmin: Boolean,
    orders: List<StoreOrder>,
    onOpenAdmin: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Account & Orders", style = MaterialTheme.typography.titleLarge)
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(userName.ifBlank { "Shopper" }, style = MaterialTheme.typography.titleMedium)
                    Text(userEmail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (isAdmin) {
                        Spacer(Modifier.height(6.dp))
                        Button(
                            onClick = {
                                onDismiss()
                                onOpenAdmin()
                            },
                            modifier = Modifier.height(48.dp).testTag("open_admin_dashboard"),
                        ) {
                            Text("Open Admin Portal")
                        }
                    }
                }
            }

            Text("My Orders (${orders.size})", style = MaterialTheme.typography.titleMedium)
            if (orders.isEmpty()) {
                Text("No orders placed yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                orders.forEach { order ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(order.orderNumber, style = MaterialTheme.typography.titleMedium)
                                Text(formatEtb(order.total), style = MaterialTheme.typography.titleMedium, color = EthioRed)
                            }
                            Text(
                                "${order.status} · ${order.paymentMethod.uppercase()} (${order.paymentStatus})",
                                style = MaterialTheme.typography.labelLarge,
                                color = EthioGreen,
                            )
                            Text(order.itemsSummary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (!order.trackingNote.isNullOrBlank()) {
                                Text("Update: ${order.trackingNote}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onSignOut()
                },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button"),
            ) {
                Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Sign out of Google")
            }

            CopyrightFooter()
        }
    }
}
