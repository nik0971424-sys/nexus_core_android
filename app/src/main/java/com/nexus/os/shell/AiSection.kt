package com.nexus.os.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.os.core.NexusStorage
import com.nexus.os.core.security.KeystoreVault
import com.nexus.os.modules.ai.AiMessage
import com.nexus.os.modules.ai.AiProviderAdapter
import com.nexus.os.modules.ai.OpenAiCompatibleAdapter
import com.nexus.os.ui.theme.ObsidianTokens
import kotlinx.coroutines.launch

@Composable
internal fun AiSection(storage: NexusStorage, vault: KeystoreVault, modifier: Modifier) {
    val scope = rememberCoroutineScope()
    val adapter: AiProviderAdapter = remember { OpenAiCompatibleAdapter() }
    val config = remember(vault) { vault.loadConfig() }
    var provider by remember { mutableStateOf(config.providerName.ifBlank { "OpenAI-compatible" }) }
    var baseUrl by remember { mutableStateOf(config.baseUrl) }
    var modelId by remember { mutableStateOf(config.modelId) }
    var apiKey by remember { mutableStateOf("") }
    var draft by remember { mutableStateOf("") }
    var messages by remember { mutableStateOf(storage.aiMessages()) }
    var settingsExpanded by remember { mutableStateOf(!vault.hasApiKey() || baseUrl.isBlank() || modelId.isBlank()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var info by remember { mutableStateOf("") }

    Column(modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            onClick = { settingsExpanded = !settingsExpanded },
            color = ObsidianTokens.Card,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, ObsidianTokens.Border, RoundedCornerShape(10.dp))
        ) {
            Text(if (settingsExpanded) "НАСТРОЙКИ ПРОВАЙДЕРА · СВЕРНУТЬ" else "НАСТРОЙКИ ПРОВАЙДЕРА · РАСКРЫТЬ", color = ObsidianTokens.Primary, modifier = Modifier.padding(12.dp), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        if (settingsExpanded) {
            Column(Modifier.fillMaxWidth().background(ObsidianTokens.Card, RoundedCornerShape(10.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AiField("Провайдер", provider, { provider = it })
                AiField("Base URL", baseUrl, { baseUrl = it })
                AiField("Model ID", modelId, { modelId = it })
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("API-ключ") },
                    visualTransformation = PasswordVisualTransformation(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ObsidianTokens.Accent, unfocusedBorderColor = ObsidianTokens.Border, focusedLabelColor = ObsidianTokens.Accent, unfocusedLabelColor = ObsidianTokens.Secondary, cursorColor = ObsidianTokens.Accent)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        vault.saveConfig(provider.trim(), baseUrl.trim(), modelId.trim())
                        if (apiKey.isNotBlank()) vault.saveApiKey(apiKey)
                        apiKey = ""
                        info = "Настройки сохранены; ключ хранится в Android Keystore."
                        error = ""
                    }, colors = ButtonDefaults.buttonColors(containerColor = ObsidianTokens.Accent, contentColor = ObsidianTokens.Background)) { Text("Сохранить в Keystore") }
                    TextButton(onClick = { vault.clearApiKey(); apiKey = ""; info = "Ключ удалён." }) { Text("Удалить ключ", color = ObsidianTokens.Secondary) }
                }
                Text(if (vault.hasApiKey()) "Ключ сохранён" else "Ключ не сохранён", color = ObsidianTokens.Secondary, fontSize = 11.sp)
                if (info.isNotBlank()) Text(info, color = ObsidianTokens.Secondary, fontSize = 11.sp)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("ЧАТ · ${messages.size} сообщений", color = ObsidianTokens.Secondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            TextButton(onClick = { storage.clearAiMessages(); messages = emptyList(); error = "" }) { Text("Очистить чат", color = ObsidianTokens.Secondary, fontSize = 11.sp) }
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth().background(ObsidianTokens.Card, RoundedCornerShape(10.dp)).padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(messages, key = { it.id }) { message ->
                Column(Modifier.fillMaxWidth().background(ObsidianTokens.Background, RoundedCornerShape(8.dp)).padding(10.dp)) {
                    Text(if (message.role == "user") "ВЫ" else "AI · ${message.model}", color = ObsidianTokens.Secondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    Text(message.content, color = ObsidianTokens.Primary, fontSize = 13.sp)
                }
            }
        }
        if (loading) Text("Ожидание ответа…", color = ObsidianTokens.Secondary, fontSize = 12.sp)
        if (error.isNotBlank()) Text(error, color = ObsidianTokens.Status, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = draft, onValueChange = { draft = it }, modifier = Modifier.weight(1f), enabled = !loading, placeholder = { Text("Введите сообщение") }, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ObsidianTokens.Accent, unfocusedBorderColor = ObsidianTokens.Border, cursorColor = ObsidianTokens.Accent))
            Button(enabled = !loading && draft.isNotBlank() && vault.hasApiKey() && baseUrl.isNotBlank() && modelId.isNotBlank(), onClick = {
                val prompt = draft.trim()
                draft = ""
                error = ""
                info = ""
                loading = true
                storage.addAiMessage("user", prompt, modelId)
                messages = storage.aiMessages()
                val requestMessages = messages.map { AiMessage(it.role, it.content) }
                scope.launch {
                    try {
                        val response = adapter.complete(baseUrl, vault.readApiKey().orEmpty(), modelId, requestMessages)
                        storage.addAiMessage("assistant", response, modelId)
                        messages = storage.aiMessages()
                    } catch (failure: Exception) {
                        error = failure.message?.take(500) ?: "Не удалось выполнить запрос."
                    } finally {
                        loading = false
                    }
                }
            }, colors = ButtonDefaults.buttonColors(containerColor = ObsidianTokens.Accent, contentColor = ObsidianTokens.Background)) { Text("Отправить") }
        }
    }
}

@Composable
private fun AiField(label: String, value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(value = value, onValueChange = onValueChange, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text(label) }, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ObsidianTokens.Accent, unfocusedBorderColor = ObsidianTokens.Border, focusedLabelColor = ObsidianTokens.Accent, unfocusedLabelColor = ObsidianTokens.Secondary, cursorColor = ObsidianTokens.Accent))
}
