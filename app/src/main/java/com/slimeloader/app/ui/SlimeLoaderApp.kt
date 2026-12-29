package com.slimeloader.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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
                Page.Home -> HomePage()
                else -> EmptyPage(page.label)
            }
        }
    }
}

@Composable
private fun PixelSlime() {
    Column(
        modifier = Modifier
            .size(width = 54.dp, height = 48.dp)
            .background(Panel, RoundedCornerShape(8.dp))
            .padding(7.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Pixel(Cyan); Pixel(Cyan); Pixel(Cyan); Pixel(Cyan)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Pixel(Cyan); Pixel(Color.White); Pixel(Cyan); Pixel(Cyan)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Pixel(Cyan); Pixel(Cyan); Pixel(Cyan); Pixel(Cyan)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Pixel(Color(0xFF22AFC6)); Pixel(Cyan); Pixel(Cyan); Pixel(Color(0xFF22AFC6))
        }
    }
}

@Composable
private fun Pixel(color: Color) {
    Box(Modifier.size(8.dp).background(color))
}

@Composable
private fun HomePage() {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Panel),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(18.dp)) {
                Text("أهلاً بك في Slime Loader", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(7.dp))
                Text(
                    "مكانك لإدارة إضافات Terraria Mobile.",
                    color = Muted,
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).background(Gold, RoundedCornerShape(1.dp)))
                    Spacer(Modifier.width(8.dp))
                    Text("إصدار تجريبي 0.1.0", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatusTile("المودات", "0", Modifier.weight(1f))
            StatusTile("الحالة", "قريباً", Modifier.weight(1f))
        }

        Text("الوصول السريع", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        QuickCard("المودات", "استعراض وإدارة المودات")
        QuickCard("التنزيلات", "ملفاتك التي تم تنزيلها")
        QuickCard("السجل", "رسائل وتشخيصات التطبيق")

        Text(
            "تنبيه: تحميل المودات وتشغيل اللعبة غير مفعّل في هذه النسخة.",
            color = Muted,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun StatusTile(title: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = PanelLight),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(title, color = Muted, fontSize = 11.sp)
            Spacer(Modifier.height(5.dp))
            Text(value, color = Cyan, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun QuickCard(title: String, subtitle: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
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
    Card(
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(title, color = Cyan, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("هذا القسم قيد التطوير.", color = Muted, fontSize = 13.sp)
        }
    }
}
