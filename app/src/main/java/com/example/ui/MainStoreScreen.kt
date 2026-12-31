package com.example.ui

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.StoreCatalogSeed
import com.example.data.StoreProduct
import com.example.data.UiState
import com.example.data.formatEtb
import com.example.ui.theme.EthioRed
import com.example.ui.theme.NotoSansEthiopic
import com.example.ui.theme.StoreGold

private enum class ActiveSheet { NONE, AISLES, CART, CHECKOUT, FAVS, ACCOUNT, PRODUCT }

@Composable
fun MainStoreScreen(
    viewModel: StoreViewModel,
    userName: String,
    userEmail: String,
    orientationMode: OrientationMode,
    onCycleOrientation: () -> Unit,
    onSignOut: () -> Unit,
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val productsState by viewModel.productsState.collectAsStateWithLifecycle()
    val cartState by viewModel.cartState.collectAsStateWithLifecycle()
    val favsState by viewModel.favoritesState.collectAsStateWithLifecycle()
    val ordersState by viewModel.myOrdersState.collectAsStateWithLifecycle()
    val adminOrdersState by viewModel.adminOrdersState.collectAsStateWithLifecycle()
    val adminCustomersState by viewModel.adminCustomersState.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val isCheckingOut by viewModel.isCheckingOut.collectAsStateWithLifecycle()
    val lastReceipt by viewModel.lastReceipt.collectAsStateWithLifecycle()

    val products = (productsState as? UiState.Success)?.data ?: StoreCatalogSeed.defaultProducts
    val cartItems = (cartState as? UiState.Success)?.data.orEmpty()
    val favorites = (favsState as? UiState.Success)?.data.orEmpty()
    val myOrders = (ordersState as? UiState.Success)?.data.orEmpty()
    val adminOrders = (adminOrdersState as? UiState.Success)?.data.orEmpty()
    val adminCustomers = (adminCustomersState as? UiState.Success)?.data.orEmpty()

    val favoriteIds = remember(favorites) { favorites.map { it.productId }.toSet() }
    val cartCount = remember(cartItems) { cartItems.sumOf { it.quantity }.toInt() }
    val cartTotal = remember(cartItems) { cartItems.sumOf { it.price * it.quantity } }

    var show3D by remember { mutableStateOf(true) }
    var showAdminScreen by remember { mutableStateOf(false) }
    var activeSheet by remember { mutableStateOf(ActiveSheet.NONE) }
    var selectedProduct by remember { mutableStateOf<StoreProduct?>(null) }
    var selectedPreviewUrl by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (showAdminScreen && isAdmin) {
        AdminScreen(
            products = products,
            orders = adminOrders,
            customers = adminCustomers,
            paymentStatuses = viewModel.paymentStatuses,
            onSaveProduct = viewModel::saveProduct,
            onDeleteProduct = viewModel::deleteProduct,
            onSeedCatalog = viewModel::seedCatalog,
            onUpdateOrder = viewModel::updateOrder,
            onDeleteOrder = viewModel::deleteOrder,
            onDeleteCustomer = viewModel::deleteCustomer,
            onBack = { showAdminScreen = false },
        )
        return
    }

    val filteredProducts = remember(products, searchQuery, selectedCategory) {
        products.filter { p ->
            val catOk = selectedCategory == null || p.categoryId == selectedCategory
            val q = searchQuery.trim().lowercase()
            val qOk = q.isEmpty() || p.name.lowercase().contains(q) || p.amharicName.lowercase().contains(q)
            catOk && qOk && p.active
        }
    }

    val headerBlock: @Composable () -> Unit = {
        Surface(color = MaterialTheme.colorScheme.primary) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ShoppingCart,
                        contentDescription = null,
                        tint = StoreGold,
                        modifier = Modifier.size(22.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Vistamaindora-ET-Store",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!isLandscape) {
                            Text(
                                text = stringResource(R.string.brand_tagline),
                                style = MaterialTheme.typography.labelSmall,
                                color = StoreGold,
                                maxLines = 1,
                            )
                        }
                    }

                    // Orientation toggle (Vertical / Horizontal / Auto)
                    Surface(
                        color = Color.White.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .clickable(onClick = onCycleOrientation)
                            .testTag("orientation_switch_button"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ScreenRotation,
                                contentDescription = "Switch orientation",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = orientationMode.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                            )
                        }
                    }

                    if (isAdmin) {
                        IconButton(
                            onClick = { showAdminScreen = true },
                            modifier = Modifier.testTag("header_admin_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = "Open Admin Portal",
                                tint = StoreGold,
                            )
                        }
                    }

                    IconButton(
                        onClick = { activeSheet = ActiveSheet.ACCOUNT },
                        modifier = Modifier.testTag("header_account_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Person,
                            contentDescription = "Account and orders",
                            tint = Color.White,
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.weight(1f).height(38.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = Color(0xFF596489),
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("search_input"),
                                decorationBox = { inner ->
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            stringResource(R.string.search_placeholder),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color(0xFF596489),
                                        )
                                    }
                                    inner()
                                },
                            )
                        }
                    }

                    FilterChip(
                        selected = show3D,
                        onClick = { show3D = !show3D },
                        label = {
                            Text(
                                text = if (show3D) "3D" else "Grid",
                                style = MaterialTheme.typography.labelSmall,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (show3D) Icons.Rounded.ViewInAr else Icons.Outlined.GridView,
                                contentDescription = "Toggle 3D or Catalog",
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        modifier = Modifier.testTag("toggle_3d_catalog"),
                    )
                }
            }
        }
    }

    val categoryStrip: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (!show3D) {
                Surface(
                    color = if (selectedCategory == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.clickable { selectedCategory = null },
                ) {
                    Text(
                        text = "All",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selectedCategory == null) Color.White else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
            StoreCatalogSeed.categories.forEach { cat ->
                val isSel = selectedCategory == cat.id
                Surface(
                    color = Color(cat.bgHex),
                    shape = RoundedCornerShape(12.dp),
                    shadowElevation = if (isSel) 4.dp else 1.dp,
                    modifier = Modifier
                        .clickable {
                            selectedCategory = if (isSel && !show3D) null else cat.id
                            if (show3D) viewModel.sendCommand(StoreCommand.GoCategory(cat.id))
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(cat.emoji)
                        Text(
                            text = cat.title,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF10204A),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }

    val contentArea: @Composable (Modifier) -> Unit = { mod ->
        Box(modifier = mod.fillMaxSize()) {
            if (show3D) {
                Store3DWebView(
                    products = products,
                    favoriteIds = favoriteIds,
                    cartCount = cartCount,
                    cartTotalEtb = cartTotal,
                    commands = viewModel.storeCommands,
                    onProductSelected = { id, img ->
                        selectedProduct = products.firstOrNull { it.id == id }
                            ?: StoreCatalogSeed.defaultProducts.firstOrNull { it.id == id }
                        selectedPreviewUrl = img
                        if (selectedProduct != null) activeSheet = ActiveSheet.PRODUCT
                    },
                    onAddToCart = { id -> viewModel.addProductToCartById(id) },
                    onToggleFavorite = { id -> viewModel.toggleFavoriteById(id) },
                    onOpenCheckout = { activeSheet = ActiveSheet.CHECKOUT },
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 156.dp),
                    contentPadding = PaddingValues(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
                ) {
                    items(filteredProducts, key = { it.id }) { product ->
                        val isFav = favoriteIds.contains(product.id)
                        ProductCatalogCard(
                            product = product,
                            isFavorite = isFav,
                            onTap = {
                                selectedProduct = product
                                selectedPreviewUrl = null
                                activeSheet = ActiveSheet.PRODUCT
                            },
                            onAdd = { viewModel.addProductToCart(product) },
                            onToggleFavorite = { viewModel.toggleFavorite(product, isFav) },
                        )
                    }
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (!isLandscape) {
                Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
                    EthiopianFlagRibbon(height = 3.dp)
                    NavigationBar {
                        NavigationBarItem(
                            selected = show3D && activeSheet == ActiveSheet.NONE,
                            onClick = {
                                activeSheet = ActiveSheet.NONE
                                viewModel.sendCommand(StoreCommand.ResetView)
                            },
                            icon = { Icon(Icons.Outlined.Home, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_home)) },
                        )
                        NavigationBarItem(
                            selected = activeSheet == ActiveSheet.AISLES,
                            onClick = { activeSheet = ActiveSheet.AISLES },
                            icon = { Icon(Icons.Outlined.GridView, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_aisles)) },
                        )
                        NavigationBarItem(
                            selected = activeSheet == ActiveSheet.CART,
                            onClick = { activeSheet = ActiveSheet.CART },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (cartCount > 0) Badge { Text("$cartCount") }
                                    },
                                ) {
                                    Icon(Icons.Outlined.ShoppingCart, contentDescription = null)
                                }
                            },
                            label = { Text(stringResource(R.string.nav_cart)) },
                        )
                        NavigationBarItem(
                            selected = activeSheet == ActiveSheet.FAVS,
                            onClick = { activeSheet = ActiveSheet.FAVS },
                            icon = { Icon(Icons.Outlined.FavoriteBorder, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_favs)) },
                        )
                        NavigationBarItem(
                            selected = activeSheet == ActiveSheet.ACCOUNT,
                            onClick = { activeSheet = ActiveSheet.ACCOUNT },
                            icon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_more)) },
                        )
                    }
                    CopyrightFooter()
                }
            }
        },
    ) { padding ->
        if (isLandscape) {
            Row(modifier = Modifier.fillMaxSize().padding(padding)) {
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    headerBlock()
                    categoryStrip()
                    contentArea(Modifier.weight(1f))
                    CopyrightFooter(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars))
                }
                NavigationRail(
                    modifier = Modifier.fillMaxHeight().windowInsetsPadding(WindowInsets.statusBars),
                ) {
                    Spacer(Modifier.weight(1f))
                    NavigationRailItem(
                        selected = activeSheet == ActiveSheet.NONE,
                        onClick = {
                            activeSheet = ActiveSheet.NONE
                            viewModel.sendCommand(StoreCommand.ResetView)
                        },
                        icon = { Icon(Icons.Outlined.Home, contentDescription = "Home") },
                        label = { Text(stringResource(R.string.nav_home)) },
                    )
                    NavigationRailItem(
                        selected = activeSheet == ActiveSheet.AISLES,
                        onClick = { activeSheet = ActiveSheet.AISLES },
                        icon = { Icon(Icons.Outlined.GridView, contentDescription = "Aisles") },
                        label = { Text(stringResource(R.string.nav_aisles)) },
                    )
                    NavigationRailItem(
                        selected = activeSheet == ActiveSheet.CART,
                        onClick = { activeSheet = ActiveSheet.CART },
                        icon = {
                            BadgedBox(badge = { if (cartCount > 0) Badge { Text("$cartCount") } }) {
                                Icon(Icons.Outlined.ShoppingCart, contentDescription = "Cart")
                            }
                        },
                        label = { Text(stringResource(R.string.nav_cart)) },
                    )
                    NavigationRailItem(
                        selected = activeSheet == ActiveSheet.FAVS,
                        onClick = { activeSheet = ActiveSheet.FAVS },
                        icon = { Icon(Icons.Outlined.FavoriteBorder, contentDescription = "Favorites") },
                        label = { Text(stringResource(R.string.nav_favs)) },
                    )
                    NavigationRailItem(
                        selected = activeSheet == ActiveSheet.ACCOUNT,
                        onClick = { activeSheet = ActiveSheet.ACCOUNT },
                        icon = { Icon(Icons.Outlined.Person, contentDescription = "Account") },
                        label = { Text(stringResource(R.string.nav_more)) },
                    )
                    Spacer(Modifier.weight(1f))
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                headerBlock()
                categoryStrip()
                contentArea(Modifier.weight(1f))
            }
        }
    }

    // ---------- Sheets ----------
    when (activeSheet) {
        ActiveSheet.PRODUCT -> selectedProduct?.let { prod ->
            ProductDetailSheet(
                product = prod,
                previewDataUrl = selectedPreviewUrl,
                isFavorite = favoriteIds.contains(prod.id),
                onAddToCart = { viewModel.addProductToCart(prod) },
                onToggleFavorite = { viewModel.toggleFavorite(prod, favoriteIds.contains(prod.id)) },
                onGoToShelf = {
                    show3D = true
                    viewModel.sendCommand(StoreCommand.GoProduct(prod.id))
                },
                onDismiss = { activeSheet = ActiveSheet.NONE },
            )
        }
        ActiveSheet.AISLES -> AislesSheet(
            onSelectCategory = { catId ->
                selectedCategory = catId
                if (show3D) viewModel.sendCommand(StoreCommand.GoCategory(catId))
            },
            onDismiss = { activeSheet = ActiveSheet.NONE },
        )
        ActiveSheet.CART -> CartSheet(
            cartItems = cartItems,
            onUpdateQty = viewModel::updateCartQuantity,
            onGoToCheckout = { activeSheet = ActiveSheet.CHECKOUT },
            onDismiss = { activeSheet = ActiveSheet.NONE },
        )
        ActiveSheet.CHECKOUT -> CheckoutSheet(
            cartItems = cartItems,
            paymentStatuses = viewModel.paymentStatuses,
            isProcessing = isCheckingOut,
            onSubmitOrder = { delType, area, street, phone, method ->
                viewModel.checkout(cartItems, delType, area, street, phone, method)
            },
            onDismiss = { activeSheet = ActiveSheet.NONE },
        )
        ActiveSheet.FAVS -> FavoritesSheet(
            favorites = favorites,
            onGoToProduct = { pid ->
                val prod = products.firstOrNull { it.id == pid }
                if (prod != null) {
                    selectedProduct = prod
                    selectedPreviewUrl = null
                    activeSheet = ActiveSheet.PRODUCT
                }
            },
            onDismiss = { activeSheet = ActiveSheet.NONE },
        )
        ActiveSheet.ACCOUNT -> AccountSheet(
            userName = userName,
            userEmail = userEmail,
            isAdmin = isAdmin,
            orders = myOrders,
            onOpenAdmin = { showAdminScreen = true },
            onSignOut = onSignOut,
            onDismiss = { activeSheet = ActiveSheet.NONE },
        )
        ActiveSheet.NONE -> {}
    }

    lastReceipt?.let { receipt ->
        activeSheet = ActiveSheet.NONE
        ReceiptSheet(
            receipt = receipt,
            onDismiss = { viewModel.clearReceipt() },
        )
    }
}

@Composable
private fun ProductCatalogCard(
    product: StoreProduct,
    isFavorite: Boolean,
    onTap: () -> Unit,
    onAdd: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onTap),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .background(Color(StoreCatalogSeed.categoryById(product.categoryId).bgHex), RoundedCornerShape(12.dp)),
            ) {
                Text(
                    text = StoreCatalogSeed.productEmoji(product.modelType, product.categoryId),
                    style = MaterialTheme.typography.displaySmall,
                    modifier = Modifier.align(Alignment.Center),
                )
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.align(Alignment.TopEnd),
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = EthioRed,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = product.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = product.amharicName,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = NotoSansEthiopic),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(formatEtb(product.price), style = MaterialTheme.typography.titleMedium, color = EthioRed)
                if (product.oldPrice > product.price) {
                    Text(
                        text = formatEtb(product.oldPrice),
                        style = MaterialTheme.typography.labelSmall.copy(textDecoration = TextDecoration.LineThrough),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = onAdd,
                colors = ButtonDefaults.buttonColors(
                    containerColor = StoreGold,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Text("Add to cart", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
