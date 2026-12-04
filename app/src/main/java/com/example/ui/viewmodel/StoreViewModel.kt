package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CartItem
import com.example.data.model.DefaultSpiceCatalog
import com.example.data.model.DeliveryAddress
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.Product
import com.example.data.model.ProductReview
import com.example.data.model.StoreConfig
import com.example.data.model.UserProfile
import com.example.data.model.WishlistItem
import com.example.data.repository.RazorpayCheckoutInitResult
import com.example.data.repository.StoreRepository
import com.example.util.NetworkMonitor
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

data class CartTotals(
  val items: List<CartItem> = emptyList(),
  val mrpSubtotal: Double = 0.0,
  val discountedSubtotal: Double = 0.0,
  val totalSavings: Double = 0.0,
  val deliveryCharge: Double = 0.0,
  val freeDeliveryThreshold: Double = 499.0,
  val grandTotal: Double = 0.0,
  val totalCount: Int = 0
)

data class OrderPlacementFeedback(
  val orderId: String,
  val paymentMethod: PaymentMethod,
  val paymentStatus: PaymentStatus,
  val message: String,
  val razorpayReady: RazorpayCheckoutInitResult.Ready? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class StoreViewModel(
  private val repository: StoreRepository,
  private val networkMonitor: NetworkMonitor,
  val currentUserId: String
) : ViewModel() {

  private companion object {
    const val TAG = "StoreViewModel"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }

  private fun <T> Flow<T>.toUiState(defaultErrorMsg: String): StateFlow<UiState<T>> =
    this.map<T, UiState<T>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, defaultErrorMsg, rootError)
        emit(UiState.Error(rootError.message ?: defaultErrorMsg))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading
      )

  val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), true)

  val isAdmin: StateFlow<Boolean> = repository.observeIsAdmin(currentUserId)
    .catch { error ->
      if (error is CancellationException &&
        generateSequence<Throwable>(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull() == null
      ) throw error
      emit(repository.isBootstrappedAdmin())
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), repository.isBootstrappedAdmin())

  val productsState: StateFlow<UiState<List<Product>>> = repository.observeActiveProducts(currentUserId)
    .map { cloudProducts ->
      if (cloudProducts.isEmpty()) DefaultSpiceCatalog.initialProducts else cloudProducts
    }
    .toUiState("Failed to load spices catalog")

  val storeConfig: StateFlow<StoreConfig> = repository.observeStoreConfig(currentUserId)
    .catch { error ->
      if (error is CancellationException &&
        generateSequence<Throwable>(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull() == null
      ) throw error
      emit(StoreConfig())
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), StoreConfig())

  val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
    .catch { error ->
      if (error is CancellationException &&
        generateSequence<Throwable>(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull() == null
      ) throw error
      emit(null)
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

  val addressesState: StateFlow<UiState<List<DeliveryAddress>>> = repository.observeAddresses(currentUserId)
    .toUiState("Failed to load addresses")

  val cartItemsState: StateFlow<UiState<List<CartItem>>> = repository.observeCart(currentUserId)
    .toUiState("Failed to load shopping cart")

  val cartTotals: StateFlow<CartTotals> = combine(cartItemsState, storeConfig) { state, config ->
    val items = (state as? UiState.Success)?.data ?: emptyList()
    val mrpSubtotal = items.sumOf { it.lineMrp }
    val discountedSubtotal = items.sumOf { it.lineTotal }
    val savings = (mrpSubtotal - discountedSubtotal).coerceAtLeast(0.0)
    val delivery = when {
      items.isEmpty() -> 0.0
      discountedSubtotal >= config.freeDeliveryThreshold -> 0.0
      else -> config.deliveryCharge
    }
    val grandTotal = discountedSubtotal + delivery
    val totalCount = items.sumOf { it.quantity }.toInt()
    CartTotals(
      items = items,
      mrpSubtotal = mrpSubtotal,
      discountedSubtotal = discountedSubtotal,
      totalSavings = savings,
      deliveryCharge = delivery,
      freeDeliveryThreshold = config.freeDeliveryThreshold,
      grandTotal = grandTotal,
      totalCount = totalCount
    )
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), CartTotals())

  val wishlistState: StateFlow<UiState<List<WishlistItem>>> = repository.observeWishlist(currentUserId)
    .toUiState("Failed to load wishlist")

  val ordersState: StateFlow<UiState<List<Order>>> = repository.observeCustomerOrders(currentUserId)
    .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
    .toUiState("Failed to load orders")

  // Admin-only streams (gated behind isAdmin)
  val adminAllProductsState: StateFlow<UiState<List<Product>>> = isAdmin
    .flatMapLatest { admin ->
      if (admin) repository.observeAllProductsAdmin(currentUserId)
      else flowOf(emptyList())
    }
    .toUiState("Failed to load admin catalog")

  val adminAllOrdersState: StateFlow<UiState<List<Order>>> = isAdmin
    .flatMapLatest { admin ->
      if (admin) repository.observeAllOrdersAdmin(currentUserId)
        .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
      else flowOf(emptyList())
    }
    .toUiState("Failed to load all orders")

  val adminCustomersState: StateFlow<UiState<List<UserProfile>>> = isAdmin
    .flatMapLatest { admin ->
      if (admin) repository.observeAllCustomersAdmin(currentUserId)
      else flowOf(emptyList())
    }
    .toUiState("Failed to load customers")

  // Search & Filter State
  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  private val _selectedCategory = MutableStateFlow<String?>(null)
  val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

  private val _selectedProductIdForReviews = MutableStateFlow<String?>(null)
  val productReviewsState: StateFlow<UiState<List<ProductReview>>> = _selectedProductIdForReviews
    .flatMapLatest { pid ->
      if (pid.isNullOrBlank()) flowOf(emptyList())
      else repository.observeProductReviews(currentUserId, pid)
    }
    .toUiState("Failed to load reviews")

  private val _actionMessage = MutableStateFlow<String?>(null)
  val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

  private val _isSubmittingOrder = MutableStateFlow(false)
  val isSubmittingOrder: StateFlow<Boolean> = _isSubmittingOrder.asStateFlow()

  private val _orderSuccess = MutableStateFlow<OrderPlacementFeedback?>(null)
  val orderSuccess: StateFlow<OrderPlacementFeedback?> = _orderSuccess.asStateFlow()

  init {
    viewModelScope.launch {
      repository.ensureUserProfileExists()
      if (repository.isBootstrappedAdmin()) {
        repository.seedDefaultCatalogAdmin()
      }
    }
  }

  fun updateSearchQuery(query: String) {
    _searchQuery.value = query
  }

  fun selectCategory(category: String?) {
    _selectedCategory.value = category
  }

  fun loadReviewsForProduct(productId: String) {
    _selectedProductIdForReviews.value = productId
  }

  fun clearActionMessage() {
    _actionMessage.value = null
  }

  fun clearOrderSuccess() {
    _orderSuccess.value = null
  }

  fun addToCart(product: Product, weight: String, quantity: Long = 1L) {
    viewModelScope.launch {
      repository.addToCart(product, weight, quantity)
        .onSuccess { _actionMessage.value = "Added ${product.name} ($weight) to cart" }
        .onFailure { _actionMessage.value = it.message ?: "Could not add to cart" }
    }
  }

  fun updateCartQuantity(cartItemId: String, newQuantity: Long) {
    viewModelScope.launch {
      repository.updateCartQuantity(cartItemId, newQuantity)
        .onFailure { _actionMessage.value = it.message ?: "Could not update cart" }
    }
  }

  fun removeFromCart(cartItemId: String) {
    viewModelScope.launch {
      repository.removeFromCart(cartItemId)
        .onSuccess { _actionMessage.value = "Item removed from cart" }
        .onFailure { _actionMessage.value = it.message ?: "Could not remove item" }
    }
  }

  fun toggleWishlist(product: Product, currentlyWishlisted: Boolean) {
    viewModelScope.launch {
      repository.toggleWishlist(product, currentlyWishlisted)
        .onSuccess {
          _actionMessage.value = if (currentlyWishlisted) "Removed from wishlist" else "Saved to wishlist"
        }
        .onFailure { _actionMessage.value = it.message ?: "Could not update wishlist" }
    }
  }

  fun submitReview(productId: String, rating: Int, comment: String) {
    viewModelScope.launch {
      val name = userProfile.value?.name ?: "Masala Lover"
      repository.submitProductReview(productId, name, rating, comment)
        .onSuccess { _actionMessage.value = "Thank you for your review!" }
        .onFailure { _actionMessage.value = it.message ?: "Could not submit review" }
    }
  }

  fun updateProfile(name: String, phone: String) {
    viewModelScope.launch {
      repository.updateUserProfile(name, phone)
        .onSuccess { _actionMessage.value = "Profile updated" }
        .onFailure { _actionMessage.value = it.message ?: "Could not update profile" }
    }
  }

  fun saveAddress(
    addressId: String?,
    fullName: String,
    phone: String,
    addressLine: String,
    city: String,
    state: String,
    pinCode: String,
    label: String,
    isDefault: Boolean
  ) {
    viewModelScope.launch {
      repository.saveAddress(addressId, fullName, phone, addressLine, city, state, pinCode, label, isDefault)
        .onSuccess { _actionMessage.value = "Delivery address saved" }
        .onFailure { _actionMessage.value = it.message ?: "Could not save address" }
    }
  }

  fun deleteAddress(addressId: String) {
    viewModelScope.launch {
      repository.deleteAddress(addressId)
        .onSuccess { _actionMessage.value = "Address removed" }
        .onFailure { _actionMessage.value = it.message ?: "Could not delete address" }
    }
  }

  fun placeOrder(
    customerName: String,
    customerPhone: String,
    addressLine: String,
    city: String,
    state: String,
    pinCode: String,
    deliveryNote: String,
    items: List<CartItem>,
    subtotal: Double,
    discountAmount: Double,
    deliveryCharge: Double,
    totalAmount: Double,
    paymentMethod: PaymentMethod,
    clearCartAfterPlace: Boolean = true
  ) {
    viewModelScope.launch {
      _isSubmittingOrder.value = true
      val placeRes = repository.placeOrder(
        customerName = customerName,
        customerPhone = customerPhone,
        addressLine = addressLine,
        city = city,
        state = state,
        pinCode = pinCode,
        deliveryNote = deliveryNote,
        cartItems = items,
        subtotal = subtotal,
        discountAmount = discountAmount,
        deliveryCharge = deliveryCharge,
        totalAmount = totalAmount,
        paymentMethod = paymentMethod,
        clearCartAfterPlace = clearCartAfterPlace
      )
      placeRes.onFailure { err ->
        _isSubmittingOrder.value = false
        _actionMessage.value = err.message ?: "Order placement failed"
        return@launch
      }

      val orderId = placeRes.getOrThrow()
      if (paymentMethod == PaymentMethod.COD) {
        _isSubmittingOrder.value = false
        _orderSuccess.value = OrderPlacementFeedback(
          orderId = orderId,
          paymentMethod = PaymentMethod.COD,
          paymentStatus = PaymentStatus.PENDING_COD,
          message = "Order confirmed! Pay ₹${totalAmount.toInt()} in cash or UPI when the store owner delivers to your doorstep."
        )
      } else {
        val initRes = repository.initializeServerRazorpayOrder(orderId, totalAmount)
        _isSubmittingOrder.value = false
        initRes.onSuccess { init ->
          when (init) {
            is RazorpayCheckoutInitResult.Ready -> {
              _orderSuccess.value = OrderPlacementFeedback(
                orderId = orderId,
                paymentMethod = PaymentMethod.RAZORPAY_UPI,
                paymentStatus = PaymentStatus.PENDING_VERIFICATION,
                message = "Razorpay order ${init.razorpayOrderId} initialized. Complete UPI checkout and await server signature verification.",
                razorpayReady = init
              )
            }
            is RazorpayCheckoutInitResult.VerificationServerRequired -> {
              _orderSuccess.value = OrderPlacementFeedback(
                orderId = orderId,
                paymentMethod = PaymentMethod.RAZORPAY_UPI,
                paymentStatus = PaymentStatus.PENDING_VERIFICATION,
                message = init.reason
              )
            }
          }
        }.onFailure { err ->
          _orderSuccess.value = OrderPlacementFeedback(
            orderId = orderId,
            paymentMethod = PaymentMethod.RAZORPAY_UPI,
            paymentStatus = PaymentStatus.PENDING_VERIFICATION,
            message = "Order created ($orderId), but online payment server returned: ${err.message}. Payment remains unverified until completed."
          )
        }
      }
    }
  }

  fun verifyRazorpayPayment(
    orderId: String,
    razorpayOrderId: String,
    razorpayPaymentId: String,
    razorpaySignature: String
  ) {
    viewModelScope.launch {
      repository.verifyRazorpayPaymentOnServer(
        orderId, razorpayOrderId, razorpayPaymentId, razorpaySignature
      ).onSuccess {
        _actionMessage.value = "Payment verified securely by server!"
      }.onFailure { err ->
        _actionMessage.value = "Payment verification failed: ${err.message}"
      }
    }
  }

  fun cancelOrder(orderId: String) {
    viewModelScope.launch {
      repository.cancelOrderByCustomer(orderId)
        .onSuccess { _actionMessage.value = "Order cancelled" }
        .onFailure { _actionMessage.value = it.message ?: "Cannot cancel order" }
    }
  }

  // --- ADMIN ACTIONS ---

  fun seedCatalogAdmin() {
    viewModelScope.launch {
      repository.seedDefaultCatalogAdmin()
        .onSuccess { count ->
          _actionMessage.value = if (count > 0) "Synced $count spices to Firestore" else "Catalog is already up to date"
        }
        .onFailure { _actionMessage.value = it.message ?: "Failed to sync catalog" }
    }
  }

  fun saveProductAdmin(product: Product) {
    viewModelScope.launch {
      repository.saveProductAdmin(product)
        .onSuccess { _actionMessage.value = "Product '${product.name}' saved" }
        .onFailure { _actionMessage.value = it.message ?: "Failed to save product" }
    }
  }

  fun deleteProductAdmin(productId: String) {
    viewModelScope.launch {
      repository.deleteProductAdmin(productId)
        .onSuccess { _actionMessage.value = "Product deleted" }
        .onFailure { _actionMessage.value = it.message ?: "Failed to delete product" }
    }
  }

  fun updateOrderStatusAdmin(
    orderId: String,
    status: OrderStatus,
    paymentStatus: PaymentStatus? = null
  ) {
    viewModelScope.launch {
      repository.updateOrderStatusAdmin(orderId, status, paymentStatus)
        .onSuccess { _actionMessage.value = "Order updated to ${status.label}" }
        .onFailure { _actionMessage.value = it.message ?: "Failed to update order" }
    }
  }

  fun updateStoreConfigAdmin(
    deliveryCharge: Double,
    freeDeliveryThreshold: Double,
    supportPhone: String,
    supportEmail: String,
    bannerMessage: String
  ) {
    viewModelScope.launch {
      repository.updateStoreConfigAdmin(
        deliveryCharge, freeDeliveryThreshold, supportPhone, supportEmail, bannerMessage
      ).onSuccess {
        _actionMessage.value = "Store delivery & support settings saved"
      }.onFailure {
        _actionMessage.value = it.message ?: "Failed to update store settings"
      }
    }
  }
}
