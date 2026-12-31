package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class StoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    fun isCurrentUserAdmin(user: FirebaseUser?): Boolean {
        if (user == null) return false
        return user.isEmailVerified && user.email.equals(ADMIN_EMAIL, ignoreCase = true)
    }

    suspend fun checkAdminMembership(uid: String): Boolean {
        val current = auth.currentUser ?: return false
        if (isCurrentUserAdmin(current)) return true
        return try {
            val snap = db.collection("admins").document(uid).get().await()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    // ---------- User Profile ----------
    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "email" to (user.email ?: ""),
                    "displayName" to (user.displayName?.take(120)?.ifBlank { "Shopper" } ?: "Shopper"),
                    "photoUrl" to user.photoUrl?.toString()?.take(500),
                    "role" to "customer",
                    "orderCount" to 0L,
                    "totalSpent" to 0.0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updates = mapOf(
                    "displayName" to (user.displayName?.take(120)?.ifBlank { "Shopper" } ?: snap.getString("displayName") ?: "Shopper"),
                    "photoUrl" to user.photoUrl?.toString()?.take(500),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeAllCustomers(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users")
                .snapshots()
                .map { it.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = error.unwrapFirestoreException()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "users")
                    }
                    throw error
                }
        )
    }

    suspend fun deleteCustomerRecord(customerUid: String): Result<Unit> {
        val path = "users/$customerUid"
        return try {
            requireUserId()
            require(customerUid.isNotBlank())
            db.collection("users").document(customerUid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---------- Products Catalog ----------
    fun observeProducts(): Flow<List<StoreProduct>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("products")
                .snapshots()
                .map { it.toObjects(StoreProduct::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = error.unwrapFirestoreException()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "products")
                    }
                    throw error
                }
        )
    }

    suspend fun seedDefaultProductsIfEmpty(): Result<Int> {
        return try {
            requireUserId()
            val existing = db.collection("products").get().await()
            if (!existing.isEmpty) return Result.success(0)
            var count = 0
            for (chunk in StoreCatalogSeed.defaultProducts.chunked(20)) {
                val batch = db.batch()
                for (p in chunk) {
                    val docRef = db.collection("products").document(p.id)
                    batch.set(
                        docRef,
                        mapOf(
                            "name" to p.name.take(120),
                            "amharicName" to p.amharicName.take(120),
                            "categoryId" to p.categoryId,
                            "price" to p.price,
                            "oldPrice" to p.oldPrice,
                            "weightKg" to p.weightKg,
                            "stock" to p.stock,
                            "modelType" to p.modelType,
                            "description" to p.description?.take(500),
                            "active" to p.active,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ).filterValues { it != null }
                    )
                    count++
                }
                batch.commit().await()
            }
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "products")
            Result.failure(e)
        }
    }

    suspend fun upsertProduct(product: StoreProduct, isNew: Boolean): Result<Unit> {
        val safeId = product.id.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .ifBlank { "prod_${System.currentTimeMillis()}" }
        val path = "products/$safeId"
        return try {
            requireUserId()
            require(product.name.isNotBlank() && product.name.length <= 120) { "Product name must be 1–120 characters." }
            require(product.price >= 0.0) { "Price cannot be negative." }
            require(product.stock >= 0L) { "Stock cannot be negative." }

            val docRef = db.collection("products").document(safeId)
            val common = mapOf(
                "name" to product.name.trim().take(120),
                "amharicName" to product.amharicName.trim().take(120),
                "categoryId" to product.categoryId,
                "price" to product.price,
                "oldPrice" to product.oldPrice.coerceAtLeast(0.0),
                "weightKg" to product.weightKg.coerceIn(0.0, 1000.0),
                "stock" to product.stock.coerceIn(0L, 100000L),
                "modelType" to product.modelType.ifBlank { "sack" }.take(40),
                "description" to product.description?.trim()?.take(500)?.ifBlank { null },
                "active" to product.active,
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            if (isNew) {
                docRef.set(common + ("createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                docRef.update(common).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(productId: String): Result<Unit> {
        val path = "products/$productId"
        return try {
            requireUserId()
            require(productId.isNotBlank())
            db.collection("products").document(productId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---------- Cart ----------
    fun observeCart(userId: String): Flow<List<CartItem>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/cart"
        emitAll(
            db.collection("users").document(uid).collection("cart")
                .snapshots()
                .map { it.toObjects(CartItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = error.unwrapFirestoreException()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addToCart(product: StoreProduct): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeId = product.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val path = "users/$uid/cart/$safeId"
        return try {
            val docRef = db.collection("users").document(uid).collection("cart").document(safeId)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val currentQty = (snap.getLong("quantity") ?: 1L).coerceAtMost(29L)
                docRef.update(
                    mapOf(
                        "quantity" to (currentQty + 1L),
                        "price" to product.price,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "productId" to safeId,
                        "name" to product.name.take(120),
                        "amharicName" to product.amharicName.take(120),
                        "price" to product.price,
                        "weightKg" to product.weightKg,
                        "quantity" to 1L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCartQuantity(productId: String, newQty: Long): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/cart/$productId"
        return try {
            val docRef = db.collection("users").document(uid).collection("cart").document(productId)
            if (newQty <= 0L) {
                docRef.delete().await()
            } else {
                docRef.update(
                    mapOf(
                        "quantity" to newQty.coerceIn(1L, 30L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearCart(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/cart"
        return try {
            val snap = db.collection("users").document(uid).collection("cart").get().await()
            val batch = db.batch()
            snap.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---------- Favorites ----------
    fun observeFavorites(userId: String): Flow<List<FavoriteItem>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/favorites"
        emitAll(
            db.collection("users").document(uid).collection("favorites")
                .snapshots()
                .map { it.toObjects(FavoriteItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = error.unwrapFirestoreException()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun toggleFavorite(product: StoreProduct, isCurrentlyFavorite: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeId = product.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val path = "users/$uid/favorites/$safeId"
        return try {
            val docRef = db.collection("users").document(uid).collection("favorites").document(safeId)
            if (isCurrentlyFavorite) {
                docRef.delete().await()
            } else {
                docRef.set(
                    mapOf(
                        "productId" to safeId,
                        "name" to product.name.take(120),
                        "price" to product.price,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---------- Orders ----------
    fun observeMyOrders(userId: String): Flow<List<StoreOrder>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        emitAll(
            db.collection("orders")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(StoreOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val fsErr = error.unwrapFirestoreException()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "orders")
                    }
                    throw error
                }
        )
    }

    fun observeAllOrders(): Flow<List<StoreOrder>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("orders")
                .snapshots()
                .map { snap ->
                    snap.toObjects(StoreOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val fsErr = error.unwrapFirestoreException()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "orders")
                    }
                    throw error
                }
        )
    }

    suspend fun placeOrder(
        orderNumber: String,
        customerName: String,
        customerEmail: String,
        customerPhone: String,
        deliveryType: String,
        deliveryArea: String,
        deliveryStreet: String,
        paymentMethod: PaymentMethod,
        paymentStatus: String,
        paymentReference: String,
        subtotal: Double,
        deliveryFee: Double,
        total: Double,
        items: List<CartItem>,
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("orders").document()
        return try {
            val itemCount = items.sumOf { it.quantity }.coerceIn(1L, 100L)
            val summary = items.joinToString("\n") {
                "${it.quantity}x ${it.name} (${formatEtb(it.price * it.quantity)})"
            }.take(2000)

            val payload = mapOf(
                "orderNumber" to orderNumber.take(40),
                "userId" to uid,
                "customerName" to customerName.ifBlank { "Shopper" }.take(120),
                "customerEmail" to customerEmail.take(200),
                "customerPhone" to customerPhone.take(30),
                "deliveryType" to deliveryType,
                "deliveryArea" to deliveryArea.take(80),
                "deliveryStreet" to deliveryStreet.take(200),
                "paymentMethod" to paymentMethod.id,
                "paymentStatus" to paymentStatus,
                "paymentReference" to paymentReference.take(160),
                "subtotal" to subtotal,
                "deliveryFee" to deliveryFee,
                "total" to total,
                "itemCount" to itemCount,
                "itemsSummary" to summary.ifBlank { "Store items" },
                "status" to "Confirmed",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()

            // Best-effort bump of customer record totals
            try {
                db.collection("users").document(uid).update(
                    mapOf(
                        "phone" to customerPhone.ifBlank { null },
                        "defaultArea" to deliveryArea.ifBlank { null },
                        "defaultStreet" to deliveryStreet.ifBlank { null },
                        "orderCount" to FieldValue.increment(1L),
                        "totalSpent" to FieldValue.increment(total),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ).filterValues { it != null }
                ).await()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Non-fatal if user profile update is still pending
            }

            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(
        orderId: String,
        status: String,
        paymentStatus: String,
        trackingNote: String?,
    ): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank())
            val payload = mapOf(
                "status" to status,
                "paymentStatus" to paymentStatus,
                "trackingNote" to trackingNote?.trim()?.take(300)?.ifBlank { null },
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            db.collection("orders").document(orderId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteOrder(orderId: String): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank())
            db.collection("orders").document(orderId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}

fun Throwable.unwrapFirestoreException(): FirebaseFirestoreException? =
    generateSequence(this) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
