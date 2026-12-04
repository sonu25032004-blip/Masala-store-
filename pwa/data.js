window.MASALA_DATA = (() => {
  const CATEGORIES = [
    { id: "HALDI_POWDER", name: "Haldi Powder", subtitle: "High-Curcumin Golden Turmeric", accent: "#D97706", badge: "PURITY" },
    { id: "MIRCHI_POWDER", name: "Mirchi Powder", subtitle: "Vibrant Kashmiri & Guntur", accent: "#DC2626", badge: "FIERY" },
    { id: "DHANIYA_POWDER", name: "Dhaniya Powder", subtitle: "Stone-Ground Coriander", accent: "#15803D", badge: "FRESH" },
    { id: "GARAM_MASALA", name: "Garam Masala", subtitle: "Royal 14-Spice Roast", accent: "#9A3412", badge: "BLEND" },
    { id: "JEERA", name: "Jeera", subtitle: "Unjha Aromatic Cumin", accent: "#78350F", badge: "WHOLE" },
    { id: "KALI_MIRCH", name: "Kali Mirch", subtitle: "Bold Malabar Black Pepper", accent: "#334155", badge: "BOLD" },
    { id: "ELAICHI", name: "Elaichi", subtitle: "Idukki Green Cardamom", accent: "#16A34A", badge: "AROMA" },
    { id: "LAUNG", name: "Laung", subtitle: "Hand-Picked Whole Cloves", accent: "#7C2D12", badge: "CLOVE" },
    { id: "DALCHINI", name: "Dalchini", subtitle: "True Ceylon Cinnamon", accent: "#B45309", badge: "BARK" },
    { id: "SABUT_MASALE", name: "Sabut Masale", subtitle: "Whole Tempering Spices", accent: "#047857", badge: "WHOLE" },
    { id: "SPECIAL_MASALA", name: "Special Masala", subtitle: "Regional Chef Blends", accent: "#EA580C", badge: "CHEF" },
    { id: "COMBO_PACKS", name: "Combo Packs", subtitle: "Kitchen Value Bundles", accent: "#14532D", badge: "SAVE" }
  ];

  const WEIGHTS = ["100g", "200g", "500g", "1kg"];

  const PRODUCTS = [
    {
      id: "haldi_salem_gold",
      name: "Salem Gold Haldi Powder",
      category: "Haldi Powder",
      description: "Sun-dried Salem turmeric cold-ground at low temperatures to preserve 4.5%+ natural curcumin, deep golden hue, and earthy warmth.",
      price: 95,
      discountPrice: 76,
      weights: WEIGHTS,
      stock: 85,
      rating: 4.9,
      reviewCount: 148,
      sectionTag: "hot_deal"
    },
    {
      id: "mirchi_kashmiri_red",
      name: "Kashmiri Lal Mirchi Powder",
      category: "Mirchi Powder",
      description: "De-stemmed Kashmiri chilies stone-milled for rich ruby color and gentle smoky heat ideal for curries and tandoori marinades.",
      price: 135,
      discountPrice: 109,
      weights: WEIGHTS,
      stock: 64,
      rating: 4.8,
      reviewCount: 112,
      sectionTag: "best_seller"
    },
    {
      id: "dhaniya_kota_fresh",
      name: "Kota Roasted Dhaniya Powder",
      category: "Dhaniya Powder",
      description: "Single-origin Kota green coriander seeds slow-roasted and coarsely milled for bright citrusy aroma in everyday dals and sabzis.",
      price: 80,
      discountPrice: 64,
      weights: WEIGHTS,
      stock: 92,
      rating: 4.7,
      reviewCount: 86,
      sectionTag: "best_seller"
    },
    {
      id: "garam_masala_shahi",
      name: "Shahi Garam Masala",
      category: "Garam Masala",
      description: "Hand-roasted 14-spice royal blend with Malabar pepper, green cardamom, mace, nutmeg, and Ceylon cinnamon.",
      price: 160,
      discountPrice: 128,
      weights: WEIGHTS,
      stock: 54,
      rating: 4.9,
      reviewCount: 203,
      sectionTag: "hot_deal"
    },
    {
      id: "jeera_unjha_premium",
      name: "Unjha Royal Jeera (Cumin)",
      category: "Jeera",
      description: "Bold, machine-cleaned Unjha cumin seeds bursting with essential oils for crisp tadkas and roasted jeera powder.",
      price: 140,
      discountPrice: 115,
      weights: WEIGHTS,
      stock: 70,
      rating: 4.8,
      reviewCount: 91,
      sectionTag: "best_seller"
    },
    {
      id: "kali_mirch_malabar",
      name: "Tellicherry Malabar Kali Mirch",
      category: "Kali Mirch",
      description: "Extra-bold TGSEB Malabar black peppercorns harvested at peak ripeness for lingering warmth and crisp spice notes.",
      price: 210,
      discountPrice: 175,
      weights: WEIGHTS,
      stock: 42,
      rating: 4.9,
      reviewCount: 77,
      sectionTag: "new_arrival"
    },
    {
      id: "elaichi_idukki_green",
      name: "Idukki 8mm Green Elaichi",
      category: "Elaichi",
      description: "Aromatic bold 8mm green cardamom pods from Idukki hills—fragrant, plump, and rich in essential oils for chai and mithai.",
      price: 380,
      discountPrice: 319,
      weights: WEIGHTS,
      stock: 36,
      rating: 4.9,
      reviewCount: 134,
      sectionTag: "hot_deal"
    },
    {
      id: "laung_kanyakumari_whole",
      name: "Kanyakumari Whole Laung",
      category: "Laung",
      description: "Oil-rich intact whole flower buds with sweet, pungent aroma for biryanis, pulao, and masala chai.",
      price: 240,
      discountPrice: 198,
      weights: WEIGHTS,
      stock: 48,
      rating: 4.7,
      reviewCount: 61,
      sectionTag: "new_arrival"
    },
    {
      id: "dalchini_ceylon_quills",
      name: "True Ceylon Dalchini Quills",
      category: "Dalchini",
      description: "Delicate multi-layered true Ceylon cinnamon quills with subtle sweetness and zero harshness.",
      price: 195,
      discountPrice: 159,
      weights: WEIGHTS,
      stock: 51,
      rating: 4.8,
      reviewCount: 54,
      sectionTag: "new_arrival"
    },
    {
      id: "sabut_tadka_medley",
      name: "Panch Phoron & Sabut Masale",
      category: "Sabut Masale",
      description: "Whole bay leaf, star anise, black cardamom, mace, and tempering spices cleaned and packed airtight.",
      price: 170,
      discountPrice: 139,
      weights: WEIGHTS,
      stock: 60,
      rating: 4.7,
      reviewCount: 49,
      sectionTag: "special_offer"
    },
    {
      id: "special_hyderabadi_biryani",
      name: "Hyderabadi Dum Biryani Masala",
      category: "Special Masala",
      description: "Signature chef-crafted slow-roasted blend with rose petals, shahi jeera, stone flower, and saffron notes.",
      price: 145,
      discountPrice: 115,
      weights: WEIGHTS,
      stock: 73,
      rating: 4.9,
      reviewCount: 165,
      sectionTag: "best_seller"
    },
    {
      id: "special_kitchen_king",
      name: "Punjabi Kitchen King Masala",
      category: "Special Masala",
      description: "All-purpose aromatic curry blend with roasted chana dal, kasuri methi, ginger, and warm whole spices.",
      price: 125,
      discountPrice: 99,
      weights: WEIGHTS,
      stock: 80,
      rating: 4.8,
      reviewCount: 119,
      sectionTag: "new_arrival"
    },
    {
      id: "combo_daily_tadka_box",
      name: "Essential Kitchen Trio Combo",
      category: "Combo Packs",
      description: "Complete daily spice set: Salem Haldi + Kashmiri Mirchi + Kota Dhaniya in airtight freshness packs.",
      price: 340,
      discountPrice: 249,
      weights: WEIGHTS,
      stock: 45,
      rating: 4.9,
      reviewCount: 188,
      sectionTag: "special_offer"
    },
    {
      id: "combo_royal_masala_dabba",
      name: "Royal Festival Masala Combo",
      category: "Combo Packs",
      description: "Curated 6-spice festival gift box featuring Shahi Garam Masala, Idukki Elaichi, Jeera, Laung, Dalchini & Kali Mirch.",
      price: 599,
      discountPrice: 449,
      weights: WEIGHTS,
      stock: 28,
      rating: 5.0,
      reviewCount: 96,
      sectionTag: "special_offer"
    }
  ];

  const STORE_CONFIG = {
    deliveryCharge: 40,
    freeDeliveryThreshold: 499,
    supportPhone: "+91 98765 43210",
    supportEmail: "care@masalastore.in",
    bannerMessage: "Free home delivery on orders above ₹499"
  };

  function getWeightMultiplier(weight) {
    switch ((weight || "").trim().toLowerCase()) {
      case "200g": return 1.9;
      case "500g": return 4.5;
      case "1kg": return 8.5;
      default: return 1.0;
    }
  }

  function priceForWeight(product, weight) {
    const mult = getWeightMultiplier(weight);
    const mrp = Math.round(product.price * mult);
    const baseSale = product.discountPrice > 0 && product.discountPrice < product.price
      ? product.discountPrice
      : product.price;
    const sale = Math.round(baseSale * mult);
    return { mrp, sale };
  }

  function discountPercent(product) {
    if (product.price > 0 && product.discountPrice > 0 && product.discountPrice < product.price) {
      return Math.round(((product.price - product.discountPrice) / product.price) * 100);
    }
    return 0;
  }

  function categoryMeta(categoryName) {
    return CATEGORIES.find((c) => c.name.toLowerCase() === String(categoryName).toLowerCase()) || CATEGORIES[10];
  }

  return {
    CATEGORIES,
    PRODUCTS,
    STORE_CONFIG,
    priceForWeight,
    discountPercent,
    categoryMeta
  };
})();
