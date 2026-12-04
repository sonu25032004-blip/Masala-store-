package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CartItem
import com.example.data.model.DeliveryAddress
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.UserProfile
import com.example.ui.components.SpiceProductImage
import com.example.ui.components.formatRupees
import com.example.ui.viewmodel.CartTotals
import com.example.ui.viewmodel.OrderPlacementFeedback

@Composable
fun CartScreen(
  cartTotals: CartTotals,
  isOnline: Boolean,
  onExploreSpices: () -> Unit,
  onIncreaseQty: (CartItem) -> Unit,
  onDecreaseQty: (CartItem) -> Unit,
  onRemoveItem: (CartItem) -> Unit,
  onCheckoutClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  if (cartTotals.items.isEmpty()) {
    Column(
      modifier = modifier
        .fillMaxSize()
        .padding(24.dp),
      verticalArrangement = Arrangement.Center,
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_empty_cart),
        contentDescription = "Empty spice basket",
        modifier = Modifier
          .size(210.dp)
          .clip(MaterialTheme.shapes.large),
        contentScale = ContentScale.Crop
      )
      Spacer(Modifier.height(18.dp))
      Text(
        text = "Your Spice Basket is Empty",
        style = MaterialTheme.typography.headlineMedium,
        textAlign = TextAlign.Center
      )
      Spacer(Modifier.height(6.dp))
      Text(
        text = "Explore freshly ground Haldi, Kashmiri Mirchi, Shahi Garam Masala, and Combo Packs.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
      )
      Spacer(Modifier.height(20.dp))
      Button(
        onClick = onExploreSpices,
        modifier = Modifier
          .height(50.dp)
          .testTag("empty_cart_explore_button"),
        shape = MaterialTheme.shapes.medium
      ) {
        Text("Explore Spices")
      }
    }
    return
  }

  Column(modifier = modifier.fillMaxSize()) {
    LazyColumn(
      modifier = Modifier.weight(1f),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      item {
        val threshold = cartTotals.freeDeliveryThreshold
        val remaining = (threshold - cartTotals.discountedSubtotal).coerceAtLeast(0.0)
        val progress = if (threshold > 0) (cartTotals.discountedSubtotal / threshold).toFloat().coerceIn(0f, 1f) else 1f
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
          shape = MaterialTheme.shapes.medium
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Filled.LocalShipping, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
              Text(
                text = if (remaining <= 0.0) "Yay! You unlocked FREE owner-direct delivery"
                else "Add ${formatRupees(remaining)} more for FREE delivery",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
              )
            }
            LinearProgressIndicator(
              progress = { progress },
              modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
              color = MaterialTheme.colorScheme.primary,
              trackColor = Color.White
            )
          }
        }
      }

      items(cartTotals.items, key = { it.id }) { item ->
        Card(
          shape = MaterialTheme.shapes.medium,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            SpiceProductImage(
              imageUrl = item.imageUrl,
              category = item.category,
              productName = item.productName,
              modifier = Modifier
                .size(76.dp)
                .clip(MaterialTheme.shapes.small)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(item.productName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Text("${item.category} • ${item.weight}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(formatRupees(item.lineTotal), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                if (item.lineMrp > item.lineTotal) {
                  Text(
                    text = formatRupees(item.lineMrp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textDecoration = TextDecoration.LineThrough
                  )
                }
              }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
              IconButton(
                onClick = { onRemoveItem(item) },
                modifier = Modifier.size(34.dp).testTag("remove_cart_${item.id}")
              ) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove item", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
              }
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  IconButton(
                    onClick = { onDecreaseQty(item) },
                    modifier = Modifier.size(34.dp).testTag("dec_qty_${item.id}")
                  ) {
                    Icon(Icons.Filled.Remove, contentDescription = "Decrease quantity", modifier = Modifier.size(16.dp))
                  }
                  Text(
                    text = "${item.quantity}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp)
                  )
                  IconButton(
                    onClick = { onIncreaseQty(item) },
                    modifier = Modifier.size(34.dp).testTag("inc_qty_${item.id}")
                  ) {
                    Icon(Icons.Filled.Add, contentDescription = "Increase quantity", modifier = Modifier.size(16.dp))
                  }
                }
              }
            }
          }
        }
      }

      item {
        Card(
          shape = MaterialTheme.shapes.medium,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Price Breakdown", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            SummaryRow("MRP Subtotal (${cartTotals.totalCount} items)", formatRupees(cartTotals.mrpSubtotal))
            SummaryRow("Spice Discount", "-${formatRupees(cartTotals.totalSavings)}", valueColor = MaterialTheme.colorScheme.primary)
            SummaryRow(
              "Owner Delivery Charge",
              if (cartTotals.deliveryCharge == 0.0) "FREE" else formatRupees(cartTotals.deliveryCharge),
              valueColor = if (cartTotals.deliveryCharge == 0.0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            HorizontalDivider()
            SummaryRow("Total Payable", formatRupees(cartTotals.grandTotal), bold = true)
          }
        }
      }
    }

    Surface(shadowElevation = 8.dp, color = MaterialTheme.colorScheme.surface) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column {
          Text("Grand Total", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Text(formatRupees(cartTotals.grandTotal), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
        Button(
          onClick = onCheckoutClick,
          enabled = isOnline,
          modifier = Modifier
            .height(50.dp)
            .testTag("checkout_button"),
          shape = MaterialTheme.shapes.medium,
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
        ) {
          Text(if (isOnline) "Proceed to Checkout" else "Offline — Reconnect")
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutScreen(
  items: List<CartItem>,
  subtotal: Double,
  discountAmount: Double,
  deliveryCharge: Double,
  totalAmount: Double,
  userProfile: UserProfile?,
  savedAddresses: List<DeliveryAddress>,
  isSubmitting: Boolean,
  onBack: () -> Unit,
  onPlaceOrder: (
    customerName: String,
    phone: String,
    addressLine: String,
    city: String,
    state: String,
    pinCode: String,
    deliveryNote: String,
    paymentMethod: PaymentMethod
  ) -> Unit
) {
  BackHandler(onBack = onBack)

  val defaultAddr = savedAddresses.firstOrNull { it.defaultAddress } ?: savedAddresses.firstOrNull()
  var fullName by remember(defaultAddr, userProfile) {
    mutableStateOf(defaultAddr?.fullName?.ifBlank { userProfile?.name ?: "" } ?: userProfile?.name ?: "")
  }
  var phone by remember(defaultAddr, userProfile) {
    mutableStateOf(defaultAddr?.phone?.ifBlank { userProfile?.phone ?: "" } ?: userProfile?.phone ?: "")
  }
  var addressLine by remember(defaultAddr) { mutableStateOf(defaultAddr?.addressLine ?: "") }
  var city by remember(defaultAddr) { mutableStateOf(defaultAddr?.city ?: "") }
  var state by remember(defaultAddr) { mutableStateOf(defaultAddr?.state ?: "") }
  var pinCode by remember(defaultAddr) { mutableStateOf(defaultAddr?.pinCode ?: "") }
  var deliveryNote by remember { mutableStateOf("") }
  var selectedPayment by remember { mutableStateOf(PaymentMethod.COD) }
  var validationError by remember { mutableStateOf<String?>(null) }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Checkout") },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
      )
    }
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      if (savedAddresses.isNotEmpty()) {
        Text("Saved Addresses", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(savedAddresses, key = { it.id }) { addr ->
            FilterChip(
              selected = addressLine == addr.addressLine && pinCode == addr.pinCode,
              onClick = {
                fullName = addr.fullName
                phone = addr.phone
                addressLine = addr.addressLine
                city = addr.city
                state = addr.state
                pinCode = addr.pinCode
              },
              label = { Text("${addr.label}: ${addr.city}") }
            )
          }
        }
      }

      Text("Delivery Details", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
      OutlinedTextField(
        value = fullName,
        onValueChange = { fullName = it },
        label = { Text("Customer Full Name *") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("checkout_name_input")
      )
      OutlinedTextField(
        value = phone,
        onValueChange = { phone = it },
        label = { Text("Mobile Number *") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("checkout_phone_input")
      )
      OutlinedTextField(
        value = addressLine,
        onValueChange = { addressLine = it },
        label = { Text("Full Delivery Address (House/Flat, Street, Landmark) *") },
        minLines = 2,
        modifier = Modifier.fillMaxWidth().testTag("checkout_address_input")
      )
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = city,
          onValueChange = { city = it },
          label = { Text("City *") },
          singleLine = true,
          modifier = Modifier.weight(1f).testTag("checkout_city_input")
        )
        OutlinedTextField(
          value = state,
          onValueChange = { state = it },
          label = { Text("State *") },
          singleLine = true,
          modifier = Modifier.weight(1f).testTag("checkout_state_input")
        )
      }
      OutlinedTextField(
        value = pinCode,
        onValueChange = { pinCode = it.take(6) },
        label = { Text("PIN Code *") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("checkout_pin_input")
      )
      OutlinedTextField(
        value = deliveryNote,
        onValueChange = { deliveryNote = it },
        label = { Text("Delivery Note for Store Owner (Optional)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
      )

      Text("Order Summary (${items.sumOf { it.quantity }} items)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          items.forEach { item ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text("${item.productName} (${item.weight}) × ${item.quantity}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
              Text(formatRupees(item.lineTotal), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            }
          }
          HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
          SummaryRow("Items Subtotal", formatRupees(subtotal))
          if (discountAmount > 0) SummaryRow("You Save", "-${formatRupees(discountAmount)}", valueColor = MaterialTheme.colorScheme.primary)
          SummaryRow("Delivery Charge", if (deliveryCharge == 0.0) "FREE" else formatRupees(deliveryCharge))
          SummaryRow("Total Amount", formatRupees(totalAmount), bold = true)
        }
      }

      Text("Payment Method", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      PaymentMethodCard(
        title = "Cash on Delivery (COD)",
        subtitle = "Pay cash or UPI directly to the shop owner upon delivery.",
        icon = Icons.Filled.Payments,
        selected = selectedPayment == PaymentMethod.COD,
        onClick = { selectedPayment = PaymentMethod.COD },
        testTag = "payment_cod_option"
      )
      PaymentMethodCard(
        title = "Online Payment — Razorpay / UPI",
        subtitle = "Server-side verified payment via Razorpay Cloud Function (UPI, Cards, NetBanking).",
        icon = Icons.Filled.QrCode2,
        selected = selectedPayment == PaymentMethod.RAZORPAY_UPI,
        onClick = { selectedPayment = PaymentMethod.RAZORPAY_UPI },
        testTag = "payment_razorpay_option"
      )

      if (!validationError.isNullOrBlank()) {
        Surface(color = MaterialTheme.colorScheme.errorContainer, shape = MaterialTheme.shapes.small) {
          Text(validationError!!, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
        }
      }

      Button(
        onClick = {
          when {
            fullName.trim().length < 2 -> validationError = "Please enter customer name (at least 2 characters)."
            phone.trim().length < 7 -> validationError = "Please enter a valid mobile number."
            addressLine.trim().length < 5 -> validationError = "Please enter full delivery address."
            city.trim().length < 2 -> validationError = "Please enter city."
            state.trim().length < 2 -> validationError = "Please enter state."
            pinCode.trim().length < 4 -> validationError = "Please enter valid PIN code."
            else -> {
              validationError = null
              onPlaceOrder(fullName, phone, addressLine, city, state, pinCode, deliveryNote, selectedPayment)
            }
          }
        },
        enabled = !isSubmitting,
        modifier = Modifier
          .fillMaxWidth()
          .height(54.dp)
          .testTag("place_order_button"),
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
      ) {
        if (isSubmitting) {
          CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
        } else {
          Text("Place Order • ${formatRupees(totalAmount)}", style = MaterialTheme.typography.titleMedium)
        }
      }
      Spacer(Modifier.height(16.dp))
    }
  }
}

@Composable
fun OrderSuccessScreen(
  feedback: OrderPlacementFeedback,
  onVerifyRazorpaySubmit: (orderId: String, rzpOrderId: String, rzpPaymentId: String, rzpSignature: String) -> Unit,
  onTrackOrders: () -> Unit,
  onContinueShopping: () -> Unit
) {
  var rzpPaymentIdInput by remember { mutableStateOf("") }
  var rzpSignatureInput by remember { mutableStateOf("") }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(24.dp),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Icon(
      imageVector = Icons.Filled.CheckCircle,
      contentDescription = "Order Placed",
      tint = MaterialTheme.colorScheme.primary,
      modifier = Modifier.size(72.dp)
    )
    Spacer(Modifier.height(14.dp))
    Text("Order Placed!", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
    Spacer(Modifier.height(6.dp))
    Text("Order ID: ${feedback.orderId}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(12.dp))

    Surface(
      color = when (feedback.paymentStatus) {
        PaymentStatus.VERIFIED_PAID -> MaterialTheme.colorScheme.primaryContainer
        PaymentStatus.PENDING_VERIFICATION -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.secondaryContainer
      },
      shape = RoundedCornerShape(10.dp)
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        Icon(Icons.Filled.Security, contentDescription = null, modifier = Modifier.size(16.dp))
        Text("Payment Status: ${feedback.paymentStatus.label}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
      }
    }

    Spacer(Modifier.height(12.dp))
    Text(
      text = feedback.message,
      style = MaterialTheme.typography.bodyMedium,
      textAlign = TextAlign.Center,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    if (feedback.razorpayReady != null) {
      Spacer(Modifier.height(16.dp))
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Verify Razorpay Signature on Server", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          Text("Razorpay Order: ${feedback.razorpayReady.razorpayOrderId}", style = MaterialTheme.typography.bodySmall)
          OutlinedTextField(
            value = rzpPaymentIdInput,
            onValueChange = { rzpPaymentIdInput = it },
            label = { Text("Razorpay Payment ID") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = rzpSignatureInput,
            onValueChange = { rzpSignatureInput = it },
            label = { Text("Razorpay Signature") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
          Button(
            onClick = {
              onVerifyRazorpaySubmit(
                feedback.orderId,
                feedback.razorpayReady.razorpayOrderId,
                rzpPaymentIdInput.trim(),
                rzpSignatureInput.trim()
              )
            },
            enabled = rzpPaymentIdInput.isNotBlank() && rzpSignatureInput.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
          ) {
            Text("Verify Payment With Server")
          }
        }
      }
    }

    Spacer(Modifier.height(22.dp))
    Button(
      onClick = onTrackOrders,
      modifier = Modifier.fillMaxWidth().height(50.dp).testTag("track_orders_button"),
      shape = MaterialTheme.shapes.medium
    ) {
      Text("Track My Order")
    }
    Spacer(Modifier.height(10.dp))
    OutlinedButton(
      onClick = onContinueShopping,
      modifier = Modifier.fillMaxWidth().height(48.dp),
      shape = MaterialTheme.shapes.medium
    ) {
      Text("Continue Shopping")
    }
  }
}

@Composable
private fun PaymentMethodCard(
  title: String,
  subtitle: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .testTag(testTag),
    colors = CardDefaults.cardColors(
      containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface
    ),
    shape = MaterialTheme.shapes.medium
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      RadioButton(selected = selected, onClick = onClick)
      Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
      Column(modifier = Modifier.weight(1f)) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
  }
}

@Composable
private fun SummaryRow(
  label: String,
  value: String,
  bold: Boolean = false,
  valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(
      text = label,
      style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
      fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
    )
    Text(
      text = value,
      style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
      fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
      color = valueColor
    )
  }
}
