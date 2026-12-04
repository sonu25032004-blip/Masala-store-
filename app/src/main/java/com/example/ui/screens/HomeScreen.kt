package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Product
import com.example.data.model.SectionTag
import com.example.data.model.SpiceCategory
import com.example.data.model.StoreConfig
import com.example.ui.components.MasalaStoreLogo
import com.example.ui.components.ProductCard
import com.example.ui.components.StoreTrustSection
import com.example.ui.theme.SaffronOrange

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeTopBar(
  onMenuClick: () -> Unit,
  onNotificationClick: () -> Unit,
  onProfileClick: () -> Unit
) {
  TopAppBar(
    title = { MasalaStoreLogo(compact = true) },
    navigationIcon = {
      IconButton(
        onClick = onMenuClick,
        modifier = Modifier.testTag("hamburger_menu_button")
      ) {
        Icon(Icons.Filled.Menu, contentDescription = "Open menu")
      }
    },
    actions = {
      IconButton(
        onClick = onNotificationClick,
        modifier = Modifier.testTag("notification_button")
      ) {
        Icon(Icons.Filled.Notifications, contentDescription = "Notifications")
      }
      IconButton(
        onClick = onProfileClick,
        modifier = Modifier.testTag("top_profile_button")
      ) {
        Icon(Icons.Filled.Person, contentDescription = "Customer Profile")
      }
    },
    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
  )
}

@Composable
fun HomeScreen(
  products: List<Product>,
  wishlistIds: Set<String>,
  storeConfig: StoreConfig,
  searchQuery: String,
  isOnline: Boolean,
  onSearchQueryChange: (String) -> Unit,
  onShopNowClick: () -> Unit,
  onCategoryClick: (String) -> Unit,
  onViewAllCategories: () -> Unit,
  onProductClick: (Product) -> Unit,
  onAddToCart: (Product) -> Unit,
  onToggleWishlist: (Product) -> Unit,
  onSupportClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val q = searchQuery.trim()
  val searchResults = remember(products, q) {
    if (q.isBlank()) emptyList()
    else products.filter {
      it.name.contains(q, ignoreCase = true) ||
        it.category.contains(q, ignoreCase = true) ||
        it.description.contains(q, ignoreCase = true)
    }
  }

  val hotDeals = remember(products) {
    products.filter { it.sectionTag == SectionTag.HOT_DEAL.key }.ifEmpty { products.take(4) }
  }
  val bestSellers = remember(products) {
    products.filter { it.sectionTag == SectionTag.BEST_SELLER.key }.ifEmpty { products.take(4) }
  }
  val newArrivals = remember(products) {
    products.filter { it.sectionTag == SectionTag.NEW_ARRIVAL.key }.ifEmpty { products.takeLast(4) }
  }
  val specialOffers = remember(products) {
    products.filter { it.sectionTag == SectionTag.SPECIAL_OFFER.key }.ifEmpty { products.take(4) }
  }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .testTag("home_lazy_column"),
    contentPadding = PaddingValues(bottom = 24.dp),
    verticalArrangement = Arrangement.spacedBy(18.dp)
  ) {
    if (!isOnline) {
      item {
        Surface(
          color = MaterialTheme.colorScheme.errorContainer,
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Icon(
              Icons.Filled.WifiOff,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.size(18.dp)
            )
            Text(
              text = "You're offline. Showing cached spices — live checkout resumes once online.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer
            )
          }
        }
      }
    }

    // Search Bar
    item {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchQueryChange,
        placeholder = { Text("Search Haldi, Kashmiri Mirchi, Garam Masala...") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search spices") },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(onClick = { onSearchQueryChange("") }) {
              Icon(Icons.Filled.Close, contentDescription = "Clear search")
            }
          }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        colors = OutlinedTextFieldDefaults.colors(
          focusedContainerColor = MaterialTheme.colorScheme.surface,
          unfocusedContainerColor = MaterialTheme.colorScheme.surface
        ),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 4.dp)
          .testTag("search_bar_input")
      )
    }

    if (q.isNotBlank()) {
      item {
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
          Text(
            text = "Search Results (${searchResults.size})",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
          )
          Spacer(modifier = Modifier.height(10.dp))
          if (searchResults.isEmpty()) {
            Card(
              modifier = Modifier.fillMaxWidth(),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
              Text(
                text = "No spices matched \"$q\". Try Haldi, Jeera, Elaichi, or Combo Packs.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(16.dp)
              )
            }
          } else {
            searchResults.chunked(2).forEach { pair ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
              ) {
                pair.forEach { product ->
                  ProductCard(
                    product = product,
                    isWishlisted = product.id in wishlistIds,
                    onProductClick = { onProductClick(product) },
                    onAddToCart = { onAddToCart(product) },
                    onToggleWishlist = { onToggleWishlist(product) },
                    modifier = Modifier.weight(1f)
                  )
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
              }
            }
          }
        }
      }
    } else {
      // Promotional Offer Hero Banner
      item {
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
          shape = MaterialTheme.shapes.large,
          elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
          Box(modifier = Modifier.height(204.dp)) {
            Image(
              painter = painterResource(id = R.drawable.img_hero_spices),
              contentDescription = "Masala Store Promotional Banner",
              modifier = Modifier.fillMaxSize(),
              contentScale = ContentScale.Crop
            )
            Box(
              modifier = Modifier
                .fillMaxSize()
                .background(
                  Brush.horizontalGradient(
                    colors = listOf(
                      Color(0xFF0A2E1A).copy(alpha = 0.90f),
                      Color(0xFF0A2E1A).copy(alpha = 0.45f),
                      Color.Transparent
                    )
                  )
                )
            )
            Column(
              modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(18.dp)
                .fillMaxWidth(0.75f),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Surface(
                color = SaffronOrange,
                shape = RoundedCornerShape(8.dp)
              ) {
                Text(
                  text = storeConfig.bannerMessage.ifBlank { "FRESH HARVEST • UP TO 25% OFF" },
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
              }
              Text(
                text = "Pure Spices,\nBetter Taste",
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White
              )
              Button(
                onClick = onShopNowClick,
                colors = ButtonDefaults.buttonColors(containerColor = SaffronOrange),
                shape = MaterialTheme.shapes.small,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                modifier = Modifier.testTag("shop_now_button")
              ) {
                Text("Shop Now", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.size(6.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
              }
            }
          }
        }
      }

      // Categories Horizontal Carousel
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          SectionHeader(
            title = "Spice Categories",
            actionLabel = "See All",
            onActionClick = onViewAllCategories
          )
          LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            items(SpiceCategory.entries) { cat ->
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                  .width(76.dp)
                  .clip(MaterialTheme.shapes.medium)
                  .clickable { onCategoryClick(cat.displayName) }
                  .padding(vertical = 4.dp)
                  .testTag("home_cat_${cat.name}")
              ) {
                Surface(
                  modifier = Modifier.size(56.dp),
                  shape = CircleShape,
                  color = Color(cat.accentHex).copy(alpha = 0.16f)
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(
                      text = cat.displayName.take(2).uppercase(),
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                      color = Color(cat.accentHex)
                    )
                  }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = cat.displayName,
                  style = MaterialTheme.typography.labelSmall,
                  textAlign = TextAlign.Center,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
          }
        }
      }

      // Hot Deals
      item {
        ProductShelfSection(
          title = "Hot Deals",
          subtitle = "Freshly ground harvest discounts",
          products = hotDeals,
          wishlistIds = wishlistIds,
          onProductClick = onProductClick,
          onAddToCart = onAddToCart,
          onToggleWishlist = onToggleWishlist
        )
      }

      // Special Combo Banner
      item {
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clickable { onCategoryClick(SpiceCategory.COMBO_PACKS.displayName) },
          shape = MaterialTheme.shapes.large
        ) {
          Box(modifier = Modifier.height(148.dp)) {
            Image(
              painter = painterResource(id = R.drawable.img_combo_banner),
              contentDescription = "Masala Dabba Combo Offers",
              modifier = Modifier.fillMaxSize(),
              contentScale = ContentScale.Crop
            )
            Box(
              modifier = Modifier
                .fillMaxSize()
                .background(
                  Brush.horizontalGradient(
                    colors = listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent)
                  )
                )
            )
            Column(
              modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(16.dp)
                .fillMaxWidth(0.68f),
              verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.LocalOffer, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(16.dp))
                Text("COMBO SAVINGS", style = MaterialTheme.typography.labelSmall, color = Color(0xFFFBBF24), fontWeight = FontWeight.Bold)
              }
              Text("Masala Dabba & Kitchen Packs", style = MaterialTheme.typography.titleLarge, color = Color.White)
              Text("Save up to ₹150 on curated spice sets", style = MaterialTheme.typography.bodySmall, color = Color(0xFFE5E7EB))
            }
          }
        }
      }

      // Best Selling Products
      item {
        ProductShelfSection(
          title = "Best Selling Products",
          subtitle = "Loved by Indian home kitchens",
          products = bestSellers,
          wishlistIds = wishlistIds,
          onProductClick = onProductClick,
          onAddToCart = onAddToCart,
          onToggleWishlist = onToggleWishlist
        )
      }

      // New Arrivals
      item {
        ProductShelfSection(
          title = "New Arrivals",
          subtitle = "Whole spices from single estates",
          products = newArrivals,
          wishlistIds = wishlistIds,
          onProductClick = onProductClick,
          onAddToCart = onAddToCart,
          onToggleWishlist = onToggleWishlist
        )
      }

      // Special Offers
      item {
        ProductShelfSection(
          title = "Special Offers",
          subtitle = "Curated combos & festive blends",
          products = specialOffers,
          wishlistIds = wishlistIds,
          onProductClick = onProductClick,
          onAddToCart = onAddToCart,
          onToggleWishlist = onToggleWishlist
        )
      }

      // Free Delivery, Secure Payment & Support
      item {
        StoreTrustSection(
          config = storeConfig,
          onSupportClick = onSupportClick,
          modifier = Modifier.padding(horizontal = 16.dp)
        )
      }
    }
  }
}

@Composable
private fun SectionHeader(
  title: String,
  actionLabel: String? = null,
  onActionClick: (() -> Unit)? = null,
  subtitle: String? = null
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Column {
      Text(
        text = title,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold
      )
      if (!subtitle.isNullOrBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }
    if (actionLabel != null && onActionClick != null) {
      TextButton(onClick = onActionClick) {
        Text(actionLabel, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.SemiBold)
      }
    }
  }
}

@Composable
private fun ProductShelfSection(
  title: String,
  subtitle: String,
  products: List<Product>,
  wishlistIds: Set<String>,
  onProductClick: (Product) -> Unit,
  onAddToCart: (Product) -> Unit,
  onToggleWishlist: (Product) -> Unit
) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    SectionHeader(title = title, subtitle = subtitle)
    LazyRow(
      contentPadding = PaddingValues(horizontal = 16.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      items(products, key = { "${title}_${it.id}" }) { product ->
        ProductCard(
          product = product,
          isWishlisted = product.id in wishlistIds,
          onProductClick = { onProductClick(product) },
          onAddToCart = { onAddToCart(product) },
          onToggleWishlist = { onToggleWishlist(product) },
          cardWidth = 172.dp
        )
      }
    }
  }
}
