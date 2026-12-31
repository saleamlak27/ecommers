package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CartItem
import com.example.data.FavoriteItem
import com.example.data.PaymentGatewayService
import com.example.data.PaymentGatewayStatus
import com.example.data.PaymentMethod
import com.example.data.StoreCatalogSeed
import com.example.data.StoreOrder
import com.example.data.StoreProduct
import com.example.data.StoreRepository
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.unwrapFirestoreException
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class OrientationMode(val label: String) {
    AUTO("Auto"),
    PORTRAIT("Vertical"),
    LANDSCAPE("Horizontal"),
}

sealed interface StoreCommand {
    data class GoCategory(val categoryId: String) : StoreCommand
    data class GoProduct(val productId: String) : StoreCommand
    data object GoCounter : StoreCommand
    data object ResetView : StoreCommand
    data object CompleteCheckout : StoreCommand
}

data class CheckoutFeedback(
    val orderNumber: String,
    val paymentMethod: PaymentMethod,
    val paymentStatus: String,
    val reference: String,
    val totalEtb: Double,
    val deliveryType: String,
    val addressSummary: String,
    val message: String,
)

@OptIn(ExperimentalCoroutinesApi::class)
class StoreViewModel(
    private val repository: StoreRepository,
    private val paymentService: PaymentGatewayService = PaymentGatewayService(),
    private val currentUserId: String,
    private val currentUser: FirebaseUser,
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(repository.isCurrentUserAdmin(currentUser))
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage = _toastMessage.asSharedFlow()

    private val _storeCommands = MutableSharedFlow<StoreCommand>(extraBufferCapacity = 8)
    val storeCommands = _storeCommands.asSharedFlow()

    private val _isCheckingOut = MutableStateFlow(false)
    val isCheckingOut: StateFlow<Boolean> = _isCheckingOut.asStateFlow()

    private val _lastReceipt = MutableStateFlow<CheckoutFeedback?>(null)
    val lastReceipt: StateFlow<CheckoutFeedback?> = _lastReceipt.asStateFlow()

    val paymentStatuses: List<PaymentGatewayStatus> = paymentService.allStatuses()

    val productsState: StateFlow<UiState<List<StoreProduct>>> = repository.observeProducts()
        .map<List<StoreProduct>, UiState<List<StoreProduct>>> { list ->
            UiState.Success(if (list.isEmpty()) StoreCatalogSeed.defaultProducts else list.sortedBy { it.categoryId + it.name })
        }
        .catch { error ->
            val fsErr = error.unwrapFirestoreException()
            if (fsErr == null && error is CancellationException) throw error
            Log.w(TAG, "Product stream fallback", fsErr ?: error)
            emit(UiState.Success(StoreCatalogSeed.defaultProducts))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Success(StoreCatalogSeed.defaultProducts)
        )

    val cartState: StateFlow<UiState<List<CartItem>>> = repository.observeCart(currentUserId)
        .map<List<CartItem>, UiState<List<CartItem>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = error.unwrapFirestoreException()
            if (fsErr == null && error is CancellationException) throw error
            emit(UiState.Error((fsErr ?: error).localizedMessage ?: "Failed to load cart"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val favoritesState: StateFlow<UiState<List<FavoriteItem>>> = repository.observeFavorites(currentUserId)
        .map<List<FavoriteItem>, UiState<List<FavoriteItem>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = error.unwrapFirestoreException()
            if (fsErr == null && error is CancellationException) throw error
            emit(UiState.Error((fsErr ?: error).localizedMessage ?: "Failed to load favorites"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val myOrdersState: StateFlow<UiState<List<StoreOrder>>> = repository.observeMyOrders(currentUserId)
        .map<List<StoreOrder>, UiState<List<StoreOrder>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = error.unwrapFirestoreException()
            if (fsErr == null && error is CancellationException) throw error
            emit(UiState.Error((fsErr ?: error).localizedMessage ?: "Failed to load orders"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val adminOrdersState: StateFlow<UiState<List<StoreOrder>>> = _isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else repository.observeAllOrders()
                .map<List<StoreOrder>, UiState<List<StoreOrder>>> { UiState.Success(it) }
                .catch { error ->
                    val fsErr = error.unwrapFirestoreException()
                    if (fsErr == null && error is CancellationException) throw error
                    emit(UiState.Error((fsErr ?: error).localizedMessage ?: "Failed to load admin orders"))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val adminCustomersState: StateFlow<UiState<List<UserProfile>>> = _isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else repository.observeAllCustomers()
                .map<List<UserProfile>, UiState<List<UserProfile>>> { list ->
                    UiState.Success(list.sortedByDescending { it.totalSpent })
                }
                .catch { error ->
                    val fsErr = error.unwrapFirestoreException()
                    if (fsErr == null && error is CancellationException) throw error
                    emit(UiState.Error((fsErr ?: error).localizedMessage ?: "Failed to load customers"))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUser)
            val isMember = repository.checkAdminMembership(currentUserId)
            _isAdmin.value = isMember
            if (isMember) {
                repository.seedDefaultProductsIfEmpty()
            }
        }
    }

    fun sendCommand(command: StoreCommand) {
        _storeCommands.tryEmit(command)
    }

    fun clearReceipt() {
        _lastReceipt.value = null
    }

    fun addProductToCart(product: StoreProduct) {
        viewModelScope.launch {
            repository.addToCart(product)
                .onSuccess { _toastMessage.tryEmit("Added ${product.name}") }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Could not add item") }
        }
    }

    fun addProductToCartById(productId: String) {
        val list = (productsState.value as? UiState.Success)?.data ?: StoreCatalogSeed.defaultProducts
        val p = list.firstOrNull { it.id == productId } ?: return
        addProductToCart(p)
    }

    fun updateCartQuantity(productId: String, qty: Long) {
        viewModelScope.launch {
            repository.updateCartQuantity(productId, qty)
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Could not update cart") }
        }
    }

    fun toggleFavorite(product: StoreProduct, isFav: Boolean) {
        viewModelScope.launch {
            repository.toggleFavorite(product, isFav)
                .onSuccess {
                    _toastMessage.tryEmit(if (isFav) "Removed from favorites" else "Saved to favorites")
                }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Could not update favorite") }
        }
    }

    fun toggleFavoriteById(productId: String) {
        val list = (productsState.value as? UiState.Success)?.data ?: StoreCatalogSeed.defaultProducts
        val p = list.firstOrNull { it.id == productId } ?: return
        val favs = (favoritesState.value as? UiState.Success)?.data.orEmpty()
        val isFav = favs.any { it.productId == productId }
        toggleFavorite(p, isFav)
    }

    fun checkout(
        cartItems: List<CartItem>,
        deliveryType: String,
        deliveryArea: String,
        deliveryStreet: String,
        phone: String,
        paymentMethod: PaymentMethod,
    ) {
        if (cartItems.isEmpty()) {
            _toastMessage.tryEmit("Your cart is empty.")
            return
        }
        val isHome = deliveryType == "Home delivery"
        if (isHome) {
            if (deliveryStreet.trim().length < 4) {
                _toastMessage.tryEmit("Enter a valid street or landmark.")
                return
            }
            val normalized = phone.replace(Regex("\\s+"), "")
            if (!Regex("^(\\+251|0)[79]\\d{8}$").matches(normalized)) {
                _toastMessage.tryEmit("Enter a valid Ethiopian mobile (09… or +251…).")
                return
            }
        }

        val subtotal = cartItems.sumOf { it.price * it.quantity }
        val fee = if (isHome && subtotal < 3000.0) 150.0 else 0.0
        val total = subtotal + fee
        val orderNumber = "VM-${System.currentTimeMillis().toString().takeLast(6)}"

        viewModelScope.launch {
            _isCheckingOut.value = true
            try {
                val paymentResult = paymentService.initiatePayment(
                    method = paymentMethod,
                    orderNumber = orderNumber,
                    amountEtb = total,
                    customerEmail = currentUser.email.orEmpty(),
                    customerName = currentUser.displayName.orEmpty().ifBlank { "Shopper" },
                    customerPhone = phone,
                )

                val orderResult = repository.placeOrder(
                    orderNumber = orderNumber,
                    customerName = currentUser.displayName.orEmpty().ifBlank { "Shopper" },
                    customerEmail = currentUser.email.orEmpty(),
                    customerPhone = phone,
                    deliveryType = deliveryType,
                    deliveryArea = if (isHome) deliveryArea else "",
                    deliveryStreet = if (isHome) deliveryStreet.trim() else "",
                    paymentMethod = paymentMethod,
                    paymentStatus = paymentResult.paymentStatus,
                    paymentReference = paymentResult.reference,
                    subtotal = subtotal,
                    deliveryFee = fee,
                    total = total,
                    items = cartItems,
                )

                orderResult
                    .onSuccess {
                        repository.clearCart()
                        _storeCommands.tryEmit(StoreCommand.CompleteCheckout)
                        _lastReceipt.value = CheckoutFeedback(
                            orderNumber = orderNumber,
                            paymentMethod = paymentMethod,
                            paymentStatus = paymentResult.paymentStatus,
                            reference = paymentResult.reference,
                            totalEtb = total,
                            deliveryType = deliveryType,
                            addressSummary = if (isHome) "$deliveryArea, ${deliveryStreet.trim()}" else "Store counter pickup",
                            message = paymentResult.message,
                        )
                    }
                    .onFailure {
                        _toastMessage.tryEmit(it.localizedMessage ?: "Failed to save order.")
                    }
            } finally {
                _isCheckingOut.value = false
            }
        }
    }

    // ---------- Admin Actions ----------
    fun saveProduct(product: StoreProduct, isNew: Boolean) {
        viewModelScope.launch {
            repository.upsertProduct(product, isNew)
                .onSuccess { _toastMessage.tryEmit(if (isNew) "Added ${product.name}" else "Updated ${product.name}") }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Product save failed") }
        }
    }

    fun deleteProduct(productId: String, name: String) {
        viewModelScope.launch {
            repository.deleteProduct(productId)
                .onSuccess { _toastMessage.tryEmit("Deleted $name") }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Delete failed") }
        }
    }

    fun seedCatalog() {
        viewModelScope.launch {
            repository.seedDefaultProductsIfEmpty()
                .onSuccess { n ->
                    _toastMessage.tryEmit(if (n > 0) "Seeded $n products to Firestore" else "Catalog already populated")
                }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Seed failed") }
        }
    }

    fun updateOrder(orderId: String, status: String, paymentStatus: String, trackingNote: String?) {
        viewModelScope.launch {
            repository.updateOrderStatus(orderId, status, paymentStatus, trackingNote)
                .onSuccess { _toastMessage.tryEmit("Order updated to $status") }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Update failed") }
        }
    }

    fun deleteOrder(orderId: String) {
        viewModelScope.launch {
            repository.deleteOrder(orderId)
                .onSuccess { _toastMessage.tryEmit("Order record deleted") }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Delete failed") }
        }
    }

    fun deleteCustomer(uid: String, name: String) {
        viewModelScope.launch {
            repository.deleteCustomerRecord(uid)
                .onSuccess { _toastMessage.tryEmit("Removed customer $name") }
                .onFailure { _toastMessage.tryEmit(it.localizedMessage ?: "Delete failed") }
        }
    }

    private companion object {
        const val TAG = "StoreViewModel"
    }
}
