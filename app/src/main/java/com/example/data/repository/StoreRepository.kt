package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.model.CartItem
import com.example.data.model.DefaultSpiceCatalog
import com.example.data.model.DeliveryAddress
import com.example.data.model.Order
import com.example.data.model.OrderItem
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentRecord
import com.example.data.model.PaymentStatus
import com.example.data.model.Product
import com.example.data.model.ProductReview
import com.example.data.model.StoreConfig
import com.example.data.model.UserProfile
import com.example.data.model.WishlistItem
import com.example.data.remote.CreateRazorpayOrderRequest
import com.example.data.remote.OperationType
import com.example.data.remote.PaymentGatewayClient
import com.example.data.remote.VerifyRazorpayPaymentRequest
import com.example.data.remote.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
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

private const val BOOTSTRAP_ADMIN_EMAIL = "sonu25032004@gmail.com"

sealed interface RazorpayCheckoutInitResult {
  data class Ready(
    val orderId: String,
    val razorpayOrderId: String,
    val amountInPaise: Long,
    val keyId: String
  ) : RazorpayCheckoutInitResult

  data class VerificationServerRequired(
    val orderId: String,
    val reason: String
  ) : RazorpayCheckoutInitResult
}

class StoreRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

  private fun sanitizeId(raw: String): String =
    raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifBlank { "item" }

  private fun <T> Flow<T>.logAndRethrowFirestoreError(
    uid: String,
    op: OperationType,
    path: String
  ): Flow<T> = catch { error ->
    val firestoreError = generateSequence(error) { it.cause }
      .filterIsInstance<FirebaseFirestoreException>()
      .firstOrNull()
    if (firestoreError == null && error is CancellationException) throw error
    val exceptionToLog = firestoreError ?: (error as? Exception)
    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
      handleFirestoreError(exceptionToLog, op, path)
    }
    throw error
  }

  fun isBootstrappedAdmin(): Boolean {
    val user = auth.currentUser ?: return false
    return user.isEmailVerified && user.email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)
  }

  fun observeIsAdmin(uid: String): Flow<Boolean> = flow {
    if (isBootstrappedAdmin()) {
      emit(true)
      return@flow
    }
    val path = "admins/$uid"
    emitAll(
      db.collection("admins").document(uid)
        .snapshots()
        .map { it.exists() || isBootstrappedAdmin() }
        .logAndRethrowFirestoreError(uid, OperationType.GET, path)
    )
  }

  fun observeActiveProducts(uid: String): Flow<List<Product>> =
    db.collection("products")
      .whereEqualTo("active", true)
      .snapshots()
      .map { snap ->
        snap.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
      .logAndRethrowFirestoreError(uid, OperationType.LIST, "products")

  fun observeAllProductsAdmin(uid: String): Flow<List<Product>> =
    db.collection("products")
      .snapshots()
      .map { snap ->
        snap.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
      .logAndRethrowFirestoreError(uid, OperationType.LIST, "products")

  fun observeProductReviews(uid: String, productId: String): Flow<List<ProductReview>> =
    db.collection("products").document(productId).collection("reviews")
      .whereEqualTo("productId", productId)
      .snapshots()
      .map { snap ->
        snap.toObjects(ProductReview::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
      .logAndRethrowFirestoreError(uid, OperationType.LIST, "products/$productId/reviews")

  fun observeStoreConfig(uid: String): Flow<StoreConfig> =
    db.collection("store_config").document("settings")
      .snapshots()
      .map { snap ->
        if (snap.exists()) {
          snap.toObject(StoreConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: StoreConfig()
        } else {
          StoreConfig()
        }
      }
      .logAndRethrowFirestoreError(uid, OperationType.GET, "store_config/settings")

  fun observeUserProfile(uid: String): Flow<UserProfile?> =
    db.collection("users").document(uid)
      .snapshots()
      .map { snap ->
        if (snap.exists()) {
          snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } else null
      }
      .logAndRethrowFirestoreError(uid, OperationType.GET, "users/$uid")

  fun observeAddresses(uid: String): Flow<List<DeliveryAddress>> =
    db.collection("users").document(uid).collection("addresses")
      .snapshots()
      .map { snap ->
        snap.toObjects(DeliveryAddress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
      .logAndRethrowFirestoreError(uid, OperationType.LIST, "users/$uid/addresses")

  fun observeCart(uid: String): Flow<List<CartItem>> =
    db.collection("users").document(uid).collection("cart")
      .snapshots()
      .map { snap ->
        snap.toObjects(CartItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
      .logAndRethrowFirestoreError(uid, OperationType.LIST, "users/$uid/cart")

  fun observeWishlist(uid: String): Flow<List<WishlistItem>> =
    db.collection("users").document(uid).collection("wishlist")
      .snapshots()
      .map { snap ->
        snap.toObjects(WishlistItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
      .logAndRethrowFirestoreError(uid, OperationType.LIST, "users/$uid/wishlist")

  fun observeCustomerOrders(uid: String): Flow<List<Order>> =
    db.collection("orders")
      .whereEqualTo("userId", uid)
      .snapshots()
      .map { snap ->
        snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
      .logAndRethrowFirestoreError(uid, OperationType.LIST, "orders")

  fun observeAllOrdersAdmin(uid: String): Flow<List<Order>> =
    db.collection("orders")
      .snapshots()
      .map { snap ->
        snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
      .logAndRethrowFirestoreError(uid, OperationType.LIST, "orders")

  fun observeAllCustomersAdmin(uid: String): Flow<List<UserProfile>> =
    db.collection("users")
      .snapshots()
      .map { snap ->
        snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
      .logAndRethrowFirestoreError(uid, OperationType.LIST, "users")

  suspend fun ensureUserProfileExists(): Result<Unit> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val path = "users/$uid"
    return try {
      val user = auth.currentUser!!
      val docRef = db.collection("users").document(uid)
      val snap = docRef.get().await()
      if (!snap.exists()) {
        val role = if (isBootstrappedAdmin()) "admin" else "customer"
        val payload = mapOf(
          "userId" to uid,
          "name" to (user.displayName?.takeIf { it.isNotBlank() } ?: "Masala Lover"),
          "email" to (user.email ?: ""),
          "phone" to (user.phoneNumber ?: ""),
          "photoUrl" to (user.photoUrl?.toString() ?: ""),
          "role" to role,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp()
        )
        docRef.set(payload).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateUserProfile(name: String, phone: String): Result<Unit> {
    val uid = auth.currentUser?.uid
    val path = "users/${uid ?: "unauthenticated"}"
    return try {
      val validUid = requireUserId()
      val cleanName = name.trim()
      require(cleanName.length in 1..100) { "Name must be between 1 and 100 characters" }
      val cleanPhone = phone.trim().take(25)
      db.collection("users").document(validUid).update(
        mapOf(
          "name" to cleanName,
          "phone" to cleanPhone,
          "updatedAt" to FieldValue.serverTimestamp()
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun saveAddress(
    addressId: String?,
    fullName: String,
    phone: String,
    addressLine: String,
    city: String,
    state: String,
    pinCode: String,
    label: String,
    isDefault: Boolean
  ): Result<Unit> {
    val uid = auth.currentUser?.uid
    val colPath = "users/${uid ?: "unauthenticated"}/addresses"
    return try {
      val validUid = requireUserId()
      require(fullName.trim().length in 2..100) { "Full name must be at least 2 characters" }
      require(phone.trim().length in 7..20) { "Enter a valid mobile number" }
      require(addressLine.trim().length in 5..300) { "Enter complete delivery address" }
      require(city.trim().length in 2..80) { "Enter city name" }
      require(state.trim().length in 2..80) { "Enter state name" }
      require(pinCode.trim().length in 4..12) { "Enter valid PIN code" }

      val colRef = db.collection("users").document(validUid).collection("addresses")
      val docRef = if (addressId.isNullOrBlank()) colRef.document() else colRef.document(addressId)

      if (addressId.isNullOrBlank()) {
        docRef.set(
          mapOf(
            "userId" to validUid,
            "fullName" to fullName.trim(),
            "phone" to phone.trim(),
            "addressLine" to addressLine.trim(),
            "city" to city.trim(),
            "state" to state.trim(),
            "pinCode" to pinCode.trim(),
            "label" to label.trim().ifBlank { "Home" }.take(30),
            "defaultAddress" to isDefault,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
          )
        ).await()
      } else {
        docRef.update(
          mapOf(
            "fullName" to fullName.trim(),
            "phone" to phone.trim(),
            "addressLine" to addressLine.trim(),
            "city" to city.trim(),
            "state" to state.trim(),
            "pinCode" to pinCode.trim(),
            "label" to label.trim().ifBlank { "Home" }.take(30),
            "defaultAddress" to isDefault,
            "updatedAt" to FieldValue.serverTimestamp()
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, colPath)
      Result.failure(e)
    }
  }

  suspend fun deleteAddress(addressId: String): Result<Unit> {
    val uid = auth.currentUser?.uid
    val path = "users/${uid ?: "unauthenticated"}/addresses/$addressId"
    return try {
      val validUid = requireUserId()
      db.collection("users").document(validUid)
        .collection("addresses").document(addressId)
        .delete()
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun addToCart(product: Product, weight: String, quantityDelta: Long = 1L): Result<Unit> {
    val uid = auth.currentUser?.uid
    val itemId = sanitizeId("${product.id}_$weight")
    val path = "users/${uid ?: "unauthenticated"}/cart/$itemId"
    return try {
      val validUid = requireUserId()
      val (mrp, sale) = product.priceForWeight(weight)
      val docRef = db.collection("users").document(validUid).collection("cart").document(itemId)
      val existingSnap = docRef.get().await()
      if (existingSnap.exists()) {
        val currentQty = existingSnap.getLong("quantity") ?: 1L
        val nextQty = (currentQty + quantityDelta).coerceIn(1L, 50L)
        docRef.update(
          mapOf(
            "quantity" to nextQty,
            "weight" to weight,
            "unitPrice" to mrp,
            "unitDiscountPrice" to sale,
            "updatedAt" to FieldValue.serverTimestamp()
          )
        ).await()
      } else {
        docRef.set(
          mapOf(
            "userId" to validUid,
            "productId" to product.id,
            "productName" to product.name.take(120),
            "category" to product.category.take(60),
            "weight" to weight.take(20),
            "unitPrice" to mrp,
            "unitDiscountPrice" to sale,
            "quantity" to quantityDelta.coerceIn(1L, 50L),
            "imageUrl" to product.imageUrl.take(200000),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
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

  suspend fun updateCartQuantity(cartItemId: String, newQuantity: Long): Result<Unit> {
    val uid = auth.currentUser?.uid
    val path = "users/${uid ?: "unauthenticated"}/cart/$cartItemId"
    return try {
      val validUid = requireUserId()
      val docRef = db.collection("users").document(validUid).collection("cart").document(cartItemId)
      if (newQuantity <= 0L) {
        docRef.delete().await()
      } else {
        docRef.update(
          mapOf(
            "quantity" to newQuantity.coerceIn(1L, 50L),
            "updatedAt" to FieldValue.serverTimestamp()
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

  suspend fun removeFromCart(cartItemId: String): Result<Unit> {
    val uid = auth.currentUser?.uid
    val path = "users/${uid ?: "unauthenticated"}/cart/$cartItemId"
    return try {
      val validUid = requireUserId()
      db.collection("users").document(validUid)
        .collection("cart").document(cartItemId)
        .delete()
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun toggleWishlist(product: Product, currentlyWishlisted: Boolean): Result<Unit> {
    val uid = auth.currentUser?.uid
    val cleanId = sanitizeId(product.id)
    val path = "users/${uid ?: "unauthenticated"}/wishlist/$cleanId"
    return try {
      val validUid = requireUserId()
      val docRef = db.collection("users").document(validUid).collection("wishlist").document(cleanId)
      if (currentlyWishlisted) {
        docRef.delete().await()
      } else {
        docRef.set(
          mapOf(
            "userId" to validUid,
            "productId" to cleanId,
            "productName" to product.name.take(120),
            "category" to product.category.take(60),
            "price" to product.price.coerceAtLeast(1.0),
            "discountPrice" to product.effectiveBasePrice.coerceIn(0.0, product.price.coerceAtLeast(1.0)),
            "imageUrl" to product.imageUrl.take(200000),
            "createdAt" to FieldValue.serverTimestamp()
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

  suspend fun submitProductReview(
    productId: String,
    userName: String,
    rating: Int,
    comment: String
  ): Result<Unit> {
    val uid = auth.currentUser?.uid
    val path = "products/$productId/reviews"
    return try {
      val validUid = requireUserId()
      require(comment.trim().length in 1..500) { "Review comment must be 1-500 characters" }
      val reviewRef = db.collection("products").document(productId)
        .collection("reviews").document(validUid)
      val snap = reviewRef.get().await()
      if (snap.exists()) {
        reviewRef.update(
          mapOf(
            "userName" to userName.trim().ifBlank { "Verified Buyer" }.take(80),
            "rating" to rating.coerceIn(1, 5).toLong(),
            "comment" to comment.trim(),
            "updatedAt" to FieldValue.serverTimestamp()
          )
        ).await()
      } else {
        reviewRef.set(
          mapOf(
            "productId" to productId,
            "userId" to validUid,
            "userName" to userName.trim().ifBlank { "Verified Buyer" }.take(80),
            "rating" to rating.coerceIn(1, 5).toLong(),
            "comment" to comment.trim(),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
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

  suspend fun placeOrder(
    customerName: String,
    customerPhone: String,
    addressLine: String,
    city: String,
    state: String,
    pinCode: String,
    deliveryNote: String,
    cartItems: List<CartItem>,
    subtotal: Double,
    discountAmount: Double,
    deliveryCharge: Double,
    totalAmount: Double,
    paymentMethod: PaymentMethod,
    clearCartAfterPlace: Boolean = true
  ): Result<String> {
    val path = "orders"
    return try {
      val uid = requireUserId()
      val userEmail = auth.currentUser?.email ?: ""
      require(cartItems.isNotEmpty()) { "Cart is empty" }
      require(customerName.trim().length in 2..100) { "Enter valid customer name" }
      require(customerPhone.trim().length in 7..20) { "Enter valid phone number" }
      require(addressLine.trim().length in 5..300) { "Enter valid delivery address" }
      require(city.trim().length in 2..80) { "Enter valid city" }
      require(state.trim().length in 2..80) { "Enter valid state" }
      require(pinCode.trim().length in 4..12) { "Enter valid PIN code" }

      val orderRef = db.collection("orders").document()
      val paymentRef = db.collection("payments").document()
      val initialPaymentStatus = when (paymentMethod) {
        PaymentMethod.COD -> PaymentStatus.PENDING_COD.code
        PaymentMethod.RAZORPAY_UPI -> PaymentStatus.PENDING_VERIFICATION.code
      }

      val itemMaps = cartItems.take(50).map { item ->
        mapOf(
          "productId" to item.productId,
          "productName" to item.productName,
          "weight" to item.weight,
          "quantity" to item.quantity,
          "unitPrice" to item.unitDiscountPrice
        )
      }

      val batch = db.batch()
      batch.set(
        orderRef,
        mapOf(
          "userId" to uid,
          "customerName" to customerName.trim(),
          "customerEmail" to userEmail.take(150),
          "customerPhone" to customerPhone.trim(),
          "addressLine" to addressLine.trim(),
          "city" to city.trim(),
          "state" to state.trim(),
          "pinCode" to pinCode.trim(),
          "items" to itemMaps,
          "subtotal" to subtotal.coerceAtLeast(0.0),
          "discountAmount" to discountAmount.coerceAtLeast(0.0),
          "deliveryCharge" to deliveryCharge.coerceAtLeast(0.0),
          "totalAmount" to totalAmount.coerceAtLeast(1.0),
          "paymentMethod" to paymentMethod.code,
          "paymentStatus" to initialPaymentStatus,
          "razorpayOrderId" to "",
          "razorpayPaymentId" to "",
          "orderStatus" to OrderStatus.PLACED.code,
          "deliveryNote" to deliveryNote.trim().take(300),
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp()
        )
      )
      batch.set(
        paymentRef,
        mapOf(
          "orderId" to orderRef.id,
          "userId" to uid,
          "amount" to totalAmount.coerceAtLeast(1.0),
          "currency" to "INR",
          "method" to paymentMethod.code,
          "status" to initialPaymentStatus,
          "razorpayOrderId" to "",
          "razorpayPaymentId" to "",
          "verifiedByServer" to false,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp()
        )
      )
      if (clearCartAfterPlace) {
        cartItems.forEach { cartItem ->
          if (cartItem.id.isNotBlank()) {
            batch.delete(
              db.collection("users").document(uid).collection("cart").document(cartItem.id)
            )
          }
        }
      }
      batch.commit().await()
      Result.success(orderRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun initializeServerRazorpayOrder(
    orderId: String,
    amountInRupees: Double
  ): Result<RazorpayCheckoutInitResult> {
    if (!PaymentGatewayClient.isConfigured) {
      return Result.success(
        RazorpayCheckoutInitResult.VerificationServerRequired(
          orderId = orderId,
          reason = "Order saved with status 'Awaiting Server Verification'. Configure RAZORPAY_KEY_ID and PAYMENT_VERIFICATION_BASE_URL in AI Studio Secrets after deploying the Firebase Cloud Function to launch live Razorpay UPI checkout."
        )
      )
    }
    return try {
      val user = auth.currentUser ?: error("User not signed in")
      val idToken = user.getIdToken(false).await().token ?: error("Missing Firebase ID token")
      val api = PaymentGatewayClient.createApi()
      val amountPaise = (amountInRupees * 100.0).toLong().coerceAtLeast(100L)
      val response = api.createRazorpayOrder(
        bearerToken = "Bearer $idToken",
        request = CreateRazorpayOrderRequest(
          orderId = orderId,
          amountInPaise = amountPaise,
          currency = "INR"
        )
      )
      Result.success(
        RazorpayCheckoutInitResult.Ready(
          orderId = orderId,
          razorpayOrderId = response.razorpayOrderId,
          amountInPaise = response.amountInPaise,
          keyId = response.keyId
        )
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w("RazorpayInit", "Razorpay server order init failed: ${e.message}", e)
      Result.failure(e)
    }
  }

  suspend fun verifyRazorpayPaymentOnServer(
    orderId: String,
    razorpayOrderId: String,
    razorpayPaymentId: String,
    razorpaySignature: String
  ): Result<Boolean> {
    if (!PaymentGatewayClient.isConfigured) {
      return Result.failure(IllegalStateException("Server payment verification endpoint not configured."))
    }
    return try {
      val user = auth.currentUser ?: error("User not signed in")
      val idToken = user.getIdToken(false).await().token ?: error("Missing Firebase ID token")
      val api = PaymentGatewayClient.createApi()
      val resp = api.verifyRazorpayPayment(
        bearerToken = "Bearer $idToken",
        request = VerifyRazorpayPaymentRequest(
          orderId = orderId,
          razorpayOrderId = razorpayOrderId,
          razorpayPaymentId = razorpayPaymentId,
          razorpaySignature = razorpaySignature
        )
      )
      if (!resp.verified) {
        Result.failure(IllegalStateException(resp.message))
      } else {
        Result.success(true)
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun cancelOrderByCustomer(orderId: String): Result<Unit> {
    val path = "orders/$orderId"
    return try {
      requireUserId()
      db.collection("orders").document(orderId).update(
        mapOf(
          "orderStatus" to OrderStatus.CANCELLED.code,
          "updatedAt" to FieldValue.serverTimestamp()
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  // --- ADMIN OPERATIONS ---

  suspend fun seedDefaultCatalogAdmin(): Result<Int> {
    return try {
      requireUserId()
      val existingSnap = db.collection("products").get().await()
      val existingIds = existingSnap.documents.map { it.id }.toSet()
      val batch = db.batch()
      var added = 0
      DefaultSpiceCatalog.initialProducts.forEach { product ->
        if (product.id !in existingIds) {
          val ref = db.collection("products").document(product.id)
          batch.set(
            ref,
            mapOf(
              "name" to product.name,
              "category" to product.category,
              "description" to product.description,
              "price" to product.price,
              "discountPrice" to product.discountPrice,
              "weights" to product.weights,
              "stock" to product.stock,
              "rating" to product.rating,
              "reviewCount" to product.reviewCount,
              "imageUrl" to product.imageUrl,
              "sectionTag" to product.sectionTag,
              "active" to product.active,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp()
            )
          )
          added++
        }
      }
      val configRef = db.collection("store_config").document("settings")
      val configSnap = configRef.get().await()
      if (!configSnap.exists()) {
        val defaults = StoreConfig()
        batch.set(
          configRef,
          mapOf(
            "deliveryCharge" to defaults.deliveryCharge,
            "freeDeliveryThreshold" to defaults.freeDeliveryThreshold,
            "supportPhone" to defaults.supportPhone,
            "supportEmail" to defaults.supportEmail,
            "bannerMessage" to defaults.bannerMessage,
            "updatedAt" to FieldValue.serverTimestamp()
          )
        )
      }
      batch.commit().await()
      Result.success(added)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "products")
      Result.failure(e)
    }
  }

  suspend fun saveProductAdmin(product: Product): Result<Unit> {
    val isNew = product.id.isBlank()
    val docRef = if (isNew) db.collection("products").document() else db.collection("products").document(product.id)
    val path = docRef.path
    return try {
      requireUserId()
      require(product.name.trim().length in 2..120) { "Product name must be 2-120 characters" }
      require(product.price > 0.0) { "Price must be greater than 0" }
      val validDiscount = product.discountPrice.coerceIn(0.0, product.price)
      if (isNew) {
        docRef.set(
          mapOf(
            "name" to product.name.trim(),
            "category" to product.category.trim(),
            "description" to product.description.trim().take(1000),
            "price" to product.price,
            "discountPrice" to validDiscount,
            "weights" to product.weights.ifEmpty { DefaultSpiceCatalog.standardWeights }.take(8),
            "stock" to product.stock.coerceIn(0L, 100000L),
            "rating" to product.rating.coerceIn(0.0, 5.0),
            "reviewCount" to product.reviewCount.coerceIn(0L, 1000000L),
            "imageUrl" to product.imageUrl.take(200000),
            "sectionTag" to product.sectionTag,
            "active" to product.active,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
          )
        ).await()
      } else {
        docRef.update(
          mapOf(
            "name" to product.name.trim(),
            "category" to product.category.trim(),
            "description" to product.description.trim().take(1000),
            "price" to product.price,
            "discountPrice" to validDiscount,
            "weights" to product.weights.ifEmpty { DefaultSpiceCatalog.standardWeights }.take(8),
            "stock" to product.stock.coerceIn(0L, 100000L),
            "imageUrl" to product.imageUrl.take(200000),
            "sectionTag" to product.sectionTag,
            "active" to product.active,
            "updatedAt" to FieldValue.serverTimestamp()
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

  suspend fun deleteProductAdmin(productId: String): Result<Unit> {
    val path = "products/$productId"
    return try {
      requireUserId()
      db.collection("products").document(productId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun updateOrderStatusAdmin(
    orderId: String,
    newStatus: OrderStatus,
    newPaymentStatus: PaymentStatus? = null
  ): Result<Unit> {
    val path = "orders/$orderId"
    return try {
      requireUserId()
      val updates = mutableMapOf<String, Any>(
        "orderStatus" to newStatus.code,
        "updatedAt" to FieldValue.serverTimestamp()
      )
      if (newPaymentStatus != null) {
        updates["paymentStatus"] = newPaymentStatus.code
      }
      db.collection("orders").document(orderId).update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateStoreConfigAdmin(
    deliveryCharge: Double,
    freeDeliveryThreshold: Double,
    supportPhone: String,
    supportEmail: String,
    bannerMessage: String
  ): Result<Unit> {
    val path = "store_config/settings"
    return try {
      requireUserId()
      db.collection("store_config").document("settings").set(
        mapOf(
          "deliveryCharge" to deliveryCharge.coerceIn(0.0, 5000.0),
          "freeDeliveryThreshold" to freeDeliveryThreshold.coerceIn(0.0, 50000.0),
          "supportPhone" to supportPhone.trim().ifBlank { "+91 98765 43210" }.take(30),
          "supportEmail" to supportEmail.trim().ifBlank { "care@masalastore.in" }.take(120),
          "bannerMessage" to bannerMessage.trim().take(200),
          "updatedAt" to FieldValue.serverTimestamp()
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }
}
