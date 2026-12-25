package kz.mealbook.app

import android.annotation.SuppressLint
import android.webkit.*
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.room.withTransaction
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kz.mealbook.app.data.*
import kz.mealbook.app.domain.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream

// Calls run on WebView's bridge thread. Only bundled assets can reach this object.
class CookbookBridge(private val db: MealDatabase) {
    @JavascriptInterface
    fun savedIds(): String = runBlocking {
        JSONArray(db.dao().saved().first().map { it.id }.filter { it.startsWith("local-plus-") }
            .map { it.removePrefix("local-plus-") }).toString()
    }

    @JavascriptInterface
    fun update(raw: String, enabled: Boolean): Boolean = runCatching {
        require(raw.length <= 40000)
        val obj = JSONObject(raw)
        val key = obj.getString("id")
        require(key.matches(Regex("[0-9]{1,16}")))
        val parts = obj.getJSONArray("parts")
        require(parts.length() in 1..80)
        val meal = Meal(
            id = "local-plus-$key",
            name = obj.getString("name").take(100),
            instructions = obj.getString("steps").take(6000),
            photo = if (key.length <= 5) "file:///android_asset/$key.jpg" else "",
            category = "MealBook",
            ingredients = List(parts.length()) { i ->
                val row = parts.getJSONArray(i)
                Ingredient(row.getString(0).take(100), row.getString(1).take(50))
            }
        )
        runBlocking {
            db.withTransaction {
                val dao = db.dao()
                val previous = dao.find(meal.id)?.meal()
                if (enabled) {
                    dao.insert(meal.entity())
                    dao.updateJson(meal.id, meal.entity().json)
                }
                dao.markSaved(meal.id, enabled)
                ShoppingGenerator.generate(listOfNotNull(previous, meal)).forEach { dao.uncheck(it.key) }
            }
        }
        true
    }.getOrDefault(false)
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun Kitchen(db: MealDatabase, close: () -> Unit) {
    var browser by remember { mutableStateOf<WebView?>(null) }
    DisposableEffect(Unit) { onDispose {
        browser?.removeJavascriptInterface("Cookbook")
        browser?.destroy()
    } }
    BackHandler { close() }
    Column(Modifier.fillMaxSize().systemBarsPadding()) {
        TextButton(onClick = close) { Text("← MealBook  /  TheMealDB") }
        AndroidView(modifier = Modifier.fillMaxWidth().weight(1f), factory = { ctx ->
            WebView(ctx).apply {
                browser = this
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                webChromeClient = WebChromeClient()
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = true
                    override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse {
                        val path = request.url.path.orEmpty().removePrefix("/")
                        if (request.url.host == "appassets.androidplatform.net" &&
                            path.matches(Regex("[a-zA-Z0-9_-]+[.](html|css|js|jpg|png|webmanifest)"))) {
                            val mime = when (path.substringAfterLast('.')) {
                                "html" -> "text/html"
                                "css" -> "text/css"
                                "js" -> "application/javascript"
                                "png" -> "image/png"
                                "jpg" -> "image/jpeg"
                                else -> "application/manifest+json"
                            }
                            val stream = runCatching { ctx.assets.open(path) }.getOrNull()
                            if (stream != null) return WebResourceResponse(mime, "UTF-8", stream)
                        }
                        return WebResourceResponse("text/plain","UTF-8",ByteArrayInputStream(byteArrayOf()))
                    }
                }
                addJavascriptInterface(CookbookBridge(db), "Cookbook")
                loadUrl("https://appassets.androidplatform.net/index.html")
            }
        })
    }
}
