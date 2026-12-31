package com.eduresearchhub.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Navy = Color(0xFF101B32)
private val NavySoft = Color(0xFF1B2A47)
private val Gold = Color(0xFFD8AD55)
private val Canvas = Color(0xFFF5F6F8)
private val Ink = Color(0xFF172238)
private val Muted = Color(0xFF6D7788)

data class StudioTool(val title: String, val subtitle: String, val icon: ImageVector, val description: String)

private val studioTools = listOf(
    StudioTool("AI Article Writer", "Essays, reports and articles", Icons.Default.Article, "Create structured educational articles, essays, reports and stories. AI generation will be connected through a protected provider service in a later phase."),
    StudioTool("Research Assistant", "Explore topics and sources", Icons.Default.Search, "Organise research questions, summaries and citations. Sources must be verified and must never be invented."),
    StudioTool("Book Creator", "Build books chapter by chapter", Icons.Default.MenuBook, "Plan a book, organise chapters, prepare a table of contents and export finished work."),
    StudioTool("Hausa Translator", "Hausa ↔ English", Icons.Default.Translate, "Translate and proofread Hausa and English while preserving ƙ, ɗ and ɓ."),
    StudioTool("Lesson Creator", "Plans and learning outcomes", Icons.Default.School, "Prepare lesson plans, objectives, teaching materials, activities and assessments."),
    StudioTool("Quiz Generator", "Questions and marking guides", Icons.Default.Quiz, "Prepare multiple-choice, true/false, fill-in, short-answer and essay questions with marking guides."),
    StudioTool("Islamic Knowledge", "Careful, source-led learning", Icons.Default.AccountBalance, "Support Islamic learning with careful Qur'an and Hadith references. Never fabricate quotations, references or grading."),
    StudioTool("Social Media Content", "Posts, captions and campaigns", Icons.Default.Campaign, "Draft educational posts, captions, awareness campaigns and hashtags in Hausa or English."),
    StudioTool("AI Image Creator", "Educational visual concepts", Icons.Default.Image, "Create educational illustrations, posters, diagrams and book-cover concepts through a real image provider."),
    StudioTool("Video Script Creator", "Scripts and scene planning", Icons.Default.Videocam, "Plan hooks, narration, scenes and calls to action for YouTube, TikTok and documentary videos.")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { EdureSearchApp() }
    }
}

@Composable
private fun EdureSearchApp() {
    var selectedTool by remember { mutableStateOf<StudioTool?>(null) }
    var query by remember { mutableStateOf("") }
    var darkMode by remember { mutableStateOf(false) }

    MaterialTheme(
        colorScheme = if (darkMode) darkColorScheme(primary = Gold, background = Navy, surface = NavySoft)
        else lightColorScheme(primary = Navy, secondary = Gold, background = Canvas, surface = Color.White)
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            if (selectedTool == null) {
                Dashboard(
                    query = query,
                    onQueryChange = { query = it },
                    onToolClick = { selectedTool = it },
                    darkMode = darkMode,
                    onThemeChange = { darkMode = it }
                )
            } else {
                ToolDetail(tool = selectedTool!!, onBack = { selectedTool = null })
            }
        }
    }
}

@Composable
private fun Dashboard(
    query: String,
    onQueryChange: (String) -> Unit,
    onToolClick: (StudioTool) -> Unit,
    darkMode: Boolean,
    onThemeChange: (Boolean) -> Unit
) {
    val filtered = studioTools.filter {
        it.title.contains(query, ignoreCase = true) || it.subtitle.contains(query, ignoreCase = true)
    }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(22.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("EDURESEARCH HUB", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text("Digital AI Studio", color = if (darkMode) Color.White else Navy, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
            }
            Surface(shape = RoundedCornerShape(14.dp), color = Navy) {
                Icon(Icons.Default.AutoAwesome, contentDescription = "Studio mark", tint = Gold, modifier = Modifier.padding(13.dp).size(25.dp))
            }
        }
        Spacer(Modifier.height(22.dp))
        Surface(shape = RoundedCornerShape(24.dp), color = Navy, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(22.dp)) {
                Text("Your ideas. Your knowledge. One studio.", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("A focused workspace for learning, research and creating educational content.", color = Color(0xFFD5DCE8), fontSize = 13.sp, lineHeight = 19.sp)
                Spacer(Modifier.height(18.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Lightbulb, contentDescription = null, tint = Gold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("10 specialist tools in one place", color = Gold, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Search your studio tools…") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp)
        )
        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Your workspace", color = if (darkMode) Color.White else Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text("Choose a tool to get started", color = Muted, fontSize = 12.sp)
            }
            Icon(Icons.Default.GridView, contentDescription = null, tint = Gold)
        }
        Spacer(Modifier.height(14.dp))
        if (filtered.isEmpty()) {
            Text("No tools match that search.", color = Muted, modifier = Modifier.padding(12.dp))
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                filtered.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        pair.forEach { tool ->
                            ToolCard(tool, Modifier.weight(1f), darkMode) { onToolClick(tool) }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Surface(color = if (darkMode) NavySoft else Color(0xFFECEFF4), shape = RoundedCornerShape(18.dp)) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.DarkMode, contentDescription = null, tint = Gold)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Appearance", fontWeight = FontWeight.SemiBold, color = if (darkMode) Color.White else Ink)
                    Text("Switch between light and dark mode", color = Muted, fontSize = 11.sp)
                }
                Switch(checked = darkMode, onCheckedChange = onThemeChange)
            }
        }
        Spacer(Modifier.height(24.dp))
        Text("EDURESEARCH HUB  •  LEARN. RESEARCH. CREATE.", color = Muted, fontSize = 10.sp, letterSpacing = 1.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ToolCard(tool: StudioTool, modifier: Modifier, darkMode: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        color = if (darkMode) NavySoft else Color.White,
        shape = RoundedCornerShape(18.dp),
        shadowElevation = if (darkMode) 0.dp else 2.dp
    ) {
        Column(Modifier.padding(14.dp).heightIn(min = 132.dp)) {
            Surface(color = if (darkMode) Color(0xFF35435D) else Color(0xFFFFF5E2), shape = RoundedCornerShape(12.dp)) {
                Icon(tool.icon, contentDescription = null, tint = Gold, modifier = Modifier.padding(10.dp).size(22.dp))
            }
            Spacer(Modifier.height(13.dp))
            Text(tool.title, color = if (darkMode) Color.White else Ink, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Spacer(Modifier.height(5.dp))
            Text(tool.subtitle, color = if (darkMode) Color(0xFFB7C1D0) else Muted, fontSize = 11.sp, lineHeight = 15.sp)
        }
    }
}

@Composable
private fun ToolDetail(tool: StudioTool, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().background(Canvas).padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") }
            Text("Studio tool", color = Muted, fontSize = 13.sp)
        }
        Spacer(Modifier.height(24.dp))
        Surface(color = Navy, shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.fillMaxWidth().padding(22.dp)) {
                Icon(tool.icon, contentDescription = null, tint = Gold, modifier = Modifier.size(34.dp))
                Spacer(Modifier.height(16.dp))
                Text(tool.title, color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(tool.subtitle, color = Gold, fontSize = 13.sp)
            }
        }
        Spacer(Modifier.height(20.dp))
        Text("About this tool", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(tool.description, color = Muted, fontSize = 14.sp, lineHeight = 21.sp)
        Spacer(Modifier.height(20.dp))
        Surface(color = Color(0xFFFFF5E2), shape = RoundedCornerShape(16.dp)) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Default.Info, contentDescription = null, tint = Navy)
                Spacer(Modifier.width(10.dp))
                Text("This is the first interface foundation. AI execution, project saving and export will be implemented and tested in later development phases. No simulated AI result is shown.", color = Navy, fontSize = 12.sp, lineHeight = 18.sp)
            }
        }
        Spacer(Modifier.weight(1f))
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Back to dashboard") }
    }
}
