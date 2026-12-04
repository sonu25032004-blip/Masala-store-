package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DeliveryAddress
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.Product
import com.example.data.model.StoreConfig
import com.example.data.model.UserProfile
import com.example.data.model.WishlistItem
import com.example.ui.components.SpiceProductImage
import com.example.ui.components.formatRupees

@Composable
fun WishlistScreen(
  wishlistItems: List<WishlistItem>,
  products: List<Product>,
  onProductClick: (Product) -> Unit,
  onMoveToCart: (Product) -> Unit,
  onRemoveWishlist: (Product) -> Unit,
  onExploreSpices: () -> Unit,
  modifier: Modifier = Modifier
) {
  if (wishlistItems.isEmpty()) {
    Column(
      modifier = modifier.fillMaxSize().padding(24.dp),
      verticalArrangement = Arrangement.Center,
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Icon(Icons.Filled.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(64.dp))
      Spacer(Modifier.height(12.dp))
      Text("Your Wishlist is Empty", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
      Spacer(Modifier.height(6.dp))
      Text("Tap the heart on any spice to save it here for quick reordering.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Spacer(Modifier.height(16.dp))
      Button(onClick = onExploreSpices) { Text("Browse Spices") }
    }
    return
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item {
      Text("My Saved Spices (${wishlistItems.size})", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    }
    items(wishlistItems, key = { it.id }) { wish ->
      val matchedProduct = products.firstOrNull { it.id == wish.productId } ?: Product(
        id = wish.productId,
        name = wish.productName,
        category = wish.category,
        price = wish.price,
        discountPrice = wish.discountPrice,
        imageUrl = wish.imageUrl,
        stock = 20
      )
      Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.clickable { onProductClick(matchedProduct) }
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          SpiceProductImage(
            imageUrl = wish.imageUrl,
            category = wish.category,
            productName = wish.productName,
            modifier = Modifier.size(72.dp).clip(MaterialTheme.shapes.small)
          )
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(wish.productName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(wish.category, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(formatRupees(wish.discountPrice.takeIf { it > 0 } ?: wish.price), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
          }
          Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            IconButton(onClick = { onRemoveWishlist(matchedProduct) }, modifier = Modifier.size(34.dp)) {
              Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove from wishlist", tint = MaterialTheme.colorScheme.error)
            }
            Button(
              onClick = { onMoveToCart(matchedProduct) },
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
              Icon(Icons.Filled.ShoppingCart, contentDescription = null, modifier = Modifier.size(15.dp))
              Spacer(Modifier.width(4.dp))
              Text("Add", style = MaterialTheme.typography.labelMedium)
            }
          }
        }
      }
    }
  }
}

@Composable
fun ProfileScreen(
  userProfile: UserProfile?,
  userEmail: String,
  isAdmin: Boolean,
  ordersCount: Int,
  wishlistCount: Int,
  addressesCount: Int,
  storeConfig: StoreConfig,
  onEditProfile: (String, String) -> Unit,
  onOpenOrders: () -> Unit,
  onOpenWishlist: () -> Unit,
  onOpenAddresses: () -> Unit,
  onOpenAdminPanel: () -> Unit,
  onLogout: () -> Unit,
  modifier: Modifier = Modifier
) {
  var showEditDialog by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
        shape = MaterialTheme.shapes.large
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(18.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          Box(
            modifier = Modifier
              .size(60.dp)
              .clip(CircleShape)
              .background(Color.White.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = (userProfile?.name?.firstOrNull() ?: userEmail.firstOrNull() ?: 'M').uppercase(),
              style = MaterialTheme.typography.headlineMedium,
              color = Color.White,
              fontWeight = FontWeight.Bold
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = userProfile?.name?.ifBlank { "Masala Store Customer" } ?: "Masala Store Customer",
              style = MaterialTheme.typography.titleLarge,
              color = Color.White,
              fontWeight = FontWeight.Bold
            )
            Text(userEmail, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
            if (!userProfile?.phone.isNullOrBlank()) {
              Text(userProfile?.phone ?: "", style = MaterialTheme.typography.bodySmall, color = Color(0xFFFDE68A))
            }
            if (isAdmin) {
              Spacer(Modifier.height(4.dp))
              Surface(color = MaterialTheme.colorScheme.secondary, shape = RoundedCornerShape(6.dp)) {
                Text(
                  text = "STORE ADMIN",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
              }
            }
          }
          IconButton(
            onClick = { showEditDialog = true },
            modifier = Modifier.testTag("edit_profile_button")
          ) {
            Icon(Icons.Filled.Edit, contentDescription = "Edit profile", tint = Color.White)
          }
        }
      }
    }

    item {
      ProfileMenuCard(
        icon = Icons.Filled.ReceiptLong,
        title = "My Orders",
        subtitle = "$ordersCount orders • Owner-direct doorstep delivery",
        onClick = onOpenOrders,
        testTag = "profile_my_orders"
      )
    }
    item {
      ProfileMenuCard(
        icon = Icons.Filled.Favorite,
        title = "My Wishlist",
        subtitle = "$wishlistCount saved spices",
        onClick = onOpenWishlist,
        testTag = "profile_my_wishlist"
      )
    }
    item {
      ProfileMenuCard(
        icon = Icons.Filled.LocationOn,
        title = "My Addresses",
        subtitle = "$addressesCount saved delivery locations",
        onClick = onOpenAddresses,
        testTag = "profile_my_addresses"
      )
    }
    if (isAdmin) {
      item {
        ProfileMenuCard(
          icon = Icons.Filled.AdminPanelSettings,
          title = "Admin Dashboard",
          subtitle = "Manage spice catalog, stock, pricing, orders & delivery",
          onClick = onOpenAdminPanel,
          highlighted = true,
          testTag = "open_admin_dashboard_button"
        )
      }
    }
    item {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Icon(Icons.Filled.SupportAgent, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Column {
            Text("Store Support", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text("${storeConfig.supportPhone} • ${storeConfig.supportEmail}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
      }
    }
    item {
      Spacer(Modifier.height(6.dp))
      OutlinedButton(
        onClick = onLogout,
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("logout_button"),
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
      ) {
        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Logout")
      }
    }
  }

  if (showEditDialog) {
    var nameInput by remember { mutableStateOf(userProfile?.name ?: "") }
    var phoneInput by remember { mutableStateOf(userProfile?.phone ?: "") }
    AlertDialog(
      onDismissRequest = { showEditDialog = false },
      title = { Text("Edit Profile") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(value = nameInput, onValueChange = { nameInput = it }, label = { Text("Full Name") }, singleLine = true)
          OutlinedTextField(value = phoneInput, onValueChange = { phoneInput = it }, label = { Text("Mobile Number") }, singleLine = true)
        }
      },
      confirmButton = {
        Button(onClick = {
          onEditProfile(nameInput, phoneInput)
          showEditDialog = false
        }) { Text("Save") }
      },
      dismissButton = {
        TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
      }
    )
  }
}

@Composable
private fun ProfileMenuCard(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  highlighted: Boolean = false,
  testTag: String
) {
  Card(
    modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).testTag(testTag),
    colors = CardDefaults.cardColors(
      containerColor = if (highlighted) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface
    ),
    shape = MaterialTheme.shapes.medium
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Icon(icon, contentDescription = null, tint = if (highlighted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary)
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdersScreen(
  orders: List<Order>,
  onCancelOrder: (String) -> Unit,
  onBack: () -> Unit
) {
  BackHandler(onBack = onBack)
  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("My Orders") },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
      )
    }
  ) { innerPadding ->
    if (orders.isEmpty()) {
      Box(modifier = Modifier.fillMaxSize().padding(innerPadding).padding(24.dp), contentAlignment = Alignment.Center) {
        Text("No orders placed yet. Your spice orders and owner delivery updates will appear here.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        items(orders, key = { it.id }) { order ->
          val status = OrderStatus.fromCode(order.orderStatus)
          val payStatus = PaymentStatus.fromCode(order.paymentStatus)
          val payMethod = PaymentMethod.fromCode(order.paymentMethod)
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.medium
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Order #${order.id.take(8).uppercase()}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Surface(
                  color = when (status) {
                    OrderStatus.DELIVERED -> MaterialTheme.colorScheme.primaryContainer
                    OrderStatus.REJECTED, OrderStatus.CANCELLED -> MaterialTheme.colorScheme.errorContainer
                    else -> MaterialTheme.colorScheme.secondaryContainer
                  },
                  shape = RoundedCornerShape(8.dp)
                ) {
                  Text(
                    text = status.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                  )
                }
              }

              // Owner Personal Delivery Timeline
              if (status != OrderStatus.REJECTED && status != OrderStatus.CANCELLED) {
                val steps = listOf(
                  OrderStatus.PLACED,
                  OrderStatus.PROCESSING,
                  OrderStatus.PACKED,
                  OrderStatus.OUT_FOR_DELIVERY,
                  OrderStatus.DELIVERED
                )
                val currentIdx = steps.indexOf(status).coerceAtLeast(0)
                Row(
                  modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  steps.forEachIndexed { idx, step ->
                    val reached = idx <= currentIdx
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                      Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = step.label,
                        tint = if (reached) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(16.dp)
                      )
                      Text(
                        text = when (step) {
                          OrderStatus.PLACED -> "Placed"
                          OrderStatus.PROCESSING -> "Process"
                          OrderStatus.PACKED -> "Packed"
                          OrderStatus.OUT_FOR_DELIVERY -> "On Way"
                          OrderStatus.DELIVERED -> "Done"
                          else -> step.label
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (reached) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                      )
                    }
                  }
                }
              }

              HorizontalDivider()
              order.parsedItems().forEach { item ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text("${item.productName} (${item.weight}) × ${item.quantity}", style = MaterialTheme.typography.bodySmall)
                  Text(formatRupees(item.unitPrice * item.quantity), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                }
              }
              Text("Deliver to: ${order.addressLine}, ${order.city}, ${order.state} - ${order.pinCode}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${payMethod.label} • ${payStatus.label}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                Text("Total: ${formatRupees(order.totalAmount)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
              }

              if (status == OrderStatus.PLACED) {
                OutlinedButton(
                  onClick = { onCancelOrder(order.id) },
                  modifier = Modifier.align(Alignment.End),
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                  Text("Cancel Order")
                }
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddressesScreen(
  addresses: List<DeliveryAddress>,
  onSaveAddress: (
    id: String?,
    fullName: String,
    phone: String,
    addressLine: String,
    city: String,
    state: String,
    pinCode: String,
    label: String,
    isDefault: Boolean
  ) -> Unit,
  onDeleteAddress: (String) -> Unit,
  onBack: () -> Unit
) {
  BackHandler(onBack = onBack)
  var editingAddress by remember { mutableStateOf<DeliveryAddress?>(null) }
  var showDialog by remember { mutableStateOf(false) }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("My Delivery Addresses") },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
      )
    },
    floatingActionButton = {
      FloatingActionButton(
        onClick = {
          editingAddress = null
          showDialog = true
        },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = Color.White,
        modifier = Modifier.testTag("add_address_fab")
      ) {
        Icon(Icons.Filled.Add, contentDescription = "Add address")
      }
    }
  ) { innerPadding ->
    if (addresses.isEmpty()) {
      Box(modifier = Modifier.fillMaxSize().padding(innerPadding).padding(24.dp), contentAlignment = Alignment.Center) {
        Text("No saved addresses yet. Tap + to add a home or office delivery address.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        items(addresses, key = { it.id }) { addr ->
          Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalAlignment = Alignment.Top,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                  Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(6.dp)) {
                    Text(addr.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                  }
                  if (addr.defaultAddress) {
                    Text("Default", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                  }
                }
                Text("${addr.fullName} • ${addr.phone}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("${addr.addressLine}, ${addr.city}, ${addr.state} - ${addr.pinCode}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              Row {
                IconButton(onClick = { editingAddress = addr; showDialog = true }) {
                  Icon(Icons.Filled.Edit, contentDescription = "Edit address")
                }
                IconButton(onClick = { onDeleteAddress(addr.id) }) {
                  Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete address", tint = MaterialTheme.colorScheme.error)
                }
              }
            }
          }
        }
      }
    }
  }

  if (showDialog) {
    var fullName by remember { mutableStateOf(editingAddress?.fullName ?: "") }
    var phone by remember { mutableStateOf(editingAddress?.phone ?: "") }
    var street by remember { mutableStateOf(editingAddress?.addressLine ?: "") }
    var city by remember { mutableStateOf(editingAddress?.city ?: "") }
    var state by remember { mutableStateOf(editingAddress?.state ?: "") }
    var pinCode by remember { mutableStateOf(editingAddress?.pinCode ?: "") }
    var label by remember { mutableStateOf(editingAddress?.label ?: "Home") }
    var isDefault by remember { mutableStateOf(editingAddress?.defaultAddress ?: true) }

    AlertDialog(
      onDismissRequest = { showDialog = false },
      title = { Text(if (editingAddress == null) "Add Delivery Address" else "Edit Address") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label (Home / Work)") }, singleLine = true)
          OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Recipient Name") }, singleLine = true)
          OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, singleLine = true)
          OutlinedTextField(value = street, onValueChange = { street = it }, label = { Text("Street / Landmark") }, maxLines = 2)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = state, onValueChange = { state = it }, label = { Text("State") }, singleLine = true, modifier = Modifier.weight(1f))
          }
          OutlinedTextField(value = pinCode, onValueChange = { pinCode = it.take(6) }, label = { Text("PIN Code") }, singleLine = true)
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Set as default", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = isDefault, onCheckedChange = { isDefault = it })
          }
        }
      },
      confirmButton = {
        Button(onClick = {
          onSaveAddress(editingAddress?.id, fullName, phone, street, city, state, pinCode, label, isDefault)
          showDialog = false
        }) { Text("Save") }
      },
      dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } }
    )
  }
}
