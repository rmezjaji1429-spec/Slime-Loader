package com.slimeloader.app.ui

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

private const val CATALOG_URL = "https://raw.githubusercontent.com/rmezjaji1429-spec/sweft-mods/main/mods.json"
private const val MAX_DOWNLOAD_BYTES = 64L * 1024 * 1024

internal data class StoreMod(val name: String, val author: String, val description: String, val url: String)

private fun open(url: String): HttpURLConnection {
    require(url.startsWith("https://")) { "الرابط غير آمن" }
    val connection = URL(url).openConnection() as HttpURLConnection
    connection.connectTimeout = 15000
    connection.readTimeout = 30000
    connection.useCaches = false
    if (connection.responseCode != 200) {
        val code = connection.responseCode
        connection.disconnect()
        error("رد الخادم $code")
    }
    return connection
}

private fun loadCatalog(): List<StoreMod> {
    val text = open(CATALOG_URL).inputStream.bufferedReader().use { it.readText() }
    val array = JSONArray(text)
    return (0 until array.length()).map { index ->
        val item = array.getJSONObject(index)
        StoreMod(item.optString("name"), item.optString("by"), item.optString("desc"), item.optString("url"))
    }
}

/** Downloads a package to the cache; the caller imports and deletes it. */
internal fun downloadToCache(context: Context, url: String): File {
    val file = File.createTempFile("store-", ".zip", context.cacheDir)
    try {
        open(url).inputStream.use { input ->
            file.outputStream().use { output ->
                val buffer = ByteArray(8192)
                var total = 0L
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    total += read
                    require(total <= MAX_DOWNLOAD_BYTES) { "الملف أكبر من 64 ميغابايت" }
                    output.write(buffer, 0, read)
                }
            }
        }
        return file
    } catch (error: Throwable) {
        file.delete()
        throw error
    }
}

@Composable
internal fun StorePage(busy: Boolean, message: String, onDownload: (StoreMod) -> Unit) {
    var mods by remember { mutableStateOf<List<StoreMod>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var attempt by remember { mutableStateOf(0) }
    LaunchedEffect(attempt) {
        failed = false
        val result = withContext(Dispatchers.IO) { runCatching { loadCatalog() } }
        result.onSuccess { mods = it }.onFailure { failed = true }
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("متجر المودات", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        if (message.isNotEmpty()) Text(message, color = Color(0xFFFFC857), fontSize = 12.sp)
        val list = mods
        if (failed) {
            Text("تعذر تحميل المتجر، تأكد من الإنترنت.", color = Color(0xFF9BB2C0), fontSize = 12.sp)
            OutlinedButton(onClick = { attempt++ }) { Text("إعادة المحاولة") }
        } else if (list == null) {
            CircularProgressIndicator()
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(list) { mod ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF102638)), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(mod.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(mod.author, color = Color(0xFF45D7E8), fontSize = 11.sp)
                            Text(mod.description, color = Color(0xFF9BB2C0), fontSize = 12.sp)
                            Button(onClick = { onDownload(mod) }, enabled = !busy && mod.url.isNotBlank()) {
                                Text(if (mod.url.isBlank()) "الرابط قريباً" else "تحميل")
                            }
                        }
                    }
                }
            }
        }
    }
}
