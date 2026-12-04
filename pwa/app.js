(() => {
  const { CATEGORIES, PRODUCTS, STORE_CONFIG, priceForWeight, discountPercent, categoryMeta } = window.MASALA_DATA;

  const STORAGE_KEYS = {
    CART: "masala_store_pwa_cart_v1",
    WISHLIST: "masala_store_pwa_wishlist_v1",
    ORDERS: "masala_store_pwa_orders_v1",
    PROFILE: "masala_store_pwa_profile_v1"
  };

  function safeRead(key, fallback) {
    try {
      const raw = localStorage.getItem(key);
      return raw ? JSON.parse(raw) : fallback;
    } catch {
      return fallback;
    }
  }

  function safeWrite(key, value) {
    try {
      localStorage.setItem(key, JSON.stringify(value));
    } catch {
      // Ignore storage quota errors
    }
  }

  function escapeHtml(text) {
    return String(text ?? "")
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;")
      .replace(/'/g, "&#39;");
  }

  const state = {
    tab: "home",
    selectedCategory: null,
    searchQuery: "",
    detailProductId: null,
    detailWeight: "100g",
    checkoutOpen: false,
    drawerOpen: false,
    modalInfo: null, // "notifications" | "support" | "install-guide"
    isOnline: navigator.onLine,
    deferredInstallPrompt: null,
    isStandalone: window.matchMedia("(display-mode: standalone)").matches || window.navigator.standalone === true,
    toast: "",
    toastTimer: null,
    cart: safeRead(STORAGE_KEYS.CART, []),
    wishlist: safeRead(STORAGE_KEYS.WISHLIST, []),
    orders: safeRead(STORAGE_KEYS.ORDERS, []),
    profile: safeRead(STORAGE_KEYS.PROFILE, {
      name: "",
      phone: "",
      addressLine: "",
      city: "",
      state: "",
      pinCode: ""
    })
  };

  const TABS = [
    { id: "home", label: "Home", icon: "M3 10.5L12 3l9 7.5V20a1 1 0 0 1-1 1h-5.5v-6h-5v6H4a1 1 0 0 1-1-1z" },
    { id: "categories", label: "Categories", icon: "M4 4h7v7H4zm9 0h7v7h-7zM4 13h7v7H4zm9 0h7v7h-7z" },
    { id: "wishlist", label: "Wishlist", icon: "M12 21s-7-4.35-9.33-8.36C.7 9.25 2.4 4.8 6.4 4.1A5.2 5.2 0 0 1 12 6.6 5.2 5.2 0 0 1 17.6 4.1c4 .7 5.7 5.15 3.73 8.54C19 16.65 12 21 12 21z" },
    { id: "cart", label: "Cart", icon: "M7 18a2 2 0 1 0 0 4 2 2 0 0 0 0-4zm10 0a2 2 0 1 0 0 4 2 2 0 0 0 0-4zM3 3h2l2.4 10.4a2 2 0 0 0 2 1.6h7.8a2 2 0 0 0 1.9-1.4L21 7H6.2" },
    { id: "profile", label: "Profile", icon: "M12 12a4.5 4.5 0 1 0-4.5-4.5A4.5 4.5 0 0 0 12 12zm0 2.5c-4.4 0-8 2.2-8 4.8V21h16v-1.7c0-2.6-3.6-4.8-8-4.8z" }
  ];

  function showToast(msg) {
    state.toast = msg;
    if (state.toastTimer) clearTimeout(state.toastTimer);
    render();
    state.toastTimer = setTimeout(() => {
      state.toast = "";
      render();
    }, 2600);
  }

  function getCartTotals() {
    let mrpSubtotal = 0;
    let discountedSubtotal = 0;
    let totalCount = 0;

    state.cart.forEach((item) => {
      mrpSubtotal += item.unitPrice * item.quantity;
      discountedSubtotal += item.unitDiscountPrice * item.quantity;
      totalCount += item.quantity;
    });

    const totalSavings = Math.max(0, mrpSubtotal - discountedSubtotal);
    const deliveryCharge = state.cart.length === 0 || discountedSubtotal >= STORE_CONFIG.freeDeliveryThreshold
      ? 0
      : STORE_CONFIG.deliveryCharge;
    const grandTotal = discountedSubtotal + deliveryCharge;

    return {
      items: state.cart,
      mrpSubtotal,
      discountedSubtotal,
      totalSavings,
      deliveryCharge,
      grandTotal,
      totalCount
    };
  }

  function addToCart(productId, weight = "100g") {
    const product = PRODUCTS.find((p) => p.id === productId);
    if (!product || product.stock <= 0) return;
    const { mrp, sale } = priceForWeight(product, weight);
    const id = `${product.id}_${weight}`;
    const existing = state.cart.find((item) => item.id === id);
    if (existing) {
      existing.quantity = Math.min(50, existing.quantity + 1);
    } else {
      state.cart.push({
        id,
        productId: product.id,
        productName: product.name,
        category: product.category,
        weight,
        unitPrice: mrp,
        unitDiscountPrice: sale,
        quantity: 1
      });
    }
    safeWrite(STORAGE_KEYS.CART, state.cart);
    showToast(`Added ${product.name} (${weight}) to cart`);
  }

  function updateCartQty(itemId, delta) {
    const idx = state.cart.findIndex((c) => c.id === itemId);
    if (idx < 0) return;
    const nextQty = state.cart[idx].quantity + delta;
    if (nextQty <= 0) {
      state.cart.splice(idx, 1);
    } else {
      state.cart[idx].quantity = Math.min(50, nextQty);
    }
    safeWrite(STORAGE_KEYS.CART, state.cart);
    render();
  }

  function toggleWishlist(productId) {
    const idx = state.wishlist.indexOf(productId);
    const product = PRODUCTS.find((p) => p.id === productId);
    if (idx >= 0) {
      state.wishlist.splice(idx, 1);
      showToast("Removed from wishlist");
    } else {
      state.wishlist.push(productId);
      showToast(`Saved ${product ? product.name : "spice"} to wishlist`);
    }
    safeWrite(STORAGE_KEYS.WISHLIST, state.wishlist);
  }

  async function triggerInstall() {
    if (state.deferredInstallPrompt) {
      state.deferredInstallPrompt.prompt();
      const { outcome } = await state.deferredInstallPrompt.userChoice;
      state.deferredInstallPrompt = null;
      if (outcome === "accepted") {
        showToast("Installing MASALA STORE on your phone!");
      }
      render();
    } else {
      state.modalInfo = "install-guide";
      render();
    }
  }

  function spiceBowlSvg(categoryName) {
    const meta = categoryMeta(categoryName);
    return `
      <svg viewBox="0 0 120 96" width="96" height="78" aria-hidden="true">
        <circle cx="60" cy="48" r="36" fill="rgba(255,255,255,0.48)"/>
        <circle cx="60" cy="48" r="30" fill="#B45309"/>
        <circle cx="60" cy="48" r="27" fill="#FDE68A"/>
        <circle cx="60" cy="48" r="23" fill="${escapeHtml(meta.accent)}"/>
        <circle cx="53" cy="41" r="8" fill="rgba(255,255,255,0.22)"/>
        <circle cx="68" cy="54" r="3.5" fill="rgba(0,0,0,0.14)"/>
      </svg>
    `;
  }

  function renderProductCard(product) {
    const meta = categoryMeta(product.category);
    const pct = discountPercent(product);
    const wished = state.wishlist.includes(product.id);
    const defaultWeight = product.weights[0] || "100g";
    const { mrp, sale } = priceForWeight(product, defaultWeight);

    return `
      <article class="product-card" data-product-id="${escapeHtml(product.id)}">
        <div class="product-art" data-open-detail="${escapeHtml(product.id)}" style="background: linear-gradient(135deg, ${meta.accent}22, ${meta.accent}4D);">
          ${pct > 0 ? `<span class="discount-tag">${pct}% OFF</span>` : ""}
          <button type="button" class="wishlist-fab" data-toggle-wish="${escapeHtml(product.id)}" aria-label="${wished ? "Remove from wishlist" : "Add to wishlist"}">
            <span>${wished ? "❤️" : "🤍"}</span>
          </button>
          ${spiceBowlSvg(product.category)}
          <span class="spice-badge" style="color:${meta.accent}">${escapeHtml(meta.badge)}</span>
        </div>
        <div class="product-body">
          <div class="product-cat">${escapeHtml(product.category)}</div>
          <h3 class="product-name" data-open-detail="${escapeHtml(product.id)}">${escapeHtml(product.name)}</h3>
          <div class="product-meta">
            <span>★ ${product.rating.toFixed(1)} (${product.reviewCount})</span>
            <span>${escapeHtml(defaultWeight)}</span>
          </div>
          <div class="price-row">
            <div>
              <div class="price-sale">₹${sale}</div>
              ${pct > 0 ? `<div class="price-mrp">₹${mrp}</div>` : ""}
            </div>
            <button type="button" class="add-btn" data-add-cart="${escapeHtml(product.id)}" data-weight="${escapeHtml(defaultWeight)}">+ ADD</button>
          </div>
        </div>
      </article>
    `;
  }

  function renderHomeView() {
    const q = state.searchQuery.trim().toLowerCase();
    const filtered = q
      ? PRODUCTS.filter((p) =>
          p.name.toLowerCase().includes(q) ||
          p.category.toLowerCase().includes(q) ||
          p.description.toLowerCase().includes(q)
        )
      : [];

    const hotDeals = PRODUCTS.filter((p) => p.sectionTag === "hot_deal");
    const bestSellers = PRODUCTS.filter((p) => p.sectionTag === "best_seller");
    const newArrivals = PRODUCTS.filter((p) => p.sectionTag === "new_arrival");
    const specialOffers = PRODUCTS.filter((p) => p.sectionTag === "special_offer");

    return `
      <div class="section-pad">
        <div class="search-wrap">
          <span class="search-icon">🔍</span>
          <input
            type="search"
            id="home-search-input"
            class="search-input"
            placeholder="Search Haldi, Kashmiri Mirchi, Garam Masala..."
            value="${escapeHtml(state.searchQuery)}"
            aria-label="Search spices"
          />
          ${state.searchQuery ? `<button type="button" class="search-clear" data-clear-search aria-label="Clear search">✕</button>` : ""}
        </div>

        ${q ? `
          <h2 class="section-title" style="margin-bottom:12px;">Search Results (${filtered.length})</h2>
        ` : `
          <div class="hero-card">
            <img src="./images/img_hero_spices.jpg" alt="Masala Store Fresh Indian Spices Banner" />
            <div class="hero-scrim">
              <span class="pill-badge">${escapeHtml(STORE_CONFIG.bannerMessage)}</span>
              <h1 class="hero-heading">Pure Spices,<br/>Better Taste</h1>
              <button type="button" class="btn-primary" data-goto-tab="categories">Shop Now →</button>
            </div>
          </div>
        `}
      </div>

      ${q ? (
        filtered.length === 0
          ? `<div class="section-pad"><div class="card-box">No spices matched "${escapeHtml(state.searchQuery)}". Try Haldi, Jeera, Elaichi, or Combo Packs.</div></div>`
          : `<div class="product-grid">${filtered.map(renderProductCard).join("")}</div>`
      ) : `
        <div class="section-header">
          <div>
            <h2 class="section-title">Spice Categories</h2>
          </div>
          <button type="button" class="text-action" data-goto-tab="categories">See All</button>
        </div>
        <div class="cat-row">
          ${CATEGORIES.map((c) => `
            <button type="button" class="cat-chip-item" data-pick-cat="${escapeHtml(c.name)}">
              <span class="cat-circle" style="background:${c.accent}26; color:${c.accent};">${escapeHtml(c.name.slice(0, 2).toUpperCase())}</span>
              <span class="cat-label">${escapeHtml(c.name)}</span>
            </button>
          `).join("")}
        </div>

        <div class="section-header">
          <div>
            <h2 class="section-title">Hot Deals</h2>
            <p class="section-subtitle">Freshly ground harvest discounts</p>
          </div>
        </div>
        <div class="shelf-row">${hotDeals.map(renderProductCard).join("")}</div>

        <div class="combo-banner" data-pick-cat="Combo Packs">
          <img src="./images/img_combo_banner.jpg" alt="Masala Dabba Combo Offers" />
          <div class="combo-scrim">
            <span style="color:#FBBF24;font-size:0.72rem;font-weight:800;">🏷️ COMBO SAVINGS</span>
            <strong style="font-size:1.12rem;">Masala Dabba & Kitchen Packs</strong>
            <span style="font-size:0.8rem;color:#E5E7EB;">Save up to ₹150 on curated spice sets</span>
          </div>
        </div>

        <div class="section-header">
          <div>
            <h2 class="section-title">Best Selling Products</h2>
            <p class="section-subtitle">Loved by Indian home kitchens</p>
          </div>
        </div>
        <div class="shelf-row">${bestSellers.map(renderProductCard).join("")}</div>

        <div class="section-header">
          <div>
            <h2 class="section-title">New Arrivals</h2>
            <p class="section-subtitle">Whole spices from single estates</p>
          </div>
        </div>
        <div class="shelf-row">${newArrivals.map(renderProductCard).join("")}</div>

        <div class="section-header">
          <div>
            <h2 class="section-title">Special Offers</h2>
            <p class="section-subtitle">Curated combos & festive blends</p>
          </div>
        </div>
        <div class="shelf-row">${specialOffers.map(renderProductCard).join("")}</div>

        <div class="section-pad" style="margin-top:20px;">
          <h2 class="section-title">Why Shop With MASALA STORE</h2>
          <div class="trust-grid">
            <div class="card-box">
              <strong>🚚 Free Delivery</strong>
              <p class="section-subtitle">Orders ₹${STORE_CONFIG.freeDeliveryThreshold}+</p>
            </div>
            <div class="card-box">
              <strong>🔒 Secure Pay</strong>
              <p class="section-subtitle">COD & UPI Ready</p>
            </div>
          </div>
          <button type="button" class="card-box" data-open-modal="support" style="width:100%;margin-top:10px;text-align:left;background:var(--soft-mint);border-color:var(--outline);">
            <strong>🎧 Owner-Direct Customer Support</strong>
            <p class="section-subtitle">${escapeHtml(STORE_CONFIG.supportPhone)} • ${escapeHtml(STORE_CONFIG.supportEmail)}</p>
          </button>
        </div>
      `}
    `;
  }

  function renderCategoriesView() {
    const q = state.searchQuery.trim().toLowerCase();
    const list = PRODUCTS.filter((p) => {
      const catOk = !state.selectedCategory || p.category.toLowerCase() === state.selectedCategory.toLowerCase();
      const qOk = !q || p.name.toLowerCase().includes(q) || p.category.toLowerCase().includes(q) || p.description.toLowerCase().includes(q);
      return catOk && qOk;
    });

    return `
      <div class="section-pad">
        <h2 class="section-title" style="margin-bottom:4px;">Browse All 12 Spice Categories</h2>
        <p class="section-subtitle" style="margin-bottom:12px;">Cold-ground powders, whole sabut spices & value combos</p>
        <div class="search-wrap">
          <span class="search-icon">🔍</span>
          <input
            type="search"
            id="cat-search-input"
            class="search-input"
            placeholder="Filter by spice name or category..."
            value="${escapeHtml(state.searchQuery)}"
          />
          ${state.searchQuery ? `<button type="button" class="search-clear" data-clear-search aria-label="Clear search">✕</button>` : ""}
        </div>
      </div>

      <div class="chip-scroll">
        <button type="button" class="filter-chip ${!state.selectedCategory ? "active" : ""}" data-filter-cat="">All (${PRODUCTS.length})</button>
        ${CATEGORIES.map((c) => `
          <button type="button" class="filter-chip ${state.selectedCategory === c.name ? "active" : ""}" data-filter-cat="${escapeHtml(c.name)}">${escapeHtml(c.name)}</button>
        `).join("")}
      </div>

      ${list.length === 0
        ? `<div class="section-pad"><div class="card-box">No spices found in this selection.</div></div>`
        : `<div class="product-grid">${list.map(renderProductCard).join("")}</div>`}
    `;
  }

  function renderWishlistView() {
    const items = PRODUCTS.filter((p) => state.wishlist.includes(p.id));
    if (items.length === 0) {
      return `
        <div class="section-pad">
          <div class="card-box" style="text-align:center;padding:28px 18px;">
            <div style="font-size:2.4rem;">❤️</div>
            <h2 style="margin:8px 0 6px;">Your Wishlist is Empty</h2>
            <p class="section-subtitle" style="margin-bottom:16px;">Tap the heart icon on any spice to save it here for quick reordering.</p>
            <button type="button" class="btn-primary" data-goto-tab="categories">Explore Spices</button>
          </div>
        </div>
      `;
    }
    return `
      <div class="section-pad" style="margin-bottom:12px;">
        <h2 class="section-title">My Wishlist (${items.length})</h2>
      </div>
      <div class="product-grid">${items.map(renderProductCard).join("")}</div>
    `;
  }

  function renderCartView() {
    const totals = getCartTotals();
    if (totals.items.length === 0) {
      return `
        <div class="section-pad">
          <div class="card-box" style="text-align:center;padding:24px 18px;">
            <img src="./images/img_empty_cart.jpg" alt="Empty Spice Basket" style="width:100%;max-width:260px;border-radius:16px;margin-bottom:12px;" />
            <h2 style="margin:6px 0;">Your spice basket is empty</h2>
            <p class="section-subtitle" style="margin-bottom:16px;">Add aromatic whole spices and freshly ground masalas to get started.</p>
            <button type="button" class="btn-primary" data-goto-tab="categories">Browse Spices</button>
          </div>
        </div>
      `;
    }

    return `
      <div class="section-pad" style="display:flex;flex-direction:column;gap:12px;">
        <h2 class="section-title">Shopping Cart (${totals.totalCount} items)</h2>
        ${totals.items.map((item) => `
          <div class="card-box" style="display:flex;justify-content:space-between;align-items:center;gap:12px;">
            <div style="min-width:0;flex:1;">
              <div class="product-cat">${escapeHtml(item.category)} • ${escapeHtml(item.weight)}</div>
              <strong style="display:block;margin:2px 0;">${escapeHtml(item.productName)}</strong>
              <div>
                <span class="price-sale">₹${item.unitDiscountPrice * item.quantity}</span>
                ${item.unitPrice > item.unitDiscountPrice ? `<span class="price-mrp" style="margin-left:6px;">₹${item.unitPrice * item.quantity}</span>` : ""}
              </div>
            </div>
            <div style="display:flex;flex-direction:column;align-items:flex-end;gap:6px;">
              <div class="qty-box">
                <button type="button" data-qty-id="${escapeHtml(item.id)}" data-qty-delta="-1" aria-label="Decrease quantity">−</button>
                <span>${item.quantity}</span>
                <button type="button" data-qty-id="${escapeHtml(item.id)}" data-qty-delta="1" aria-label="Increase quantity">+</button>
              </div>
              <button type="button" class="text-action" style="min-height:32px;font-size:0.78rem;" data-qty-id="${escapeHtml(item.id)}" data-qty-delta="-99">Remove</button>
            </div>
          </div>
        `).join("")}

        <div class="card-box">
          <h3 style="margin:0 0 10px;">Price Summary</h3>
          <div style="display:flex;justify-content:space-between;margin-bottom:6px;">
            <span>MRP Total</span><span>₹${totals.mrpSubtotal}</span>
          </div>
          <div style="display:flex;justify-content:space-between;margin-bottom:6px;color:var(--deep-green);font-weight:700;">
            <span>Masala Discount</span><span>−₹${totals.totalSavings}</span>
          </div>
          <div style="display:flex;justify-content:space-between;margin-bottom:8px;">
            <span>Delivery Charge</span>
            <span>${totals.deliveryCharge === 0 ? '<strong style="color:var(--deep-green)">FREE</strong>' : `₹${totals.deliveryCharge}`}</span>
          </div>
          <hr style="border:none;border-top:1px solid var(--outline);margin:8px 0;" />
          <div style="display:flex;justify-content:space-between;font-size:1.1rem;font-weight:800;">
            <span>Total Amount</span><span>₹${totals.grandTotal}</span>
          </div>
          <p class="section-subtitle" style="margin-top:6px;">
            ${totals.deliveryCharge === 0
              ? "Free home delivery applied!"
              : `Add ₹${STORE_CONFIG.freeDeliveryThreshold - totals.discountedSubtotal} more for Free Delivery.`}
          </p>
          <button type="button" class="btn-green" id="proceed-checkout-btn" style="width:100%;margin-top:12px;">Proceed to Checkout • ₹${totals.grandTotal}</button>
        </div>
      </div>
    `;
  }

  function renderProfileView() {
    return `
      <div class="section-pad" style="display:flex;flex-direction:column;gap:14px;">
        <div class="card-box" style="background:linear-gradient(135deg,#14532D,#166534);color:#FFFFFF;">
          <div style="display:flex;align-items:center;gap:12px;">
            <img src="./images/img_masala_emblem.jpg" alt="Masala Store" style="width:52px;height:52px;border-radius:14px;object-fit:cover;" />
            <div>
              <strong style="font-size:1.1rem;display:block;">MASALA STORE App</strong>
              <span style="font-size:0.82rem;opacity:0.9;">Pure Spices, Better Taste • Android PWA</span>
            </div>
          </div>
          <div style="margin-top:14px;display:flex;gap:8px;flex-wrap:wrap;">
            ${state.isStandalone
              ? `<span class="pill-badge" style="background:#DCFCE7;color:#14532D;">✓ Installed on Home Screen</span>`
              : `<button type="button" class="btn-primary" id="profile-install-btn">📲 Install App on Android Phone</button>`}
          </div>
        </div>

        <div class="card-box">
          <h3 style="margin:0 0 8px;">My Orders (${state.orders.length})</h3>
          ${state.orders.length === 0
            ? `<p class="section-subtitle">Orders placed in this browser are saved offline here for quick status reference.</p>`
            : state.orders.map((ord) => `
              <div style="border-top:1px solid var(--outline);padding:10px 0;">
                <div style="display:flex;justify-content:space-between;font-weight:700;">
                  <span>#${escapeHtml(ord.id)}</span>
                  <span style="color:var(--deep-green);">₹${ord.totalAmount}</span>
                </div>
                <div class="section-subtitle">${escapeHtml(ord.status)} • ${escapeHtml(ord.paymentMethod)} • ${escapeHtml(ord.city)}</div>
              </div>
            `).join("")}
        </div>

        <div class="card-box">
          <h3 style="margin:0 0 8px;">Customer Support & Owner Delivery</h3>
          <p class="section-subtitle" style="margin:0 0 6px;">Orders are personally packed and delivered directly by the MASALA STORE owner.</p>
          <p style="margin:0;font-weight:700;">${escapeHtml(STORE_CONFIG.supportPhone)} • ${escapeHtml(STORE_CONFIG.supportEmail)}</p>
        </div>
      </div>
    `;
  }

  function renderProductDetailModal() {
    if (!state.detailProductId) return "";
    const p = PRODUCTS.find((item) => item.id === state.detailProductId);
    if (!p) return "";
    const meta = categoryMeta(p.category);
    const pct = discountPercent(p);
    const { mrp, sale } = priceForWeight(p, state.detailWeight);
    const wished = state.wishlist.includes(p.id);

    return `
      <div class="modal-backdrop" data-close-detail>
        <div class="modal-card" onclick="event.stopPropagation()">
          <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:10px;">
            <span class="product-cat">${escapeHtml(p.category)}</span>
            <button type="button" class="icon-btn" data-close-detail aria-label="Close product details">✕</button>
          </div>
          <div style="height:170px;border-radius:16px;background:linear-gradient(135deg,${meta.accent}22,${meta.accent}4D);display:grid;place-items:center;position:relative;margin-bottom:14px;">
            ${spiceBowlSvg(p.category)}
            ${pct > 0 ? `<span class="discount-tag">${pct}% OFF</span>` : ""}
          </div>
          <h2 style="margin:0 0 6px;">${escapeHtml(p.name)}</h2>
          <div class="product-meta" style="margin-bottom:10px;">
            <span>★ ${p.rating.toFixed(1)} (${p.reviewCount} reviews)</span>
            <span style="color:var(--deep-green);font-weight:700;">In Stock (${p.stock})</span>
          </div>
          <p style="margin:0 0 14px;color:var(--stone);font-size:0.9rem;">${escapeHtml(p.description)}</p>

          <strong style="font-size:0.86rem;">Select Pack Weight</strong>
          <div style="display:flex;gap:8px;flex-wrap:wrap;margin:8px 0 14px;">
            ${p.weights.map((w) => `
              <button type="button" class="filter-chip ${state.detailWeight === w ? "active" : ""}" data-select-weight="${escapeHtml(w)}">${escapeHtml(w)}</button>
            `).join("")}
          </div>

          <div style="display:flex;align-items:baseline;gap:10px;margin-bottom:14px;">
            <span style="font-size:1.5rem;font-weight:800;color:var(--deep-green);">₹${sale}</span>
            ${pct > 0 ? `<span class="price-mrp" style="font-size:1rem;">₹${mrp}</span>` : ""}
          </div>

          <div style="display:flex;gap:10px;">
            <button type="button" class="btn-outline" data-toggle-wish="${escapeHtml(p.id)}" aria-label="Toggle wishlist">${wished ? "❤️ Saved" : "🤍 Save"}</button>
            <button type="button" class="btn-green" style="flex:1;" data-detail-add="${escapeHtml(p.id)}">Add to Cart</button>
          </div>
        </div>
      </div>
    `;
  }

  function renderCheckoutModal() {
    if (!state.checkoutOpen) return "";
    const totals = getCartTotals();
    return `
      <div class="modal-backdrop" data-close-checkout>
        <div class="modal-card" onclick="event.stopPropagation()">
          <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:8px;">
            <h2 style="margin:0;">Checkout (₹${totals.grandTotal})</h2>
            <button type="button" class="icon-btn" data-close-checkout aria-label="Close checkout">✕</button>
          </div>
          <form id="checkout-form" style="display:flex;flex-direction:column;gap:10px;">
            <label>Full Name<input class="form-field" name="name" required value="${escapeHtml(state.profile.name)}" placeholder="e.g., Priya Sharma" /></label>
            <label>Mobile Number<input class="form-field" name="phone" type="tel" required minlength="10" value="${escapeHtml(state.profile.phone)}" placeholder="10-digit mobile number" /></label>
            <label>Delivery Address<input class="form-field" name="addressLine" required value="${escapeHtml(state.profile.addressLine)}" placeholder="House no., Street, Landmark" /></label>
            <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px;">
              <label>City<input class="form-field" name="city" required value="${escapeHtml(state.profile.city)}" /></label>
              <label>PIN Code<input class="form-field" name="pinCode" required pattern="[0-9]{6}" value="${escapeHtml(state.profile.pinCode)}" /></label>
            </div>
            <label>State<input class="form-field" name="state" required value="${escapeHtml(state.profile.state)}" /></label>
            <label>Payment Method
              <select class="form-field" name="paymentMethod">
                <option value="Cash on Delivery (COD)">Cash on Delivery (COD)</option>
                <option value="UPI on Delivery">UPI on Owner Delivery</option>
              </select>
            </label>
            <button type="submit" class="btn-green" style="margin-top:6px;">Confirm Order • ₹${totals.grandTotal}</button>
          </form>
        </div>
      </div>
    `;
  }

  function renderInfoModal() {
    if (!state.modalInfo) return "";
    let title = "";
    let body = "";
    if (state.modalInfo === "notifications") {
      title = "Masala Store Updates";
      body = `
        <p>• ${escapeHtml(STORE_CONFIG.bannerMessage)}</p>
        <p>• Install MASALA STORE via Chrome's <strong>Add to Home screen</strong> for offline spice browsing.</p>
      `;
    } else if (state.modalInfo === "support") {
      title = "Customer Support";
      body = `
        <p><strong>Phone:</strong> ${escapeHtml(STORE_CONFIG.supportPhone)}</p>
        <p><strong>Email:</strong> ${escapeHtml(STORE_CONFIG.supportEmail)}</p>
        <p>Direct shop-owner delivery & spice freshness guarantee.</p>
      `;
    } else {
      title = "Install on Android Chrome";
      body = `
        <ol style="padding-left:18px;margin:0;display:flex;flex-direction:column;gap:8px;">
          <li>Open your deployed <strong>HTTPS URL</strong> in <strong>Google Chrome</strong> on Android.</li>
          <li>Tap the <strong>⋮ Menu</strong> in the top-right corner of Chrome.</li>
          <li>Select <strong>Add to home screen</strong> or <strong>Install app</strong>.</li>
          <li>Tap <strong>Install</strong> to add the MASALA STORE icon directly to your phone.</li>
        </ol>
      `;
    }
    return `
      <div class="modal-backdrop" data-close-modal>
        <div class="modal-card" onclick="event.stopPropagation()">
          <h2 style="margin:0 0 10px;">${title}</h2>
          <div style="font-size:0.92rem;line-height:1.5;">${body}</div>
          <div style="text-align:right;margin-top:16px;">
            <button type="button" class="btn-primary" data-close-modal>Close</button>
          </div>
        </div>
      </div>
    `;
  }

  function renderDrawer() {
    if (!state.drawerOpen) return "";
    return `
      <div class="drawer-backdrop" data-close-drawer>
        <nav class="drawer-panel" onclick="event.stopPropagation()" aria-label="Store menu">
          <div class="brand-lockup" style="margin-bottom:16px;">
            <img src="./images/img_masala_emblem.jpg" alt="Masala Store" class="brand-emblem" />
            <div>
              <div class="brand-title">MASALA STORE</div>
              <div class="brand-tagline">Pure Spices, Better Taste</div>
            </div>
          </div>
          <hr style="border:none;border-top:1px solid var(--outline);margin:10px 0;" />
          <div style="display:flex;flex-direction:column;gap:4px;">
            <button type="button" class="btn-outline" style="justify-content:flex-start;border:none;" data-drawer-tab="categories">📦 All 12 Spice Categories</button>
            <button type="button" class="btn-outline" style="justify-content:flex-start;border:none;" data-drawer-tab="cart">🛒 Shopping Cart</button>
            <button type="button" class="btn-outline" style="justify-content:flex-start;border:none;" data-drawer-tab="wishlist">❤️ My Wishlist</button>
            <button type="button" class="btn-outline" style="justify-content:flex-start;border:none;" data-open-modal="support">🎧 Customer Support</button>
            <button type="button" class="btn-outline" style="justify-content:flex-start;border:none;" id="drawer-install-btn">📲 Install Android App</button>
          </div>
        </nav>
      </div>
    `;
  }

  function renderNavItems(cartCount) {
    return TABS.map((t) => `
      <button type="button" class="nav-item ${state.tab === t.id ? "active" : ""}" data-goto-tab="${t.id}" aria-label="${t.label}">
        <svg viewBox="0 0 24 24" width="22" height="22" fill="${state.tab === t.id ? "currentColor" : "none"}" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
          <path d="${t.icon}"/>
        </svg>
        <span>${t.label}</span>
        ${t.id === "cart" && cartCount > 0 ? `<span class="nav-badge">${cartCount}</span>` : ""}
      </button>
    `).join("");
  }

  function render() {
    const root = document.getElementById("app");
    if (!root) return;

    const activeElementId = document.activeElement && document.activeElement.id;
    const selectionStart = document.activeElement && typeof document.activeElement.selectionStart === "number"
      ? document.activeElement.selectionStart
      : null;

    const totals = getCartTotals();
    let contentHtml = "";
    if (state.tab === "home") contentHtml = renderHomeView();
    else if (state.tab === "categories") contentHtml = renderCategoriesView();
    else if (state.tab === "wishlist") contentHtml = renderWishlistView();
    else if (state.tab === "cart") contentHtml = renderCartView();
    else contentHtml = renderProfileView();

    root.innerHTML = `
      <header class="topbar">
        <div class="topbar-left">
          <button type="button" class="icon-btn" id="open-drawer-btn" aria-label="Open menu">☰</button>
          <div class="brand-lockup">
            <img src="./images/img_masala_emblem.jpg" alt="Masala Store logo" class="brand-emblem" />
            <div>
              <div class="brand-title">MASALA STORE</div>
              <div class="brand-tagline">Pure Spices, Better Taste</div>
            </div>
          </div>
        </div>
        <div style="display:flex;align-items:center;">
          <button type="button" class="icon-btn" data-open-modal="notifications" aria-label="Notifications">🔔</button>
          <button type="button" class="icon-btn" data-goto-tab="profile" aria-label="Profile">👤</button>
        </div>
      </header>

      ${!state.isStandalone && state.deferredInstallPrompt ? `
        <div class="install-banner">
          <span>Install <strong>MASALA STORE</strong> on your Android home screen</span>
          <button type="button" class="install-banner-btn" id="banner-install-btn">Install App</button>
        </div>
      ` : ""}

      ${!state.isOnline ? `
        <div class="offline-banner">
          <span>⚠️ You are offline. Cached spice catalog, wishlist, and cart remain available.</span>
        </div>
      ` : ""}

      <div class="workspace">
        <aside class="nav-rail" aria-label="Primary navigation">
          ${renderNavItems(totals.totalCount)}
        </aside>
        <main class="main-content">${contentHtml}</main>
      </div>

      <nav class="bottom-nav" aria-label="Bottom navigation">
        ${renderNavItems(totals.totalCount)}
      </nav>

      ${renderDrawer()}
      ${renderProductDetailModal()}
      ${renderCheckoutModal()}
      ${renderInfoModal()}
      ${state.toast ? `<div class="toast" role="status">${escapeHtml(state.toast)}</div>` : ""}
    `;

    bindEvents();

    if (activeElementId === "home-search-input" || activeElementId === "cat-search-input") {
      const input = document.getElementById(activeElementId);
      if (input) {
        input.focus();
        if (selectionStart !== null) {
          input.setSelectionRange(selectionStart, selectionStart);
        }
      }
    }
  }

  function bindEvents() {
    const homeInput = document.getElementById("home-search-input");
    if (homeInput) {
      homeInput.addEventListener("input", (e) => {
        state.searchQuery = e.target.value;
        render();
      });
    }

    const catInput = document.getElementById("cat-search-input");
    if (catInput) {
      catInput.addEventListener("input", (e) => {
        state.searchQuery = e.target.value;
        render();
      });
    }

    document.querySelectorAll("[data-clear-search]").forEach((el) => {
      el.addEventListener("click", () => {
        state.searchQuery = "";
        render();
      });
    });

    document.querySelectorAll("[data-goto-tab]").forEach((el) => {
      el.addEventListener("click", () => {
        state.tab = el.getAttribute("data-goto-tab");
        render();
      });
    });

    document.querySelectorAll("[data-pick-cat]").forEach((el) => {
      el.addEventListener("click", () => {
        state.selectedCategory = el.getAttribute("data-pick-cat");
        state.tab = "categories";
        render();
      });
    });

    document.querySelectorAll("[data-filter-cat]").forEach((el) => {
      el.addEventListener("click", () => {
        const val = el.getAttribute("data-filter-cat");
        state.selectedCategory = val || null;
        render();
      });
    });

    document.querySelectorAll("[data-add-cart]").forEach((el) => {
      el.addEventListener("click", (e) => {
        e.stopPropagation();
        addToCart(el.getAttribute("data-add-cart"), el.getAttribute("data-weight") || "100g");
      });
    });

    document.querySelectorAll("[data-toggle-wish]").forEach((el) => {
      el.addEventListener("click", (e) => {
        e.stopPropagation();
        toggleWishlist(el.getAttribute("data-toggle-wish"));
      });
    });

    document.querySelectorAll("[data-open-detail]").forEach((el) => {
      el.addEventListener("click", () => {
        const id = el.getAttribute("data-open-detail");
        const prod = PRODUCTS.find((p) => p.id === id);
        state.detailProductId = id;
        state.detailWeight = prod && prod.weights[0] ? prod.weights[0] : "100g";
        render();
      });
    });

    document.querySelectorAll("[data-close-detail]").forEach((el) => {
      el.addEventListener("click", () => {
        state.detailProductId = null;
        render();
      });
    });

    document.querySelectorAll("[data-select-weight]").forEach((el) => {
      el.addEventListener("click", () => {
        state.detailWeight = el.getAttribute("data-select-weight");
        render();
      });
    });

    document.querySelectorAll("[data-detail-add]").forEach((el) => {
      el.addEventListener("click", () => {
        addToCart(el.getAttribute("data-detail-add"), state.detailWeight);
      });
    });

    document.querySelectorAll("[data-qty-id]").forEach((el) => {
      el.addEventListener("click", () => {
        updateCartQty(el.getAttribute("data-qty-id"), Number(el.getAttribute("data-qty-delta")));
      });
    });

    const checkoutBtn = document.getElementById("proceed-checkout-btn");
    if (checkoutBtn) {
      checkoutBtn.addEventListener("click", () => {
        state.checkoutOpen = true;
        render();
      });
    }

    document.querySelectorAll("[data-close-checkout]").forEach((el) => {
      el.addEventListener("click", () => {
        state.checkoutOpen = false;
        render();
      });
    });

    const checkoutForm = document.getElementById("checkout-form");
    if (checkoutForm) {
      checkoutForm.addEventListener("submit", (e) => {
        e.preventDefault();
        const fd = new FormData(checkoutForm);
        const totals = getCartTotals();
        const profile = {
          name: String(fd.get("name") || "").trim(),
          phone: String(fd.get("phone") || "").trim(),
          addressLine: String(fd.get("addressLine") || "").trim(),
          city: String(fd.get("city") || "").trim(),
          state: String(fd.get("state") || "").trim(),
          pinCode: String(fd.get("pinCode") || "").trim()
        };
        const order = {
          id: `MS${Date.now().toString().slice(-6)}`,
          status: "Order Confirmed (Owner Delivery)",
          paymentMethod: String(fd.get("paymentMethod") || "Cash on Delivery (COD)"),
          totalAmount: totals.grandTotal,
          city: profile.city,
          createdAt: new Date().toISOString()
        };
        state.profile = profile;
        state.orders.unshift(order);
        state.cart = [];
        state.checkoutOpen = false;
        state.tab = "profile";
        safeWrite(STORAGE_KEYS.PROFILE, state.profile);
        safeWrite(STORAGE_KEYS.ORDERS, state.orders);
        safeWrite(STORAGE_KEYS.CART, state.cart);
        showToast(`Order #${order.id} confirmed!`);
      });
    }

    const drawerBtn = document.getElementById("open-drawer-btn");
    if (drawerBtn) {
      drawerBtn.addEventListener("click", () => {
        state.drawerOpen = true;
        render();
      });
    }

    document.querySelectorAll("[data-close-drawer]").forEach((el) => {
      el.addEventListener("click", () => {
        state.drawerOpen = false;
        render();
      });
    });

    document.querySelectorAll("[data-drawer-tab]").forEach((el) => {
      el.addEventListener("click", () => {
        state.drawerOpen = false;
        state.tab = el.getAttribute("data-drawer-tab");
        render();
      });
    });

    document.querySelectorAll("[data-open-modal]").forEach((el) => {
      el.addEventListener("click", () => {
        state.drawerOpen = false;
        state.modalInfo = el.getAttribute("data-open-modal");
        render();
      });
    });

    document.querySelectorAll("[data-close-modal]").forEach((el) => {
      el.addEventListener("click", () => {
        state.modalInfo = null;
        render();
      });
    });

    ["banner-install-btn", "profile-install-btn", "drawer-install-btn"].forEach((id) => {
      const btn = document.getElementById(id);
      if (btn) {
        btn.addEventListener("click", () => {
          state.drawerOpen = false;
          triggerInstall();
        });
      }
    });
  }

  window.addEventListener("beforeinstallprompt", (e) => {
    e.preventDefault();
    state.deferredInstallPrompt = e;
    render();
  });

  window.addEventListener("appinstalled", () => {
    state.deferredInstallPrompt = null;
    state.isStandalone = true;
    showToast("MASALA STORE installed!");
  });

  window.addEventListener("online", () => {
    state.isOnline = true;
    render();
  });

  window.addEventListener("offline", () => {
    state.isOnline = false;
    render();
  });

  if ("serviceWorker" in navigator) {
    window.addEventListener("load", () => {
      navigator.serviceWorker.register("./sw.js").catch(() => {});
    });
  }

  if (window.location.hash === "#categories") state.tab = "categories";
  if (window.location.hash === "#cart") state.tab = "cart";

  render();
})();
