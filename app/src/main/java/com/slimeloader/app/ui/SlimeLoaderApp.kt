package com.slimeloader.app.ui

import android.net.Uri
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

private val Navy = Color(0xFF071522)
private val Panel = Color(0xFF102638)
private val PanelLight = Color(0xFF17364A)
private val Cyan = Color(0xFF45D7E8)
private val Gold = Color(0xFFFFC857)
private val Muted = Color(0xFF9BB2C0)

private enum class Page(val label: String) {
    Home("الرئيسية"), Mods("المودات"), Downloads("التنزيلات"),
    Logs("السجل"), Settings("الإعدادات")
}

@Composable
fun SlimeLoaderApp() {
    var page by remember { mutableStateOf(Page.Home) }
    val context = LocalContext.current
    var gameInfo by remember { mutableStateOf(checkTerrariaInstall(context)) }
    val prefs = remember { context.getSharedPreferences("slime_loader", android.content.Context.MODE_PRIVATE) }
    var selectedMods by remember { mutableStateOf(prefs.getStringSet("mods", emptySet())!!.map { Uri.parse(it) }) }
    var enabledMods by remember { mutableStateOf(prefs.getStringSet("enabled_mods", emptySet())!!.toSet()) }
    var logs by remember { mutableStateOf(prefs.getString("logs", "تم تشغيل Slime Loader.") ?: "تم تشغيل Slime Loader.") }
    var modLabels by remember { mutableStateOf(runCatching { val obj = org.json.JSONObject(prefs.getString("mod_labels", "{}") ?: "{}"); buildMap { val keys = obj.keys(); while (keys.hasNext()) { val key = keys.next(); put(key, obj.optString(key)) } } }.getOrDefault(emptyMap())) }
    LaunchedEffect(selectedMods) { prefs.edit().putStringSet("mods", selectedMods.map { it.toString() }.toSet()).apply() }
    LaunchedEffect(enabledMods) { prefs.edit().putStringSet("enabled_mods", enabledMods).apply() }
    LaunchedEffect(logs) { prefs.edit().putString("logs", logs.take(5000)).apply() }
    LaunchedEffect(modLabels) { val obj = org.json.JSONObject(); modLabels.forEach { (key, value) -> obj.put(key, value) }; prefs.edit().putString("mod_labels", obj.toString()).apply() }
    fun addLog(message: String) { logs = (message + "\n" + logs).take(5000) }
    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            uris.forEach { uri ->
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
            }
            val accepted = mutableListOf<Uri>()
            uris.forEach { uri ->
                val result = installModPackage(context, uri)
                if (result.isSuccess) {
                    val installed = result.getOrThrow()
                    accepted += installed.uri
                    modLabels = modLabels + (installed.uri.toString() to installed.label)
                    addLog("تم تثبيت الحزمة محليًا: ${installed.label}")
                } else {
                    addLog("تعذر تثبيت ${getDisplayName(context, uri)}: ${result.exceptionOrNull()?.message ?: "حزمة غير صالحة"}")
                }
            }
            val fresh = accepted.filterNot { it in selectedMods }
            selectedMods = (selectedMods + fresh).distinct()
            if (fresh.isNotEmpty()) addLog("أضيفت ${fresh.size} حزمة إلى المكتبة.")
        }
    }

    Scaffold(
        containerColor = Navy,
        bottomBar = {
            NavigationBar(containerColor = Panel) {
                val items = listOf(
                    Page.Home to Icons.Default.Home,
                    Page.Mods to Icons.Default.Extension,
                    Page.Downloads to Icons.Default.Download,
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
                Page.Home -> HomePage(selectedMods.size, enabledMods.size, gameInfo) { gameInfo = checkTerrariaInstall(context) }
                Page.Mods -> ModsPage(
                    mods = selectedMods,
                    enabledMods = enabledMods,
                    fileName = { uri -> modLabels[uri.toString()] ?: getDisplayName(context, uri) },
                    onPick = { picker.launch(arrayOf("*/*")) },
                    onToggle = { uri -> enabledMods = if (uri.toString() in enabledMods) enabledMods - uri.toString() else enabledMods + uri.toString() },
                    onRemove = { uri -> selectedMods = selectedMods.filterNot { it == uri }; enabledMods = enabledMods - uri.toString(); removeInstalledPackage(uri); modLabels = modLabels - uri.toString(); addLog("تم حذف الحزمة من المكتبة المحلية.") }
                )
                Page.Logs -> LogsPage(logs = logs, onClear = { logs = "تم مسح السجل." })
                Page.Settings -> SettingsPage(modCount = selectedMods.size, enabledCount = enabledMods.size)
                Page.Downloads -> DownloadsPage()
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

    val parsed = context.contentResolver.openInputStream(uri)?.use { raw ->
        val input = java.io.DataInputStream(java.io.BufferedInputStream(raw))
        fun read7BitEncodedInt(): Int {
            var result = 0
            var shift = 0
            while (shift < 35) {
                val value = input.readUnsignedByte()
                result = result or ((value and 0x7f) shl shift)
                if ((value and 0x80) == 0) return result
                shift += 7
            }
            error("طول نص غير صالح داخل ملف tmod")
        }
        fun readTmodString(): String {
            val length = read7BitEncodedInt()
            require(length in 0..4096) { "نص طويل أو غير صالح داخل ملف tmod" }
            val bytes = ByteArray(length)
            input.readFully(bytes)
            return String(bytes, Charsets.UTF_8)
        }
        fun skipFully(length: Int) {
            var remaining = length
            while (remaining > 0) {
                val skipped = input.skipBytes(remaining)
                if (skipped > 0) {
                    remaining -= skipped
                } else {
                    if (input.read() < 0) error("ملف tmod ناقص أو تالف")
                    remaining--
                }
            }
        }

        val header = ByteArray(4)
        input.readFully(header)
        require(String(header, Charsets.US_ASCII) == "TMOD") { "ترويسة ملف tmod غير صحيحة" }
        val loaderVersion = readTmodString()
        skipFully(20) // Stored package hash; inspected, not treated as trusted.
        skipFully(256) // Mod Browser signature.
        val declaredDataLength = input.readInt().toLong() and 0xffffffffL
        require(declaredDataLength <= 256L * 1024 * 1024) { "حجم بيانات tmod يتجاوز الحد المسموح" }
        val modName = readTmodString()
        val modVersion = readTmodString()
        val count = input.readInt()
        require(count in 0..10000) { "عدد الملفات داخل tmod غير صالح" }

        var dllCount = 0
        var totalCompressed = 0L
        val compressedLengths = ArrayList<Int>(count)
        repeat(count) {
            val path = readTmodString()
            val unpackedLength = input.readInt()
            val compressedLength = input.readInt()
            require(path.isNotBlank() && !path.startsWith("/") && !path.contains('\\') &&
                !path.contains(':') && !path.contains('\u0000') &&
                !path.split('/').any { it.isBlank() || it == ".." || it == "." }) {
                "مسار غير آمن داخل tmod"
            }
            require(unpackedLength >= 0 && compressedLength >= 0) { "حجم ملف غير صالح داخل tmod" }
            require(unpackedLength <= 128 * 1024 * 1024 && compressedLength <= 128 * 1024 * 1024) {
                "أحد ملفات tmod يتجاوز الحد المسموح"
            }
            totalCompressed += compressedLength.toLong()
            require(totalCompressed <= 256L * 1024 * 1024) { "الحزمة أكبر من الحد المسموح" }
            if (path.endsWith(".dll", ignoreCase = true)) dllCount++
            compressedLengths += compressedLength
        }
        // tMod files store the complete entry table first, followed by all
        // compressed payloads in the same order.
        compressedLengths.forEach(::skipFully)
        require(modName.isNotBlank() && modName.length <= 120) { "اسم مود tmod غير صالح" }
        require(modVersion.isNotBlank() && modVersion.length <= 40) { "إصدار مود tmod غير صالح" }
        Triple(modName, modVersion, "$loaderVersion • $count ملف • $dllCount مكتبة DLL")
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
        val label = "${parsed.first} • ${parsed.second} • tModLoader ${parsed.third} • فحص فقط"
        InstalledMod(Uri.fromFile(destination), label)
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
private fun HomePage(modCount: Int, enabledCount: Int, gameInfo: TerrariaInstallInfo, onRefreshGame: () -> Unit) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp)) {
                Text("أهلاً بك في Slime Loader", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(7.dp))
                Text("مكانك لإدارة إضافات Terraria Mobile.", color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).background(Gold, RoundedCornerShape(1.dp)))
                    Spacer(Modifier.width(8.dp))
                    Text("إصدار تجريبي 0.5.0", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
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
            StatusTile("المودات المفعّلة", enabledCount.toString(), Modifier.weight(1f))
        }
        Text("الوصول السريع", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        QuickCard("المودات", "استيراد ملفات المودات من جهازك")
        QuickCard("التنزيلات", "ملفاتك التي تم تنزيلها")
        QuickCard("السجل", "رسائل وتشخيصات التطبيق")
        Text("يمكنك الآن إضافة ملفات إلى قائمة المودات. تشغيلها داخل Terraria لم يُفعّل بعد.", color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun ModsPage(
    mods: List<Uri>,
    enabledMods: Set<String>,
    fileName: (Uri) -> String,
    onPick: () -> Unit,
    onToggle: (Uri) -> Unit,
    onRemove: (Uri) -> Unit
) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("مكتبة المودات", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Text("استورد .bl و.bmod و.zip، أو افحص ملفات tModLoader .tmod (بيانات فقط، دون تشغيل).", color = Muted, fontSize = 12.sp)
        Button(onClick = onPick, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Navy)) {
            Icon(Icons.Default.Extension, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("استيراد ملفات")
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
                                Text(if (uri.toString() in enabledMods) "مفعّل" else "متوقف", color = if (uri.toString() in enabledMods) Cyan else Muted, fontSize = 10.sp)
                            }
                            Switch(checked = uri.toString() in enabledMods, onCheckedChange = { onToggle(uri) })
                            TextButton(onClick = { onRemove(uri) }) { Text("حذف", color = Gold) }
                        }
                    }
                }
            }
        }
        Text("تُثبّت الحزم داخل مساحة Slime Loader الخاصة وتُفحص المسارات والأحجام. مفاتيح التفعيل تحفظ اختيارك فقط؛ تشغيل المودات داخل Terraria يحتاج محرك تشغيل مستقل.", color = Muted, fontSize = 11.sp)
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
private fun DownloadsPage() {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("التنزيلات", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Card(colors = CardDefaults.cardColors(containerColor = Panel), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("إصدارات Slime Loader", color = Cyan, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text("من هنا تقدر تفتح صفحة الإصدارات وتحمل أحدث APK منشور للمشروع.", color = Muted, fontSize = 12.sp)
                Button(
                    onClick = {
                        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse("https://github.com/rmezjaji1429-spec/Slime-Loader/releases"))
                        context.startActivity(intent)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Navy)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("فتح صفحة تحميل الإصدارات")
                }
            }
        }
        Text("التنزيل يتم من GitHub. تأكد من اختيار أحدث إصدار منشور.", color = Muted, fontSize = 11.sp)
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
private fun SettingsPage(modCount: Int, enabledCount: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("الإعدادات", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        StatusTile("الملفات المحفوظة", modCount.toString(), Modifier.fillMaxWidth())
        StatusTile("المودات المحددة كتفعيل", enabledCount.toString(), Modifier.fillMaxWidth())
        Text("يتم حفظ قائمة الملفات وحالات التفعيل محليًا على جهازك.", color = Muted, fontSize = 12.sp)
        Text("إصدار التطبيق: 0.5.0 (تجريبي)", color = Gold, fontSize = 12.sp)
        Text("تنبيه: لا يوجد حتى الآن محرك لتشغيل المودات داخل Terraria.", color = Muted, fontSize = 11.sp)
    }
}
