package com.nexus.os

import android.app.ActivityManager
import android.content.Context
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.StatFs
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.text.NumberFormat
import java.util.Date
import java.util.Locale

private val Obsidian = Color(0xFF0C0C0C)
private val CardColor = Color(0xFF161616)
private val BorderColor = Color(0xFF262626)
private val PrimaryText = Color(0xFFF2F2F2)
private val SecondaryText = Color(0xFF9E9E9E)
private val Accent = Color(0xFFE5E5E5)
private val StatusGreen = Color(0xFF22C55E)

private data class SystemCard(val name: String, val status: String, val detail: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                background = Obsidian,
                surface = CardColor,
                primary = Accent,
                onBackground = PrimaryText,
                onSurface = PrimaryText,
                onPrimary = Obsidian
            )) {
                DashboardScreen(this)
            }
        }
    }
}

@Composable
private fun DashboardScreen(context: Context) {
    val spaces = listOf("Главный", "Разработка", "ИИ", "Терминал")
    var selectedSpace by remember { mutableIntStateOf(0) }
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(1_000)
        }
    }

    val cards = when (selectedSpace) {
        1 -> listOf(
            SystemCard("NEXUS CORE", "Запланирован", "Архитектура определена; реализация не начата."),
            SystemCard("BRIDGE", "Запланирован", "Контракты описаны; интеграция не подключена."),
            SystemCard("TERMUX", "Доступен", "Среда Termux обнаружена; связь с приложением не подключена."),
            SystemCard("SHELL", "В разработке", "Текущий экран приложения; роль HOME не включена.")
        )
        2 -> listOf(
            SystemCard("AI ENGINE", "Не подключён", "Провайдеры и API-вызовы не настроены в приложении."),
            SystemCard("NEXUS CORE", "Запланирован", "Оркестрация и хранение контекста ещё не реализованы."),
            SystemCard("BRIDGE", "Запланирован", "AI-интеграционный транспорт ещё не реализован.")
        )
        3 -> listOf(
            SystemCard("TERMUX", "Доступен", "Termux установлен; терминальная сессия не запущена из приложения."),
            SystemCard("BRIDGE", "Запланирован", "Безопасный IPC с Termux ещё не подключён."),
            SystemCard("NEXUS CORE", "Запланирован", "Управление терминальными сессиями не реализовано.")
        )
        else -> listOf(
            SystemCard("NEXUS CORE", "Запланирован", "Центральные сервисы ещё не реализованы."),
            SystemCard("SHELL", "В разработке", "Первый экран приложения; Android HOME не настроен."),
            SystemCard("BRIDGE", "Запланирован", "Связь Android и внешних сред ещё не подключена."),
            SystemCard("AI ENGINE", "Не подключён", "AI-провайдеры в приложении не настроены."),
            SystemCard("TERMUX", "Доступен", "Termux установлен; интеграция приложения не настроена.")
        )
    }

    val batteryManager = context.getSystemService(BatteryManager::class.java)
    val batteryPercent = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        ?.takeIf { it in 0..100 }
    val batteryStatus = context.registerReceiver(null, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED))
        ?.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    val charging = batteryStatus == BatteryManager.BATTERY_STATUS_CHARGING ||
        batteryStatus == BatteryManager.BATTERY_STATUS_FULL
    val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val memory = ActivityManager.MemoryInfo().also(activityManager::getMemoryInfo)
    val runtime = Runtime.getRuntime()
    val totalMemory = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) memory.totalMem else runtime.maxMemory()
    val storage = StatFs(context.filesDir.absolutePath)
    val freeStorage = storage.availableBytes
    val locale = Locale.forLanguageTag("ru-RU")
    val time = DateFormat.getTimeInstance(DateFormat.SHORT, locale).format(now)
    val date = DateFormat.getDateInstance(DateFormat.FULL, locale).format(now)
    val numberFormat = NumberFormat.getIntegerInstance(locale)

    Column(
        modifier = Modifier.fillMaxSize().background(Obsidian).padding(horizontal = 28.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("SAMSUNG NEXUS OS", color = PrimaryText, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text("Obsidian Dashboard (v0.1)", color = SecondaryText, fontSize = 14.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(time, color = Accent, fontSize = 25.sp, fontWeight = FontWeight.Medium)
                Text(date.replaceFirstChar { it.uppercase(locale) }, color = SecondaryText, fontSize = 13.sp)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            spaces.forEachIndexed { index, label ->
                val selected = selectedSpace == index
                Surface(
                    onClick = { selectedSpace = index },
                    color = if (selected) Accent else CardColor,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.border(1.dp, BorderColor, RoundedCornerShape(10.dp))
                ) {
                    Text(label, color = if (selected) Obsidian else SecondaryText, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), fontSize = 14.sp)
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricCard("УСТРОЙСТВО", "${Build.MANUFACTURER} ${Build.MODEL}", "Android ${Build.VERSION.RELEASE}", Modifier.weight(1f))
            MetricCard("БАТАРЕЯ", batteryPercent?.let { "$it%" } ?: "Недоступно", when {
                batteryPercent == null -> "Состояние недоступно"
                charging -> "Заряжается"
                else -> "Не заряжается"
            }, Modifier.weight(1f))
            MetricCard("ОПЕРАТИВНАЯ ПАМЯТЬ", "${formatBytes(memory.availMem, numberFormat)} свободно", "из ${formatBytes(totalMemory, numberFormat)}", Modifier.weight(1f))
            MetricCard("ХРАНИЛИЩЕ", formatBytes(freeStorage, numberFormat), "Свободно в данных приложения", Modifier.weight(1f))
        }

        Text("ПОДСИСТЕМЫ · ${spaces[selectedSpace].uppercase(locale)}", color = SecondaryText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 230.dp),
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(cards) { card -> SystemCardView(card) }
        }
        Text("Состояния отражают текущую реализацию приложения, а не готовность архитектурных планов.", color = SecondaryText, fontSize = 12.sp)
    }
}

@Composable
private fun MetricCard(title: String, value: String, detail: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.background(CardColor, RoundedCornerShape(12.dp)).border(1.dp, BorderColor, RoundedCornerShape(12.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text(title, color = SecondaryText, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        Text(value, color = PrimaryText, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 2)
        Text(detail, color = SecondaryText, fontSize = 11.sp, maxLines = 2)
    }
}

@Composable
private fun SystemCardView(card: SystemCard) {
    Column(
        modifier = Modifier.fillMaxWidth().background(CardColor, RoundedCornerShape(12.dp)).border(1.dp, BorderColor, RoundedCornerShape(12.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(7.dp).height(7.dp).background(if (card.status == "Доступен") StatusGreen else SecondaryText, RoundedCornerShape(50)))
            Spacer(Modifier.width(9.dp))
            Text(card.name, color = PrimaryText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Text(card.status, color = SecondaryText, fontSize = 11.sp)
        }
        Text(card.detail, color = SecondaryText, fontSize = 13.sp, lineHeight = 18.sp)
    }
}

private fun formatBytes(bytes: Long, numberFormat: NumberFormat): String {
    val gibibytes = bytes / (1024.0 * 1024.0 * 1024.0)
    return "${numberFormat.format(gibibytes.toInt())} GiB"
}
