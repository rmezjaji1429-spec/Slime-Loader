package com.slimeloader.app.ui

import android.net.Uri
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.slimeloader.app.runtime.NativeEngine
import com.slimeloader.app.runtime.bridge.AndroidMessengerBridgeTransport
import com.slimeloader.app.runtime.bridge.BridgeProtocol

private val Navy = Color(0xFF071522)
private val Panel = Color(0xFF102638)
private val PanelLight = Color(0xFF17364A)
private val Cyan = Color(0xFF45D7E8)
private val Gold = Color(0xFFFFC857)
private val Muted = Color(0xFF9BB2C0)

private enum class Page(val label: String) {
    Home("الرئيسية"), Mods("المودات"), Store("المتجر"),
    Logs("السجل"), Settings("الإعدادات")
}

@Composable
fun SlimeLoaderApp() {
    var page by remember { mutableStateOf(Page.Home) }
    val context = LocalContext.current
    var gameInfo by remember { mutableStateOf(checkTerrariaInstall(context)) }
    val engineStatus = remember { runCatching { org.json.JSONObject(NativeEngine.status()) } }
    val prefs = remember { context.getSharedPreferences("slime_loader", android.content.Context.MODE_PRIVATE) }
    var selectedMods by remember { mutableStateOf(prefs.getStringSet("mods", emptySet())!!.map { Uri.parse(it) }) }
    var logs by remember { mutableStateOf(prefs.getString("logs", "تم تشغيل Slime Loader.") ?: "تم تشغيل Slime Loader.") }
    var modLabels by remember { mutableStateOf(runCatching { val obj = org.json.JSONObject(prefs.getString("mod_labels", "{}") ?: "{}"); buildMap { val keys = obj.keys(); while (keys.hasNext()) { val key = keys.next(); put(key, obj.optString(key)) } } }.getOrDefault(emptyMap())) }
    LaunchedEffect(selectedMods) { prefs.edit().putStringSet("mods", selectedMods.map { it.toString() }.toSet()).apply() }
    LaunchedEffect(logs) { prefs.edit().putString("logs", logs.take(5000)).apply() }
    LaunchedEffect(modLabels) { val obj = org.json.JSONObject(); modLabels.forEach { (key, value) -> obj.put(key, value) }; prefs.edit().putString("mod_labels", obj.toString()).apply() }
    fun addLog(message: String) { logs = (message + "\n" + logs).take(5000) }
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var bridgeBusy by remember { mutableStateOf(false) }
    var bridgeStatus by remember { mutableStateOf("لم يتم اختبار الاتصال بعد") }
    fun testManagedBridge() {
        if (bridgeBusy) return
        bridgeBusy = true
        scope.launch {
            val result = runCatching {
                AndroidMessengerBridgeTransport(context).exchange(
                    AndroidMessengerBridgeTransport.newRequest(BridgeProtocol.OP_HELLO)
                )
            }
            bridgeStatus = result.fold(
                { response -> if (response.ok) "متصل: " + response.payload else "رفض الاتصال: " + response.errorCode },
                { error -> "غير متصل: " + (error.message ?: error.javaClass.simpleName) }
            )
            addLog("اختبار جسر C#: " + bridgeStatus)
            bridgeBusy = false
        }
    }
    fun addInstalled(installed: InstalledMod) {
        modLabels = modLabels + (installed.uri.toString() to installed.label)
        selectedMods = (selectedMods + installed.uri).distinct()
        addLog("تم تثبيت الحزمة محليًا: ${installed.label}")
    }
    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            busy = true
            scope.launch {
                uris.forEach { uri ->
                    val (result, name) = withContext(Dispatchers.IO) {
                        installModPackage(context, uri) to runCatching { getDisplayName(context, uri) }.getOrDefault("الملف")
                    }
                    result.onSuccess { addInstalled(it) }
                        .onFailure { addLog("تعذر تثبيت $name: ${it.message ?: "حزمة غير صالحة"}") }
                }
                busy = false
            }
        }
    }
    var storeMessage by remember { mutableStateOf("") }
    fun downloadMod(mod: StoreMod) {
        busy = true
        storeMessage = "جاري تنزيل ${mod.name}..."
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val file = downloadToCache(context, mod.url)
                    try { installModPackage(context, Uri.fromFile(file)).getOrThrow() } finally { file.delete() }
                }
            }
            result.onSuccess { addInstalled(it); storeMessage = "تمت إضافة ${mod.name} إلى مكتبتك" }
                .onFailure { storeMessage = "تعذر تنزيل ${mod.name}: ${it.message ?: "خطأ غير معروف"}"; addLog(storeMessage) }
            busy = false
        }
    }

    Scaffold(
        containerColor = Navy,
        bottomBar = {
            NavigationBar(containerColor = Panel) {
                val items = listOf(
                    Page.Home to Icons.Default.Home,
                    Page.Mods to Icons.Default.Extension,
                    Page.Store to Icons.Default.ShoppingCart,
                    Page.Logs to Icons.Default.Terminal,
                    Page.Settings to Icons.Default.Settings
                )
                items.forEach { (item, icon) ->
                    NavigationBarItem(
                        selected = page == item,
                        onClick = { page = item },
                        icon = { Icon(icon, contentDescription = item.label) },
                        label = { Text(item.label, fontSize = 10.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Cyan,
                            selectedTextColor = Cyan,
                            indicatorColor = Color(0xFF1B4053),
                            unselectedIconColor = Muted,
                            unselectedTextColor = Muted
                        )
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PixelSlime()
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("SLIME LOADER", color = Cyan, fontSize = 21.sp, fontWeight = FontWeight.Black)
                    Text("TERRARIA MOBILE", color = Muted, fontSize = 10.sp, letterSpacing = 2.sp)
                }
            }
            Spacer(Modifier.height(22.dp))

            when (page) {
                Page.Home -> HomePage(selectedMods.size, gameInfo, engineStatus, bridgeStatus, bridgeBusy, ::testManagedBridge) { gameInfo = checkTerrariaInstall(context) }
                Page.Mods -> ModsPage(
                    mods = selectedMods,
                    busy = busy,
                    fileName = { uri -> modLabels[uri.toString()] ?: getDisplayName(context, uri) },
                    onPick = { picker.launch(arrayOf("*/*")) },
                    onRemove = { uri -> selectedMods = selectedMods.filterNot { it == uri }; removeInstalledPackage(uri); modLabels = modLabels - uri.toString(); addLog("تم حذف الحزمة من المكتبة المحلية.") }
                )
                Page.Logs -> LogsPage(logs = logs, onClear = { logs = "تم مسح السجل." })
                Page.Settings -> SettingsPage(modCount = selectedMods.size)
                Page.Store -> StorePage(busy = busy, message = storeMessage, onDownload = { downloadMod(it) })
            }
        }
    }
}



private data class TerrariaInstallInfo(
    val installed: Boolean,
    val versionName: String? = null
)

private fun checkTerrariaInstall(context: android.content.Context): TerrariaInstallInfo {
    val packageName = "com.and.games505.TerrariaPaid"
    return try {
        val packageInfo = context.packageManager.getPackageInfo(packageName, 0)
        TerrariaInstallInfo(installed = true, versionName = packageInfo.versionName)
    } catch (_: android.content.pm.PackageManager.NameNotFoundException) {
        TerrariaInstallInfo(installed = false)
    } catch (_: Exception) {
        TerrariaInstallInfo(installed = false)
    }
}

private data class InstalledMod(val uri: Uri, val label: String)

private fun installModPackage(context: android.content.Context, uri: Uri): Result<InstalledMod> = runCatching {
    val filename = getDisplayName(context, uri)
    if (filename.lowercase().endsWith(".tmod")) {
        return@runCatching inspectAndStoreTmod(context, uri)
    }
    require(filename.lowercase().endsWith(".bl") || filename.lowercase().endsWith(".bmod") || filename.lowercase().endsWith(".zip")) {
        "الصيغة غير مدعومة؛ اختر .bl أو .bmod أو .zip أو .tmod"
    }

    val modsRoot = java.io.File(context.filesDir, "mods")
    require(modsRoot.exists() || modsRoot.mkdirs()) { "تعذر إنشاء مجلد المودات" }
    val staging = java.io.File(modsRoot, ".staging-${java.util.UUID.randomUUID()}")
    require(staging.mkdirs()) { "تعذر تجهيز مساحة التثبيت" }

    try {
        var manifestText: String? = null
        var manifestRelativePath: String? = null
        var hasMainScript = false
        var fileCount = 0
        var totalBytes = 0L
        val buffer = ByteArray(8192)

        val input = context.contentResolver.openInputStream(uri) ?: error("تعذر فتح الملف")
        java.util.zip.ZipInputStream(input).use { stream ->
            var entry = stream.nextEntry
            while (entry != null) {
                fileCount++
                require(fileCount <= 2000) { "الحزمة تحتوي على ملفات كثيرة جدًا" }

                val rawName = entry.name
                require(rawName.isNotBlank() && !rawName.startsWith("/") && !rawName.startsWith("\\") && !rawName.contains('\\') && !rawName.contains(':') && !rawName.contains('\u0000')) {
                    "مسار ملف غير آمن داخل الحزمة"
                }
                val segments = rawName.removeSuffix("/").split('/')
                require(segments.none { it == ".." || it == "." || it.isBlank() }) { "الحزمة تحتوي على مسار غير آمن" }

                val target = java.io.File(staging, rawName).canonicalFile
                val stagingPrefix = staging.canonicalPath + java.io.File.separator
                require(target.canonicalPath.startsWith(stagingPrefix) || target.canonicalFile == staging.canonicalFile) {
                    "مسار ملف خارج مجلد الحزمة"
                }

                if (entry.isDirectory) {
                    require(target.mkdirs() || target.isDirectory) { "تعذر إنشاء مجلد داخل الحزمة" }
                } else {
                    target.parentFile?.let { require(it.mkdirs() || it.isDirectory) { "تعذر إنشاء مجلد ملف" } }
                    val isManifest = rawName == "manifest.json" ||
                        (segments.size == 2 && segments.last() == "manifest.json")
                    val isMain = rawName == "content/main.js" ||
                        (segments.size >= 3 && segments.takeLast(2) == listOf("content", "main.js"))
                    java.io.FileOutputStream(target).use { output ->
                        var entryBytes = 0L
                        while (true) {
                            val count = stream.read(buffer)
                            if (count < 0) break
                            entryBytes += count
                            totalBytes += count
                            require(entryBytes <= 32L * 1024 * 1024) { "أحد ملفات الحزمة أكبر من 32 ميغابايت" }
                            require(totalBytes <= 128L * 1024 * 1024) { "حجم الحزمة بعد فك الضغط يتجاوز 128 ميغابايت" }
                            if (isManifest) {
                                require(entryBytes <= 512L * 1024) { "ملف manifest.json أكبر من الحد المسموح" }
                            }
                            output.write(buffer, 0, count)
                        }
                    }
                    if (isManifest && manifestText == null) {
                        manifestText = target.readText(Charsets.UTF_8)
                        manifestRelativePath = rawName
                    }
                    if (isMain) hasMainScript = true
                }
                stream.closeEntry()
                entry = stream.nextEntry
            }
        }

        val json = org.json.JSONObject(manifestText ?: error("لم يتم العثور على manifest.json"))
        val uid = json.optString("uid")
        val id = json.optString("id")
        val name = json.optString("name")
        val version = json.optString("version")
        val formatVersion = json.optInt("blVersion", -1)
        require(uid.matches(Regex("(?i)[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}"))) { "معرّف uid غير صالح" }
        require(id.matches(Regex("[A-Za-z][A-Za-z0-9_]{0,63}"))) { "معرّف id غير صالح" }
        require(name.isNotBlank() && name.length <= 120) { "اسم المود غير صالح" }
        require(version.isNotBlank() && version.length <= 40) { "رقم إصدار المود غير صالح" }
        require(formatVersion == 3) { "صيغة الحزمة غير مدعومة؛ المطلوب blVersion 3" }

        val destination = java.io.File(modsRoot, uid)
        if (destination.exists()) require(destination.deleteRecursively()) { "تعذر استبدال النسخة المحلية السابقة" }
        require(staging.renameTo(destination)) { "تعذر إكمال تثبيت الحزمة" }

        val entrypointStatus = if (hasMainScript) "main.js موجود" else "main.js غير موجود"
        val label = "$name • $version • $id • $entrypointStatus • $fileCount ملف"
        InstalledMod(Uri.fromFile(destination), label)
    } catch (error: Throwable) {
        staging.deleteRecursively()
        throw error
    }
}


/**
 * Reads the public tModLoader container metadata without loading or executing
 * any assembly. The original .tmod is preserved as an opaque file.
 */
private fun inspectAndStoreTmod(context: android.content.Context, uri: Uri): InstalledMod {
    val modsRoot = java.io.File(context.filesDir, "mods")
    require(modsRoot.exists() || modsRoot.mkdirs()) { "تعذر إنشاء مجلد المودات" }

    val parsed = context.contentResolver.openInputStream(uri)?.use { input ->
        com.slimeloader.app.runtime.parseTmodMetadata(input)
    } ?: error("تعذر فتح ملف tmod")

    val uid = java.util.UUID.randomUUID().toString()
    val staging = java.io.File(modsRoot, ".staging-$uid")
    require(staging.mkdirs()) { "تعذر تجهيز مساحة حفظ tmod" }
    try {
        val destinationFile = java.io.File(staging, "original.tmod")
        context.contentResolver.openInputStream(uri)?.use { input ->
            java.io.FileOutputStream(destinationFile).use { output ->
                val buffer = ByteArray(8192)
                var total = 0L
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    total += read
                    require(total <= 256L * 1024 * 1024) { "ملف tmod أكبر من 256 ميغابايت" }
                    output.write(buffer, 0, read)
                }
            }
        } ?: error("تعذر إعادة فتح ملف tmod")
        val destination = java.io.File(modsRoot, uid)
        require(staging.renameTo(destination)) { "تعذر حفظ ملف tmod" }
        val label = "${parsed.modName} • ${parsed.modVersion} • tModLoader ${parsed.tmodLoaderVersion} • ${parsed.fileCount} ملف • ${parsed.dllCount} DLL • فحص فقط"
        return InstalledMod(Uri.fromFile(destination), label)
    } catch (error: Throwable) {
        staging.deleteRecursively()
        throw error
    }
}

private fun removeInstalledPackage(uri: Uri) {
    if (uri.scheme == "file") {
        val directory = uri.path?.let { java.io.File(it) } ?: return
        val canonical = directory.canonicalFile
        val parent = canonical.parentFile ?: return
        if (parent.name == "mods" && canonical.name.matches(Regex("(?i)[0-9a-f-]{36}"))) {
            canonical.deleteRecursively()
        }
    }
}

private fun getDisplayName(context: android.content.Context, uri: Uri): String {
    var name: String? = null
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (index >= 0 && cursor.moveToFirst()) name = cursor.getString(index)
    }
    return name ?: uri.lastPathSegment ?: "ملف بدون اسم"
}

@Composable
private fun PixelSlime() {
    Column(
        modifier = Modifier.size(width = 54.dp, height = 48.dp)
            .background(Panel, RoundedCornerShape(8.dp)).padding(7.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) { Pixel(Cyan); Pixel(Cyan); Pixel(Cyan); Pixel(Cyan) }
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) { Pixel(Cyan); Pixel(Color.White); Pixel(Cyan); Pixel(Cyan) }
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) { Pixel(Cyan); Pixel(Cyan); Pixel(Cyan); Pixel(Cyan) }
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) { Pixel(Color(0xFF22AFC6)); Pixel(Cyan); Pixel(Cyan); Pixel(Color(0xFF22AFC6)) }
    }
}

@Composable
private fun Pixel(color: Color) {
    Box(Modifier.size(8.dp).background(color))
}

@Composable
private fun HomePage(modCount: Int, gameInfo: TerrariaInstallInfo, engineStatus: Result<org.json.JSONObject>, bridgeStatus: String, bridgeBusy: Boolean, onTestBridge: () -> Unit, onRefreshGame: () -> Unit) {
    val context = LocalContext.current
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp)) {
                Text("أهلاً بك في Slime Loader", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(7.dp))
                Text("مكانك لإدارة إضافات Terraria Mobile.", color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).background(Gold, RoundedCornerShape(1.dp)))
                    Spacer(Modifier.width(8.dp))
                    Text("إصدار تجريبي 0.8.0", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("محرك Slime", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                if (engineStatus.isSuccess) {
                    val status = engineStatus.getOrThrow()
                    Text("النواة الأصلية: تعمل", color = Cyan, fontSize = 13.sp)
                    Text("الإصدار: " + status.optString("version", "غير معروف") + " • API " + status.optInt("apiVersion", 0), color = Muted, fontSize = 11.sp)
                    Text("الحالة: تمهيد فقط — ربط Terraria وتشغيل المودات غير متاح", color = Gold, fontSize = 11.sp)
                } else {
                    Text("تعذر تحميل النواة الأصلية: " + (engineStatus.exceptionOrNull()?.javaClass?.simpleName ?: "خطأ"), color = Gold, fontSize = 11.sp)
                }
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("جسر C# التجريبي", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(bridgeStatus, color = if (bridgeStatus.startsWith("متصل")) Cyan else Gold, fontSize = 11.sp)
                Button(
                    onClick = onTestBridge,
                    enabled = !bridgeBusy,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Navy)
                ) {
                    Text(if (bridgeBusy) "جاري اختبار الاتصال..." else "اختبار اتصال بيئة C#")
                }
                Text("يتطلب تثبيت تطبيق Managed Runtime Probe وتطابق توقيع التطبيقين. الاختبار تشخيصي فقط.", color = Muted, fontSize = 10.sp)
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("حالة Terraria", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(
                    if (gameInfo.installed) "تم العثور على نسخة Google Play" else "لم يتم العثور على نسخة Google Play",
                    color = if (gameInfo.installed) Cyan else Gold,
                    fontSize = 13.sp
                )
                if (gameInfo.installed) {
                    Text("الإصدار المثبّت: ${gameInfo.versionName ?: "غير معروف"}", color = Muted, fontSize = 12.sp)
                    Text("معرّف الحزمة: com.and.games505.TerrariaPaid", color = Muted, fontSize = 10.sp)
                } else {
                    Text("تأكد أن Terraria مثبتة من Google Play.", color = Muted, fontSize = 11.sp)
                }
                if (gameInfo.installed) {
                    Button(
                        onClick = {
                            context.packageManager.getLaunchIntentForPackage("com.and.games505.TerrariaPaid")?.let { intent ->
                                context.startActivity(intent)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Navy)
                    ) {
                        Text("تشغيل Terraria")
                    }
                }
                OutlinedButton(onClick = onRefreshGame, modifier = Modifier.fillMaxWidth()) {
                    Text("إعادة فحص اللعبة", color = Cyan)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatusTile("المودات المستوردة", modCount.toString(), Modifier.weight(1f))
        }
        Text("الوصول السريع", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        QuickCard("المودات", "استيراد ملفات المودات من جهازك")
        QuickCard("المتجر", "نزّل المودات وأضفها لمكتبتك")
        QuickCard("السجل", "رسائل وتشخيصات التطبيق")
        Text("يمكنك الآن إضافة ملفات إلى قائمة المودات. تشغيلها داخل Terraria لم يُفعّل بعد.", color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun ModsPage(
    mods: List<Uri>,
    busy: Boolean,
    fileName: (Uri) -> String,
    onPick: () -> Unit,
    onRemove: (Uri) -> Unit
) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("مكتبة المودات", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Text("استورد .bl و.bmod و.zip، أو افحص ملفات tModLoader .tmod (بيانات فقط، دون تشغيل).", color = Muted, fontSize = 12.sp)
        Button(onClick = onPick, enabled = !busy, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Navy)) {
            Icon(Icons.Default.Extension, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(if (busy) "جاري الاستيراد..." else "استيراد ملفات")
        }
        Text("الملفات المضافة: ${mods.size}", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        if (mods.isEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = Panel), modifier = Modifier.fillMaxWidth()) {
                Text("ما أضفت أي ملفات حتى الآن.", color = Muted, modifier = Modifier.padding(18.dp))
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(mods, key = { it.toString() }) { uri ->
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Extension, contentDescription = null, tint = Cyan)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(fileName(uri), color = Color.White, fontSize = 12.sp)
                            }
                            TextButton(onClick = { onRemove(uri) }, enabled = !busy) { Text("حذف", color = Gold) }
                        }
                    }
                }
            }
        }
        Text("تُثبّت الحزم داخل مساحة Slime Loader الخاصة وتُفحص المسارات والأحجام. تشغيل المودات داخل Terraria يحتاج محرك تشغيل مستقل.", color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun StatusTile(title: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = PanelLight), shape = RoundedCornerShape(8.dp)) {
        Column(Modifier.padding(14.dp)) {
            Text(title, color = Muted, fontSize = 11.sp)
            Spacer(Modifier.height(5.dp))
            Text(value, color = Cyan, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun QuickCard(title: String, subtitle: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 15.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(7.dp).background(Cyan, RoundedCornerShape(1.dp)))
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(Modifier.height(3.dp))
                Text(subtitle, color = Muted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun EmptyPage(title: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Text(title, color = Cyan, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("هذا القسم قيد التطوير.", color = Muted, fontSize = 13.sp)
        }
    }
}


@Composable
private fun LogsPage(logs: String, onClear: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("سجل التطبيق", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("آخر نشاطات التطبيق", color = Muted, modifier = Modifier.weight(1f), fontSize = 12.sp)
            TextButton(onClick = onClear) { Text("مسح السجل", color = Gold) }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Panel), modifier = Modifier.fillMaxWidth()) {
            Text(logs, color = Muted, modifier = Modifier.padding(14.dp), fontSize = 12.sp)
        }
    }
}

@Composable
private fun SettingsPage(modCount: Int) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("الإعدادات", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        StatusTile("الملفات المحفوظة", modCount.toString(), Modifier.fillMaxWidth())
        Text("يتم حفظ قائمة الملفات محليًا على جهازك.", color = Muted, fontSize = 12.sp)
        Text("إصدار التطبيق: 0.8.0 (تجريبي)", color = Gold, fontSize = 12.sp)
        OutlinedButton(
            onClick = {
                runCatching {
                    context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse("https://github.com/rmezjaji1429-spec/Slime-Loader/releases")))
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("صفحة إصدارات التطبيق", color = Cyan) }
        Text("تنبيه: لا يوجد حتى الآن محرك لتشغيل المودات داخل Terraria.", color = Muted, fontSize = 11.sp)
    }
}
