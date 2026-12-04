package com.example.data.remote

import com.example.BuildConfig
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class CreateRazorpayOrderRequest(
  val orderId: String,
  val amountInPaise: Long,
  val currency: String = "INR"
)

@JsonClass(generateAdapter = true)
data class CreateRazorpayOrderResponse(
  val razorpayOrderId: String,
  val amountInPaise: Long,
  val currency: String,
  val keyId: String
)

@JsonClass(generateAdapter = true)
data class VerifyRazorpayPaymentRequest(
  val orderId: String,
  val razorpayOrderId: String,
  val razorpayPaymentId: String,
  val razorpaySignature: String
)

@JsonClass(generateAdapter = true)
data class VerifyRazorpayPaymentResponse(
  val verified: Boolean,
  val paymentStatus: String,
  val message: String
)

interface PaymentVerificationApi {
  @POST("createRazorpayOrder")
  suspend fun createRazorpayOrder(
    @Header("Authorization") bearerToken: String,
    @Body request: CreateRazorpayOrderRequest
  ): CreateRazorpayOrderResponse

  @POST("verifyRazorpayPayment")
  suspend fun verifyRazorpayPayment(
    @Header("Authorization") bearerToken: String,
    @Body request: VerifyRazorpayPaymentRequest
  ): VerifyRazorpayPaymentResponse
}

object PaymentGatewayClient {
  val baseUrl: String
    get() = BuildConfig.PAYMENT_VERIFICATION_BASE_URL.trim().let {
      if (it.endsWith("/")) it else "$it/"
    }

  val razorpayKeyId: String
    get() = BuildConfig.RAZORPAY_KEY_ID.trim()

  val isConfigured: Boolean
    get() = baseUrl.startsWith("https://") &&
      !baseUrl.contains("unconfigured.invalid") &&
      razorpayKeyId.isNotBlank() &&
      razorpayKeyId != "rzp_test_placeholder"

  private val moshi: Moshi by lazy {
    Moshi.Builder()
      .addLast(KotlinJsonAdapterFactory())
      .build()
  }

  private val okHttpClient: OkHttpClient by lazy {
    val logger = HttpLoggingInterceptor().apply {
      level = HttpLoggingInterceptor.Level.BASIC
    }
    OkHttpClient.Builder()
      .connectTimeout(20, TimeUnit.SECONDS)
      .readTimeout(25, TimeUnit.SECONDS)
      .addInterceptor(logger)
      .build()
  }

  fun createApi(): PaymentVerificationApi {
    return Retrofit.Builder()
      .baseUrl(baseUrl)
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(PaymentVerificationApi::class.java)
  }
}
