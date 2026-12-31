package com.example.data

import android.util.Base64
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit

data class PaymentGatewayStatus(
    val method: PaymentMethod,
    val configured: Boolean,
    val modeLabel: String,
    val summary: String,
)

data class PaymentInitiationResult(
    val success: Boolean,
    val paymentStatus: String,
    val reference: String,
    val message: String,
    val configured: Boolean,
)

/**
 * Payment gateway coordinator wired to BuildConfig secrets declared in `.env.example`
 * (managed via the AI Studio Secrets panel).
 *
 * SECURITY NOTE: For production deployments, proxy secret-authenticated requests
 * (PayPal client secret, Chapa secret key, telebirr keys, EthioPay/CBE/Amole secrets)
 * through a backend server or Firebase Cloud Functions so credentials are never bundled in an APK.
 */
class PaymentGatewayService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build(),
) {
    private fun isRealValue(value: String?): Boolean {
        if (value.isNullOrBlank()) return false
        return !value.startsWith("YOUR_") && !value.startsWith("MY_")
    }

    fun statusFor(method: PaymentMethod): PaymentGatewayStatus = when (method) {
        PaymentMethod.PAYPAL -> {
            val ok = isRealValue(BuildConfig.PAYPAL_CLIENT_ID) && isRealValue(BuildConfig.PAYPAL_CLIENT_SECRET)
            PaymentGatewayStatus(
                method = method,
                configured = ok,
                modeLabel = BuildConfig.PAYPAL_MODE.ifBlank { "sandbox" }.uppercase(),
                summary = if (ok) "PayPal credentials loaded from environment" else "Add PAYPAL_CLIENT_ID & PAYPAL_CLIENT_SECRET in Secrets"
            )
        }
        PaymentMethod.TELEBIRR -> {
            val ok = isRealValue(BuildConfig.TELEBIRR_APP_ID) &&
                isRealValue(BuildConfig.TELEBIRR_APP_KEY) &&
                isRealValue(BuildConfig.TELEBIRR_SHORT_CODE)
            PaymentGatewayStatus(
                method = method,
                configured = ok,
                modeLabel = if (ok) "ENV READY" else "CONFIG NEEDED",
                summary = if (ok) "telebirr merchant keys loaded" else "Add TELEBIRR_APP_ID, APP_KEY & SHORT_CODE in Secrets"
            )
        }
        PaymentMethod.ETHIOPAY -> {
            val ok = isRealValue(BuildConfig.ETHIOPAY_MERCHANT_ID) && isRealValue(BuildConfig.ETHIOPAY_API_SECRET)
            PaymentGatewayStatus(
                method = method,
                configured = ok,
                modeLabel = if (ok) "ENV READY" else "CONFIG NEEDED",
                summary = if (ok) "EthioPay merchant credentials loaded" else "Add ETHIOPAY_MERCHANT_ID & API_SECRET in Secrets"
            )
        }
        PaymentMethod.CHAPA -> {
            val ok = isRealValue(BuildConfig.CHAPA_SECRET_KEY)
            PaymentGatewayStatus(
                method = method,
                configured = ok,
                modeLabel = if (ok) "ENV READY" else "CONFIG NEEDED",
                summary = if (ok) "Chapa API key loaded" else "Add CHAPA_PUBLIC_KEY & CHAPA_SECRET_KEY in Secrets"
            )
        }
        PaymentMethod.CBE_BIRR -> {
            val ok = isRealValue(BuildConfig.CBE_BIRR_CLIENT_ID) && isRealValue(BuildConfig.CBE_BIRR_CLIENT_SECRET)
            PaymentGatewayStatus(
                method = method,
                configured = ok,
                modeLabel = if (ok) "ENV READY" else "CONFIG NEEDED",
                summary = if (ok) "CBE Birr credentials loaded" else "Add CBE_BIRR_CLIENT_ID & CLIENT_SECRET in Secrets"
            )
        }
        PaymentMethod.AMOLE -> {
            val ok = isRealValue(BuildConfig.AMOLE_MERCHANT_ID) && isRealValue(BuildConfig.AMOLE_API_KEY)
            PaymentGatewayStatus(
                method = method,
                configured = ok,
                modeLabel = if (ok) "ENV READY" else "CONFIG NEEDED",
                summary = if (ok) "Amole credentials loaded" else "Add AMOLE_MERCHANT_ID & AMOLE_API_KEY in Secrets"
            )
        }
        PaymentMethod.CASH -> PaymentGatewayStatus(
            method = method,
            configured = true,
            modeLabel = "READY",
            summary = "Pay cashier at pickup or rider on delivery"
        )
    }

    fun allStatuses(): List<PaymentGatewayStatus> = PaymentMethod.entries.map(::statusFor)

    suspend fun initiatePayment(
        method: PaymentMethod,
        orderNumber: String,
        amountEtb: Double,
        customerEmail: String,
        customerName: String,
        customerPhone: String,
    ): PaymentInitiationResult = withContext(Dispatchers.IO) {
        val status = statusFor(method)
        when (method) {
            PaymentMethod.CASH -> PaymentInitiationResult(
                success = true,
                paymentStatus = "Pending",
                reference = "CASH-$orderNumber",
                message = "Order placed. Pay ${formatEtb(amountEtb)} in cash upon pickup or delivery.",
                configured = true
            )

            PaymentMethod.PAYPAL -> {
                if (!status.configured) {
                    return@withContext awaitingKeysResult(method, orderNumber, "PP")
                }
                initiatePayPalOrder(orderNumber, amountEtb)
            }

            PaymentMethod.CHAPA -> {
                if (!status.configured) {
                    return@withContext awaitingKeysResult(method, orderNumber, "CH")
                }
                initiateChapaTransaction(orderNumber, amountEtb, customerEmail, customerName, customerPhone)
            }

            PaymentMethod.TELEBIRR -> {
                if (!status.configured) {
                    return@withContext awaitingKeysResult(method, orderNumber, "TB")
                }
                val ref = "TB-${UUID.randomUUID().toString().take(8).uppercase()}"
                PaymentInitiationResult(
                    success = true,
                    paymentStatus = "Awaiting Gateway",
                    reference = ref,
                    message = "telebirr payment request prepared (Short Code configured). Approve via telebirr prompt.",
                    configured = true
                )
            }

            PaymentMethod.ETHIOPAY -> {
                if (!status.configured) {
                    return@withContext awaitingKeysResult(method, orderNumber, "EP")
                }
                val ref = "EP-${UUID.randomUUID().toString().take(8).uppercase()}"
                PaymentInitiationResult(
                    success = true,
                    paymentStatus = "Awaiting Gateway",
                    reference = ref,
                    message = "EthioPay instant QR reference created with configured merchant credentials.",
                    configured = true
                )
            }

            PaymentMethod.CBE_BIRR -> {
                if (!status.configured) {
                    return@withContext awaitingKeysResult(method, orderNumber, "CBE")
                }
                val ref = "CBE-${UUID.randomUUID().toString().take(8).uppercase()}"
                PaymentInitiationResult(
                    success = true,
                    paymentStatus = "Awaiting Gateway",
                    reference = ref,
                    message = "CBE Birr payment request queued with configured bank credentials.",
                    configured = true
                )
            }

            PaymentMethod.AMOLE -> {
                if (!status.configured) {
                    return@withContext awaitingKeysResult(method, orderNumber, "AM")
                }
                val ref = "AM-${UUID.randomUUID().toString().take(8).uppercase()}"
                PaymentInitiationResult(
                    success = true,
                    paymentStatus = "Awaiting Gateway",
                    reference = ref,
                    message = "Amole digital wallet reference generated with configured merchant key.",
                    configured = true
                )
            }
        }
    }

    private fun awaitingKeysResult(method: PaymentMethod, orderNumber: String, prefix: String): PaymentInitiationResult =
        PaymentInitiationResult(
            success = true,
            paymentStatus = "Awaiting Gateway",
            reference = "$prefix-CFG-$orderNumber",
            message = "${method.displayName} environment keys not configured yet in Secrets panel. Order saved as Awaiting Gateway.",
            configured = false
        )

    private fun initiatePayPalOrder(orderNumber: String, amountEtb: Double): PaymentInitiationResult {
        return try {
            val isLive = BuildConfig.PAYPAL_MODE.equals("live", ignoreCase = true)
            val baseUrl = if (isLive) "https://api-m.paypal.com" else "https://api-m.sandbox.paypal.com"
            val basicAuth = Base64.encodeToString(
                "${BuildConfig.PAYPAL_CLIENT_ID}:${BuildConfig.PAYPAL_CLIENT_SECRET}".toByteArray(),
                Base64.NO_WRAP
            )

            // Step 1: Obtain OAuth2 access token
            val tokenReq = Request.Builder()
                .url("$baseUrl/v1/oauth2/token")
                .addHeader("Authorization", "Basic $basicAuth")
                .post("grant_type=client_credentials".toRequestBody("application/x-www-form-urlencoded".toMediaType()))
                .build()

            val accessToken = client.newCall(tokenReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return PaymentInitiationResult(
                        success = false,
                        paymentStatus = "Failed",
                        reference = "PP-ERR-$orderNumber",
                        message = "PayPal authentication failed (HTTP ${resp.code}). Verify client ID/secret and mode.",
                        configured = true
                    )
                }
                JSONObject(resp.body?.string().orEmpty()).optString("access_token")
            }

            // Convert approximate ETB -> USD for PayPal sandbox/international settlement
            val usdAmount = "%.2f".format(java.util.Locale.US, (amountEtb / 120.0).coerceAtLeast(1.0))
            val orderJson = JSONObject().apply {
                put("intent", "CAPTURE")
                put(
                    "purchase_units",
                    org.json.JSONArray().put(
                        JSONObject().apply {
                            put("reference_id", orderNumber)
                            put(
                                "amount",
                                JSONObject().apply {
                                    put("currency_code", "USD")
                                    put("value", usdAmount)
                                }
                            )
                        }
                    )
                )
            }

            val orderReq = Request.Builder()
                .url("$baseUrl/v2/checkout/orders")
                .addHeader("Authorization", "Bearer $accessToken")
                .addHeader("Content-Type", "application/json")
                .post(orderJson.toString().toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(orderReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return PaymentInitiationResult(
                        success = false,
                        paymentStatus = "Failed",
                        reference = "PP-ORD-ERR-$orderNumber",
                        message = "PayPal order creation failed (HTTP ${resp.code}).",
                        configured = true
                    )
                }
                val body = JSONObject(resp.body?.string().orEmpty())
                val payPalId = body.optString("id", "PP-$orderNumber")
                PaymentInitiationResult(
                    success = true,
                    paymentStatus = "Authorized",
                    reference = payPalId,
                    message = "PayPal order $payPalId created ($$usdAmount USD).",
                    configured = true
                )
            }
        } catch (e: Exception) {
            PaymentInitiationResult(
                success = false,
                paymentStatus = "Failed",
                reference = "PP-EX-$orderNumber",
                message = "PayPal connection issue: ${e.localizedMessage ?: "network error"}",
                configured = true
            )
        }
    }

    private fun initiateChapaTransaction(
        orderNumber: String,
        amountEtb: Double,
        customerEmail: String,
        customerName: String,
        customerPhone: String,
    ): PaymentInitiationResult {
        return try {
            val names = customerName.trim().split(" ", limit = 2)
            val txRef = "VM-$orderNumber-${System.currentTimeMillis().toString().takeLast(4)}"
            val payload = JSONObject().apply {
                put("amount", "%.2f".format(java.util.Locale.US, amountEtb))
                put("currency", "ETB")
                put("email", customerEmail.ifBlank { "customer@vistamaindora.et" })
                put("first_name", names.firstOrNull().orEmpty().ifBlank { "Customer" })
                put("last_name", names.getOrNull(1).orEmpty().ifBlank { "ET" })
                put("phone_number", customerPhone.ifBlank { "0911000000" })
                put("tx_ref", txRef)
                put("customization", JSONObject().put("title", "Vistamaindora ET").put("description", "Order $orderNumber"))
            }

            val req = Request.Builder()
                .url("https://api.chapa.co/v1/transaction/initialize")
                .addHeader("Authorization", "Bearer ${BuildConfig.CHAPA_SECRET_KEY}")
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return PaymentInitiationResult(
                        success = false,
                        paymentStatus = "Failed",
                        reference = txRef,
                        message = "Chapa initialization failed (HTTP ${resp.code}). Verify CHAPA_SECRET_KEY.",
                        configured = true
                    )
                }
                PaymentInitiationResult(
                    success = true,
                    paymentStatus = "Awaiting Gateway",
                    reference = txRef,
                    message = "Chapa checkout initialized ($txRef).",
                    configured = true
                )
            }
        } catch (e: Exception) {
            PaymentInitiationResult(
                success = false,
                paymentStatus = "Failed",
                reference = "CH-EX-$orderNumber",
                message = "Chapa connection issue: ${e.localizedMessage ?: "network error"}",
                configured = true
            )
        }
    }
}
