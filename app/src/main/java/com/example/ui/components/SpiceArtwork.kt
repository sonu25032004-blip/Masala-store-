package com.example.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Product
import com.example.data.model.SpiceCategory
import com.example.data.model.StoreConfig
import kotlin.math.roundToInt

fun formatRupees(amount: Double): String = "₹${amount.roundToInt()}"

@Composable
fun MasalaStoreLogo(
  modifier: Modifier = Modifier,
  compact: Boolean = false,
  onLightBackground: Boolean = true
) {
  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    Image(
      painter = painterResource(id = R.drawable.img_masala_emblem),
      contentDescription = "Masala Store crest",
      modifier = Modifier
        .size(if (compact) 34.dp else 44.dp)
        .clip(RoundedCornerShape(10.dp)),
      contentScale = ContentScale.Crop
    )
    Column {
      Text(
        text = "MASALA STORE",
        style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = if (onLightBackground) MaterialTheme.colorScheme.primary else Color.White
      )
      if (!compact) {
        Text(
          text = "Pure Spices, Better Taste",
          style = MaterialTheme.typography.labelSmall,
          color = if (onLightBackground) MaterialTheme.colorScheme.secondary else Color(0xFFFDE68A)
        )
      }
    }
  }
}

@Composable
fun SpiceProductImage(
  imageUrl: String,
  category: String,
  productName: String,
  modifier: Modifier = Modifier
) {
  val decodedBitmap = remember(imageUrl) {
    if (imageUrl.startsWith("data:image/")) {
      try {
        val base64Part = imageUrl.substringAfter("base64,", "")
        if (base64Part.isNotBlank()) {
          val bytes = Base64.decode(base64Part, Base64.DEFAULT)
          BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        } else null
      } catch (_: Exception) {
        null
      }
    } else null
  }

  when {
    decodedBitmap != null -> {
      Image(
        bitmap = decodedBitmap,
        contentDescription = productName,
        modifier = modifier,
        contentScale = ContentScale.Crop
      )
    }
    imageUrl.startsWith("http://") || imageUrl.startsWith("https://") || imageUrl.startsWith("content://") -> {
      AsyncImage(
        model = imageUrl,
        contentDescription = productName,
        modifier = modifier,
        contentScale = ContentScale.Crop,
        error = painterResource(id = R.drawable.img_hero_spices)
      )
    }
    else -> {
      SpiceBowlIllustration(
        category = category,
        modifier = modifier
      )
    }
  }
}

@Composable
fun SpiceBowlIllustration(
  category: String,
  modifier: Modifier = Modifier
) {
  val cat = SpiceCategory.fromName(category)
  val primaryColor = Color(cat.accentHex)
  val bgTop = primaryColor.copy(alpha = 0.14f)
  val bgBottom = primaryColor.copy(alpha = 0.30f)

  Box(
    modifier = modifier.background(
      Brush.linearGradient(colors = listOf(bgTop, bgBottom))
    ),
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val cx = size.width / 2f
      val cy = size.height / 2f
      val radius = size.minDimension * 0.34f

      // Soft ambient halo
      drawCircle(
        color = Color.White.copy(alpha = 0.45f),
        radius = radius * 1.18f,
        center = Offset(cx, cy)
      )
      // Brass rim bowl
      drawCircle(
        color = Color(0xFFB45309),
        radius = radius,
        center = Offset(cx, cy)
      )
      drawCircle(
        color = Color(0xFFFDE68A),
        radius = radius * 0.90f,
        center = Offset(cx, cy)
      )
      // Spice mound inside bowl
      drawCircle(
        color = primaryColor,
        radius = radius * 0.78f,
        center = Offset(cx, cy)
      )
      // Spice texture highlights
      drawCircle(
        color = Color.White.copy(alpha = 0.22f),
        radius = radius * 0.28f,
        center = Offset(cx - radius * 0.22f, cy - radius * 0.22f)
      )
      drawCircle(
        color = Color.Black.copy(alpha = 0.12f),
        radius = radius * 0.10f,
        center = Offset(cx + radius * 0.26f, cy + radius * 0.18f)
      )
    }
    Surface(
      modifier = Modifier
        .align(Alignment.BottomStart)
        .padding(8.dp),
      shape = RoundedCornerShape(8.dp),
      color = Color.White.copy(alpha = 0.92f)
    ) {
      Text(
        text = cat.badgeLabel.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = primaryColor,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
      )
    }
  }
}

@Composable
fun ProductCard(
  product: Product,
  isWishlisted: Boolean,
  onProductClick: () -> Unit,
  onAddToCart: () -> Unit,
  onToggleWishlist: () -> Unit,
  modifier: Modifier = Modifier,
  cardWidth: Dp? = null
) {
  val widthModifier = if (cardWidth != null) modifier.width(cardWidth) else modifier.fillMaxWidth()
  Card(
    modifier = widthModifier
      .testTag("product_card_${product.id}")
      .clickable(onClick = onProductClick),
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
  ) {
    Column {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(136.dp)
          .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
      ) {
        SpiceProductImage(
          imageUrl = product.imageUrl,
          category = product.category,
          productName = product.name,
          modifier = Modifier.fillMaxSize()
        )
        if (product.discountPercent > 0) {
          Surface(
            modifier = Modifier
              .align(Alignment.TopStart)
              .padding(8.dp),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.secondary
          ) {
            Text(
              text = "${product.discountPercent}% OFF",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
            )
          }
        }
        IconButton(
          onClick = onToggleWishlist,
          modifier = Modifier
            .align(Alignment.TopEnd)
            .minimumInteractiveComponentSize()
            .testTag("wishlist_toggle_${product.id}")
        ) {
          Box(
            modifier = Modifier
              .size(32.dp)
              .clip(CircleShape)
              .background(Color.White.copy(alpha = 0.90f)),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = if (isWishlisted) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
              contentDescription = if (isWishlisted) "Remove from wishlist" else "Add to wishlist",
              tint = if (isWishlisted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp)
            )
          }
        }
      }

      Column(
        modifier = Modifier.padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        Text(
          text = product.category,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = product.name,
          style = MaterialTheme.typography.titleMedium,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          minLines = 2
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          Icon(
            imageVector = Icons.Filled.Star,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(14.dp)
          )
          Text(
            text = String.format("%.1f", product.rating),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = "(${product.reviewCount})",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Spacer(modifier = Modifier.weight(1f))
          Text(
            text = product.weights.firstOrNull() ?: "100g",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Column {
            Text(
              text = formatRupees(product.effectiveBasePrice),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary
            )
            if (product.discountPercent > 0) {
              Text(
                text = formatRupees(product.price),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textDecoration = TextDecoration.LineThrough
              )
            }
          }
          Surface(
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(10.dp))
              .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
              .clickable(enabled = product.stock > 0, onClick = onAddToCart)
              .testTag("add_cart_${product.id}"),
            color = if (product.stock > 0) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
              if (product.stock > 0) {
                Icon(
                  imageVector = Icons.Filled.Add,
                  contentDescription = "Add to cart",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(15.dp)
                )
                Text(
                  text = "ADD",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary
                )
              } else {
                Text(
                  text = "OUT",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.error
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun StoreTrustSection(
  config: StoreConfig,
  onSupportClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    Text(
      text = "Why Shop With MASALA STORE",
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold
    )
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      TrustPillCard(
        icon = Icons.Filled.LocalShipping,
        title = "Free Delivery",
        subtitle = "Orders ₹${config.freeDeliveryThreshold.roundToInt()}+",
        modifier = Modifier.weight(1f)
      )
      TrustPillCard(
        icon = Icons.Filled.Security,
        title = "Secure Pay",
        subtitle = "COD & Razorpay UPI",
        modifier = Modifier.weight(1f)
      )
    }
    Card(
      modifier = Modifier
        .fillMaxWidth()
        .clickable(onClick = onSupportClick)
        .testTag("customer_support_card"),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
      shape = MaterialTheme.shapes.medium
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primary
        ) {
          Icon(
            imageVector = Icons.Filled.SupportAgent,
            contentDescription = "Customer Support",
            tint = Color.White,
            modifier = Modifier
              .padding(10.dp)
              .size(22.dp)
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Owner-Direct Customer Support",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = "${config.supportPhone} • ${config.supportEmail}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
    }
  }
}

@Composable
private fun TrustPillCard(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  subtitle: String,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    shape = MaterialTheme.shapes.medium
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.secondaryContainer
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = MaterialTheme.colorScheme.secondary,
          modifier = Modifier
            .padding(8.dp)
            .size(20.dp)
        )
      }
      Column {
        Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }
  }
}
