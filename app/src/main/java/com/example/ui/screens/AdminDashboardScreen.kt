package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.DefaultSpiceCatalog
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentStatus
import com.example.data.model.Product
import com.example.data.model.SectionTag
import com.example.data.model.SpiceCategory
import com.example.data.model.StoreConfig
import com.example.data.model.UserProfile
import com.example.ui.components.SpiceProductImage
import com.example.ui.components.formatRupees
import java.io.ByteArrayOutputStream
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
  isAdmin: Boolean,
  products: List<Product>,
  orders: List<Order>,
  customers: List<UserProfile>,
  storeConfig: StoreConfig,
  onSeedCatalog: () -> Unit,
  onSaveProduct: (Product) -> Unit,
  onDeleteProduct: (String) -> Unit,
  onUpdateOrderStatus: (String, OrderStatus, PaymentStatus?) -> Unit,
  onUpdateStoreConfig: (Double, Double, String, String, String) -> Unit,
  onBack: () -> Unit
) {
  BackHandler(onBack = onBack)

  if (!isAdmin) {
    Scaffold(
      topBar = {
        TopAppBar(
          title = { Text("Restricted") },
          navigationIcon = {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
          }
        )
      }
    ) { innerPadding ->
      Box(modifier = Modifier.fillMaxSize().padding(innerPadding).padding(24.dp), contentAlignment = Alignment.Center) {
        Text("Only authorized Masala Store administrators can access the Admin Dashboard.", style = MaterialTheme.typography.titleMedium)
      }
    }
    return
  }

  var selectedTab by remember { mutableIntStateOf(0) }
  var editingProduct by remember { mutableStateOf<Product?>(null) }
  var showProductDialog by remember { mutableStateOf(false) }

  val tabs = listOf("Overview", "Products", "Orders", "Customers")

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Admin Dashboard", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
      )
    },
    floatingActionButton = {
      if (selectedTab == 1) {
        FloatingActionButton(
          onClick = {
            editingProduct = Product(
              name = "",
              category = SpiceCategory.HALDI_POWDER.displayName,
              description = "",
              price = 120.0,
              discountPrice = 99.0,
              weights = DefaultSpiceCatalog.standardWeights,
              stock = 50,
              imageUrl = "preset:haldi",
              sectionTag = SectionTag.STANDARD.key,
              active = true
            )
            showProductDialog = true
          },
          containerColor = MaterialTheme.colorScheme.secondary,
          contentColor = Color.White,
          modifier = Modifier.testTag("admin_add_product_fab")
        ) {
          Icon(Icons.Filled.Add, contentDescription = "Add new spice")
        }
      }
    }
  ) { innerPadding ->
    Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
      TabRow(selectedTabIndex = selectedTab) {
        tabs.forEachIndexed { idx, title ->
          Tab(
            selected = selectedTab == idx,
            onClick = { selectedTab = idx },
            text = { Text(title, maxLines = 1) }
          )
        }
      }

      when (selectedTab) {
        0 -> AdminOverviewTab(
          products = products,
          orders = orders,
          customersCount = customers.size,
          storeConfig = storeConfig,
          onSeedCatalog = onSeedCatalog,
          onUpdateStoreConfig = onUpdateStoreConfig
        )
        1 -> AdminProductsTab(
          products = products,
          onEdit = { editingProduct = it; showProductDialog = true },
          onDelete = onDeleteProduct
        )
        2 -> AdminOrdersTab(
          orders = orders,
          onUpdateOrderStatus = onUpdateOrderStatus
        )
        3 -> AdminCustomersTab(customers = customers)
      }
    }
  }

  if (showProductDialog && editingProduct != null) {
    AdminProductEditorDialog(
      initial = editingProduct!!,
      onDismiss = { showProductDialog = false },
      onSave = { saved ->
        onSaveProduct(saved)
        showProductDialog = false
      }
    )
  }
}

@Composable
private fun AdminOverviewTab(
  products: List<Product>,
  orders: List<Order>,
  customersCount: Int,
  storeConfig: StoreConfig,
  onSeedCatalog: () -> Unit,
  onUpdateStoreConfig: (Double, Double, String, String, String) -> Unit
) {
  val totalSales = orders.filter {
    it.orderStatus != OrderStatus.REJECTED.code && it.orderStatus != OrderStatus.CANCELLED.code
  }.sumOf { it.totalAmount }

  val startOfToday = remember {
    Calendar.getInstance().apply {
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }.timeInMillis
  }
  val dailyOrders = orders.count { (it.createdAt?.toDate()?.time ?: 0L) >= startOfToday }
  val pendingOrders = orders.count { it.orderStatus == OrderStatus.PLACED.code || it.orderStatus == OrderStatus.PROCESSING.code }

  var deliveryChargeInput by remember(storeConfig) { mutableStateOf(storeConfig.deliveryCharge.toInt().toString()) }
  var thresholdInput by remember(storeConfig) { mutableStateOf(storeConfig.freeDeliveryThreshold.toInt().toString()) }
  var phoneInput by remember(storeConfig) { mutableStateOf(storeConfig.supportPhone) }
  var emailInput by remember(storeConfig) { mutableStateOf(storeConfig.supportEmail) }
  var bannerInput by remember(storeConfig) { mutableStateOf(storeConfig.bannerMessage) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        MetricCard("Total Sales", formatRupees(totalSales), Modifier.weight(1f))
        MetricCard("Daily Orders", "$dailyOrders", Modifier.weight(1f))
      }
    }
    item {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        MetricCard("Active Orders", "$pendingOrders", Modifier.weight(1f))
        MetricCard("Products / Users", "${products.size} / $customersCount", Modifier.weight(1f))
      }
    }
    item {
      OutlinedButton(
        onClick = onSeedCatalog,
        modifier = Modifier.fillMaxWidth().testTag("admin_seed_catalog_button")
      ) {
        Icon(Icons.Filled.CloudSync, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Sync Default 14-Spice Catalog to Firestore")
      }
    }
    item {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Manage Delivery Charges & Store Support", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = deliveryChargeInput,
              onValueChange = { deliveryChargeInput = it },
              label = { Text("Delivery Fee (₹)") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
              value = thresholdInput,
              onValueChange = { thresholdInput = it },
              label = { Text("Free Above (₹)") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.weight(1f)
            )
          }
          OutlinedTextField(value = phoneInput, onValueChange = { phoneInput = it }, label = { Text("Support Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = emailInput, onValueChange = { emailInput = it }, label = { Text("Support Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = bannerInput, onValueChange = { bannerInput = it }, label = { Text("Home Banner Text") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          Button(
            onClick = {
              onUpdateStoreConfig(
                deliveryChargeInput.toDoubleOrNull() ?: 40.0,
                thresholdInput.toDoubleOrNull() ?: 499.0,
                phoneInput,
                emailInput,
                bannerInput
              )
            },
            modifier = Modifier.fillMaxWidth().testTag("admin_save_config_button")
          ) {
            Text("Save Delivery & Support Settings")
          }
        }
      }
    }
  }
}

@Composable
private fun MetricCard(title: String, value: String, modifier: Modifier = Modifier) {
  Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
    }
  }
}

@Composable
private fun AdminProductsTab(
  products: List<Product>,
  onEdit: (Product) -> Unit,
  onDelete: (String) -> Unit
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    items(products, key = { it.id }) { p ->
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          SpiceProductImage(p.imageUrl, p.category, p.name, Modifier.size(60.dp).clip(MaterialTheme.shapes.small))
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(p.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text("${p.category} • Stock: ${p.stock}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("MRP ${formatRupees(p.price)} • Sale ${formatRupees(p.effectiveBasePrice)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
          }
          IconButton(onClick = { onEdit(p) }) { Icon(Icons.Filled.Edit, contentDescription = "Edit product") }
          IconButton(onClick = { onDelete(p.id) }) { Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete product", tint = MaterialTheme.colorScheme.error) }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminOrdersTab(
  orders: List<Order>,
  onUpdateOrderStatus: (String, OrderStatus, PaymentStatus?) -> Unit
) {
  if (orders.isEmpty()) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
      Text("No customer orders yet.", style = MaterialTheme.typography.bodyLarge)
    }
    return
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    items(orders, key = { it.id }) { order ->
      val currentStatus = OrderStatus.fromCode(order.orderStatus)
      val payStatus = PaymentStatus.fromCode(order.paymentStatus)
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("#${order.id.take(8).uppercase()} • ${order.customerName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(formatRupees(order.totalAmount), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
          }
          Text("Phone: ${order.customerPhone} • ${order.city}, ${order.pinCode}", style = MaterialTheme.typography.bodySmall)
          Text("${order.addressLine}, ${order.state}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Text("Status: ${currentStatus.label} • Payment: ${payStatus.label}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)

          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (currentStatus == OrderStatus.PLACED) {
              Button(
                onClick = { onUpdateOrderStatus(order.id, OrderStatus.PROCESSING, null) },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
              ) { Text("Accept", style = MaterialTheme.typography.labelSmall) }
              OutlinedButton(
                onClick = { onUpdateOrderStatus(order.id, OrderStatus.REJECTED, null) },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
              ) { Text("Reject", style = MaterialTheme.typography.labelSmall) }
            }
            listOf(OrderStatus.PROCESSING, OrderStatus.PACKED, OrderStatus.OUT_FOR_DELIVERY, OrderStatus.DELIVERED).forEach { next ->
              FilterChip(
                selected = currentStatus == next,
                onClick = {
                  val paidUpdate = if (next == OrderStatus.DELIVERED && order.paymentMethod == "COD") {
                    PaymentStatus.VERIFIED_PAID
                  } else null
                  onUpdateOrderStatus(order.id, next, paidUpdate)
                },
                label = { Text(next.label, style = MaterialTheme.typography.labelSmall) }
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AdminCustomersTab(customers: List<UserProfile>) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    items(customers, key = { it.id.ifBlank { it.userId } }) { user ->
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(user.name.ifBlank { "Customer" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(user.email, style = MaterialTheme.typography.bodySmall)
            if (user.phone.isNotBlank()) {
              Text("Phone: ${user.phone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
          Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(6.dp)) {
            Text(user.role.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminProductEditorDialog(
  initial: Product,
  onDismiss: () -> Unit,
  onSave: (Product) -> Unit
) {
  val context = LocalContext.current
  var name by remember { mutableStateOf(initial.name) }
  var category by remember { mutableStateOf(initial.category) }
  var description by remember { mutableStateOf(initial.description) }
  var priceStr by remember { mutableStateOf(initial.price.toInt().toString()) }
  var discountStr by remember { mutableStateOf(initial.discountPrice.toInt().toString()) }
  var stockStr by remember { mutableStateOf(initial.stock.toString()) }
  var imageUrl by remember { mutableStateOf(initial.imageUrl) }
  var sectionTag by remember { mutableStateOf(initial.sectionTag) }
  var active by remember { mutableStateOf(initial.active) }

  // Google Play compliant Photo Picker (zero storage permission)
  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) {
      try {
        context.contentResolver.openInputStream(uri)?.use { stream ->
          val original = BitmapFactory.decodeStream(stream)
          if (original != null) {
            val scaled = Bitmap.createScaledBitmap(original, 280, 280, true)
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 70, baos)
            val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
            imageUrl = "data:image/jpeg;base64,$b64"
          }
        }
      } catch (_: Exception) {
      }
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (initial.id.isBlank()) "Add New Spice" else "Edit Spice") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Spice Name *") }, singleLine = true)
        Text("Category", style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          SpiceCategory.entries.forEach { cat ->
            FilterChip(
              selected = category == cat.displayName,
              onClick = { category = cat.displayName },
              label = { Text(cat.displayName, style = MaterialTheme.typography.labelSmall) }
            )
          }
        }
        OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, maxLines = 3)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = priceStr, onValueChange = { priceStr = it }, label = { Text("MRP (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
          OutlinedTextField(value = discountStr, onValueChange = { discountStr = it }, label = { Text("Offer (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
          OutlinedTextField(value = stockStr, onValueChange = { stockStr = it }, label = { Text("Stock") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
        }
        OutlinedTextField(value = imageUrl, onValueChange = { imageUrl = it }, label = { Text("Image URL or Preset") }, singleLine = true)
        OutlinedButton(
          onClick = {
            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
          },
          modifier = Modifier.fillMaxWidth()
        ) {
          Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text("Pick Product Image from Gallery")
        }
        Text("Homepage Section", style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          SectionTag.entries.forEach { tag ->
            FilterChip(
              selected = sectionTag == tag.key,
              onClick = { sectionTag = tag.key },
              label = { Text(tag.title, style = MaterialTheme.typography.labelSmall) }
            )
          }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text("Active in Storefront", style = MaterialTheme.typography.bodyMedium)
          Switch(checked = active, onCheckedChange = { active = it })
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val p = priceStr.toDoubleOrNull()?.coerceAtLeast(1.0) ?: 100.0
          val d = discountStr.toDoubleOrNull()?.coerceIn(0.0, p) ?: p
          val s = stockStr.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
          onSave(
            initial.copy(
              name = name.trim(),
              category = category,
              description = description.trim(),
              price = p,
              discountPrice = d,
              stock = s,
              imageUrl = imageUrl.trim(),
              sectionTag = sectionTag,
              active = active
            )
          )
        },
        enabled = name.trim().length >= 2
      ) { Text("Save Spice") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
  )
}
