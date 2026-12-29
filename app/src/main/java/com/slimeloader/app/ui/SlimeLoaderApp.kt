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
private val Cyan = Color(0xFF45D7E8)
private val Gold = Color(0xFFFFC857)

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
                            unselectedIconColor = Color.LightGray,
                            unselectedTextColor = Color.LightGray
                        )
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(20.dp)
        ) {
            Text("SLIME LOADER", color = Cyan, fontSize = 23.sp, fontWeight = FontWeight.Black)
            Text("Terraria Mobile companion", color = Color.LightGray, fontSize = 12.sp)
            Spacer(Modifier.height(24.dp))

            when (page) {
                Page.Home -> HomePage()
                else -> EmptyPage(page.label)
            }
        }
    }
}

@Composable
private fun HomePage() {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Panel),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(18.dp)) {
                Text("مرحباً بك في Slime Loader", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("واجهة أولية لإدارة تجربة Terraria Mobile.", color = Color.LightGray)
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).background(Gold, RoundedCornerShape(3.dp)))
                    Spacer(Modifier.width(8.dp))
                    Text("نسخة تجريبية 0.1.0", color = Gold, fontSize = 12.sp)
                }
            }
        }
        Text("الوصول السريع", color = Color.White, fontWeight = FontWeight.Bold)
        QuickCard("المودات", "إدارة المودات ستتوفر لاحقاً")
        QuickCard("التنزيلات", "عرض الملفات والتنزيلات")
        QuickCard("السجل", "متابعة رسائل التطبيق")
    }
}

@Composable
private fun QuickCard(title: String, subtitle: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, color = Cyan, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(subtitle, color = Color.LightGray, fontSize = 12.sp)
        }
    }
}

@Composable
private fun EmptyPage(title: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Panel),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(title, color = Cyan, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("هذا القسم قيد التطوير.", color = Color.LightGray)
        }
    }
}
