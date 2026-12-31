package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val ADMIN_EMAIL = "smdy12212722@gmail.com"

data class StoreCategory(
    val id: String,
    val title: String,
    val emoji: String,
    val bgHex: Long,
)

@Keep
@IgnoreExtraProperties
data class StoreProduct(
    @DocumentId val id: String = "",
    val name: String = "",
    val amharicName: String = "",
    val categoryId: String = "deals",
    val price: Double = 0.0,
    val oldPrice: Double = 0.0,
    val weightKg: Double = 0.5,
    val stock: Long = 25L,
    val modelType: String = "sack",
    val description: String? = null,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val phone: String? = null,
    val defaultArea: String? = null,
    val defaultStreet: String? = null,
    val photoUrl: String? = null,
    val role: String = "customer",
    val orderCount: Long = 0L,
    val totalSpent: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CartItem(
    @DocumentId val id: String = "",
    val productId: String = "",
    val name: String = "",
    val amharicName: String = "",
    val price: Double = 0.0,
    val weightKg: Double = 0.0,
    val quantity: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FavoriteItem(
    @DocumentId val id: String = "",
    val productId: String = "",
    val name: String = "",
    val price: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StoreOrder(
    @DocumentId val id: String = "",
    val orderNumber: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerEmail: String = "",
    val customerPhone: String = "",
    val deliveryType: String = "Pickup",
    val deliveryArea: String = "",
    val deliveryStreet: String = "",
    val paymentMethod: String = "telebirr",
    val paymentStatus: String = "Pending",
    val paymentReference: String = "",
    val subtotal: Double = 0.0,
    val deliveryFee: Double = 0.0,
    val total: Double = 0.0,
    val itemCount: Long = 0L,
    val itemsSummary: String = "",
    val status: String = "Confirmed",
    val trackingNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

enum class PaymentMethod(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val emoji: String,
    val envKeysHint: String,
) {
    TELEBIRR(
        id = "telebirr",
        displayName = "telebirr",
        subtitle = "Ethio Telecom Mobile Money",
        emoji = "📱",
        envKeysHint = "TELEBIRR_APP_ID, TELEBIRR_APP_KEY, TELEBIRR_SHORT_CODE"
    ),
    ETHIOPAY(
        id = "ethiopay",
        displayName = "EthioPay",
        subtitle = "National QR & Instant Switch",
        emoji = "🏦",
        envKeysHint = "ETHIOPAY_MERCHANT_ID, ETHIOPAY_API_SECRET"
    ),
    CHAPA(
        id = "chapa",
        displayName = "Chapa",
        subtitle = "Cards & Ethiopian Wallets",
        emoji = "💳",
        envKeysHint = "CHAPA_PUBLIC_KEY, CHAPA_SECRET_KEY"
    ),
    CBE_BIRR(
        id = "cbebirr",
        displayName = "CBE Birr",
        subtitle = "Commercial Bank of Ethiopia",
        emoji = "🏛️",
        envKeysHint = "CBE_BIRR_CLIENT_ID, CBE_BIRR_CLIENT_SECRET"
    ),
    AMOLE(
        id = "amole",
        displayName = "Amole",
        subtitle = "Dashen Bank Digital Wallet",
        emoji = "💠",
        envKeysHint = "AMOLE_MERCHANT_ID, AMOLE_API_KEY"
    ),
    PAYPAL(
        id = "paypal",
        displayName = "PayPal",
        subtitle = "International Checkout (USD)",
        emoji = "🅿️",
        envKeysHint = "PAYPAL_CLIENT_ID, PAYPAL_CLIENT_SECRET"
    ),
    CASH(
        id = "cash",
        displayName = "Cash",
        subtitle = "Pay at Counter or on Delivery",
        emoji = "💵",
        envKeysHint = "No keys required"
    );

    companion object {
        fun fromId(raw: String): PaymentMethod =
            entries.firstOrNull { it.id == raw } ?: TELEBIRR
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

val ADDIS_SUBCITIES = listOf(
    "Bole",
    "Yeka",
    "Arada",
    "Kirkos",
    "Lideta",
    "Gullele",
    "Kolfe Keranio",
    "Akaky Kaliti",
    "Nifas Silk-Lafto",
    "Addis Ketema",
    "Lemi Kura",
)

val ORDER_STATUSES = listOf(
    "Confirmed",
    "Packing",
    "On the way",
    "Ready at counter",
    "Delivered",
    "Cancelled",
)

val PAYMENT_STATUSES = listOf(
    "Pending",
    "Awaiting Gateway",
    "Authorized",
    "Paid",
    "Failed",
    "Refunded",
)

fun formatEtb(amount: Double): String {
    val rounded = kotlin.math.round(amount).toLong()
    return "ETB %,d".format(java.util.Locale.US, rounded)
}
