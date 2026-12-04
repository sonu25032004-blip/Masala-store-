package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Product
import com.example.data.model.SpiceCategory
import com.example.ui.components.ProductCard

@Composable
fun CategoriesAndSearchScreen(
  products: List<Product>,
  wishlistIds: Set<String>,
  selectedCategory: String?,
  searchQuery: String,
  onSearchQueryChange: (String) -> Unit,
  onSelectCategory: (String?) -> Unit,
  onProductClick: (Product) -> Unit,
  onAddToCart: (Product) -> Unit,
  onToggleWishlist: (Product) -> Unit,
  modifier: Modifier = Modifier
) {
  val filteredProducts = remember(products, selectedCategory, searchQuery) {
    val q = searchQuery.trim()
    products.filter { p ->
      val catMatch = selectedCategory == null || p.category.equals(selectedCategory, ignoreCase = true)
      val searchMatch = q.isBlank() ||
        p.name.contains(q, ignoreCase = true) ||
        p.category.contains(q, ignoreCase = true) ||
        p.description.contains(q, ignoreCase = true)
      catMatch && searchMatch
    }
  }

  LazyVerticalGrid(
    columns = GridCells.Adaptive(minSize = 164.dp),
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item(span = { GridItemSpan(maxLineSpan) }) {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Browse All 12 Spice Categories",
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold
        )
        OutlinedTextField(
          value = searchQuery,
          onValueChange = onSearchQueryChange,
          placeholder = { Text("Search by spice name or category...") },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
          trailingIcon = {
            if (searchQuery.isNotEmpty()) {
              IconButton(onClick = { onSearchQueryChange("") }) {
                Icon(Icons.Filled.Close, contentDescription = "Clear")
              }
            }
          },
          singleLine = true,
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("category_search_input")
        )
      }
    }

    // Visual Category Tiles Row
    item(span = { GridItemSpan(maxLineSpan) }) {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
          FilterChip(
            selected = selectedCategory == null,
            onClick = { onSelectCategory(null) },
            label = { Text("All (${products.size})") },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = MaterialTheme.colorScheme.primary,
              selectedLabelColor = Color.White
            )
          )
        }
        items(SpiceCategory.entries) { cat ->
          val count = products.count { it.category.equals(cat.displayName, ignoreCase = true) }
          val isSelected = selectedCategory.equals(cat.displayName, ignoreCase = true)
          Card(
            modifier = Modifier
              .width(136.dp)
              .clickable { onSelectCategory(if (isSelected) null else cat.displayName) }
              .testTag("category_card_${cat.name}"),
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(
              containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 4.dp else 1.dp)
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
              ) {
                Box(
                  modifier = Modifier
                    .size(28.dp)
                    .background(
                      if (isSelected) Color.White.copy(alpha = 0.2f) else Color(cat.accentHex).copy(alpha = 0.16f),
                      RoundedCornerShape(8.dp)
                    ),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = cat.displayName.take(1),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) Color.White else Color(cat.accentHex)
                  )
                }
                Surface(
                  shape = RoundedCornerShape(6.dp),
                  color = if (isSelected) Color.White.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant
                ) {
                  Text(
                    text = "$count",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                  )
                }
              }
              Text(
                text = cat.displayName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = cat.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = if (isSelected) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }
      }
    }

    item(span = { GridItemSpan(maxLineSpan) }) {
      Text(
        text = "${selectedCategory ?: "All Spices"} • ${filteredProducts.size} items",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 4.dp)
      )
    }

    if (filteredProducts.isEmpty()) {
      item(span = { GridItemSpan(maxLineSpan) }) {
        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
          Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Text("No matching spices found", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Try clearing your search or selecting another category.", style = MaterialTheme.typography.bodySmall)
          }
        }
      }
    } else {
      items(filteredProducts, key = { it.id }) { product ->
        ProductCard(
          product = product,
          isWishlisted = product.id in wishlistIds,
          onProductClick = { onProductClick(product) },
          onAddToCart = { onAddToCart(product) },
          onToggleWishlist = { onToggleWishlist(product) }
        )
      }
    }
  }
}
