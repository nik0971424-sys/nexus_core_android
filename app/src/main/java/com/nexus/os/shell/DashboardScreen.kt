package com.nexus.os.shell

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.os.Build
import android.os.StatFs
import android.widget.ImageView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.nexus.os.R
import com.nexus.os.modules.apps.AppEntry
import com.nexus.os.modules.apps.AppRepository
import com.nexus.os.ui.theme.ObsidianSurface
import com.nexus.os.ui.theme.ObsidianTheme
import com.nexus.os.ui.theme.ObsidianTokens
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.text.DecimalFormat
import java.util.Date
import java.util.Locale

private data class SystemCard(val name: String, val status: String, val detail: String)

@Composable
fun DashboardScreen() {
    ObsidianTheme {
        ObsidianSurface {
            DashboardContent()
        }
    }
}

@Composable
private fun DashboardContent() {
    val context = LocalContext.current
    val repository = remember(context) { AppRepository(context) }
    val allApps = remember(repository) { repository.loadApps() }
    val spaces = listOf("Главный", "Разработка", "ИИ", "Терминал", "Приложения")
    var selectedSpace by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var now by remember { mutableStateOf(Date()) }

    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(1_000)
        }
    }

    val locale = Locale.forLanguageTag("ru-RU")
    val cards = listOf(
        SystemCard("NEXUS CORE", "Запланирован", "Центральные сервисы ещё не реализованы."),
        SystemCard("SHELL", "В разработке", "Dashboard v0.2; роль Android HOME не включена."),
        SystemCard("BRIDGE", "Запланирован", "IPC-интеграция ещё не подключена."),
        SystemCard("AI ENGINE", "Не подключён", "AI-провайдеры в приложении не настроены."),
        SystemCard("TERMUX", "Доступен", "Termux обнаруживается; интеграция приложения не настроена.")
    )

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Header(context, now, locale)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            spaces.forEachIndexed { index, label ->
                val selected = index == selectedSpace
                Surface(
                    onClick = { selectedSpace = index },
                    color = if (selected) ObsidianTokens.Accent else ObsidianTokens.Card,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.border(1.dp, ObsidianTokens.Border, RoundedCornerShape(10.dp))
                ) {
                    Text(label, color = if (selected) ObsidianTokens.Background else ObsidianTokens.Secondary, modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp), fontSize = 13.sp)
                }
            }
        }

        if (selectedSpace == 4) {
            AppsSection(repository, allApps, query, modifier = Modifier.weight(1f), onQueryChange = { query = it })
        } else {
            DeviceMetrics(context)
            Text("ПОДСИСТЕМЫ · ${spaces[selectedSpace].uppercase(locale)}", color = ObsidianTokens.Secondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 230.dp),
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) { items(cards) { SystemCardView(it) } }
        }
        Text("Состояния отражают текущую реализацию приложения.", color = ObsidianTokens.Secondary, fontSize = 12.sp)
    }
}

@Composable
private fun Header(context: Context, now: Date, locale: Locale) {
    val time = DateFormat.getTimeInstance(DateFormat.SHORT, locale).format(now)
    val date = DateFormat.getDateInstance(DateFormat.FULL, locale).format(now)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.ic_nexus_logo), "Эмблема NEXUS OS", Modifier.size(56.dp))
            Spacer(Modifier.width(14.dp))
            Column {
                Text("SAMSUNG NEXUS OS", color = ObsidianTokens.Primary, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text("Obsidian Dashboard (v0.2)", color = ObsidianTokens.Secondary, fontSize = 14.sp)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = {
                context.packageManager.getLaunchIntentForPackage("com.termux")?.let(context::startActivity)
            }) { Text("Открыть Termux", color = ObsidianTokens.Accent) }
            Column(horizontalAlignment = Alignment.End) {
                Text(time, color = ObsidianTokens.Accent, fontSize = 25.sp)
                Text(date.replaceFirstChar { it.uppercase(locale) }, color = ObsidianTokens.Secondary, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun DeviceMetrics(context: Context) {
    val batteryManager = context.getSystemService(BatteryManager::class.java)
    val battery = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.takeIf { it in 0..100 }
    val batteryIntent = context.registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
    val memory = ActivityManager.MemoryInfo().also { (context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(it) }
    val storage = StatFs(context.filesDir.absolutePath)
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        MetricCard("УСТРОЙСТВО", "${Build.MANUFACTURER} ${Build.MODEL}", "Android ${Build.VERSION.RELEASE}", Modifier.weight(1f))
        MetricCard("БАТАРЕЯ", battery?.let { "$it%" } ?: "Недоступно", if (charging) "Заряжается" else "Не заряжается", Modifier.weight(1f))
        MetricCard("ОПЕРАТИВНАЯ ПАМЯТЬ", "${formatGiB(memory.availMem)} свободно", "из ${formatGiB(memory.totalMem)}", Modifier.weight(1f))
        MetricCard("ХРАНИЛИЩЕ", formatGiB(storage.availableBytes), "Свободно в данных приложения", Modifier.weight(1f))
    }
}

@Composable
private fun MetricCard(title: String, value: String, detail: String, modifier: Modifier) {
    Column(modifier.fillMaxHeight().background(ObsidianTokens.Card, RoundedCornerShape(12.dp)).border(1.dp, ObsidianTokens.Border, RoundedCornerShape(12.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(title, color = ObsidianTokens.Secondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        Text(value, color = ObsidianTokens.Primary, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 2)
        Text(detail, color = ObsidianTokens.Secondary, fontSize = 11.sp, maxLines = 2)
    }
}

@Composable
private fun AppsSection(repository: AppRepository, apps: List<AppEntry>, query: String, modifier: Modifier, onQueryChange: (String) -> Unit) {
    val context = LocalContext.current
    val filtered = repository.filterApps(apps, query)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Поиск приложений") },
            placeholder = { Text("Название или пакет") },
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ObsidianTokens.Accent, unfocusedBorderColor = ObsidianTokens.Border, focusedLabelColor = ObsidianTokens.Accent, unfocusedLabelColor = ObsidianTokens.Secondary, cursorColor = ObsidianTokens.Accent)
        )
        Text("ПРИЛОЖЕНИЯ · ${filtered.size}", color = ObsidianTokens.Secondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        LazyVerticalGrid(GridCells.Adaptive(minSize = 190.dp), Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(filtered, key = { it.packageName }) { app -> AppCard(app) { repository.launch(context, app) } }
        }
    }
}

@Composable
private fun AppCard(app: AppEntry, onClick: () -> Unit) {
    Surface(onClick = onClick, color = ObsidianTokens.Card, shape = RoundedCornerShape(12.dp), modifier = Modifier.border(1.dp, ObsidianTokens.Border, RoundedCornerShape(12.dp))) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            AndroidView({ ImageView(it).apply { setImageDrawable(app.icon) } }, Modifier.size(38.dp))
            Spacer(Modifier.width(12.dp))
            Column {
                Text(app.label, color = ObsidianTokens.Primary, fontSize = 14.sp, maxLines = 1)
                Text(app.packageName, color = ObsidianTokens.Secondary, fontSize = 10.sp, maxLines = 1)
            }
        }
    }
}

@Composable
private fun SystemCardView(card: SystemCard) {
    Column(Modifier.fillMaxWidth().background(ObsidianTokens.Card, RoundedCornerShape(12.dp)).border(1.dp, ObsidianTokens.Border, RoundedCornerShape(12.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(7.dp).background(if (card.status == "Доступен") ObsidianTokens.Status else ObsidianTokens.Secondary, RoundedCornerShape(50)))
            Spacer(Modifier.width(9.dp))
            Text(card.name, color = ObsidianTokens.Primary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Text(card.status, color = ObsidianTokens.Secondary, fontSize = 11.sp)
        }
        Text(card.detail, color = ObsidianTokens.Secondary, fontSize = 13.sp)
    }
}

private fun formatGiB(bytes: Long): String = DecimalFormat("0.0").format(bytes / (1024.0 * 1024.0 * 1024.0)) + " GiB"
