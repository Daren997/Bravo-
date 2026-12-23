package com.astra.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

val BgDeep = Color(0xFF0A0A0F)
val BgSurface = Color(0xFF12121A)
val GlassWhite = Color(0x14FFFFFF)
val GlassBorder = Color(0x22FFFFFF)
val Violet = Color(0xFF7C3AED)
val Cyan = Color(0xFF06B6D4)
val Pink = Color(0xFFF472B6)
val TextPrimary = Color(0xFFF5F5FA)
val TextSecondary = Color(0xFF9A9AB0)
val AccentGradient = Brush.linearGradient(listOf(Violet, Cyan))

data class AstraModel(
    val id: String,
    val name: String,
    val tag: String,
    val icon: String,
    val desc: String
)

val ModelPool = listOf(
    AstraModel("anthropic/claude-fable-5.2", "Claude Fable 5.2", "ризон", "🧠", "Флагман Anthropic"),
    AstraModel("openai/gpt-6.2-astra", "GPT-6.2 Astra", "ризон", "⚡", "Флагман OpenAI"),
    AstraModel("google/gemini-4-carbon", "Gemini 4 Carbon", "мульти", "🔮", "Топ Google"),
    AstraModel("anthropic/claude-opus-5.5", "Claude Opus 5.5", "агент", "🛠", "Сильный агент"),
    AstraModel("google/gemini-4-argon", "Gemini 4 Argon", "мульти", "🌊", "Второй Gemini 4"),
    AstraModel("google/gemini-4-neon", "Gemini 4 Neon", "наука", "🔬", "Сложный софт"),
    AstraModel("meta/muse-wonder", "Muse Wonder", "ризон", "🎭", "Тёмная лошадка"),
    AstraModel("openai/gpt-6.3-astra-max", "GPT-6.3 Astra Max", "ризон", "👑", "#1 LMArena"),
    AstraModel("xiaomi/mimo-v2.6-pro", "MiMo-V2.6-Pro", "открытая", "📱", "Лучший открытый"),
    AstraModel("deepseek/deepseek-v4.1-flash", "DeepSeek V4.1 Flash", "код", "💻", "MIT, 1M контекст"),
    AstraModel("zhipu/glm-5.3", "GLM 5.3", "длинный", "📜", "Длинный контекст"),
    AstraModel("alibaba/qwen3.8-27b", "Qwen3.8 27B", "открытая", "🐉", "Apache 2.0"),
    AstraModel("moonshot/kimi-k3.1-pro", "Kimi K3.1 Pro", "ризон", "🌙", "Триллион параметров"),
    AstraModel("minimax/m4", "MiniMax M4", "ризон", "🎯", "Топ-10 китайских"),
    AstraModel("google/gemma-4-26b", "Gemma 4 26B", "быстро", "💎", "Влезает в 24GB"),
    AstraModel("openrouter/free", "Авто-роутер (free)", "бесплатно", "🔀", "OpenRouter сам выберет"),
    AstraModel("google/gemma-4-26b-a4b-it:free", "Gemma 4 26B (free)", "бесплатно", "💎", "262K, $0"),
    AstraModel("z-ai/glm-5.3:free", "GLM 5.3 (free)", "бесплатно", "📜", "1.05M, $0")
)

data class ChatMessage(val role: String, val content: String)

class ApiClient(private val apiKey: String) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    suspend fun chat(model: String, messages: List<ChatMessage>): String =
        withContext(Dispatchers.IO) {
            val arr = JSONArray()
            messages.forEach { arr.put(JSONObject().put("role", it.role).put("content", it.content)) }
            val body = JSONObject().put("model", model).put("messages", arr)
                .toString().toRequestBody("application/json".toMediaType())
            val req = Request.Builder()
                .url("https://openrouter.ai/api/v1/chat/completions")
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .post(body).build()
            client.newCall(req).execute().use { resp ->
                val text = resp.body?.string() ?: ""
                if (!resp.isSuccessful) return@withContext "Ошибка ${resp.code}: $text"
                JSONObject(text).getJSONArray("choices").getJSONObject(0)
                    .getJSONObject("message").getString("content")
            }
        }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Violet, secondary = Cyan, tertiary = Pink,
                background = BgDeep, surface = BgSurface,
                onBackground = TextPrimary, onSurface = TextPrimary
            )) { App() }
        }
    }
}

@Composable
fun App() {
    var apiKey by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf(ModelPool.first()) }
    var messages by remember { mutableStateOf(listOf<ChatMessage>()) }
    var sending by remember { mutableStateOf(false) }
    var screen by remember { mutableStateOf("chat") }
    var input by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    Box(Modifier.fillMaxSize().background(BgDeep)) {
        when (screen) {
            "settings" -> Column(Modifier.fillMaxSize().padding(16.dp)) {
                Text("Настройки", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Spacer(Modifier.height(16.dp))
                Text("Ключ OpenRouter", color = TextSecondary)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = apiKey, onValueChange = { apiKey = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("sk-or-...", color = TextSecondary) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Violet, unfocusedBorderColor = GlassBorder,
                        focusedContainerColor = BgSurface, unfocusedContainerColor = BgSurface,
                        focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary
                    )
                )
                Spacer(Modifier.height(16.dp))
                TextButton(onClick = { screen = "chat" }) { Text("назад", color = Cyan) }
            }

            "models" -> Column(Modifier.fillMaxSize().padding(16.dp)) {
                Text("Выбери мозг", fontSize = 28.sp, fontWeight = FontWeight.Black, color = TextPrimary)
                Text("15 самых мощных. Нажми — и он твой.", color = TextSecondary,
                    modifier = Modifier.padding(top = 4.dp, bottom = 16.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(ModelPool) { model ->
                        val isSel = model.id == selected.id
                        Box(
                            Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(GlassWhite)
                                .border(1.dp, if (isSel) Violet else GlassBorder, RoundedCornerShape(20.dp))
                                .clickable { selected = model; screen = "chat" }
                                .padding(16.dp)
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(model.icon, fontSize = 22.sp)
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(model.name, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text(model.tag, color = if (isSel) Cyan else TextSecondary, fontSize = 11.sp)
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(model.desc, color = TextSecondary, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            else -> Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(selected.icon, fontSize = 24.sp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(selected.name, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                        Text(selected.tag.uppercase(), color = TextSecondary, fontSize = 11.sp)
                    }
                    TextButton(onClick = { screen = "models" }) { Text("сменить", color = Cyan) }
                    TextButton(onClick = { screen = "settings" }) { Text("⚙", color = Cyan) }
                }
                LazyColumn(Modifier.weight(1f).padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(messages) { msg ->
                        val isUser = msg.role == "user"
                        Row(Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start) {
                            Column(
                                Modifier.widthIn(max = 300.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(if (isUser) Color(0xFF1E1E2E) else GlassWhite)
                                    .border(1.dp, GlassBorder, RoundedCornerShape(18.dp))
                                    .padding(14.dp)
                            ) {
                                if (!isUser) Text(selected.name, color = Violet, fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 4.dp))
                                Text(msg.content, color = TextPrimary, fontSize = 14.sp,
                                    fontFamily = if (msg.content.startsWith("```")) FontFamily.Monospace else FontFamily.Default)
                            }
                        }
                    }
                    if (sending) item {
                        Text("● ● ●", color = Violet, modifier = Modifier.padding(8.dp))
                    }
                }
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = input, onValueChange = { input = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("скажи что-нибудь", color = TextSecondary) },
                        shape = RoundedCornerShape(20.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Violet, unfocusedBorderColor = GlassBorder,
                            focusedContainerColor = BgSurface, unfocusedContainerColor = BgSurface,
                            focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary
                        )
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (input.isNotBlank() && !sending && apiKey.isNotBlank()) {
                                val text = input
                                input = ""
                                messages = messages + ChatMessage("user", text)
                                sending = true
                                scope.launch {
                                    try {
                                        val reply = ApiClient(apiKey).chat(selected.id, messages)
                                        messages = messages + ChatMessage("assistant", reply)
                                    } catch (e: Exception) {
                                        messages = messages + ChatMessage("assistant", "Ошибка: ${e.message}")
                                    } finally { sending = false }
                                }
                            }
                        },
                        modifier = Modifier.size(52.dp)
                    ) { Icon(Icons.Default.Send, contentDescription = null, tint = Cyan) }
                }
            }
        }
    }
}
