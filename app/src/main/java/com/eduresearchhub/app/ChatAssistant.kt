package com.eduresearchhub.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private data class ChatMessage(val role: String, val text: String, val time: Long)
private data class ChatSession(val id: Long, val title: String, val messages: List<ChatMessage>, val updatedAt: Long)

private fun loadChatSessions(context: Context): List<ChatSession> {
    val raw = context.getSharedPreferences("eduresearch_local", Context.MODE_PRIVATE)
        .getString("ai_chat_sessions_v1", "[]") ?: "[]"
    return try {
        val array = JSONArray(raw)
        (0 until array.length()).mapNotNull { i ->
            val item = array.optJSONObject(i) ?: return@mapNotNull null
            val messagesJson = item.optJSONArray("messages") ?: JSONArray()
            val messages = (0 until messagesJson.length()).mapNotNull { j ->
                val message = messagesJson.optJSONObject(j) ?: return@mapNotNull null
                val role = message.optString("role")
                val text = message.optString("text")
                if (role !in setOf("user", "assistant") || text.isBlank()) null
                else ChatMessage(role, text.take(20000), message.optLong("time"))
            }
            ChatSession(item.optLong("id"), item.optString("title").take(100), messages, item.optLong("updatedAt"))
        }.filter { it.id > 0 && it.messages.isNotEmpty() }.sortedByDescending { it.updatedAt }.take(50)
    } catch (_: Exception) { emptyList() }
}

private fun saveChatSessions(context: Context, sessions: List<ChatSession>) {
    val array = JSONArray()
    sessions.take(50).forEach { session ->
        val messages = JSONArray()
        session.messages.takeLast(80).forEach { message ->
            messages.put(JSONObject().put("role", message.role).put("text", message.text.take(20000)).put("time", message.time))
        }
        array.put(JSONObject().put("id", session.id).put("title", session.title.take(100))
            .put("updatedAt", session.updatedAt).put("messages", messages))
    }
    context.getSharedPreferences("eduresearch_local", Context.MODE_PRIVATE)
        .edit().putString("ai_chat_sessions_v1", array.toString()).apply()
}

@Composable
internal fun ChatAssistantScreen(darkMode: Boolean, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var sessions by remember { mutableStateOf(loadChatSessions(context)) }
    var activeId by remember { mutableStateOf<Long?>(null) }
    var input by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showHistory by remember { mutableStateOf(false) }
    val active = sessions.firstOrNull { it.id == activeId }
    val messages = active?.messages.orEmpty()
    val listState = rememberLazyListState()
    val fg = if (darkMode) Color.White else Color(0xFF172238)
    val muted = if (darkMode) Color(0xFFB7C1D0) else Color(0xFF6D7788)
    val surface = if (darkMode) Color(0xFF1B2A47) else Color.White

    fun persist(updated: List<ChatSession>) {
        sessions = updated.sortedByDescending { it.updatedAt }.take(50)
        saveChatSessions(context, sessions)
    }
    fun newChat() {
        activeId = null
        input = ""
        error = null
        showHistory = false
    }

    BackHandler { if (showHistory) showHistory = false else onBack() }

    Column(Modifier.fillMaxSize().background(if (darkMode) Color(0xFF101B32) else Color(0xFFF5F6F8))) {
        Surface(color = surface, shadowElevation = 1.dp) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = fg) }
                Column(Modifier.weight(1f)) {
                    Text("EdureSearch AI", color = fg, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text("AI Chat Assistant", color = muted, fontSize = 11.sp)
                }
                IconButton(onClick = { showHistory = !showHistory }) { Icon(Icons.Default.History, contentDescription = "Chat history", tint = fg) }
                IconButton(onClick = ::newChat) { Icon(Icons.Default.Add, contentDescription = "New chat", tint = fg) }
            }
        }

        if (showHistory) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Your conversations", color = fg, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                TextButton(onClick = ::newChat) { Text("New chat") }
            }
            if (sessions.isEmpty()) {
                Text("No saved conversations yet.", color = muted, modifier = Modifier.padding(20.dp))
            } else {
                LazyColumn(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    items(sessions, key = { it.id }) { session ->
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            colors = CardDefaults.cardColors(containerColor = surface),
                            onClick = { activeId = session.id; showHistory = false; error = null }
                        ) {
                            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.ChatBubbleOutline, contentDescription = null, tint = Color(0xFFD8AD55))
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(session.title.ifBlank { "New conversation" }, color = fg, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    Text(session.messages.lastOrNull()?.text.orEmpty(), color = muted, fontSize = 11.sp, maxLines = 1)
                                }
                                IconButton(onClick = {
                                    persist(sessions.filterNot { it.id == session.id })
                                    if (activeId == session.id) activeId = null
                                }) { Icon(Icons.Default.DeleteOutline, contentDescription = "Delete conversation", tint = muted) }
                            }
                        }
                    }
                }
            }
        } else if (messages.isEmpty()) {
            Column(
                Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(color = if (darkMode) Color(0xFF35435D) else Color(0xFFFFF5E2), shape = RoundedCornerShape(24.dp)) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color(0xFFD8AD55), modifier = Modifier.padding(20.dp).size(38.dp))
                }
                Spacer(Modifier.height(18.dp))
                Text("What can I help you with?", color = fg, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("Ask questions, learn, write, translate or explore ideas in Hausa or English.", color = muted, fontSize = 13.sp)
                Spacer(Modifier.height(20.dp))
                listOf("Explain a topic in simple Hausa", "Help me write an academic essay", "Translate English into Hausa").forEach { suggestion ->
                    OutlinedButton(onClick = { input = suggestion }, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), shape = RoundedCornerShape(14.dp)) {
                        Text(suggestion, color = fg)
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
                contentPadding = PaddingValues(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(messages) { message ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (message.role == "user") Arrangement.End else Arrangement.Start) {
                        Surface(
                            color = if (message.role == "user") Color(0xFF243653) else surface,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.widthIn(max = 330.dp)
                        ) {
                            Column(Modifier.padding(horizontal = 15.dp, vertical = 12.dp)) {
                                Text(if (message.role == "user") "You" else "EdureSearch AI", color = if (message.role == "user") Color(0xFFE8C77F) else Color(0xFFD8AD55), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(5.dp))
                                SelectionContainer { Text(message.text, color = if (message.role == "user") Color.White else fg, fontSize = 14.sp, lineHeight = 21.sp) }
                            }
                        }
                    }
                }
                if (loading) item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Color(0xFFD8AD55))
                        Spacer(Modifier.width(10.dp))
                        Text("Thinking…", color = muted, fontSize = 12.sp)
                    }
                }
            }
            LaunchedEffect(messages.size, loading) {
                if (messages.isNotEmpty()) listState.animateScrollToItem((messages.size - 1).coerceAtLeast(0))
            }
        }

        error?.let { Text(it, color = Color(0xFFB54747), fontSize = 12.sp, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) }
        Surface(color = surface, shadowElevation = 8.dp) {
            Row(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(10.dp), verticalAlignment = Alignment.Bottom) {
                OutlinedTextField(
                    value = input, onValueChange = { input = it; error = null },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Message EdureSearch AI…") },
                    shape = RoundedCornerShape(24.dp),
                    maxLines = 5,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        if (input.isNotBlank() && !loading && !showHistory) {
                            val prompt = input.trim()
                            input = ""
                            loading = true
                            error = null
                            scope.launch {
                                try {
                                    val previous = active?.messages.orEmpty()
                                    val transcript = buildString {
                                        previous.takeLast(12).forEach { append(if (it.role == "user") "User: " else "Assistant: "); append(it.text); append("\n\n") }
                                        append("User: "); append(prompt)
                                    }.takeLast(10000)
                                    val reply = SupabaseAiClient.generate(context, "Chat Assistant", transcript, "Reply naturally in the language used by the user, Hausa or English.")
                                    val now = System.currentTimeMillis()
                                    val updatedMessages = previous + listOf(ChatMessage("user", prompt, now), ChatMessage("assistant", reply, now))
                                    val id = activeId ?: now
                                    val session = ChatSession(id, (previous.firstOrNull()?.text ?: prompt).take(48), updatedMessages, now)
                                    activeId = id
                                    persist(listOf(session) + sessions.filterNot { it.id == id })
                                } catch (e: Exception) {
                                    error = e.message ?: "The AI could not complete this request."
                                    input = prompt
                                } finally { loading = false }
                            }
                        }
                    })
                )
                Spacer(Modifier.width(8.dp))
                FilledIconButton(
                    onClick = {
                        val prompt = input.trim()
                        if (prompt.isNotBlank() && !loading) {
                            input = ""
                            loading = true
                            error = null
                            scope.launch {
                                try {
                                    val previous = active?.messages.orEmpty()
                                    val transcript = buildString {
                                        previous.takeLast(12).forEach { append(if (it.role == "user") "User: " else "Assistant: "); append(it.text); append("\n\n") }
                                        append("User: "); append(prompt)
                                    }.takeLast(10000)
                                    val reply = SupabaseAiClient.generate(context, "Chat Assistant", transcript, "Reply naturally in the language used by the user, Hausa or English.")
                                    val now = System.currentTimeMillis()
                                    val updatedMessages = previous + listOf(ChatMessage("user", prompt, now), ChatMessage("assistant", reply, now))
                                    val id = activeId ?: now
                                    val session = ChatSession(id, (previous.firstOrNull()?.text ?: prompt).take(48), updatedMessages, now)
                                    activeId = id
                                    persist(listOf(session) + sessions.filterNot { it.id == id })
                                } catch (e: Exception) {
                                    error = e.message ?: "The AI could not complete this request."
                                    input = prompt
                                } finally { loading = false }
                            }
                        }
                    },
                    enabled = input.isNotBlank() && !loading && !showHistory,
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color(0xFF101B32), contentColor = Color.White)
                ) { Icon(Icons.Default.Send, contentDescription = "Send message") }
            }
        }
    }
}
