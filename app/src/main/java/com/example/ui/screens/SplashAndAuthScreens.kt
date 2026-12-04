package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.model.CartItem
import com.example.data.model.DefaultSpiceCatalog
import com.example.data.model.Product
import com.example.data.model.SpiceCategory
import com.example.data.model.StoreConfig
import com.example.data.model.WishlistItem
import com.example.data.repository.onGoogleSignInClicked
import com.example.ui.components.MasalaStoreLogo
import com.example.ui.theme.SaffronOrange
import com.example.ui.viewmodel.CartTotals
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.launch

enum class GuestTab(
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

@Composable
fun GuestStorefrontApp(
  onAuthSuccess: () -> Unit
) {
  val products = remember { DefaultSpiceCatalog.initialProducts }
  val storeConfig = remember { StoreConfig() }
  val cartItems = remember { mutableStateListOf<CartItem>() }
  val wishlistItems = remember { mutableStateListOf<WishlistItem>() }

  var activeTab by remember { mutableStateOf(GuestTab.HOME) }
  var selectedProduct by remember { mutableStateOf<Product?>(null) }
  var searchQuery by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf<String?>(null) }
  var showSignInPrompt by remember { mutableStateOf(false) }
  var showNotificationsDialog by remember { mutableStateOf(false) }
  var showSupportDialog by remember { mutableStateOf(false) }

  val snackbarHostState = remember { SnackbarHostState() }
  val drawerState = rememberDrawerState(DrawerValue.Closed)
  val scope = rememberCoroutineScope()

  val wishlistIds = wishlistItems.map { it.productId }.toSet()
  val mrpSubtotal = cartItems.sumOf { it.lineMrp }
  val saleSubtotal = cartItems.sumOf { it.lineTotal }
  val savings = (mrpSubtotal - saleSubtotal).coerceAtLeast(0.0)
  val delivery = if (cartItems.isEmpty() || saleSubtotal >= storeConfig.freeDeliveryThreshold) 0.0 else storeConfig.deliveryCharge
  val cartTotals = CartTotals(
    items = cartItems.toList(),
    mrpSubtotal = mrpSubtotal,
    discountedSubtotal = saleSubtotal,
    totalSavings = savings,
    deliveryCharge = delivery,
    freeDeliveryThreshold = storeConfig.freeDeliveryThreshold,
    grandTotal = saleSubtotal + delivery,
    totalCount = cartItems.sumOf { it.quantity }.toInt()
  )

  fun addGuestCartItem(product: Product, weight: String) {
    val (mrp, sale) = product.priceForWeight(weight)
    val id = "${product.id}_$weight"
    val idx = cartItems.indexOfFirst { it.id == id }
    if (idx >= 0) {
      val existing = cartItems[idx]
      cartItems[idx] = existing.copy(quantity = (existing.quantity + 1L).coerceAtMost(50L))
    } else {
      cartItems.add(
        CartItem(
          id = id,
          userId = "guest",
          productId = product.id,
          productName = product.name,
          category = product.category,
          weight = weight,
          unitPrice = mrp,
          unitDiscountPrice = sale,
          quantity = 1L,
          imageUrl = product.imageUrl
        )
      )
    }
    scope.launch {
      snackbarHostState.showSnackbar("Added ${product.name} ($weight) to cart")
    }
  }

  fun toggleGuestWishlist(product: Product) {
    val idx = wishlistItems.indexOfFirst { it.productId == product.id }
    if (idx >= 0) {
      wishlistItems.removeAt(idx)
      scope.launch { snackbarHostState.showSnackbar("Removed from wishlist") }
    } else {
      wishlistItems.add(
        WishlistItem(
          id = product.id,
          userId = "guest",
          productId = product.id,
          productName = product.name,
          category = product.category,
          price = product.price,
          discountPrice = product.effectiveBasePrice,
          imageUrl = product.imageUrl
        )
      )
      scope.launch { snackbarHostState.showSnackbar("Saved ${product.name} to wishlist") }
    }
  }

  if (selectedProduct != null) {
    ProductDetailScreen(
      product = selectedProduct!!,
      isWishlisted = selectedProduct!!.id in wishlistIds,
      reviewsState = UiState.Success(emptyList()),
      onBack = { selectedProduct = null },
      onLoadReviews = {},
      onAddToCart = { p, w -> addGuestCartItem(p, w) },
      onBuyNow = { p, w ->
        addGuestCartItem(p, w)
        selectedProduct = null
        showSignInPrompt = true
      },
      onToggleWishlist = { p -> toggleGuestWishlist(p) },
      onSubmitReview = { _, _, _ -> showSignInPrompt = true }
    )
    if (showSignInPrompt) {
      SignInDialog(
        onDismiss = { showSignInPrompt = false },
        onAuthSuccess = {
          showSignInPrompt = false
          onAuthSuccess()
        }
      )
    }
    return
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
            activeTab = GuestTab.CATEGORIES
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
        NavigationDrawerItem(
          label = { Text("Sign In / Admin Access") },
          selected = false,
          icon = { Icon(Icons.Filled.Lock, contentDescription = null) },
          onClick = {
            scope.launch { drawerState.close() }
            activeTab = GuestTab.PROFILE
          }
        )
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
              selectedCategory = cat.displayName
              activeTab = GuestTab.CATEGORIES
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
            onProfileClick = { activeTab = GuestTab.PROFILE }
          )
        },
        bottomBar = {
          if (!isWide) {
            NavigationBar {
              GuestTab.entries.forEach { tab ->
                val selected = activeTab == tab
                NavigationBarItem(
                  selected = selected,
                  onClick = { activeTab = tab },
                  icon = {
                    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
                    if (tab == GuestTab.CART && cartTotals.totalCount > 0) {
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
              GuestTab.entries.forEach { tab ->
                val selected = activeTab == tab
                NavigationRailItem(
                  selected = selected,
                  onClick = { activeTab = tab },
                  icon = {
                    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
                    if (tab == GuestTab.CART && cartTotals.totalCount > 0) {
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
              GuestTab.HOME -> {
                HomeScreen(
                  products = products,
                  wishlistIds = wishlistIds,
                  storeConfig = storeConfig,
                  searchQuery = searchQuery,
                  isOnline = true,
                  onSearchQueryChange = { searchQuery = it },
                  onShopNowClick = { activeTab = GuestTab.CATEGORIES },
                  onCategoryClick = { cat ->
                    selectedCategory = cat
                    activeTab = GuestTab.CATEGORIES
                  },
                  onViewAllCategories = {
                    selectedCategory = null
                    activeTab = GuestTab.CATEGORIES
                  },
                  onProductClick = { selectedProduct = it },
                  onAddToCart = { addGuestCartItem(it, it.weights.firstOrNull() ?: "100g") },
                  onToggleWishlist = { toggleGuestWishlist(it) },
                  onSupportClick = { showSupportDialog = true }
                )
              }

              GuestTab.CATEGORIES -> {
                BackHandler { activeTab = GuestTab.HOME }
                CategoriesAndSearchScreen(
                  products = products,
                  wishlistIds = wishlistIds,
                  selectedCategory = selectedCategory,
                  searchQuery = searchQuery,
                  onSearchQueryChange = { searchQuery = it },
                  onSelectCategory = { selectedCategory = it },
                  onProductClick = { selectedProduct = it },
                  onAddToCart = { addGuestCartItem(it, it.weights.firstOrNull() ?: "100g") },
                  onToggleWishlist = { toggleGuestWishlist(it) }
                )
              }

              GuestTab.WISHLIST -> {
                BackHandler { activeTab = GuestTab.HOME }
                WishlistScreen(
                  wishlistItems = wishlistItems,
                  products = products,
                  onProductClick = { selectedProduct = it },
                  onMoveToCart = { addGuestCartItem(it, it.weights.firstOrNull() ?: "100g") },
                  onRemoveWishlist = { toggleGuestWishlist(it) },
                  onExploreSpices = { activeTab = GuestTab.CATEGORIES }
                )
              }

              GuestTab.CART -> {
                BackHandler { activeTab = GuestTab.HOME }
                CartScreen(
                  cartTotals = cartTotals,
                  isOnline = true,
                  onExploreSpices = { activeTab = GuestTab.CATEGORIES },
                  onIncreaseQty = { item ->
                    val idx = cartItems.indexOfFirst { it.id == item.id }
                    if (idx >= 0) cartItems[idx] = item.copy(quantity = (item.quantity + 1L).coerceAtMost(50L))
                  },
                  onDecreaseQty = { item ->
                    val idx = cartItems.indexOfFirst { it.id == item.id }
                    if (idx >= 0) {
                      if (item.quantity <= 1L) cartItems.removeAt(idx)
                      else cartItems[idx] = item.copy(quantity = item.quantity - 1L)
                    }
                  },
                  onRemoveItem = { item -> cartItems.removeAll { it.id == item.id } },
                  onCheckoutClick = { showSignInPrompt = true }
                )
              }

              GuestTab.PROFILE -> {
                BackHandler { activeTab = GuestTab.HOME }
                AuthProfilePanel(onAuthSuccess = onAuthSuccess)
              }
            }
          }
        }
      }
    }
  }

  if (showSignInPrompt) {
    SignInDialog(
      onDismiss = { showSignInPrompt = false },
      onAuthSuccess = {
        showSignInPrompt = false
        onAuthSuccess()
      }
    )
  }

  if (showNotificationsDialog) {
    AlertDialog(
      onDismissRequest = { showNotificationsDialog = false },
      title = { Text("Masala Store Updates") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("• ${storeConfig.bannerMessage}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
          Text("• Sign in from Profile to track live owner deliveries.", style = MaterialTheme.typography.bodySmall)
        }
      },
      confirmButton = { TextButton(onClick = { showNotificationsDialog = false }) { Text("Close") } }
    )
  }

  if (showSupportDialog) {
    AlertDialog(
      onDismissRequest = { showSupportDialog = false },
      title = { Text("Customer Support") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("Phone: ${storeConfig.supportPhone}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          Text("Email: ${storeConfig.supportEmail}", style = MaterialTheme.typography.bodySmall)
        }
      },
      confirmButton = { TextButton(onClick = { showSupportDialog = false }) { Text("Close") } }
    )
  }
}

@Composable
fun AuthProfilePanel(
  onAuthSuccess: () -> Unit
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember { CredentialManager.create(context) }
  var isLoading by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  Column(
    modifier = Modifier
      .widthIn(max = 560.dp)
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(20.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = MaterialTheme.shapes.large,
      elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
      Box(modifier = Modifier.height(180.dp)) {
        Image(
          painter = painterResource(id = R.drawable.img_hero_spices),
          contentDescription = "Authentic Indian Spices",
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Crop
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
              )
            )
        )
        Column(
          modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(16.dp)
        ) {
          Surface(color = SaffronOrange, shape = RoundedCornerShape(8.dp)) {
            Text(
              text = "MASALA STORE ACCOUNT",
              style = MaterialTheme.typography.labelSmall,
              color = Color.White,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
          }
          Spacer(Modifier.height(6.dp))
          Text(
            text = "Sign in to Save Orders, Addresses & Wishlist",
            style = MaterialTheme.typography.titleLarge,
            color = Color.White
          )
        }
      }
    }

    Card(
      modifier = Modifier.fillMaxWidth(),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      shape = MaterialTheme.shapes.large
    ) {
      Column(
        modifier = Modifier.padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        Text(
          text = "Customer & Admin Login",
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.primary,
          textAlign = TextAlign.Center
        )
        Text(
          text = "Sign in with Google to place orders, track owner-direct delivery, save delivery addresses, and access the Admin Panel.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center
        )

        if (!errorMessage.isNullOrBlank()) {
          Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = errorMessage ?: "",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.padding(12.dp)
            )
          }
        }

        Button(
          onClick = {
            errorMessage = null
            isLoading = true
            onGoogleSignInClicked(
              context = context,
              credentialManager = credentialManager,
              onAuthSuccess = {
                isLoading = false
                onAuthSuccess()
              },
              onAuthError = { msg ->
                isLoading = false
                errorMessage = msg
              },
              scope = scope,
              onAuthCancelled = {
                isLoading = false
                errorMessage = "Sign-in was cancelled. Tap below to try again."
              }
            )
          },
          enabled = !isLoading,
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("google_sign_in_button"),
          shape = MaterialTheme.shapes.medium,
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
          if (isLoading) {
            CircularProgressIndicator(
              modifier = Modifier.size(22.dp),
              color = Color.White,
              strokeWidth = 2.dp
            )
          } else {
            Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(8.dp))
            Text("Sign in with Google", style = MaterialTheme.typography.labelLarge)
          }
        }
      }
    }
  }
}

@Composable
private fun SignInDialog(
  onDismiss: () -> Unit,
  onAuthSuccess: () -> Unit
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember { CredentialManager.create(context) }
  var isLoading by remember { mutableStateOf(false) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Sign In to Complete Checkout") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Sign in with Google to save your delivery address, place orders, and track delivery status.")
        if (!errorMsg.isNullOrBlank()) {
          Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          errorMsg = null
          isLoading = true
          onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { isLoading = false; onAuthSuccess() },
            onAuthError = { msg -> isLoading = false; errorMsg = msg },
            scope = scope,
            onAuthCancelled = { isLoading = false; errorMsg = "Sign-in cancelled." }
          )
        },
        enabled = !isLoading
      ) {
        if (isLoading) CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
        else Text("Sign in with Google")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Continue Browsing") }
    }
  )
}
