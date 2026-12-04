const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const ADMIN_UID = "admin_789";
const ADMIN_EMAIL = "sonu25032004@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(ms = 5000) {
  return new Date(Date.now() - ms);
}

function futureDate(ms = 60000) {
  return new Date(Date.now() + ms);
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: denied all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("products").where("active", "==", true).get());
  await assertFails(unauthDb.collection("orders").where("userId", "==", ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("cart").get()
  );
});

test("Admin email spoofing test: unverified admin email is rejected", async () => {
  const spoofDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();

  await assertFails(
    spoofDb.collection("products").doc("haldi_1").set({
      name: "Salem Haldi",
      category: "Haldi Powder",
      description: "Pure turmeric",
      price: 120,
      discountPrice: 99,
      weights: ["100g", "200g"],
      stock: 50,
      rating: 4.8,
      reviewCount: 10,
      imageUrl: "preset:haldi",
      sectionTag: "hot_deal",
      active: true,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Verified admin: can create/update products, store_config, and list customers", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  await assertSucceeds(
    adminDb.collection("products").doc("haldi_1").set({
      name: "Salem Haldi Powder",
      category: "Haldi Powder",
      description: "High-curcumin Lakadong & Salem turmeric",
      price: 150,
      discountPrice: 120,
      weights: ["100g", "200g", "500g", "1kg"],
      stock: 40,
      rating: 4.9,
      reviewCount: 24,
      imageUrl: "preset:haldi",
      sectionTag: "hot_deal",
      active: true,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    })
  );

  await assertSucceeds(
    adminDb.collection("products").doc("haldi_1").update({
      discountPrice: 110,
      stock: 35,
      updatedAt: pastDate(),
    })
  );

  await assertSucceeds(
    adminDb.collection("store_config").doc("settings").set({
      deliveryCharge: 40,
      freeDeliveryThreshold: 499,
      supportPhone: "+91 98765 43210",
      supportEmail: "support@masalastore.in",
      bannerMessage: "Free delivery on orders above ₹499",
      updatedAt: pastDate(),
    })
  );

  // Customer cannot modify products or store_config
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("products").doc("haldi_1").update({
      price: 1,
      updatedAt: pastDate(),
    })
  );
  await assertFails(
    aliceDb.collection("store_config").doc("settings").update({
      deliveryCharge: 0,
      updatedAt: pastDate(),
    })
  );

  // Customer filtered active products query succeeds, unfiltered fails
  await assertSucceeds(
    aliceDb.collection("products").where("active", "==", true).get()
  );
  await assertFails(aliceDb.collection("products").get());
});

test("User profile isolation and role escalation prevention", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "Alice Sharma",
      email: "alice@example.com",
      phone: "9876543210",
      photoUrl: "",
      role: "customer",
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    })
  );

  // Self-escalation to admin on create or update must fail
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      name: "Bob",
      email: "bob@example.com",
      phone: "",
      photoUrl: "",
      role: "admin",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: pastDate(),
    })
  );

  // Valid partial profile update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      name: "Alice S.",
      phone: "9988776655",
      updatedAt: pastDate(),
    })
  );

  // Bob cannot read Alice's profile or list users
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
});

test("Addresses, Cart, and Wishlist owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("addresses")
      .doc("addr_1")
      .set({
        userId: ALICE_UID,
        fullName: "Alice Sharma",
        phone: "9876543210",
        addressLine: "42 Spice Market Road",
        city: "Jaipur",
        state: "Rajasthan",
        pinCode: "302001",
        label: "Home",
        defaultAddress: true,
        createdAt: pastDate(10000),
        updatedAt: pastDate(10000),
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cart")
      .doc("haldi_1_100g")
      .set({
        userId: ALICE_UID,
        productId: "haldi_1",
        productName: "Salem Haldi Powder",
        category: "Haldi Powder",
        weight: "100g",
        unitPrice: 150,
        unitDiscountPrice: 120,
        quantity: 2,
        imageUrl: "preset:haldi",
        createdAt: pastDate(10000),
        updatedAt: pastDate(10000),
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cart")
      .doc("haldi_1_100g")
      .update({
        quantity: 3,
        updatedAt: pastDate(),
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("wishlist")
      .doc("haldi_1")
      .set({
        userId: ALICE_UID,
        productId: "haldi_1",
        productName: "Salem Haldi Powder",
        category: "Haldi Powder",
        price: 150,
        discountPrice: 120,
        imageUrl: "preset:haldi",
        createdAt: pastDate(),
      })
  );

  // Bob denied Alice's private subcollections
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("cart").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("addresses").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("wishlist").get()
  );
});

test("Orders & Payments: COD/Razorpay security, admin status progression, no client-forged VERIFIED_PAID", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  const baseOrder = {
    userId: ALICE_UID,
    customerName: "Alice Sharma",
    customerEmail: "alice@example.com",
    customerPhone: "9876543210",
    addressLine: "42 Spice Market Road",
    city: "Jaipur",
    state: "Rajasthan",
    pinCode: "302001",
    items: [
      {
        productId: "haldi_1",
        productName: "Salem Haldi Powder",
        weight: "200g",
        quantity: 2,
        unitPrice: 220,
      },
    ],
    subtotal: 440,
    discountAmount: 40,
    deliveryCharge: 40,
    totalAmount: 440,
    paymentMethod: "COD",
    paymentStatus: "PENDING_COD",
    razorpayOrderId: "",
    razorpayPaymentId: "",
    orderStatus: "PLACED",
    deliveryNote: "Leave at gate",
    createdAt: pastDate(10000),
    updatedAt: pastDate(10000),
  };

  // Valid COD order succeeds
  await assertSucceeds(aliceDb.collection("orders").doc("ord_1").set(baseOrder));

  // Client attempting to forge VERIFIED_PAID on create fails
  await assertFails(
    aliceDb.collection("orders").doc("ord_forged").set({
      ...baseOrder,
      paymentMethod: "RAZORPAY_UPI",
      paymentStatus: "VERIFIED_PAID",
      razorpayOrderId: "order_fake",
      razorpayPaymentId: "pay_fake",
    })
  );

  // Client future timestamp fails
  await assertFails(
    aliceDb.collection("orders").doc("ord_future").set({
      ...baseOrder,
      createdAt: futureDate(),
      updatedAt: futureDate(),
    })
  );

  // Customer filtered query succeeds, unfiltered list fails
  await assertSucceeds(
    aliceDb.collection("orders").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("orders").get());

  // Cross-user read/update fails
  await assertFails(bobDb.collection("orders").doc("ord_1").get());
  await assertFails(
    bobDb.collection("orders").doc("ord_1").update({
      orderStatus: "CANCELLED",
      updatedAt: pastDate(),
    })
  );

  // Customer cannot mark their own order DELIVERED
  await assertFails(
    aliceDb.collection("orders").doc("ord_1").update({
      orderStatus: "DELIVERED",
      updatedAt: pastDate(),
    })
  );

  // Admin can list all orders and update order status
  await assertSucceeds(adminDb.collection("orders").get());
  await assertSucceeds(
    adminDb.collection("orders").doc("ord_1").update({
      orderStatus: "OUT_FOR_DELIVERY",
      updatedAt: pastDate(),
    })
  );

  // Payment record cannot be marked verifiedByServer=true by client
  await assertFails(
    aliceDb.collection("payments").doc("pay_1").set({
      orderId: "ord_1",
      userId: ALICE_UID,
      amount: 440,
      currency: "INR",
      method: "RAZORPAY_UPI",
      status: "VERIFIED_PAID",
      razorpayOrderId: "order_123",
      razorpayPaymentId: "pay_123",
      verifiedByServer: true,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("payments").doc("pay_1").set({
      orderId: "ord_1",
      userId: ALICE_UID,
      amount: 440,
      currency: "INR",
      method: "COD",
      status: "PENDING_COD",
      razorpayOrderId: "",
      razorpayPaymentId: "",
      verifiedByServer: false,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});
