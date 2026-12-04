package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.model.CartItem
import com.example.data.model.OrderStatus
import com.example.data.model.SpiceCategory
import com.example.data.repository.StoreRepository
import com.example.data.repository.signOutUser
import com.example.ui.components.MasalaStoreLogo
import com.example.ui.screens.AddressesScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.CartScreen
import com.example.ui.screens.CategoriesAndSearchScreen
import com.example.ui.screens.CheckoutScreen
import com.example.ui.screens.GuestStorefrontApp
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HomeTopBar
import com.example.ui.screens.OrderSuccessScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.WishlistScreen
import com.example.ui.theme.MasalaStoreTheme
import com.example.ui.viewmodel.StoreViewModel
import com.example.ui.viewmodel.UiState
import com.example.util.NetworkMonitor
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

enum class MainTab(
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String
) {
  HOME("Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
  CATEGORIES("Categories", Icons.Filled.Category, Icons.Outlined.Category, "nav_categories"),
  WISHLIST("Wishlist", Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder, "nav_wishlist"),
  CART("Cart", Icons.Filled.ShoppingCart, Icons.Outlined.ShoppingCart, "nav_cart"),
  PROFILE("Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
}

sealed interface SubScreen {
  data object None : SubScreen
  data class ProductDetail(val productId: String) : SubScreen
  data class Checkout(val buyNowItems: List<CartItem>? = null) : SubScreen
  data object Orders : SubScreen
  data object Addresses : SubScreen
  data object Admin : SubScreen
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    runCatching {
      if (FirebaseApp.getApps(this).isEmpty()) {
        FirebaseApp.initializeApp(this)
      }
    }
    enableEdgeToEdge()
    setContent {
      MasalaStoreTheme {
        MasalaStoreApp()
      }
    }
  }
}

@Composable
fun MasalaStoreApp() {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember { runCatching { CredentialManager.create(context) }.getOrNull() }
  val firebaseAuth = remember { runCatching { Firebase.auth }.getOrNull() }

  var currentUser by remember { mutableStateOf<FirebaseUser?>(firebaseAuth?.currentUser) }

  DisposableEffect(firebaseAuth) {
    val auth = firebaseAuth
    if (auth == null) {
      onDispose { }
    } else {
      val listener = FirebaseAuth.AuthStateListener { a ->
        currentUser = a.currentUser
      }
      auth.addAuthStateListener(listener)
      onDispose { auth.removeAuthStateListener(listener) }
    }
  }

  val user = currentUser
  if (user == null) {
    // Immediately load MASALA STORE homepage with sample catalog in Preview / guest mode (0 Firestore calls)
    GuestStorefrontApp(
      onAuthSuccess = { currentUser = firebaseAuth?.currentUser }
    )
  } else {
    val uid = user.uid
    key(uid) {
      AuthenticatedMasalaStore(
        currentUserId = uid,
        userEmail = user.email ?: "",
        onLogoutRequested = {
          if (credentialManager != null) {
            signOutUser(credentialManager, scope) {
              currentUser = null
            }
          } else {
            firebaseAuth?.signOut()
            currentUser = null
          }
        }
      )
    }
  }
}

@Composable
fun AuthenticatedMasalaStore(
  currentUserId: String,
  userEmail: String,
  onLogoutRequested: () -> Unit
) {
  val context = LocalContext.current
  val viewModel: StoreViewModel = viewModel(
    key = currentUserId,
    factory = viewModelFactory {
      initializer {
        val app = checkNotNull(this[APPLICATION_KEY]) {
          "APPLICATION_KEY missing from CreationExtras"
        }
        val databaseId = app.getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(databaseId)
        StoreViewModel(
          repository = StoreRepository(db),
          networkMonitor = NetworkMonitor(app),
          currentUserId = currentUserId
        )
      }
    }
  )

  val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
  val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
  val productsState by viewModel.productsState.collectAsStateWithLifecycle()
  val storeConfig by viewModel.storeConfig.collectAsStateWithLifecycle()
  val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
  val addressesState by viewModel.addressesState.collectAsStateWithLifecycle()
  val cartTotals by viewModel.cartTotals.collectAsStateWithLifecycle()
  val wishlistState by viewModel.wishlistState.collectAsStateWithLifecycle()
  val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
  val reviewsState by viewModel.productReviewsState.collectAsStateWithLifecycle()
  val adminProductsState by viewModel.adminAllProductsState.collectAsStateWithLifecycle()
  val adminOrdersState by viewModel.adminAllOrdersState.collectAsStateWithLifecycle()
  val adminCustomersState by viewModel.adminCustomersState.collectAsStateWithLifecycle()

  val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
  val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
  val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
  val isSubmittingOrder by viewModel.isSubmittingOrder.collectAsStateWithLifecycle()
  val orderSuccess by viewModel.orderSuccess.collectAsStateWithLifecycle()

  var activeTab by remember { mutableStateOf(MainTab.HOME) }
  var subScreen by remember { mutableStateOf<SubScreen>(SubScreen.None) }
  var showNotificationsDialog by remember { mutableStateOf(false) }
  var showSupportDialog by remember { mutableStateOf(false) }

  val snackbarHostState = remember { SnackbarHostState() }
  val drawerState = rememberDrawerState(DrawerValue.Closed)
  val scope = rememberCoroutineScope()

  LaunchedEffect(actionMessage) {
    val msg = actionMessage
    if (!msg.isNullOrBlank()) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearActionMessage()
    }
  }

  val products = (productsState as? UiState.Success)?.data ?: emptyList()
  val wishlistItems = (wishlistState as? UiState.Success)?.data ?: emptyList()
  val wishlistIds = remember(wishlistItems) { wishlistItems.map { it.productId }.toSet() }
  val orders = (ordersState as? UiState.Success)?.data ?: emptyList()
  val addresses = (addressesState as? UiState.Success)?.data ?: emptyList()

  if (orderSuccess != null) {
    OrderSuccessScreen(
      feedback = orderSuccess!!,
      onVerifyRazorpaySubmit = { orderId, rzpOrderId, rzpPaymentId, rzpSig ->
        viewModel.verifyRazorpayPayment(orderId, rzpOrderId, rzpPaymentId, rzpSig)
      },
      onTrackOrders = {
        viewModel.clearOrderSuccess()
        subScreen = SubScreen.Orders
      },
      onContinueShopping = {
        viewModel.clearOrderSuccess()
        subScreen = SubScreen.None
        activeTab = MainTab.HOME
      }
    )
    return
  }

  when (val screen = subScreen) {
    is SubScreen.ProductDetail -> {
      val product = products.firstOrNull { it.id == screen.productId }
      if (product == null) {
        subScreen = SubScreen.None
      } else {
        ProductDetailScreen(
          product = product,
          isWishlisted = product.id in wishlistIds,
          reviewsState = reviewsState,
          onBack = { subScreen = SubScreen.None },
          onLoadReviews = { viewModel.loadReviewsForProduct(it) },
          onAddToCart = { p, w -> viewModel.addToCart(p, w) },
          onBuyNow = { p, w ->
            val (mrp, sale) = p.priceForWeight(w)
            val singleItem = CartItem(
              id = "",
              userId = currentUserId,
              productId = p.id,
              productName = p.name,
              category = p.category,
              weight = w,
              unitPrice = mrp,
              unitDiscountPrice = sale,
              quantity = 1L,
              imageUrl = p.imageUrl
            )
            subScreen = SubScreen.Checkout(buyNowItems = listOf(singleItem))
          },
          onToggleWishlist = { p -> viewModel.toggleWishlist(p, p.id in wishlistIds) },
          onSubmitReview = { pid, rating, comment -> viewModel.submitReview(pid, rating, comment) }
        )
      }
      return
    }

    is SubScreen.Checkout -> {
      val checkoutItems = screen.buyNowItems ?: cartTotals.items
      val isBuyNow = screen.buyNowItems != null
      val mrpSub = checkoutItems.sumOf { it.lineMrp }
      val saleSub = checkoutItems.sumOf { it.lineTotal }
      val savings = (mrpSub - saleSub).coerceAtLeast(0.0)
      val delivery = if (saleSub >= storeConfig.freeDeliveryThreshold || checkoutItems.isEmpty()) 0.0 else storeConfig.deliveryCharge
      val total = saleSub + delivery

      CheckoutScreen(
        items = checkoutItems,
        subtotal = mrpSub,
        discountAmount = savings,
        deliveryCharge = delivery,
        totalAmount = total,
        userProfile = userProfile,
        savedAddresses = addresses,
        isSubmitting = isSubmittingOrder,
        onBack = { subScreen = SubScreen.None },
        onPlaceOrder = { name, phone, addr, city, state, pin, note, method ->
          viewModel.placeOrder(
            customerName = name,
            customerPhone = phone,
            addressLine = addr,
            city = city,
            state = state,
            pinCode = pin,
            deliveryNote = note,
            items = checkoutItems,
            subtotal = mrpSub,
            discountAmount = savings,
            deliveryCharge = delivery,
            totalAmount = total,
            paymentMethod = method,
            clearCartAfterPlace = !isBuyNow
          )
        }
      )
      return
    }

    is SubScreen.Orders -> {
      OrdersScreen(
        orders = orders,
        onCancelOrder = { viewModel.cancelOrder(it) },
        onBack = { subScreen = SubScreen.None }
      )
      return
    }

    is SubScreen.Addresses -> {
      AddressesScreen(
        addresses = addresses,
        onSaveAddress = { id, name, phone, street, city, state, pin, label, isDef ->
          viewModel.saveAddress(id, name, phone, street, city, state, pin, label, isDef)
        },
        onDeleteAddress = { viewModel.deleteAddress(it) },
        onBack = { subScreen = SubScreen.None }
      )
      return
    }

    is SubScreen.Admin -> {
      AdminDashboardScreen(
        isAdmin = isAdmin,
        products = (adminProductsState as? UiState.Success)?.data ?: products,
        orders = (adminOrdersState as? UiState.Success)?.data ?: emptyList(),
        customers = (adminCustomersState as? UiState.Success)?.data ?: emptyList(),
        storeConfig = storeConfig,
        onSeedCatalog = { viewModel.seedCatalogAdmin() },
        onSaveProduct = { viewModel.saveProductAdmin(it) },
        onDeleteProduct = { viewModel.deleteProductAdmin(it) },
        onUpdateOrderStatus = { id, status, payStatus -> viewModel.updateOrderStatusAdmin(id, status, payStatus) },
        onUpdateStoreConfig = { dc, ft, ph, em, bn -> viewModel.updateStoreConfigAdmin(dc, ft, ph, em, bn) },
        onBack = { subScreen = SubScreen.None }
      )
      return
    }

    SubScreen.None -> Unit
  }

  ModalNavigationDrawer(
    drawerState = drawerState,
    drawerContent = {
      ModalDrawerSheet(modifier = Modifier.width(290.dp)) {
        Column(modifier = Modifier.padding(20.dp)) {
          MasalaStoreLogo(compact = false)
        }
        HorizontalDivider()
        Spacer(Modifier.height(8.dp))
        NavigationDrawerItem(
          label = { Text("All Spice Categories") },
          selected = false,
          icon = { Icon(Icons.Filled.Category, contentDescription = null) },
          onClick = {
            scope.launch { drawerState.close() }
            activeTab = MainTab.CATEGORIES
          }
        )
        NavigationDrawerItem(
          label = { Text("My Orders") },
          selected = false,
          icon = { Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null) },
          onClick = {
            scope.launch { drawerState.close() }
            subScreen = SubScreen.Orders
          }
        )
        NavigationDrawerItem(
          label = { Text("Customer Support") },
          selected = false,
          icon = { Icon(Icons.Filled.SupportAgent, contentDescription = null) },
          onClick = {
            scope.launch { drawerState.close() }
            showSupportDialog = true
          }
        )
        if (isAdmin) {
          NavigationDrawerItem(
            label = { Text("Admin Panel") },
            selected = false,
            icon = { Icon(Icons.Filled.AdminPanelSettings, contentDescription = null) },
            onClick = {
              scope.launch { drawerState.close() }
              subScreen = SubScreen.Admin
            }
          )
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        Text(
          text = "Popular Categories",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )
        listOf(
          SpiceCategory.HALDI_POWDER,
          SpiceCategory.MIRCHI_POWDER,
          SpiceCategory.GARAM_MASALA,
          SpiceCategory.COMBO_PACKS
        ).forEach { cat ->
          NavigationDrawerItem(
            label = { Text(cat.displayName) },
            selected = false,
            onClick = {
              scope.launch { drawerState.close() }
              viewModel.selectCategory(cat.displayName)
              activeTab = MainTab.CATEGORIES
            }
          )
        }
      }
    }
  ) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val isWide = maxWidth >= 600.dp

      Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
          HomeTopBar(
            onMenuClick = { scope.launch { drawerState.open() } },
            onNotificationClick = { showNotificationsDialog = true },
            onProfileClick = { activeTab = MainTab.PROFILE }
          )
        },
        bottomBar = {
          if (!isWide) {
            NavigationBar {
              MainTab.entries.forEach { tab ->
                val selected = activeTab == tab
                NavigationBarItem(
                  selected = selected,
                  onClick = { activeTab = tab },
                  icon = {
                    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
                    if (tab == MainTab.CART && cartTotals.totalCount > 0) {
                      BadgedBox(badge = { Badge { Text("${cartTotals.totalCount}") } }) {
                        Icon(icon, contentDescription = tab.label)
                      }
                    } else {
                      Icon(icon, contentDescription = tab.label)
                    }
                  },
                  label = { Text(tab.label, maxLines = 1) },
                  modifier = Modifier.testTag(tab.testTag)
                )
              }
            }
          }
        }
      ) { innerPadding ->
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
        ) {
          if (isWide) {
            NavigationRail(
              modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
              MainTab.entries.forEach { tab ->
                val selected = activeTab == tab
                NavigationRailItem(
                  selected = selected,
                  onClick = { activeTab = tab },
                  icon = {
                    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
                    if (tab == MainTab.CART && cartTotals.totalCount > 0) {
                      BadgedBox(badge = { Badge { Text("${cartTotals.totalCount}") } }) {
                        Icon(icon, contentDescription = tab.label)
                      }
                    } else {
                      Icon(icon, contentDescription = tab.label)
                    }
                  },
                  label = { Text(tab.label) },
                  modifier = Modifier.testTag(tab.testTag)
                )
              }
            }
          }

          Box(modifier = Modifier.weight(1f).fillMaxSize()) {
            when (activeTab) {
              MainTab.HOME -> {
                if (productsState is UiState.Loading && products.isEmpty()) {
                  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                  }
                } else {
                  HomeScreen(
                    products = products,
                    wishlistIds = wishlistIds,
                    storeConfig = storeConfig,
                    searchQuery = searchQuery,
                    isOnline = isOnline,
                    onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                    onShopNowClick = { activeTab = MainTab.CATEGORIES },
                    onCategoryClick = { cat ->
                      viewModel.selectCategory(cat)
                      activeTab = MainTab.CATEGORIES
                    },
                    onViewAllCategories = {
                      viewModel.selectCategory(null)
                      activeTab = MainTab.CATEGORIES
                    },
                    onProductClick = { p -> subScreen = SubScreen.ProductDetail(p.id) },
                    onAddToCart = { p -> viewModel.addToCart(p, p.weights.firstOrNull() ?: "100g") },
                    onToggleWishlist = { p -> viewModel.toggleWishlist(p, p.id in wishlistIds) },
                    onSupportClick = { showSupportDialog = true }
                  )
                }
              }

              MainTab.CATEGORIES -> {
                CategoriesAndSearchScreen(
                  products = products,
                  wishlistIds = wishlistIds,
                  selectedCategory = selectedCategory,
                  searchQuery = searchQuery,
                  onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                  onSelectCategory = { viewModel.selectCategory(it) },
                  onProductClick = { p -> subScreen = SubScreen.ProductDetail(p.id) },
                  onAddToCart = { p -> viewModel.addToCart(p, p.weights.firstOrNull() ?: "100g") },
                  onToggleWishlist = { p -> viewModel.toggleWishlist(p, p.id in wishlistIds) }
                )
              }

              MainTab.WISHLIST -> {
                WishlistScreen(
                  wishlistItems = wishlistItems,
                  products = products,
                  onProductClick = { p -> subScreen = SubScreen.ProductDetail(p.id) },
                  onMoveToCart = { p -> viewModel.addToCart(p, p.weights.firstOrNull() ?: "100g") },
                  onRemoveWishlist = { p -> viewModel.toggleWishlist(p, true) },
                  onExploreSpices = { activeTab = MainTab.CATEGORIES }
                )
              }

              MainTab.CART -> {
                CartScreen(
                  cartTotals = cartTotals,
                  isOnline = isOnline,
                  onExploreSpices = { activeTab = MainTab.CATEGORIES },
                  onIncreaseQty = { item -> viewModel.updateCartQuantity(item.id, item.quantity + 1L) },
                  onDecreaseQty = { item -> viewModel.updateCartQuantity(item.id, item.quantity - 1L) },
                  onRemoveItem = { item -> viewModel.removeFromCart(item.id) },
                  onCheckoutClick = { subScreen = SubScreen.Checkout(buyNowItems = null) }
                )
              }

              MainTab.PROFILE -> {
                ProfileScreen(
                  userProfile = userProfile,
                  userEmail = userEmail,
                  isAdmin = isAdmin,
                  ordersCount = orders.size,
                  wishlistCount = wishlistItems.size,
                  addressesCount = addresses.size,
                  storeConfig = storeConfig,
                  onEditProfile = { name, phone -> viewModel.updateProfile(name, phone) },
                  onOpenOrders = { subScreen = SubScreen.Orders },
                  onOpenWishlist = { activeTab = MainTab.WISHLIST },
                  onOpenAddresses = { subScreen = SubScreen.Addresses },
                  onOpenAdminPanel = { subScreen = SubScreen.Admin },
                  onLogout = onLogoutRequested
                )
              }
            }
          }
        }
      }
    }
  }

  if (showNotificationsDialog) {
    AlertDialog(
      onDismissRequest = { showNotificationsDialog = false },
      title = { Text("Masala Store Updates") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("• ${storeConfig.bannerMessage}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
          val latestOrder = orders.firstOrNull()
          if (latestOrder != null) {
            val st = OrderStatus.fromCode(latestOrder.orderStatus)
            Text("• Latest Order #${latestOrder.id.take(8).uppercase()}: ${st.label}", style = MaterialTheme.typography.bodySmall)
          } else {
            Text("• Place your first spice order for owner-direct doorstep delivery.", style = MaterialTheme.typography.bodySmall)
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showNotificationsDialog = false }) { Text("Close") }
      }
    )
  }

  if (showSupportDialog) {
    AlertDialog(
      onDismissRequest = { showSupportDialog = false },
      title = { Text("Customer Support") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Need help with spice orders, bulk packs, or delivery status?", style = MaterialTheme.typography.bodyMedium)
          Text("Phone: ${storeConfig.supportPhone}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          Text("Email: ${storeConfig.supportEmail}", style = MaterialTheme.typography.bodySmall)
        }
      },
      confirmButton = {
        Button(onClick = {
          showSupportDialog = false
          val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${storeConfig.supportPhone}"))
          runCatching { context.startActivity(intent) }
        }) { Text("Call Support") }
      },
      dismissButton = {
        TextButton(onClick = { showSupportDialog = false }) { Text("Close") }
      }
    )
  }
}
