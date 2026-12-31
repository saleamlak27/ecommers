package com.example.ui

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.StoreProduct
import org.json.JSONArray
import org.json.JSONObject

class StoreJsBridge(
    private val onProductSelectedCb: (productId: String, imageDataUrl: String) -> Unit,
    private val onAddToCartCb: (productId: String) -> Unit,
    private val onToggleFavoriteCb: (productId: String) -> Unit,
    private val onOpenCheckoutCb: () -> Unit,
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onProductSelected(productId: String, imageDataUrl: String?) {
        mainHandler.post { onProductSelectedCb(productId, imageDataUrl.orEmpty()) }
    }

    @JavascriptInterface
    fun onAddToCart(productId: String) {
        mainHandler.post { onAddToCartCb(productId) }
    }

    @JavascriptInterface
    fun onToggleFavorite(productId: String) {
        mainHandler.post { onToggleFavoriteCb(productId) }
    }

    @JavascriptInterface
    fun onOpenCheckout() {
        mainHandler.post { onOpenCheckoutCb() }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun Store3DWebView(
    products: List<StoreProduct>,
    favoriteIds: Set<String>,
    cartCount: Int,
    cartTotalEtb: Double,
    commands: kotlinx.coroutines.flow.Flow<StoreCommand>,
    onProductSelected: (productId: String, imageDataUrl: String) -> Unit,
    onAddToCart: (productId: String) -> Unit,
    onToggleFavorite: (productId: String) -> Unit,
    onOpenCheckout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var pageLoaded by remember { mutableStateOf(false) }

    val htmlContent = remember(context) {
        try {
            context.assets.open("store3d.html").bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (_: Exception) {
            "<html><body><p style='font-family:sans-serif;padding:24px'>Unable to load 3D scene. Switch to Catalog view.</p></body></html>"
        }
    }

    val bridge = remember {
        StoreJsBridge(
            onProductSelectedCb = onProductSelected,
            onAddToCartCb = onAddToCart,
            onToggleFavoriteCb = onToggleFavorite,
            onOpenCheckoutCb = onOpenCheckout,
        )
    }

    LaunchedEffect(pageLoaded, products) {
        if (!pageLoaded) return@LaunchedEffect
        val arr = JSONArray()
        products.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("amharicName", p.amharicName)
                    put("price", p.price)
                    put("oldPrice", p.oldPrice)
                }
            )
        }
        val quoted = JSONObject.quote(arr.toString())
        webViewRef?.evaluateJavascript("window.Store3D && window.Store3D.syncCatalog($quoted);", null)
    }

    LaunchedEffect(pageLoaded, favoriteIds) {
        if (!pageLoaded) return@LaunchedEffect
        val arr = JSONArray()
        favoriteIds.forEach { arr.put(it) }
        val quoted = JSONObject.quote(arr.toString())
        webViewRef?.evaluateJavascript("window.Store3D && window.Store3D.setFavorites($quoted);", null)
    }

    LaunchedEffect(pageLoaded, cartCount, cartTotalEtb) {
        if (!pageLoaded) return@LaunchedEffect
        webViewRef?.evaluateJavascript(
            "window.Store3D && window.Store3D.setCartCount($cartCount, $cartTotalEtb);",
            null,
        )
    }

    LaunchedEffect(pageLoaded, commands) {
        if (!pageLoaded) return@LaunchedEffect
        commands.collect { cmd ->
            val js = when (cmd) {
                is StoreCommand.GoCategory -> "window.Store3D && window.Store3D.goCategory(${JSONObject.quote(cmd.categoryId)});"
                is StoreCommand.GoProduct -> "window.Store3D && window.Store3D.goProduct(${JSONObject.quote(cmd.productId)});"
                StoreCommand.GoCounter -> "window.Store3D && window.Store3D.goCounter();"
                StoreCommand.ResetView -> "window.Store3D && window.Store3D.resetView();"
                StoreCommand.CompleteCheckout -> "window.Store3D && window.Store3D.completeCheckout();"
            }
            webViewRef?.evaluateJavascript(js, null)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                removeJavascriptInterface("AndroidBridge")
                stopLoading()
                destroy()
            }
            webViewRef = null
        }
    }

    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { ctx ->
            WebView(ctx).apply {
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    allowFileAccess = false
                    allowContentAccess = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    mediaPlaybackRequiresUserGesture = true
                    loadWithOverviewMode = true
                    useWideViewPort = true
                }
                addJavascriptInterface(bridge, "AndroidBridge")
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        pageLoaded = true
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: WebResourceError?,
                    ) {
                        // Ignore non-fatal CDN asset warnings cleanly
                    }
                }
                loadDataWithBaseURL(
                    "https://appassets.androidplatform.net/",
                    htmlContent,
                    "text/html",
                    "UTF-8",
                    null,
                )
                webViewRef = this
            }
        },
    )
}
