package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.model.Product
import com.example.data.model.ProductReview
import com.example.ui.components.SpiceProductImage
import com.example.ui.components.formatRupees
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProductDetailScreen(
  product: Product,
  isWishlisted: Boolean,
  reviewsState: UiState<List<ProductReview>>,
  onBack: () -> Unit,
  onLoadReviews: (String) -> Unit,
  onAddToCart: (Product, String) -> Unit,
  onBuyNow: (Product, String) -> Unit,
  onToggleWishlist: (Product) -> Unit,
  onSubmitReview: (String, Int, String) -> Unit
) {
  BackHandler(onBack = onBack)

  val weights = product.weights.ifEmpty { listOf("100g", "200g", "500g", "1kg") }
  var selectedWeight by remember(product.id) { mutableStateOf(weights.first()) }
  val (mrpForWeight, saleForWeight) = remember(product, selectedWeight) {
    product.priceForWeight(selectedWeight)
  }

  var reviewRating by remember { mutableIntStateOf(5) }
  var reviewComment by remember { mutableStateOf("") }

  LaunchedEffect(product.id) {
    onLoadReviews(product.id)
  }

  val reviews = (reviewsState as? UiState.Success)?.data ?: emptyList()
  val combinedRating = if (reviews.isNotEmpty()) {
    val totalScore = (product.rating * product.reviewCount) + reviews.sumOf { it.rating.toDouble() }
    val totalCount = product.reviewCount + reviews.size
    if (totalCount > 0) totalScore / totalCount else product.rating
  } else product.rating
  val combinedCount = product.reviewCount + reviews.size

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(product.category, style = MaterialTheme.typography.titleMedium) },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          IconButton(
            onClick = { onToggleWishlist(product) },
            modifier = Modifier.testTag("detail_wishlist_button")
          ) {
            Icon(
              imageVector = if (isWishlisted) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
              contentDescription = "Wishlist",
              tint = if (isWishlisted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
            )
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
      )
    },
    bottomBar = {
      Surface(
        shadowElevation = 8.dp,
        color = MaterialTheme.colorScheme.surface
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          OutlinedButton(
            onClick = { onAddToCart(product, selectedWeight) },
            enabled = product.stock > 0,
            modifier = Modifier
              .weight(1f)
              .height(50.dp)
              .testTag("add_to_cart_button"),
            shape = MaterialTheme.shapes.medium
          ) {
            Icon(Icons.Filled.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Add to Cart")
          }
          Button(
            onClick = { onBuyNow(product, selectedWeight) },
            enabled = product.stock > 0,
            modifier = Modifier
              .weight(1f)
              .height(50.dp)
              .testTag("buy_now_button"),
            shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
          ) {
            Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Buy Now")
          }
        }
      }
    }
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      item {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(250.dp)
            .clip(MaterialTheme.shapes.large)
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
                .padding(12.dp),
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.secondary
            ) {
              Text(
                text = "SAVE ${product.discountPercent}%",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
              )
            }
          }
        }
      }

      item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Surface(
              color = MaterialTheme.colorScheme.primaryContainer,
              shape = RoundedCornerShape(8.dp)
            ) {
              Text(
                text = product.category,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
              )
            }
            Surface(
              color = when {
                product.stock <= 0L -> MaterialTheme.colorScheme.errorContainer
                product.stock <= 10L -> MaterialTheme.colorScheme.tertiaryContainer
                else -> MaterialTheme.colorScheme.primaryContainer
              },
              shape = RoundedCornerShape(8.dp)
            ) {
              Text(
                text = when {
                  product.stock <= 0L -> "Out of Stock"
                  product.stock <= 10L -> "Only ${product.stock} left"
                  else -> "In Stock (${product.stock} packs)"
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (product.stock <= 0L) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
              )
            }
          }

          Text(
            text = product.name,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
          )

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Icon(Icons.Filled.Star, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
            Text(
              text = String.format("%.1f", combinedRating),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = "($combinedCount customer ratings)",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }

          Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Text(
              text = formatRupees(saleForWeight),
              style = MaterialTheme.typography.displayLarge,
              color = MaterialTheme.colorScheme.primary
            )
            if (saleForWeight < mrpForWeight) {
              Text(
                text = formatRupees(mrpForWeight),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textDecoration = TextDecoration.LineThrough,
                modifier = Modifier.padding(bottom = 6.dp)
              )
            }
          }
        }
      }

      item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Select Pack Weight",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            weights.forEach { weight ->
              val selected = weight == selectedWeight
              FilterChip(
                selected = selected,
                onClick = { selectedWeight = weight },
                label = { Text(weight, fontWeight = FontWeight.SemiBold) },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = MaterialTheme.colorScheme.primary,
                  selectedLabelColor = Color.White
                ),
                modifier = Modifier.testTag("weight_chip_$weight")
              )
            }
          }
        }
      }

      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          shape = MaterialTheme.shapes.medium
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("About This Spice", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(product.description, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
      }

      item {
        HorizontalDivider()
        Spacer(Modifier.height(6.dp))
        Text(
          text = "Customer Reviews",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold
        )
      }

      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
          shape = MaterialTheme.shapes.medium
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Rate & Review This Product", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              (1..5).forEach { star ->
                IconButton(onClick = { reviewRating = star }, modifier = Modifier.size(40.dp)) {
                  Icon(
                    imageVector = if (star <= reviewRating) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = "Rate $star stars",
                    tint = MaterialTheme.colorScheme.tertiary
                  )
                }
              }
            }
            OutlinedTextField(
              value = reviewComment,
              onValueChange = { reviewComment = it },
              label = { Text("Share aroma, purity & freshness feedback") },
              minLines = 2,
              modifier = Modifier.fillMaxWidth()
            )
            Button(
              onClick = {
                if (reviewComment.isNotBlank()) {
                  onSubmitReview(product.id, reviewRating, reviewComment)
                  reviewComment = ""
                }
              },
              enabled = reviewComment.isNotBlank(),
              modifier = Modifier.align(Alignment.End)
            ) {
              Text("Post Review")
            }
          }
        }
      }

      if (reviews.isEmpty()) {
        item {
          Text(
            text = "Be the first verified buyer to review ${product.name}.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      } else {
        items(reviews, key = { it.id }) { rev ->
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.medium
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(rev.userName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Filled.Star, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(15.dp))
                  Spacer(Modifier.width(2.dp))
                  Text("${rev.rating}/5", style = MaterialTheme.typography.labelMedium)
                }
              }
              Text(rev.comment, style = MaterialTheme.typography.bodyMedium)
            }
          }
        }
      }
    }
  }
}
