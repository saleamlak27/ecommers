package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.ORDER_STATUSES
import com.example.data.PAYMENT_STATUSES
import com.example.data.PaymentGatewayStatus
import com.example.data.StoreCatalogSeed
import com.example.data.StoreOrder
import com.example.data.StoreProduct
import com.example.data.UserProfile
import com.example.data.formatEtb
import com.example.ui.theme.EthioGreen
import com.example.ui.theme.EthioRed
import com.example.ui.theme.NotoSansEthiopic

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    products: List<StoreProduct>,
    orders: List<StoreOrder>,
    customers: List<UserProfile>,
    paymentStatuses: List<PaymentGatewayStatus>,
    onSaveProduct: (StoreProduct, Boolean) -> Unit,
    onDeleteProduct: (String, String) -> Unit,
    onSeedCatalog: () -> Unit,
    onUpdateOrder: (String, String, String, String?) -> Unit,
    onDeleteOrder: (String) -> Unit,
    onDeleteCustomer: (String, String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    var selectedTab by remember { mutableIntStateOf(0) }
    var editingProduct by remember { mutableStateOf<StoreProduct?>(null) }
    var addingNewProduct by remember { mutableStateOf(false) }
    var editingOrder by remember { mutableStateOf<StoreOrder?>(null) }

    val totalRevenue = orders.filter { it.status != "Cancelled" }.sumOf { it.total }
    val tabs = listOf("Overview", "Products (${products.size})", "Orders (${orders.size})", "Customers (${customers.size})", "Payments")

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Admin Portal") },
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to store")
                        }
                    },
                    actions = {
                        IconButton(onClick = onSeedCatalog, modifier = Modifier.testTag("admin_seed_button")) {
                            Icon(Icons.Rounded.CloudUpload, contentDescription = "Seed default products")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        titleContentColor = MaterialTheme.colorScheme.onPrimary,
                        navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                        actionIconContentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                )
                EthiopianFlagRibbon()
            }
        },
        floatingActionButton = {
            if (selectedTab == 1) {
                FloatingActionButton(
                    onClick = { addingNewProduct = true },
                    modifier = Modifier.testTag("admin_add_product_fab"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add product")
                }
            }
        },
        bottomBar = {
            CopyrightFooter(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars))
        },
        contentWindowInsets = WindowInsets.statusBars,
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            ScrollableTabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(title, maxLines = 1) },
                    )
                }
            }

            when (selectedTab) {
                0 -> AdminOverviewTab(
                    productCount = products.size,
                    lowStockCount = products.count { it.stock <= 15 },
                    orderCount = orders.size,
                    customerCount = customers.size,
                    revenueEtb = totalRevenue,
                    onSeedCatalog = onSeedCatalog,
                    onOpenProducts = { selectedTab = 1 },
                )

                1 -> LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(products, key = { it.id }) { p ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = StoreCatalogSeed.productEmoji(p.modelType, p.categoryId),
                                    style = MaterialTheme.typography.headlineSmall,
                                    modifier = Modifier.padding(end = 10.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${p.amharicName} · ${p.categoryId} · Stock: ${p.stock}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = NotoSansEthiopic),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(formatEtb(p.price), style = MaterialTheme.typography.labelLarge, color = EthioRed)
                                }
                                IconButton(onClick = { editingProduct = p }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit ${p.name}")
                                }
                                IconButton(onClick = { onDeleteProduct(p.id, p.name) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete ${p.name}", tint = EthioRed)
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(72.dp)) }
                }

                2 -> LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (orders.isEmpty()) {
                        item {
                            Text(
                                "No orders yet. Customer orders will sync here in real time.",
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                    items(orders, key = { it.id.ifBlank { it.orderNumber } }) { o ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${o.orderNumber} · ${o.customerName}", style = MaterialTheme.typography.titleMedium)
                                    Text(formatEtb(o.total), style = MaterialTheme.typography.titleMedium, color = EthioRed)
                                }
                                Text("${o.customerEmail} · ${o.customerPhone}", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "${o.status} · ${o.paymentMethod.uppercase()} (${o.paymentStatus})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = EthioGreen,
                                )
                                Text(o.itemsSummary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { editingOrder = o }) {
                                        Text("Update Tracking")
                                    }
                                    IconButton(onClick = { onDeleteOrder(o.id) }) {
                                        Icon(Icons.Outlined.Delete, contentDescription = "Delete order", tint = EthioRed)
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (customers.isEmpty()) {
                        item {
                            Text("No customer records yet.", modifier = Modifier.padding(16.dp))
                        }
                    }
                    items(customers, key = { it.userId.ifBlank { it.id } }) { c ->
                        Card(shape = RoundedCornerShape(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(c.displayName, style = MaterialTheme.typography.titleMedium)
                                    Text(c.email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        "Orders: ${c.orderCount} · Spent: ${formatEtb(c.totalSpent)}",
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }
                                IconButton(onClick = { onDeleteCustomer(c.userId.ifBlank { c.id }, c.displayName) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete customer", tint = EthioRed)
                                }
                            }
                        }
                    }
                }

                4 -> LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        ) {
                            Text(
                                "All gateway keys & secrets are read from environment variables (.env / AI Studio Secrets panel) — never hardcoded.",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                    items(paymentStatuses) { s ->
                        Card(shape = RoundedCornerShape(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(s.method.emoji, modifier = Modifier.padding(end = 10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.method.displayName, style = MaterialTheme.typography.titleMedium)
                                    Text(s.method.envKeysHint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Surface(
                                    color = if (s.configured) Color(0xFFDDF5E4) else Color(0xFFFFF3CC),
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Text(
                                        text = s.modeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (s.configured) EthioGreen else Color(0xFF7A5900),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (addingNewProduct || editingProduct != null) {
        ProductEditorDialog(
            initial = editingProduct,
            onSave = { prod, isNew ->
                onSaveProduct(prod, isNew)
                addingNewProduct = false
                editingProduct = null
            },
            onDismiss = {
                addingNewProduct = false
                editingProduct = null
            },
        )
    }

    editingOrder?.let { order ->
        OrderTrackingDialog(
            order = order,
            onSave = { st, pst, note ->
                onUpdateOrder(order.id, st, pst, note)
                editingOrder = null
            },
            onDismiss = { editingOrder = null },
        )
    }
}

@Composable
private fun AdminOverviewTab(
    productCount: Int,
    lowStockCount: Int,
    orderCount: Int,
    customerCount: Int,
    revenueEtb: Double,
    onSeedCatalog: () -> Unit,
    onOpenProducts: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Store Performance", style = MaterialTheme.typography.headlineSmall)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiCard("Revenue", formatEtb(revenueEtb), Modifier.weight(1f))
            KpiCard("Orders", "$orderCount", Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiCard("Products", "$productCount", Modifier.weight(1f))
            KpiCard("Customers", "$customerCount", Modifier.weight(1f))
        }
        KpiCard("Low Stock Alerts (≤ 15)", "$lowStockCount items", Modifier.fillMaxWidth())

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = onOpenProducts, modifier = Modifier.weight(1f).height(48.dp)) {
                Text("Manage Products")
            }
            OutlinedButton(onClick = onSeedCatalog, modifier = Modifier.weight(1f).height(48.dp)) {
                Text("Seed Catalog")
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                "A companion web dashboard (admin.html) is also included in the project root with CSV export, full product CRUD, order tracking, and customer management.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(14.dp),
            )
        }
    }
}

@Composable
private fun KpiCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductEditorDialog(
    initial: StoreProduct?,
    onSave: (StoreProduct, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val isNew = initial == null
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var amharic by remember { mutableStateOf(initial?.amharicName.orEmpty()) }
    var category by remember { mutableStateOf(initial?.categoryId ?: "deals") }
    var catExpanded by remember { mutableStateOf(false) }
    var price by remember { mutableStateOf(initial?.price?.toString() ?: "100") }
    var oldPrice by remember { mutableStateOf(initial?.oldPrice?.toString() ?: "0") }
    var weight by remember { mutableStateOf(initial?.weightKg?.toString() ?: "0.5") }
    var stock by remember { mutableStateOf(initial?.stock?.toString() ?: "25") }
    var modelType by remember { mutableStateOf(initial?.modelType ?: "sack") }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "Add Product" else "Edit Product") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(name, { name = it }, label = { Text("Product Name") }, singleLine = true)
                OutlinedTextField(amharic, { amharic = it }, label = { Text("Amharic Name") }, singleLine = true)
                ExposedDropdownMenuBox(expanded = catExpanded, onExpandedChange = { catExpanded = !catExpanded }) {
                    OutlinedTextField(
                        value = StoreCatalogSeed.categoryById(category).title,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(catExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                    )
                    ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                        StoreCatalogSeed.categories.forEach { c ->
                            DropdownMenuItem(
                                text = { Text("${c.emoji} ${c.title}") },
                                onClick = { category = c.id; catExpanded = false },
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(price, { price = it }, label = { Text("Price ETB") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(oldPrice, { oldPrice = it }, label = { Text("Old Price") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(stock, { stock = it }, label = { Text("Stock") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(weight, { weight = it }, label = { Text("Kg") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                OutlinedTextField(modelType, { modelType = it }, label = { Text("3D Model (sack/jar/shoe/kemis...)") }, singleLine = true)
                OutlinedTextField(description, { description = it }, label = { Text("Description") })
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p = StoreProduct(
                        id = initial?.id ?: name.lowercase().replace(Regex("[^a-z0-9]+"), "_").take(32).trim('_'),
                        name = name.trim(),
                        amharicName = amharic.trim(),
                        categoryId = category,
                        price = price.toDoubleOrNull() ?: 0.0,
                        oldPrice = oldPrice.toDoubleOrNull() ?: 0.0,
                        weightKg = weight.toDoubleOrNull() ?: 0.5,
                        stock = stock.toLongOrNull() ?: 0L,
                        modelType = modelType.trim().ifBlank { "sack" },
                        description = description.trim().ifBlank { null },
                        active = true,
                    )
                    if (p.name.isNotBlank()) onSave(p, isNew)
                },
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OrderTrackingDialog(
    order: StoreOrder,
    onSave: (String, String, String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var status by remember { mutableStateOf(order.status) }
    var paymentStatus by remember { mutableStateOf(order.paymentStatus) }
    var note by remember { mutableStateOf(order.trackingNote.orEmpty()) }
    var stExpanded by remember { mutableStateOf(false) }
    var pstExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Track ${order.orderNumber}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ExposedDropdownMenuBox(expanded = stExpanded, onExpandedChange = { stExpanded = !stExpanded }) {
                    OutlinedTextField(
                        value = status,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Fulfillment Status") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(stExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                    )
                    ExposedDropdownMenu(expanded = stExpanded, onDismissRequest = { stExpanded = false }) {
                        ORDER_STATUSES.forEach { s ->
                            DropdownMenuItem(text = { Text(s) }, onClick = { status = s; stExpanded = false })
                        }
                    }
                }
                ExposedDropdownMenuBox(expanded = pstExpanded, onExpandedChange = { pstExpanded = !pstExpanded }) {
                    OutlinedTextField(
                        value = paymentStatus,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Payment Status") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(pstExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                    )
                    ExposedDropdownMenu(expanded = pstExpanded, onDismissRequest = { pstExpanded = false }) {
                        PAYMENT_STATUSES.forEach { s ->
                            DropdownMenuItem(text = { Text(s) }, onClick = { paymentStatus = s; pstExpanded = false })
                        }
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Tracking note for customer") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(status, paymentStatus, note) }) { Text("Update") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
