const { onRequest } = require("firebase-functions/v2/https");
const admin = require("firebase-admin");
const crypto = require("crypto");

admin.initializeApp();

const FIRESTORE_DATABASE_ID =
  process.env.FIRESTORE_DATABASE_ID ||
  "ai-studio-android-masalast-fae82c5f-d40f-48b6-b542-76b3b50624c3";

const db = admin.firestore();
db.settings({ databaseId: FIRESTORE_DATABASE_ID });

async function authenticateRequest(req) {
  const authHeader = req.headers.authorization || "";
  if (!authHeader.startsWith("Bearer ")) {
    throw new Error("Missing Authorization Bearer token");
  }
  const idToken = authHeader.slice(7).trim();
  return admin.auth().verifyIdToken(idToken);
}

exports.createRazorpayOrder = onRequest(
  { secrets: ["RAZORPAY_KEY_ID", "RAZORPAY_KEY_SECRET"] },
  async (req, res) => {
    if (req.method !== "POST") {
      res.status(405).json({ error: "Method Not Allowed" });
      return;
    }
    try {
      const decoded = await authenticateRequest(req);
      const { orderId } = req.body || {};
      if (!orderId || typeof orderId !== "string") {
        res.status(400).json({ error: "Valid orderId is required" });
        return;
      }

      const orderRef = db.collection("orders").doc(orderId);
      const orderSnap = await orderRef.get();
      if (!orderSnap.exists) {
        res.status(404).json({ error: "Order not found" });
        return;
      }
      const orderData = orderSnap.data();
      if (orderData.userId !== decoded.uid) {
        res.status(403).json({ error: "Forbidden" });
        return;
      }

      // Compute authoritative amount from Firestore order document
      const amountInPaise = Math.round(Number(orderData.totalAmount) * 100);
      if (!Number.isFinite(amountInPaise) || amountInPaise < 100) {
        res.status(400).json({ error: "Invalid order total amount" });
        return;
      }

      const keyId = process.env.RAZORPAY_KEY_ID;
      const keySecret = process.env.RAZORPAY_KEY_SECRET;
      const basicAuth = Buffer.from(`${keyId}:${keySecret}`).toString("base64");

      const rzpRes = await fetch("https://api.razorpay.com/v1/orders", {
        method: "POST",
        headers: {
          Authorization: `Basic ${basicAuth}`,
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          amount: amountInPaise,
          currency: "INR",
          receipt: orderId,
        }),
      });

      if (!rzpRes.ok) {
        const text = await rzpRes.text();
        res.status(502).json({ error: `Razorpay order creation failed: ${text}` });
        return;
      }

      const rzpOrder = await rzpRes.json();
      await orderRef.update({
        razorpayOrderId: rzpOrder.id,
        updatedAt: admin.firestore.FieldValue.serverTimestamp(),
      });

      res.status(200).json({
        razorpayOrderId: rzpOrder.id,
        amountInPaise,
        currency: "INR",
        keyId,
      });
    } catch (err) {
      res.status(401).json({ error: err.message || "Unauthorized" });
    }
  }
);

exports.verifyRazorpayPayment = onRequest(
  { secrets: ["RAZORPAY_KEY_SECRET"] },
  async (req, res) => {
    if (req.method !== "POST") {
      res.status(405).json({ error: "Method Not Allowed" });
      return;
    }
    try {
      const decoded = await authenticateRequest(req);
      const { orderId, razorpayOrderId, razorpayPaymentId, razorpaySignature } =
        req.body || {};

      if (!orderId || !razorpayOrderId || !razorpayPaymentId || !razorpaySignature) {
        res.status(400).json({ verified: false, paymentStatus: "FAILED", message: "Missing verification parameters" });
        return;
      }

      const orderRef = db.collection("orders").doc(orderId);
      const orderSnap = await orderRef.get();
      if (!orderSnap.exists) {
        res.status(404).json({ verified: false, paymentStatus: "FAILED", message: "Order not found" });
        return;
      }
      const orderData = orderSnap.data();
      if (orderData.userId !== decoded.uid) {
        res.status(403).json({ verified: false, paymentStatus: "FAILED", message: "Forbidden" });
        return;
      }
      if (orderData.razorpayOrderId !== razorpayOrderId) {
        res.status(400).json({ verified: false, paymentStatus: "FAILED", message: "Razorpay order mismatch" });
        return;
      }

      const expectedSignature = crypto
        .createHmac("sha256", process.env.RAZORPAY_KEY_SECRET)
        .update(`${razorpayOrderId}|${razorpayPaymentId}`)
        .digest("hex");

      const expectedBuf = Buffer.from(expectedSignature, "utf8");
      const actualBuf = Buffer.from(String(razorpaySignature), "utf8");
      const signatureValid =
        expectedBuf.length === actualBuf.length &&
        crypto.timingSafeEqual(expectedBuf, actualBuf);

      if (!signatureValid) {
        await orderRef.update({
          paymentStatus: "FAILED",
          updatedAt: admin.firestore.FieldValue.serverTimestamp(),
        });
        res.status(400).json({
          verified: false,
          paymentStatus: "FAILED",
          message: "Invalid Razorpay payment signature",
        });
        return;
      }

      await orderRef.update({
        paymentStatus: "VERIFIED_PAID",
        razorpayPaymentId,
        updatedAt: admin.firestore.FieldValue.serverTimestamp(),
      });

      const paymentSnap = await db
        .collection("payments")
        .where("orderId", "==", orderId)
        .limit(1)
        .get();

      if (!paymentSnap.empty) {
        await paymentSnap.docs[0].ref.update({
          status: "VERIFIED_PAID",
          razorpayOrderId,
          razorpayPaymentId,
          verifiedByServer: true,
          updatedAt: admin.firestore.FieldValue.serverTimestamp(),
        });
      }

      res.status(200).json({
        verified: true,
        paymentStatus: "VERIFIED_PAID",
        message: "Payment verified via HMAC-SHA256",
      });
    } catch (err) {
      res.status(401).json({
        verified: false,
        paymentStatus: "FAILED",
        message: err.message || "Verification error",
      });
    }
  }
);
