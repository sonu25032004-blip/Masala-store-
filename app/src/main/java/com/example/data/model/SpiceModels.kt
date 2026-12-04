package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.math.roundToInt

enum class SpiceCategory(
  val displayName: String,
  val subtitle: String,
  val accentHex: Long,
  val badgeLabel: String
) {
  HALDI_POWDER("Haldi Powder", "High-Curcumin Golden Turmeric", 0xFFD97706, "Purity"),
  MIRCHI_POWDER("Mirchi Powder", "Vibrant Kashmiri & Guntur", 0xFFDC2626, "Fiery"),
  DHANIYA_POWDER("Dhaniya Powder", "Stone-Ground Coriander", 0xFF15803D, "Fresh"),
  GARAM_MASALA("Garam Masala", "Royal 14-Spice Roast", 0xFF9A3412, "Blend"),
  JEERA("Jeera", "Unjha Aromatic Cumin", 0xFF78350F, "Whole"),
  KALI_MIRCH("Kali Mirch", "Bold Malabar Black Pepper", 0xFF334155, "Bold"),
  ELAICHI("Elaichi", "Idukki Green Cardamom", 0xFF16A34A, "Aroma"),
  LAUNG("Laung", "Hand-Picked Whole Cloves", 0xFF7C2D12, "Clove"),
  DALCHINI("Dalchini", "True Ceylon Cinnamon", 0xFFB45309, "Bark"),
  SABUT_MASALE("Sabut Masale", "Whole Tempering Spices", 0xFF047857, "Whole"),
  SPECIAL_MASALA("Special Masala", "Regional Chef Blends", 0xFFEA580C, "Chef"),
  COMBO_PACKS("Combo Packs", "Kitchen Value Bundles", 0xFF14532D, "Save");

  companion object {
    val allNames: List<String> = entries.map { it.displayName }

    fun fromName(name: String): SpiceCategory =
      entries.firstOrNull { it.displayName.equals(name, ignoreCase = true) } ?: SPECIAL_MASALA
  }
}

enum class SectionTag(val key: String, val title: String) {
  HOT_DEAL("hot_deal", "Hot Deals"),
  BEST_SELLER("best_seller", "Best Selling"),
  NEW_ARRIVAL("new_arrival", "New Arrivals"),
  SPECIAL_OFFER("special_offer", "Special Offers"),
  STANDARD("standard", "All Spices");

  companion object {
    fun fromKey(raw: String): SectionTag =
      entries.firstOrNull { it.key == raw } ?: STANDARD
  }
}

enum class OrderStatus(val code: String, val label: String) {
  PLACED("PLACED", "Order Confirmed"),
  PROCESSING("PROCESSING", "Processing"),
  PACKED("PACKED", "Packed"),
  OUT_FOR_DELIVERY("OUT_FOR_DELIVERY", "Out for Delivery"),
  DELIVERED("DELIVERED", "Delivered"),
  REJECTED("REJECTED", "Rejected"),
  CANCELLED("CANCELLED", "Cancelled");

  companion object {
    fun fromCode(raw: String): OrderStatus =
      entries.firstOrNull { it.code == raw } ?: PLACED
  }
}

enum class PaymentMethod(val code: String, val label: String) {
  COD("COD", "Cash on Delivery (COD)"),
  RAZORPAY_UPI("RAZORPAY_UPI", "Razorpay Online / UPI");

  companion object {
    fun fromCode(raw: String): PaymentMethod =
      entries.firstOrNull { it.code == raw } ?: COD
  }
}

enum class PaymentStatus(val code: String, val label: String) {
  PENDING_COD("PENDING_COD", "Pay on Delivery"),
  PENDING_VERIFICATION("PENDING_VERIFICATION", "Awaiting Server Verification"),
  VERIFIED_PAID("VERIFIED_PAID", "Verified Paid"),
  FAILED("FAILED", "Payment Failed");

  companion object {
    fun fromCode(raw: String): PaymentStatus =
      entries.firstOrNull { it.code == raw } ?: PENDING_COD
  }
}

@Keep
@IgnoreExtraProperties
data class Product(
  @DocumentId val id: String = "",
  val name: String = "",
  val category: String = SpiceCategory.HALDI_POWDER.displayName,
  val description: String = "",
  val price: Double = 0.0,
  val discountPrice: Double = 0.0,
  val weights: List<String> = listOf("100g", "200g", "500g", "1kg"),
  val stock: Long = 0L,
  val rating: Double = 4.6,
  val reviewCount: Long = 0L,
  val imageUrl: String = "",
  val sectionTag: String = SectionTag.STANDARD.key,
  val active: Boolean = true,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  val effectiveBasePrice: Double
    get() = if (discountPrice in 1.0..price) discountPrice else price

  val discountPercent: Int
    get() = if (price > 0.0 && discountPrice in 0.01..<price) {
      (((price - discountPrice) / price) * 100.0).roundToInt()
    } else 0

  fun priceForWeight(weight: String): Pair<Double, Double> {
    val multiplier = when (weight.trim().lowercase()) {
      "100g" -> 1.0
      "200g" -> 1.9
      "500g" -> 4.5
      "1kg" -> 8.5
      else -> 1.0
    }
    val mrp = (price * multiplier).roundToInt().toDouble()
    val sale = (effectiveBasePrice * multiplier).roundToInt().toDouble()
    return mrp to sale
  }
}

@Keep
@IgnoreExtraProperties
data class ProductReview(
  @DocumentId val id: String = "",
  val productId: String = "",
  val userId: String = "",
  val userName: String = "",
  val rating: Long = 5L,
  val comment: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StoreConfig(
  @DocumentId val id: String = "settings",
  val deliveryCharge: Double = 40.0,
  val freeDeliveryThreshold: Double = 499.0,
  val supportPhone: String = "+91 98765 43210",
  val supportEmail: String = "care@masalastore.in",
  val bannerMessage: String = "Free home delivery on orders above ₹499",
  @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val name: String = "",
  val email: String = "",
  val phone: String = "",
  val photoUrl: String = "",
  val role: String = "customer",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DeliveryAddress(
  @DocumentId val id: String = "",
  val userId: String = "",
  val fullName: String = "",
  val phone: String = "",
  val addressLine: String = "",
  val city: String = "",
  val state: String = "",
  val pinCode: String = "",
  val label: String = "Home",
  val defaultAddress: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CartItem(
  @DocumentId val id: String = "",
  val userId: String = "",
  val productId: String = "",
  val productName: String = "",
  val category: String = "",
  val weight: String = "100g",
  val unitPrice: Double = 0.0,
  val unitDiscountPrice: Double = 0.0,
  val quantity: Long = 1L,
  val imageUrl: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  val lineMrp: Double get() = unitPrice * quantity
  val lineTotal: Double get() = unitDiscountPrice * quantity
  val lineSavings: Double get() = (unitPrice - unitDiscountPrice).coerceAtLeast(0.0) * quantity
}

@Keep
@IgnoreExtraProperties
data class WishlistItem(
  @DocumentId val id: String = "",
  val userId: String = "",
  val productId: String = "",
  val productName: String = "",
  val category: String = "",
  val price: Double = 0.0,
  val discountPrice: Double = 0.0,
  val imageUrl: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrderItem(
  val productId: String = "",
  val productName: String = "",
  val weight: String = "100g",
  val quantity: Long = 1L,
  val unitPrice: Double = 0.0
)

@Keep
@IgnoreExtraProperties
data class Order(
  @DocumentId val id: String = "",
  val userId: String = "",
  val customerName: String = "",
  val customerEmail: String = "",
  val customerPhone: String = "",
  val addressLine: String = "",
  val city: String = "",
  val state: String = "",
  val pinCode: String = "",
  val items: List<Map<String, Any>> = emptyList(),
  val subtotal: Double = 0.0,
  val discountAmount: Double = 0.0,
  val deliveryCharge: Double = 0.0,
  val totalAmount: Double = 0.0,
  val paymentMethod: String = PaymentMethod.COD.code,
  val paymentStatus: String = PaymentStatus.PENDING_COD.code,
  val razorpayOrderId: String = "",
  val razorpayPaymentId: String = "",
  val orderStatus: String = OrderStatus.PLACED.code,
  val deliveryNote: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun parsedItems(): List<OrderItem> =
    items.map { map ->
      OrderItem(
        productId = map["productId"] as? String ?: "",
        productName = map["productName"] as? String ?: "",
        weight = map["weight"] as? String ?: "100g",
        quantity = (map["quantity"] as? Number)?.toLong() ?: 1L,
        unitPrice = (map["unitPrice"] as? Number)?.toDouble() ?: 0.0
      )
    }
}

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
  @DocumentId val id: String = "",
  val orderId: String = "",
  val userId: String = "",
  val amount: Double = 0.0,
  val currency: String = "INR",
  val method: String = PaymentMethod.COD.code,
  val status: String = PaymentStatus.PENDING_COD.code,
  val razorpayOrderId: String = "",
  val razorpayPaymentId: String = "",
  val verifiedByServer: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
)

object DefaultSpiceCatalog {
  val standardWeights = listOf("100g", "200g", "500g", "1kg")

  val initialProducts: List<Product> = listOf(
    Product(
      id = "haldi_salem_gold",
      name = "Salem Gold Haldi Powder",
      category = SpiceCategory.HALDI_POWDER.displayName,
      description = "Sun-dried Salem turmeric cold-ground at low temperatures to preserve 4.5%+ natural curcumin, deep golden hue, and earthy warmth.",
      price = 95.0,
      discountPrice = 76.0,
      weights = standardWeights,
      stock = 85,
      rating = 4.9,
      reviewCount = 148,
      imageUrl = "preset:haldi",
      sectionTag = SectionTag.HOT_DEAL.key,
      active = true
    ),
    Product(
      id = "mirchi_kashmiri_red",
      name = "Kashmiri Lal Mirchi Powder",
      category = SpiceCategory.MIRCHI_POWDER.displayName,
      description = "De-stemmed Kashmiri chilies stone-milled for rich ruby color and gentle smoky heat ideal for curries and tandoori marinades.",
      price = 135.0,
      discountPrice = 109.0,
      weights = standardWeights,
      stock = 64,
      rating = 4.8,
      reviewCount = 112,
      imageUrl = "preset:mirchi",
      sectionTag = SectionTag.BEST_SELLER.key,
      active = true
    ),
    Product(
      id = "dhaniya_kota_fresh",
      name = "Kota Roasted Dhaniya Powder",
      category = SpiceCategory.DHANIYA_POWDER.displayName,
      description = "Single-origin Kota green coriander seeds slow-roasted and coarsely milled for bright citrusy aroma in everyday dals and sabzis.",
      price = 80.0,
      discountPrice = 64.0,
      weights = standardWeights,
      stock = 92,
      rating = 4.7,
      reviewCount = 86,
      imageUrl = "preset:dhaniya",
      sectionTag = SectionTag.BEST_SELLER.key,
      active = true
    ),
    Product(
      id = "garam_masala_shahi",
      name = "Shahi Garam Masala",
      category = SpiceCategory.GARAM_MASALA.displayName,
      description = "Hand-roasted 14-spice royal blend with Malabar pepper, green cardamom, mace, nutmeg, and Ceylon cinnamon.",
      price = 160.0,
      discountPrice = 128.0,
      weights = standardWeights,
      stock = 54,
      rating = 4.9,
      reviewCount = 203,
      imageUrl = "preset:garam_masala",
      sectionTag = SectionTag.HOT_DEAL.key,
      active = true
    ),
    Product(
      id = "jeera_unjha_premium",
      name = "Unjha Royal Jeera (Cumin)",
      category = SpiceCategory.JEERA.displayName,
      description = "Bold, machine-cleaned Unjha cumin seeds bursting with essential oils for crisp tadkas and roasted jeera powder.",
      price = 140.0,
      discountPrice = 115.0,
      weights = standardWeights,
      stock = 70,
      rating = 4.8,
      reviewCount = 91,
      imageUrl = "preset:jeera",
      sectionTag = SectionTag.BEST_SELLER.key,
      active = true
    ),
    Product(
      id = "kali_mirch_malabar",
      name = "Tellicherry Malabar Kali Mirch",
      category = SpiceCategory.KALI_MIRCH.displayName,
      description = "Extra-bold TGSEB Malabar black peppercorns harvested at peak ripeness for lingering warmth and crisp spice notes.",
      price = 210.0,
      discountPrice = 175.0,
      weights = standardWeights,
      stock = 42,
      rating = 4.9,
      reviewCount = 77,
      imageUrl = "preset:kali_mirch",
      sectionTag = SectionTag.NEW_ARRIVAL.key,
      active = true
    ),
    Product(
      id = "elaichi_idukki_green",
      name = "Idukki 8mm Green Elaichi",
      category = SpiceCategory.ELAICHI.displayName,
      description = "Aromatic bold 8mm green cardamom pods from Idukki hills—fragrant, plump, and rich in essential oils for chai and mithai.",
      price = 380.0,
      discountPrice = 319.0,
      weights = standardWeights,
      stock = 36,
      rating = 4.9,
      reviewCount = 134,
      imageUrl = "preset:elaichi",
      sectionTag = SectionTag.HOT_DEAL.key,
      active = true
    ),
    Product(
      id = "laung_kanyakumari_whole",
      name = "Kanyakumari Whole Laung",
      category = SpiceCategory.LAUNG.displayName,
      description = "Oil-rich intact whole flower buds with sweet, pungent aroma for biryanis, pulao, and masala chai.",
      price = 240.0,
      discountPrice = 198.0,
      weights = standardWeights,
      stock = 48,
      rating = 4.7,
      reviewCount = 61,
      imageUrl = "preset:laung",
      sectionTag = SectionTag.NEW_ARRIVAL.key,
      active = true
    ),
    Product(
      id = "dalchini_ceylon_quills",
      name = "True Ceylon Dalchini Quills",
      category = SpiceCategory.DALCHINI.displayName,
      description = "Delicate multi-layered true Ceylon cinnamon quills with subtle sweetness and zero harshness.",
      price = 195.0,
      discountPrice = 159.0,
      weights = standardWeights,
      stock = 51,
      rating = 4.8,
      reviewCount = 54,
      imageUrl = "preset:dalchini",
      sectionTag = SectionTag.NEW_ARRIVAL.key,
      active = true
    ),
    Product(
      id = "sabut_tadka_medley",
      name = "Panch Phoron & Sabut Masale",
      category = SpiceCategory.SABUT_MASALE.displayName,
      description = "Whole bay leaf, star anise, black cardamom, mace, and tempering spices cleaned and packed airtight.",
      price = 170.0,
      discountPrice = 139.0,
      weights = standardWeights,
      stock = 60,
      rating = 4.7,
      reviewCount = 49,
      imageUrl = "preset:sabut",
      sectionTag = SectionTag.SPECIAL_OFFER.key,
      active = true
    ),
    Product(
      id = "special_hyderabadi_biryani",
      name = "Hyderabadi Dum Biryani Masala",
      category = SpiceCategory.SPECIAL_MASALA.displayName,
      description = "Signature chef-crafted slow-roasted blend with rose petals, shahi jeera, stone flower, and saffron notes.",
      price = 145.0,
      discountPrice = 115.0,
      weights = standardWeights,
      stock = 73,
      rating = 4.9,
      reviewCount = 165,
      imageUrl = "preset:special",
      sectionTag = SectionTag.BEST_SELLER.key,
      active = true
    ),
    Product(
      id = "special_kitchen_king",
      name = "Punjabi Kitchen King Masala",
      category = SpiceCategory.SPECIAL_MASALA.displayName,
      description = "All-purpose aromatic curry blend with roasted chana dal, kasuri methi, ginger, and warm whole spices.",
      price = 125.0,
      discountPrice = 99.0,
      weights = standardWeights,
      stock = 80,
      rating = 4.8,
      reviewCount = 119,
      imageUrl = "preset:special",
      sectionTag = SectionTag.NEW_ARRIVAL.key,
      active = true
    ),
    Product(
      id = "combo_daily_tadka_box",
      name = "Essential Kitchen Trio Combo",
      category = SpiceCategory.COMBO_PACKS.displayName,
      description = "Complete daily spice set: Salem Haldi + Kashmiri Mirchi + Kota Dhaniya in airtight freshness packs.",
      price = 340.0,
      discountPrice = 249.0,
      weights = standardWeights,
      stock = 45,
      rating = 4.9,
      reviewCount = 188,
      imageUrl = "preset:combo",
      sectionTag = SectionTag.SPECIAL_OFFER.key,
      active = true
    ),
    Product(
      id = "combo_royal_masala_dabba",
      name = "Royal Festival Masala Combo",
      category = SpiceCategory.COMBO_PACKS.displayName,
      description = "Curated 6-spice festival gift box featuring Shahi Garam Masala, Idukki Elaichi, Jeera, Laung, Dalchini & Kali Mirch.",
      price = 599.0,
      discountPrice = 449.0,
      weights = standardWeights,
      stock = 28,
      rating = 5.0,
      reviewCount = 96,
      imageUrl = "preset:combo",
      sectionTag = SectionTag.SPECIAL_OFFER.key,
      active = true
    )
  )
}
