package com.nexus.os.shell

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.StatFs
import android.os.SystemClock
import android.provider.Settings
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
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.nexus.os.R
import com.nexus.os.core.NexusStorage
import com.nexus.os.core.QuickNote
import com.nexus.os.core.security.KeystoreVault
import com.nexus.os.modules.apps.AppEntry
import com.nexus.os.modules.apps.AppRepository
import com.nexus.os.modules.bridge.TermuxBridge
import com.nexus.os.ui.theme.ObsidianSurface
import com.nexus.os.ui.theme.ObsidianTheme
import com.nexus.os.ui.theme.ObsidianTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.text.DecimalFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen() {
    ObsidianTheme {
        ObsidianSurface { DashboardContent() }
    }
}

@Composable
private fun DashboardContent() {
    val context = LocalContext.current
    val repository = remember(context) { AppRepository(context) }
    val storage = remember(context) { NexusStorage(context) }
    val allApps = remember(repository) { repository.loadApps() }
    val spaces = listOf("Главный", "Разработка", "ИИ", "Терминал", "Приложения")
    var selectedSpace by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var now by remember { mutableStateOf(Date()) }
    var pinned by remember { mutableStateOf(storage.pinnedPackages().toSet()) }
    var notes by remember { mutableStateOf(storage.notes()) }
    val vault = remember(context) { KeystoreVault(context) }
    val aiConfig = remember(vault) { vault.loadConfig() }
    val aiReady = vault.hasApiKey() && aiConfig.baseUrl.isNotBlank() && aiConfig.modelId.isNotBlank()

    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(1_000)
        }
    }

    val locale = Locale.forLanguageTag("ru-RU")
    Column(
        Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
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
        when (selectedSpace) {
            4 -> AppsSection(repository, allApps, query, pinned, Modifier.weight(1f), onQueryChange = { query = it }, onPinChange = { packageName, value ->
                storage.setPinned(packageName, value)
                pinned = storage.pinnedPackages().toSet()
            })
            0 -> Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DeviceMetrics(context)
                Text("ПАНЕЛЬ · ГЛАВНЫЙ", color = ObsidianTokens.Secondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                DockSection(allApps, pinned, repository, context)
                QuickNotesSection(notes, onAdd = { text -> storage.addNote(text); notes = storage.notes() }, onDone = { id, done -> storage.setNoteDone(id, done); notes = storage.notes() }, onDelete = { id -> storage.deleteNote(id); notes = storage.notes() })
            }
            1 -> DeveloperSection(context, Modifier.weight(1f))
            2 -> Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("AI ENGINE · ${if (aiReady) "ГОТОВ" else "ТРЕБУЕТ НАСТРОЙКИ"}", color = if (aiReady) ObsidianTokens.Status else ObsidianTokens.Secondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                AiSection(storage, vault, Modifier.weight(1f))
            }
            3 -> TerminalSection(context, Modifier.weight(1f))
            else -> SystemSection(context, selectedSpace, locale, Modifier.weight(1f))
        }
        Text("NEXUS OS v0.5 · локальное состояние хранится на устройстве", color = ObsidianTokens.Secondary, fontSize = 12.sp)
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
                Text("Obsidian Launcher Shell (v0.5)", color = ObsidianTokens.Secondary, fontSize = 14.sp)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { launchPackage(context, "com.termux") }) { Text("Открыть Termux", color = ObsidianTokens.Accent) }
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
private fun DockSection(apps: List<AppEntry>, pinned: Set<String>, repository: AppRepository, context: Context) {
    val dockApps = apps.filter { it.packageName in pinned }.take(8)
    Column(Modifier.fillMaxWidth().background(ObsidianTokens.Card, RoundedCornerShape(12.dp)).border(1.dp, ObsidianTokens.Border, RoundedCornerShape(12.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("ИЗБРАННЫЕ ПРИЛОЖЕНИЯ · DOCK", color = ObsidianTokens.Secondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        if (dockApps.isEmpty()) Text("Закрепите приложения во вкладке «Приложения»", color = ObsidianTokens.Secondary, fontSize = 13.sp)
        else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            dockApps.forEach { app ->
                Surface(onClick = { repository.launch(context, app) }, color = ObsidianTokens.Background, shape = RoundedCornerShape(8.dp), modifier = Modifier.weight(1f)) {
                    Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        AndroidView({ ImageView(it).apply { setImageDrawable(app.icon) } }, Modifier.size(32.dp))
                        Text(app.label, color = ObsidianTokens.Primary, fontSize = 10.sp, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickNotesSection(notes: List<QuickNote>, onAdd: (String) -> Unit, onDone: (Long, Boolean) -> Unit, onDelete: (Long) -> Unit) {
    var text by remember { mutableStateOf("") }
    Column(Modifier.fillMaxWidth().background(ObsidianTokens.Card, RoundedCornerShape(12.dp)).border(1.dp, ObsidianTokens.Border, RoundedCornerShape(12.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("БЫСТРЫЕ ЗАДАЧИ / ЗАМЕТКИ", color = ObsidianTokens.Secondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = text, onValueChange = { text = it }, modifier = Modifier.weight(1f), singleLine = true, placeholder = { Text("Новая задача") }, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ObsidianTokens.Accent, unfocusedBorderColor = ObsidianTokens.Border, cursorColor = ObsidianTokens.Accent))
            Button(onClick = { if (text.trim().isNotEmpty()) { onAdd(text.trim()); text = "" } }, colors = ButtonDefaults.buttonColors(containerColor = ObsidianTokens.Accent, contentColor = ObsidianTokens.Background)) { Text("Добавить") }
        }
        notes.take(4).forEach { note ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { onDone(note.id, !note.done) }) { Text(if (note.done) "✓" else "○", color = ObsidianTokens.Accent, fontSize = 18.sp) }
                Text(note.text, color = if (note.done) ObsidianTokens.Secondary else ObsidianTokens.Primary, modifier = Modifier.weight(1f), maxLines = 1)
                TextButton(onClick = { onDelete(note.id) }) { Text("Удалить", color = ObsidianTokens.Secondary, fontSize = 11.sp) }
            }
        }
    }
}

@Composable
private fun AppsSection(repository: AppRepository, apps: List<AppEntry>, query: String, pinned: Set<String>, modifier: Modifier, onQueryChange: (String) -> Unit, onPinChange: (String, Boolean) -> Unit) {
    val context = LocalContext.current
    val filtered = repository.filterApps(apps, query)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(value = query, onValueChange = onQueryChange, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Поиск приложений") }, placeholder = { Text("Название или пакет") }, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ObsidianTokens.Accent, unfocusedBorderColor = ObsidianTokens.Border, focusedLabelColor = ObsidianTokens.Accent, unfocusedLabelColor = ObsidianTokens.Secondary, cursorColor = ObsidianTokens.Accent))
        Text("ПРИЛОЖЕНИЯ · ${filtered.size}", color = ObsidianTokens.Secondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        LazyVerticalGrid(GridCells.Adaptive(minSize = 190.dp), Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(filtered, key = { it.packageName }) { app -> AppCard(app, app.packageName in pinned, { repository.launch(context, app) }, { onPinChange(app.packageName, it) }) }
        }
    }
}

@Composable
private fun AppCard(app: AppEntry, pinned: Boolean, onClick: () -> Unit, onPinChange: (Boolean) -> Unit) {
    Surface(onClick = onClick, color = ObsidianTokens.Card, shape = RoundedCornerShape(12.dp), modifier = Modifier.border(1.dp, ObsidianTokens.Border, RoundedCornerShape(12.dp))) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            AndroidView({ ImageView(it).apply { setImageDrawable(app.icon) } }, Modifier.size(38.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(app.label, color = ObsidianTokens.Primary, fontSize = 14.sp, maxLines = 1)
                Text(app.packageName, color = ObsidianTokens.Secondary, fontSize = 10.sp, maxLines = 1)
            }
            IconButton(onClick = { onPinChange(!pinned) }) { Text(if (pinned) "★" else "☆", color = ObsidianTokens.Accent, fontSize = 22.sp) }
        }
    }
}

@Composable
private fun DeveloperSection(context: Context, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        InfoPanel("РАЗРАБОТКА", listOf("ABI" to Build.SUPPORTED_ABIS.joinToString(), "Android" to Build.VERSION.RELEASE, "Аптайм" to uptime()), Modifier.fillMaxWidth())
        ActionButtons(context)
    }
}

@Composable
private fun TerminalSection(context: Context, modifier: Modifier) {
    val termux = isInstalled(context, "com.termux")
    val api = isInstalled(context, "com.termux.api")
    val bridge = remember(context) { TermuxBridge(context) }
    var command by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    val quickCommands = listOf("Открыть проект" to "cd ~/nexus_core", "git status" to "git status", "adb devices" to "adb devices", "Запустить Claude" to "cd ~/nexus_core && claude")
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        InfoPanel("ТЕРМИНАЛ · BRIDGE", listOf("Wi-Fi IP" to wifiIp(context), "Termux" to if (termux) "Установлен" else "Не найден", "Termux:API" to if (api) "Установлен" else "Не найден", "BRIDGE" to "v0.5 · Termux RUN_COMMAND"), Modifier.fillMaxWidth())
        Column(Modifier.fillMaxWidth().background(ObsidianTokens.Card, RoundedCornerShape(12.dp)).border(1.dp, ObsidianTokens.Border, RoundedCornerShape(12.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("БЫСТРЫЕ КОМАНДЫ · ~/nexus_core", color = ObsidianTokens.Secondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { quickCommands.forEach { (label, value) -> TextButton(onClick = { status = bridge.runCommand(value).message }) { Text(label, color = ObsidianTokens.Accent, fontSize = 11.sp) } } }
            OutlinedTextField(value = command, onValueChange = { command = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Своя команда") }, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ObsidianTokens.Accent, unfocusedBorderColor = ObsidianTokens.Border, cursorColor = ObsidianTokens.Accent))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { status = bridge.runCommand(command).message }, enabled = command.isNotBlank(), colors = ButtonDefaults.buttonColors(containerColor = ObsidianTokens.Accent, contentColor = ObsidianTokens.Background)) { Text("Запустить в Termux") }
                Button(onClick = { status = bridge.copyCommand(command).message }, enabled = command.isNotBlank(), colors = ButtonDefaults.buttonColors(containerColor = ObsidianTokens.Card, contentColor = ObsidianTokens.Primary)) { Text("Копировать") }
            }
            if (status.isNotBlank()) Text(status, color = ObsidianTokens.Secondary, fontSize = 12.sp)
        }
        ActionButtons(context)
    }
}

@Composable
private fun ActionButtons(context: Context) {
    val bridge = remember(context) { TermuxBridge(context) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = { launchPackage(context, "com.termux") }, colors = ButtonDefaults.buttonColors(containerColor = ObsidianTokens.Accent, contentColor = ObsidianTokens.Background)) { Text("Termux") }
        Button(onClick = { bridge.openHomeSettings() }, colors = ButtonDefaults.buttonColors(containerColor = ObsidianTokens.Card, contentColor = ObsidianTokens.Primary)) { Text("Выбрать домашний экран") }
        Button(onClick = { context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) }, colors = ButtonDefaults.buttonColors(containerColor = ObsidianTokens.Card, contentColor = ObsidianTokens.Primary)) { Text("Для разработчиков") }
    }
}

@Composable
private fun InfoPanel(title: String, values: List<Pair<String, String>>, modifier: Modifier) {
    Column(modifier.fillMaxWidth().background(ObsidianTokens.Card, RoundedCornerShape(12.dp)).border(1.dp, ObsidianTokens.Border, RoundedCornerShape(12.dp)).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, color = ObsidianTokens.Secondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        values.forEach { (label, value) -> Row(Modifier.fillMaxWidth()) { Text(label, color = ObsidianTokens.Secondary, modifier = Modifier.weight(1f)); Text(value, color = ObsidianTokens.Primary) } }
    }
}

@Composable
private fun SystemSection(context: Context, selectedSpace: Int, locale: Locale, modifier: Modifier) {
    DeviceMetrics(context)
    Text("ПОДСИСТЕМЫ · ${listOf("Главный", "Разработка", "ИИ", "Терминал", "Приложения")[selectedSpace].uppercase(locale)}", color = ObsidianTokens.Secondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("AI Engine подключается в v0.4 через provider-neutral adapters.", color = ObsidianTokens.Primary, fontSize = 15.sp)
        Text("Сейчас вкладка отображает состояние проекта без фиктивных действий.", color = ObsidianTokens.Secondary, fontSize = 13.sp)
    }
}

private fun launchPackage(context: Context, packageName: String) {
    context.packageManager.getLaunchIntentForPackage(packageName)?.let(context::startActivity)
}

private fun isInstalled(context: Context, packageName: String): Boolean = try {
    context.packageManager.getPackageInfo(packageName, 0)
    true
} catch (_: Exception) { false }

@Suppress("DEPRECATION")
private fun wifiIp(context: Context): String {
    val address = (context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager).connectionInfo.ipAddress
    return if (address == 0) "Недоступен" else listOf(address and 255, address shr 8 and 255, address shr 16 and 255, address shr 24 and 255).joinToString(".")
}

private fun uptime(): String {
    val totalMinutes = SystemClock.elapsedRealtime() / 60_000
    return "${totalMinutes / 60} ч ${totalMinutes % 60} мин"
}

private fun formatGiB(bytes: Long): String = DecimalFormat("0.0").format(bytes / (1024.0 * 1024.0 * 1024.0)) + " GiB"
