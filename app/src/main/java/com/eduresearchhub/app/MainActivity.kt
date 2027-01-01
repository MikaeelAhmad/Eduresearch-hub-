package com.eduresearchhub.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.io.ByteArrayOutputStream
import android.os.Bundle
import android.graphics.Paint
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.widget.Toast
import java.text.DateFormat
import java.util.Date
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import org.json.JSONArray
import org.json.JSONObject
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import android.util.Base64
import kotlinx.coroutines.withContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Navy = Color(0xFF101B32)
private val NavySoft = Color(0xFF1B2A47)
private val Gold = Color(0xFFD8AD55)
private val Canvas = Color(0xFFF5F6F8)
private val Ink = Color(0xFF172238)
private val Muted = Color(0xFF6D7788)

data class StudioTool(val title: String, val subtitle: String, val icon: ImageVector, val description: String)
data class SavedDraft(val id: Long, val tool: String, val title: String, val body: String, val updatedAt: Long, val favorite: Boolean = false)

private data class WorkspaceAttachment(val uri: Uri, val name: String, val mimeType: String, val sizeBytes: Long)

private data class WorkspaceTemplate(val name: String, val content: String)

private fun templatesFor(tool: String): List<WorkspaceTemplate> = when (tool) {
    "AI Article Writer" -> listOf(
        WorkspaceTemplate("Educational article", "TITLE:\n\nINTRODUCTION\n\nMain discussion\n\nExamples and evidence\n\nCONCLUSION\n\nREFERENCES (verify every source)"),
        WorkspaceTemplate("Academic essay", "TITLE:\n\nTHESIS STATEMENT\n\nINTRODUCTION\n\nARGUMENT 1\n\nARGUMENT 2\n\nCOUNTERARGUMENT\n\nCONCLUSION\n\nREFERENCES"),
        WorkspaceTemplate("Report", "REPORT TITLE\nDate: \nPrepared by: \n\n1. EXECUTIVE SUMMARY\n\n2. BACKGROUND\n\n3. FINDINGS\n\n4. RECOMMENDATIONS\n\n5. CONCLUSION")
    )
    "Research Assistant" -> listOf(
        WorkspaceTemplate("Research proposal", "RESEARCH TITLE\n\n1. BACKGROUND TO THE STUDY\n\n2. STATEMENT OF THE PROBLEM\n\n3. AIM AND OBJECTIVES\n\n4. RESEARCH QUESTIONS\n\n5. SIGNIFICANCE\n\n6. METHODOLOGY\n\n7. REFERENCES (verify sources)"),
        WorkspaceTemplate("Literature review", "TOPIC:\n\nSCOPE AND SEARCH STRATEGY\n\nTHEME 1\n\nTHEME 2\n\nAREAS OF AGREEMENT\n\nRESEARCH GAPS\n\nSUMMARY\n\nVERIFIED REFERENCES"),
        WorkspaceTemplate("Source evaluation", "SOURCE TITLE:\nAUTHOR / ORGANISATION:\nPUBLICATION DATE:\nURL / IDENTIFIER:\n\nMAIN CLAIMS:\n\nEVIDENCE PROVIDED:\n\nLIMITATIONS / BIAS:\n\nRELEVANCE TO MY RESEARCH:")
    )
    "Book Creator" -> listOf(
        WorkspaceTemplate("Book outline", "BOOK TITLE\nSubtitle:\nAuthor:\n\nPREFACE\n\nTABLE OF CONTENTS\n1. Chapter One\n2. Chapter Two\n3. Chapter Three\n\nCONCLUSION\n\nABOUT THE AUTHOR"),
        WorkspaceTemplate("Chapter draft", "CHAPTER TITLE\n\nLEARNING / READING OBJECTIVES\n\nINTRODUCTION\n\nSECTION 1\n\nSECTION 2\n\nKEY TAKEAWAYS\n\nCHAPTER SUMMARY"),
        WorkspaceTemplate("Non-fiction book plan", "BOOK CONCEPT:\nTARGET READERS:\nPURPOSE:\n\nPART ONE\n\nPART TWO\n\nPART THREE\n\nRESEARCH NEEDED:\n\nEDITORIAL NOTES:")
    )
    "Hausa Translator" -> listOf(
        WorkspaceTemplate("Hausa to English", "HAUSA ORIGINAL:\n\nENGLISH TRANSLATION:\n\nNOTES ON CONTEXT / IDIOMS:\n\nTERMS TO VERIFY:"),
        WorkspaceTemplate("English to Hausa", "ENGLISH ORIGINAL:\n\nFASSARAR HAUSA:\n\nBAYANIN MA'ANA DA MAHALLI:\n\nKALMOMIN DA ZA A TABBATAR:"),
        WorkspaceTemplate("Proofreading", "ORIGINAL TEXT:\n\nCORRECTED TEXT:\n\nGRAMMAR / SPELLING NOTES:\n\nMEANING TO PRESERVE:")
    )
    "Lesson Creator" -> listOf(
        WorkspaceTemplate("Lesson plan", "SUBJECT:\nTOPIC:\nCLASS / LEVEL:\nDURATION:\nDATE:\n\nLEARNING OBJECTIVES:\n\nTEACHING MATERIALS:\n\nINTRODUCTION:\n\nTEACHER ACTIVITIES:\n\nLEARNER ACTIVITIES:\n\nASSESSMENT:\n\nHOMEWORK:"),
        WorkspaceTemplate("Scheme of work", "TERM:\nCLASS:\nSUBJECT:\n\nWEEK | TOPIC | LEARNING OUTCOMES | RESOURCES | ASSESSMENT\n\n"),
        WorkspaceTemplate("Practical lesson", "SKILL / PRACTICAL TOPIC:\nSAFETY PRECAUTIONS:\nTOOLS AND MATERIALS:\n\nDEMONSTRATION STEPS:\n1. \n2. \n3. \n\nLEARNER PRACTICE:\nASSESSMENT RUBRIC:")
    )
    "Quiz Generator" -> listOf(
        WorkspaceTemplate("Multiple-choice quiz", "QUIZ TITLE:\nSUBJECT / TOPIC:\nTIME ALLOWED:\nINSTRUCTIONS:\n\n1. Question\nA. Option\nB. Option\nC. Option\nD. Option\n\nANSWER KEY:\n1. \n\nMARKING GUIDE:"),
        WorkspaceTemplate("Mixed assessment", "ASSESSMENT TITLE:\n\nSECTION A — TRUE / FALSE\n1. \n\nSECTION B — FILL IN THE BLANKS\n1. \n\nSECTION C — SHORT ANSWER\n1. \n\nANSWER KEY AND MARKS:"),
        WorkspaceTemplate("Essay marking guide", "QUESTION:\n\nEXPECTED POINTS:\n1. \n2. \n3. \n\nMARK ALLOCATION:\nCONTENT: /\nORGANISATION: /\nLANGUAGE: /\nTOTAL: /\n\nACCEPTABLE ALTERNATIVES:")
    )
    "Islamic Knowledge" -> listOf(
        WorkspaceTemplate("Qur'an study notes", "TOPIC:\n\nQUR'AN VERSE (Arabic text and exact reference):\n\nTRANSLATION (identify translator):\n\nTAFSIR SOURCE:\n\nLESSONS AND REFLECTIONS:\n\nVERIFY TEXT AND REFERENCE BEFORE SHARING."),
        WorkspaceTemplate("Hadith study notes", "TOPIC:\n\nHADITH TEXT (verify exact wording):\n\nCOLLECTION AND REFERENCE:\n\nGRADING (only if reliably sourced):\n\nSCHOLARLY EXPLANATION:\n\nBENEFITS AND LESSONS:\n\nNOTE DIFFERENCES OF OPINION WHERE RELEVANT."),
        WorkspaceTemplate("Islamic topic outline", "TOPIC:\n\nQUR'AN EVIDENCE (verified):\n\nHADITH EVIDENCE (verified):\n\nSCHOLARLY VIEWS AND SOURCES:\n\nPRACTICAL LESSONS:\n\nPOINTS REQUIRING FURTHER VERIFICATION:")
    )
    "Social Media Content" -> listOf(
        WorkspaceTemplate("Educational post", "HOOK / OPENING:\n\nMAIN MESSAGE:\n\nKEY POINTS:\n1. \n2. \n3. \n\nCALL TO ACTION:\n\nHASHTAGS:"),
        WorkspaceTemplate("Awareness campaign", "CAMPAIGN NAME:\nAUDIENCE:\nOBJECTIVE:\n\nCORE MESSAGE:\n\nPOST 1 — AWARENESS:\n\nPOST 2 — EDUCATION:\n\nPOST 3 — ACTION:\n\nHASHTAGS:"),
        WorkspaceTemplate("Short caption", "OPENING LINE:\n\nCAPTION:\n\nQUESTION / CALL TO ACTION:\n\nHASHTAGS:")
    )
    "AI Image Creator" -> listOf(
        WorkspaceTemplate("Educational illustration brief", "SUBJECT:\nLEARNING OBJECTIVE:\nVISUAL STYLE:\nCOMPOSITION:\nCOLOURS:\nTEXT TO INCLUDE:\nAUDIENCE:\nAVOID / EXCLUSIONS:"),
        WorkspaceTemplate("Poster brief", "POSTER TITLE:\nMAIN MESSAGE:\nSUPPORTING TEXT:\nTARGET AUDIENCE:\nLAYOUT:\nBRAND COLOURS:\nFORMAT / ASPECT RATIO:\nSPELLING CHECK:"),
        WorkspaceTemplate("Book cover brief", "BOOK TITLE:\nAUTHOR:\nGENRE / SUBJECT:\nCENTRAL VISUAL:\nMOOD:\nCOLOUR PALETTE:\nFRONT COVER TEXT:\nTRIM SIZE:")
    )
    "Video Script Creator" -> listOf(
        WorkspaceTemplate("Explainer video", "VIDEO TITLE:\nTARGET AUDIENCE:\nDURATION:\n\nHOOK (0–10 seconds):\n\nINTRODUCTION:\n\nSCENE 1 — VISUAL / NARRATION:\n\nSCENE 2 — VISUAL / NARRATION:\n\nCONCLUSION:\n\nCALL TO ACTION:"),
        WorkspaceTemplate("Short-form video", "HOOK:\n\nSCENE 1:\nVISUAL:\nVOICEOVER:\n\nSCENE 2:\nVISUAL:\nVOICEOVER:\n\nENDING / CTA:"),
        WorkspaceTemplate("Documentary outline", "WORKING TITLE:\nCENTRAL QUESTION:\n\nOPENING SEQUENCE:\n\nBACKGROUND AND CONTEXT:\n\nINTERVIEWS / EVIDENCE NEEDED:\n\nSTORY DEVELOPMENT:\n\nCONCLUSION:\n\nFACT-CHECKING NOTES:")
    )
    else -> emptyList()
}

private val studioTools = listOf(
    StudioTool("AI Article Writer", "Essays, reports and articles", Icons.Default.Article, "Create structured educational articles, essays, reports and stories."),
    StudioTool("Research Assistant", "Explore topics and sources", Icons.Default.Search, "Organise research questions, summaries and citations. Sources must be verified and never invented."),
    StudioTool("Book Creator", "Build books chapter by chapter", Icons.Default.MenuBook, "Plan a book, organise chapters, prepare a table of contents and export finished work."),
    StudioTool("Hausa Translator", "Hausa ↔ English", Icons.Default.Translate, "Translate and proofread Hausa and English while preserving ƙ, ɗ and ɓ."),
    StudioTool("Lesson Creator", "Plans and learning outcomes", Icons.Default.School, "Prepare lesson plans, objectives, teaching materials, activities and assessments."),
    StudioTool("Quiz Generator", "Questions and marking guides", Icons.Default.Quiz, "Prepare multiple-choice, true/false, fill-in, short-answer and essay questions with marking guides."),
    StudioTool("Islamic Knowledge", "Careful, source-led learning", Icons.Default.AccountBalance, "Support Islamic learning with careful Qur'an and Hadith references. Never fabricate quotations or references."),
    StudioTool("Social Media Content", "Posts, captions and campaigns", Icons.Default.Campaign, "Draft educational posts, captions, awareness campaigns and hashtags in Hausa or English."),
    StudioTool("AI Image Creator", "Educational visual concepts", Icons.Default.Image, "Create educational illustrations, posters, diagrams and book-cover concepts through a real image provider."),
    StudioTool("Video Script Creator", "Scripts and scene planning", Icons.Default.Videocam, "Plan hooks, narration, scenes and calls to action for videos and documentaries.")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val recoveryParts = intent?.data?.fragment
            ?.split("&")
            ?.mapNotNull { part ->
                val pair = part.split("=", limit = 2)
                if (pair.size == 2) pair[0] to android.net.Uri.decode(pair[1]) else null
            }?.toMap().orEmpty()
        val recoveryToken = recoveryParts["access_token"]
            ?.takeIf { recoveryParts["type"] == "recovery" }
        setContent { EdureSearchApp(recoveryAccessToken = recoveryToken) }
    }
}

internal fun loadDrafts(context: Context): List<SavedDraft> {
    val raw = context.getSharedPreferences("eduresearch_local", Context.MODE_PRIVATE)
        .getString("drafts", "[]") ?: "[]"
    fun preserveRecoveryCopy() {
        // Keep the first recovery copy intact until the user explicitly exports it.
        val prefs = context.getSharedPreferences("eduresearch_local", Context.MODE_PRIVATE)
        if (prefs.getString("drafts_recovery", null) == null) {
            prefs.edit()
                .putString("drafts_recovery", raw)
                .putLong("drafts_recovery_saved_at", System.currentTimeMillis())
                .apply()
        }
    }
    if (!isLocalDraftPayloadWithinLimits(raw.length, 0)) {
        preserveRecoveryCopy()
        return emptyList()
    }
    return try {
        val array = JSONArray(raw)
        if (!isLocalDraftPayloadWithinLimits(raw.length, array.length())) {
            preserveRecoveryCopy()
            return emptyList()
        }
        val recovered = mutableListOf<SavedDraft>()
        val recoveredIds = mutableSetOf<Long>()
        var invalidRecords = false
        for (index in 0 until array.length()) {
            try {
                val item = array.getJSONObject(index)
                val id = item.getLong("id")
                val tool = item.getString("tool")
                val title = item.getString("title")
                val body = item.getString("body")
                val updatedAt = item.getLong("updatedAt")
                if (!isValidStoredDraftRecord(id, tool, title, body, updatedAt, recoveredIds)) {
                    invalidRecords = true
                } else {
                    recoveredIds.add(id)
                    recovered.add(SavedDraft(id, tool, title, body, updatedAt, item.optBoolean("favorite", false)))
                }
            } catch (_: Exception) {
                invalidRecords = true
            }
        }
        if (invalidRecords) preserveRecoveryCopy()
        recovered.sortedByDescending { it.updatedAt }
    } catch (_: Exception) {
        // Preserve the original payload before returning an empty list. This prevents
        // the next save from silently overwriting a damaged local drafts record.
        preserveRecoveryCopy()
        emptyList()
    }
}

private fun storeDrafts(context: Context, drafts: List<SavedDraft>): Boolean {
    val invalidRecord = validateDraftCollectionForStorage(drafts)
    if (invalidRecord != null) {
        Toast.makeText(context, "Cannot save project data: $invalidRecord.", Toast.LENGTH_LONG).show()
        return false
    }
    // Reserve the worst-case JSON escape expansion (\uXXXX) before allocating the JSON array.
    val estimatedJsonChars = drafts.sumOf {
        estimateDraftJsonChars(it.tool, it.title, it.body)
    }
    if (!canStoreDraftCollection(drafts.size, estimatedJsonChars)) {
        Toast.makeText(context, "Cannot save: local project storage limit reached. Export a backup or remove old projects.", Toast.LENGTH_LONG).show()
        return false
    }
    val array = JSONArray()
    drafts.forEach { draft ->
        array.put(JSONObject().put("id", draft.id).put("tool", draft.tool)
            .put("title", draft.title).put("body", draft.body).put("updatedAt", draft.updatedAt).put("favorite", draft.favorite))
    }
    val json = array.toString()
    if (json.length > MAX_LOCAL_DRAFTS_JSON_CHARS) {
        Toast.makeText(context, "Cannot save: local project data is too large. Export a backup or remove old projects.", Toast.LENGTH_LONG).show()
        return false
    }
    val saved = context.getSharedPreferences("eduresearch_local", Context.MODE_PRIVATE)
        .edit().putString("drafts", json).commit()
    if (!saved) {
        Toast.makeText(context, "Could not save projects to this device. Check available storage and try again.", Toast.LENGTH_LONG).show()
    }
    return saved
}

@Composable
private fun EdureSearchApp(recoveryAccessToken: String? = null) {
    val context = LocalContext.current
    var selectedTool by remember { mutableStateOf<StudioTool?>(null) }
    var selectedDraftId by remember { mutableStateOf<Long?>(null) }
    var showProjects by remember { mutableStateOf(false) }
    var showChatAssistant by remember { mutableStateOf(false) }
    var showAuth by remember { mutableStateOf(recoveryAccessToken != null) }
    var authSession by remember { mutableStateOf(SupabaseAuthClient.currentSession(context)) }
    var query by remember { mutableStateOf("") }
    var darkMode by remember { mutableStateOf(context.getSharedPreferences("eduresearch_local", Context.MODE_PRIVATE).getBoolean("dark_mode", false)) }
    val database = remember { RoomDraftDatabase.get(context) }
    val scope = rememberCoroutineScope()
    var drafts by remember { mutableStateOf(emptyList<SavedDraft>()) }
    var storageReady by remember { mutableStateOf(false) }

    LaunchedEffect(database) {
        drafts = withContext(Dispatchers.IO) { migrateLegacyDrafts(context, database) }
        storageReady = true
    }

    LaunchedEffect(Unit) {
        try { authSession = SupabaseAuthClient.restoreSession(context) }
        catch (_: Exception) { /* Keep the encrypted session for retry after transient network errors. */ }
    }

    fun persistDrafts(updated: List<SavedDraft>, successMessage: String? = null, afterSave: () -> Unit = {}) {
        scope.launch {
            val saved = withContext(Dispatchers.IO) { saveDraftsToRoom(database, updated) }
            if (saved) {
                drafts = updated
                afterSave()
                if (successMessage != null) Toast.makeText(context, successMessage, Toast.LENGTH_SHORT).show()
            } else Toast.makeText(context, "Could not save projects to the database. Your previous local backup remains preserved.", Toast.LENGTH_LONG).show()
        }
    }

    BackHandler(enabled = showProjects || showChatAssistant || showAuth) {
        when { showAuth -> showAuth = false; showChatAssistant -> showChatAssistant = false; else -> showProjects = false }
    }

    MaterialTheme(
        colorScheme = if (darkMode) darkColorScheme(primary = Gold, background = Navy, surface = NavySoft)
        else lightColorScheme(primary = Navy, secondary = Gold, background = Canvas, surface = Color.White)
    ) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            if (!storageReady) {
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    CircularProgressIndicator(color = Gold)
                    Spacer(Modifier.height(12.dp))
                    Text("Preparing your saved projects…", color = MaterialTheme.colorScheme.onBackground, textAlign = TextAlign.Center)
                }
            } else when {
                selectedTool != null -> ToolWorkspace(
                    tool = selectedTool!!,
                    existing = drafts.firstOrNull { it.id == selectedDraftId },
                    darkMode = darkMode,
                    onSave = { title, body, onSaved ->
                        val current = drafts.firstOrNull { it.id == selectedDraftId }
                        val itemId = current?.id ?: nextAvailableDraftId(drafts.map { it.id }.toMutableSet())
                        val cleanTitle = title.trim().ifBlank { selectedTool!!.title }
                        val item = SavedDraft(itemId, selectedTool!!.title,
                            cleanTitle, body, System.currentTimeMillis())
                        val updated = (listOf(item) + drafts.filterNot { it.id == item.id }).sortedByDescending { it.updatedAt }
                        persistDrafts(updated) {
                            selectedDraftId = item.id
                            onSaved()
                        }
                    },
                    onBack = { selectedTool = null; selectedDraftId = null }
                )
                showProjects -> ProjectsScreen(
                    drafts = drafts,
                    darkMode = darkMode,
                    onBack = { showProjects = false },
                    onOpen = { draft ->
                        selectedDraftId = draft.id
                        selectedTool = studioTools.firstOrNull { it.title == draft.tool }
                        showProjects = false
                    },
                    onRename = { draft, newTitle ->
                        val updated = drafts.map { item ->
                            if (item.id == draft.id) item.copy(title = newTitle, updatedAt = System.currentTimeMillis()) else item
                        }.sortedByDescending { it.updatedAt }
                        persistDrafts(updated)
                    },
                    onDelete = { draft ->
                        val updated = drafts.filterNot { it.id == draft.id }
                        persistDrafts(updated)
                    },
                    onToggleFavorite = { draft ->
                        val updated = drafts.map { item ->
                            if (item.id == draft.id) item.copy(favorite = !item.favorite, updatedAt = System.currentTimeMillis()) else item
                        }
                        persistDrafts(updated)
                    },
                    onDuplicate = { draft ->
                        val copy = draft.copy(
                            id = nextAvailableDraftId(drafts.map { it.id }.toMutableSet()),
                            title = duplicateProjectTitle(draft.title),
                            updatedAt = System.currentTimeMillis()
                        )
                        val updated = (listOf(copy) + drafts).sortedByDescending { it.updatedAt }
                        persistDrafts(updated)
                    },
                    onImport = { imported ->
                        if (!canMergeDraftCounts(drafts.size, imported.size)) {
                            throw IllegalArgumentException("Restoring these projects would exceed the 10,000-project device limit")
                        }
                        val usedIds = drafts.map { it.id }.toMutableSet()
                        val safeImported = imported.map { item ->
                            if (usedIds.add(item.id)) item
                            else item.copy(id = nextAvailableDraftId(usedIds))
                        }
                        val updated = (safeImported + drafts).sortedByDescending { it.updatedAt }
                        persistDrafts(updated, "${imported.size} project(s) restored")
                    }
                )
                showChatAssistant -> ChatAssistantScreen(
                    darkMode = darkMode,
                    onBack = { showChatAssistant = false }
                )
                showAuth -> AuthScreen(
                    darkMode = darkMode,
                    session = authSession,
                    recoveryAccessToken = recoveryAccessToken,
                    onSessionChanged = { authSession = it },
                    onBack = { showAuth = false }
                )
                else -> Dashboard(
                    query = query,
                    onQueryChange = { query = it },
                    onToolClick = { selectedDraftId = null; selectedTool = it },
                    darkMode = darkMode,
                    onThemeChange = { enabled ->
                        darkMode = enabled
                        context.getSharedPreferences("eduresearch_local", Context.MODE_PRIVATE)
                            .edit().putBoolean("dark_mode", enabled).apply()
                    },
                    projectCount = drafts.size,
                    recentDrafts = drafts.take(3),
                    onOpenDraft = { draft ->
                        selectedDraftId = draft.id
                        selectedTool = studioTools.firstOrNull { it.title == draft.tool }
                    },
                    onProjectsClick = { showProjects = true },
                    onChatClick = { showChatAssistant = true },
                    onAuthClick = { showAuth = true },
                    accountEmail = authSession?.email
                )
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
    onThemeChange: (Boolean) -> Unit,
    projectCount: Int,
    recentDrafts: List<SavedDraft>,
    onOpenDraft: (SavedDraft) -> Unit,
    onProjectsClick: () -> Unit,
    onChatClick: () -> Unit,
    onAuthClick: () -> Unit,
    accountEmail: String?
) {
    val filtered = studioTools.filter {
        it.title.contains(query, ignoreCase = true) || it.subtitle.contains(query, ignoreCase = true)
    }
    var showAbout by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(22.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("EDURESEARCH HUB", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text("Digital AI Studio", color = if (darkMode) Color.White else Navy, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
            }
            IconButton(onClick = onAuthClick) {
                Icon(Icons.Default.AccountCircle, contentDescription = "Account", tint = if (darkMode) Gold else Navy)
            }
            IconButton(onClick = { showAbout = true }) {
                Icon(Icons.Default.Info, contentDescription = "About EdureSearch Hub", tint = if (darkMode) Gold else Navy)
            }
            Surface(shape = RoundedCornerShape(14.dp), color = Navy) {
                Icon(Icons.Default.AutoAwesome, contentDescription = "Studio mark", tint = Gold, modifier = Modifier.padding(13.dp).size(25.dp))
            }
        }
        if (accountEmail != null) {
            Text("Signed in as $accountEmail", color = if (darkMode) Color(0xFFB7C1D0) else Muted, fontSize = 11.sp)
            Spacer(Modifier.height(8.dp))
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
        Spacer(Modifier.height(14.dp))
        Button(
            onClick = onChatClick,
            modifier = Modifier.fillMaxWidth().height(58.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Navy)
        ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Gold)
            Spacer(Modifier.width(10.dp))
            Text("Chat with AI", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.weight(1f))
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.White)
        }
        Spacer(Modifier.height(14.dp))
        Surface(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onProjectsClick),
            color = if (darkMode) NavySoft else Color.White,
            shape = RoundedCornerShape(16.dp), shadowElevation = 1.dp
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.FolderOpen, contentDescription = null, tint = Gold)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("My Projects", fontWeight = FontWeight.Bold, color = if (darkMode) Color.White else Ink)
                    Text("$projectCount saved local drafts", color = Muted, fontSize = 11.sp)
                }
                Icon(Icons.Default.ChevronRight, contentDescription = "Open projects", tint = Muted)
            }
        }
        if (recentDrafts.isNotEmpty()) {
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Recently opened work", color = if (darkMode) Color.White else Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("Latest 3", color = Muted, fontSize = 11.sp)
            }
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                recentDrafts.forEach { draft ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable { onOpenDraft(draft) },
                        color = if (darkMode) NavySoft else Color.White,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(Modifier.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Description, contentDescription = null, tint = Gold)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(draft.title, color = if (darkMode) Color.White else Ink, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                Text(draft.tool, color = Muted, fontSize = 11.sp, maxLines = 1)
                            }
                            Icon(Icons.Default.ChevronRight, contentDescription = "Open project", tint = Muted)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        OutlinedTextField(
            value = query, onValueChange = onQueryChange, modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Search your studio tools…") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true, shape = RoundedCornerShape(16.dp)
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
        if (filtered.isEmpty()) Text("No tools match that search.", color = Muted, modifier = Modifier.padding(12.dp))
        else Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            filtered.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { tool -> ToolCard(tool, Modifier.weight(1f), darkMode) { onToolClick(tool) } }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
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
    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            title = { Text("About EdureSearch Hub") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Digital AI Studio  •  Version 0.3.0", fontWeight = FontWeight.SemiBold)
                    Text("A local-first educational writing, learning and research workspace.")
                    Text("Currently available: ten workspaces, Room-based local projects with legacy migration, Crossref scholarly metadata search, templates, PDF/TXT export, JSON backup and restore.")
                    Text("AI text generation and Hausa translation are wired to a configurable Supabase/Gemini backend but require owner setup. Research Assistant searches Crossref metadata and checks DOI records. Image generation, broad web search, user accounts and cloud sync remain incomplete.")
                    Text("Your saved drafts remain in this app's private local storage unless you export or share them. Uninstalling the app may erase local drafts; keep a backup.")
                    Text("If the local drafts record cannot be read, the app preserves a recovery copy before allowing new saves.")
                    Text("No paid service is activated by this test build.")
                }
            },
            confirmButton = { TextButton(onClick = { showAbout = false }) { Text("Close") } }
        )
    }
}

@Composable
private fun ToolCard(tool: StudioTool, modifier: Modifier, darkMode: Boolean, onClick: () -> Unit) {
    Surface(modifier = modifier.clickable(onClick = onClick),
        color = if (darkMode) NavySoft else Color.White,
        shape = RoundedCornerShape(18.dp), shadowElevation = if (darkMode) 0.dp else 2.dp) {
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
private fun ToolWorkspace(
    tool: StudioTool,
    existing: SavedDraft?,
    darkMode: Boolean,
    onSave: (String, String, () -> Unit) -> Unit,
    onBack: () -> Unit
) {
    var title by remember(existing?.id, tool.title) { mutableStateOf(existing?.title ?: "") }
    var body by remember(existing?.id, tool.title) { mutableStateOf(existing?.body ?: "") }
    var savedTitle by remember(existing?.id, tool.title) { mutableStateOf(existing?.title ?: "") }
    var savedBody by remember(existing?.id, tool.title) { mutableStateOf(existing?.body ?: "") }
    var saved by remember { mutableStateOf(false) }
    var showTemplatePicker by remember { mutableStateOf(false) }
    var showExitConfirmation by remember { mutableStateOf(false) }
    var researchQuery by remember { mutableStateOf("") }
    var researchResults by remember { mutableStateOf(emptyList<ResearchSource>()) }
    var researchLoading by remember { mutableStateOf(false) }
    var researchError by remember { mutableStateOf<String?>(null) }
    var aiLoading by remember { mutableStateOf(false) }
    var aiElapsedSeconds by remember { mutableStateOf(0) }
    var aiStage by remember { mutableStateOf("Preparing your request…") }
    var attachment by remember { mutableStateOf<WorkspaceAttachment?>(null) }
    var generatedImage by remember { mutableStateOf<Bitmap?>(null) }
    var generatedImageBase64 by remember { mutableStateOf<String?>(null) }
    var aiError by remember { mutableStateOf<String?>(null) }
    var showAiSetup by remember { mutableStateOf(false) }
    var aiSetupUrl by remember { mutableStateOf("") }
    var aiSetupKey by remember { mutableStateOf("") }
    val researchScope = rememberCoroutineScope()
    val hasUnsavedChanges = title != savedTitle || body != savedBody
    val requestExit = {
        if (hasUnsavedChanges) showExitConfirmation = true else onBack()
    }
    BackHandler { requestExit() }
    val context = LocalContext.current
    LaunchedEffect(aiLoading) {
        if (aiLoading) {
            aiElapsedSeconds = 0
            while (aiLoading) { delay(1000); aiElapsedSeconds += 1 }
        }
    }
    val attachmentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) { }
            val resolver = context.contentResolver
            val mime = resolver.getType(uri) ?: "application/octet-stream"
            val name = resolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null } ?: "Selected file"
            val size = resolver.query(uri, arrayOf(android.provider.OpenableColumns.SIZE), null, null, null)?.use { cursor -> if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0) else 0L } ?: 0L
            if (size > 8L * 1024 * 1024) aiError = "Files must be 8 MB or smaller."
            else if (mime !in setOf("application/pdf", "text/plain", "text/csv") && !mime.startsWith("image/")) aiError = "Choose a PDF, TXT, CSV or supported image file."
            else { attachment = WorkspaceAttachment(uri, name, mime, size); aiError = null }
        }
    }
    val imageSaveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        if (uri != null && generatedImageBase64 != null) {
            try {
                val bitmap = generatedImage ?: throw IllegalStateException("No generated image is available.")
                context.contentResolver.openOutputStream(uri)?.use { output ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
                }
                Toast.makeText(context, "Generated image saved.", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {
                Toast.makeText(context, "Unable to save generated image.", Toast.LENGTH_LONG).show()
            }
        }
    }
    val textLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) {
            try {
                val output = context.contentResolver.openOutputStream(uri)
                    ?: throw IllegalStateException("Unable to open selected file")
                output.bufferedWriter(Charsets.UTF_8).use {
                    it.write((title.ifBlank { tool.title }) + "\n" + tool.title + "\n\n" + body)
                }
                Toast.makeText(context, "Text document exported.", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {
                Toast.makeText(context, "Unable to export text document.", Toast.LENGTH_LONG).show()
            }
        }
    }
    val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) {
            val document = PdfDocument()
            try {
                val pageWidth = 595
                val pageHeight = 842
                val margin = 48f
                val contentWidth = pageWidth - (margin * 2)
                val bottomLimit = pageHeight - 55f
                val titlePaint = Paint().apply {
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textSize = 20f
                    color = android.graphics.Color.rgb(16, 27, 50)
                }
                val bodyPaint = Paint().apply {
                    textSize = 11f
                    color = android.graphics.Color.rgb(35, 45, 60)
                }
                var pageNumber = 1
                var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                var y = 70f

                fun drawFooter(target: PdfDocument.Page, number: Int) {
                    val footerPaint = Paint(bodyPaint).apply {
                        textSize = 9f
                        color = android.graphics.Color.GRAY
                    }
                    target.canvas.drawText("EdureSearch Hub - Digital AI Studio", margin, pageHeight - 28f, footerPaint)
                    target.canvas.drawText("Page $number", pageWidth - margin - 42f, pageHeight - 28f, footerPaint)
                }

                fun nextPage() {
                    drawFooter(page, pageNumber)
                    document.finishPage(page)
                    pageNumber++
                    page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                    y = 60f
                }

                fun ensureSpace(height: Float) {
                    if (y + height > bottomLimit) nextPage()
                }

                // Wrap long titles rather than allowing them to run beyond the page edge.
                var titleRemaining = title.ifBlank { tool.title }
                while (titleRemaining.isNotEmpty()) {
                    val measured = titlePaint.breakText(titleRemaining, true, contentWidth, null).coerceAtLeast(1)
                    val count = pdfLineBreakIndex(titleRemaining, measured)
                    ensureSpace(27f)
                    page.canvas.drawText(titleRemaining.substring(0, count).trimEnd(), margin, y, titlePaint)
                    titleRemaining = titleRemaining.substring(count).trimStart()
                    y += 25f
                }
                ensureSpace(25f)
                page.canvas.drawText(tool.title, margin, y, bodyPaint)
                y += 28f

                for (paragraph in body.split('\n')) {
                    var remaining = paragraph
                    if (remaining.isEmpty()) {
                        ensureSpace(17f)
                        y += 17f
                    }
                    while (remaining.isNotEmpty()) {
                        ensureSpace(17f)
                        val measured = bodyPaint.breakText(remaining, true, contentWidth, null).coerceAtLeast(1)
                        val count = pdfLineBreakIndex(remaining, measured)
                        page.canvas.drawText(remaining.substring(0, count).trimEnd(), margin, y, bodyPaint)
                        remaining = remaining.substring(count).trimStart()
                        y += 17f
                    }
                }

                drawFooter(page, pageNumber)
                document.finishPage(page)
                val output = context.contentResolver.openOutputStream(uri)
                    ?: throw IllegalStateException("Unable to open the selected document.")
                output.use { document.writeTo(it) }
                Toast.makeText(context, "PDF exported successfully.", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {
                Toast.makeText(context, "Unable to export PDF. Please try again.", Toast.LENGTH_LONG).show()
            } finally {
                document.close()
            }
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).background(if (darkMode) Navy else Canvas).padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = requestExit) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") }
            Text("Studio workspace", color = if (darkMode) Color(0xFFB7C1D0) else Muted, fontSize = 13.sp)
        }
        Spacer(Modifier.height(20.dp))
        Surface(color = Navy, shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.fillMaxWidth().padding(22.dp)) {
                Icon(tool.icon, contentDescription = null, tint = Gold, modifier = Modifier.size(34.dp))
                Spacer(Modifier.height(14.dp))
                Text(tool.title, color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(7.dp))
                Text(tool.subtitle, color = Gold, fontSize = 13.sp)
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("Workspace", color = if (darkMode) Color.White else Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(tool.description, color = if (darkMode) Color(0xFFB7C1D0) else Muted, fontSize = 13.sp, lineHeight = 19.sp)
        if (tool.title == "Research Assistant") {
            Spacer(Modifier.height(16.dp))
            Card(colors = CardDefaults.cardColors(containerColor = if (darkMode) NavySoft else Color.White)) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text("Live scholarly source search", fontWeight = FontWeight.Bold, color = if (darkMode) Color.White else Ink)
                    Spacer(Modifier.height(5.dp))
                    Text("Search Crossref's academic publication registry. DOI records are checked against Crossref before being labelled verified.", fontSize = 12.sp, color = Muted)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = researchQuery, onValueChange = { researchQuery = it },
                        modifier = Modifier.fillMaxWidth(), label = { Text("Research topic or question") },
                        placeholder = { Text("e.g. digital learning in rural schools") }, singleLine = true
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            researchScope.launch {
                                researchLoading = true
                                researchError = null
                                researchResults = emptyList()
                                try {
                                    researchResults = CrossrefResearch.search(researchQuery.trim())
                                } catch (error: Exception) {
                                    researchError = error.message ?: "Research search failed. Check your internet connection."
                                } finally {
                                    researchLoading = false
                                }
                            }
                        },
                        enabled = researchQuery.isNotBlank() && !researchLoading,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (researchLoading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Default.Search, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (researchLoading) "Searching sources…" else "Search academic sources")
                    }
                    researchError?.let { Text(it, color = Color(0xFFB54747), fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp)) }
                    researchResults.forEach { source ->
                        Divider(Modifier.padding(vertical = 10.dp))
                        Text(source.title, fontWeight = FontWeight.SemiBold, color = if (darkMode) Color.White else Ink)
                        if (source.authors.isNotBlank()) Text(source.authors, fontSize = 11.sp, color = Muted)
                        Text(listOfNotNull(source.publisher.takeIf { it.isNotBlank() }, source.year.takeIf { it.isNotBlank() }).joinToString(" • "), fontSize = 11.sp, color = Muted)
                        Text(if (source.verified) "DOI record verified in Crossref" else "DOI record could not be verified", color = if (source.verified) Color(0xFF26734D) else Color(0xFFB7791F), fontSize = 11.sp)
                        TextButton(onClick = {
                            val target = source.url.ifBlank { "https://doi.org/${source.doi}" }
                            try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target))) }
                            catch (_: Exception) { Toast.makeText(context, "No browser available to open this source.", Toast.LENGTH_SHORT).show() }
                        }, enabled = source.url.isNotBlank() || source.doi.isNotBlank()) { Text("Open source / DOI") }
                        TextButton(onClick = {
                            val doiReference = source.doi.takeIf { it.isNotBlank() }?.let { " https://doi.org/$it" }.orEmpty()
                            val citation = "${source.authors.ifBlank { "Author not listed" }} (${source.year.ifBlank { "n.d." }}). ${source.title}. ${source.publisher}.$doiReference"
                            body = body.trimEnd() + (if (body.isBlank()) "" else "\n\n") + "REFERENCES\n" + citation
                            saved = false
                        }) { Text("Add reference to draft") }
                    }
                    if (researchResults.isNotEmpty()) {
                        Text("Verification confirms the DOI metadata exists in Crossref; it does not independently prove the paper's findings or guarantee full-text access.", fontSize = 11.sp, color = Muted)
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(value = title, onValueChange = { title = it; saved = false },
            modifier = Modifier.fillMaxWidth(), label = { Text("Project title") },
            placeholder = { Text("Enter a title for your work") }, singleLine = true,
            shape = RoundedCornerShape(14.dp), colors = if (darkMode) OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Gold, unfocusedBorderColor = Color(0xFF66738A), focusedLabelColor = Gold, unfocusedLabelColor = Color(0xFFB7C1D0), cursorColor = Gold) else OutlinedTextFieldDefaults.colors())
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(value = body, onValueChange = { body = it; saved = false },
            modifier = Modifier.fillMaxWidth().heightIn(min = 190.dp),
            label = { Text("Your notes or content") },
            placeholder = { Text("Write, paste or organise your content here…") },
            shape = RoundedCornerShape(14.dp), colors = if (darkMode) OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Gold, unfocusedBorderColor = Color(0xFF66738A), focusedLabelColor = Gold, unfocusedLabelColor = Color(0xFFB7C1D0), cursorColor = Gold) else OutlinedTextFieldDefaults.colors())
        val wordCount = body.trim().split(Regex("\\s+")).count { it.isNotBlank() }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.End
        ) {
            Text(
                "$wordCount words  •  ${body.length} characters",
                color = Muted,
                fontSize = 11.sp
            )
        }
        Spacer(Modifier.height(12.dp))
        if (tool.title != "AI Image Creator") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { attachmentLauncher.launch(arrayOf("application/pdf", "text/plain", "text/csv", "image/*")) }, enabled = !aiLoading, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.AttachFile, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Attach file")
                }
                attachment?.let { TextButton(onClick = { attachment = null }) { Icon(Icons.Default.Close, contentDescription = "Remove attachment"); Text("Remove") } }
            }
            attachment?.let { selected ->
                Surface(color = if (darkMode) NavySoft else Color(0xFFEFF3F8), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (selected.mimeType.startsWith("image/")) Icons.Default.Image else Icons.Default.Description, contentDescription = null, tint = Gold)
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(selected.name, color = if (darkMode) Color.White else Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            Text(selected.mimeType + " • " + (selected.sizeBytes / 1024).toString() + " KB", color = Muted, fontSize = 10.sp)
                        }
                    }
                }
            }
            Button(
                onClick = {
                    val prefs = context.getSharedPreferences("eduresearch_local", Context.MODE_PRIVATE)
                    if (prefs.getString("supabase_url", null).isNullOrBlank() ||
                        prefs.getString("supabase_anon_key", null).isNullOrBlank()) {
                        showAiSetup = true
                    } else {
                        val userPrompt = body.trim().ifBlank { title.trim() }
                        if (userPrompt.isBlank()) {
                            aiError = "Write a topic or instructions first."
                        } else {
                            aiError = null
                            aiLoading = true
                            researchScope.launch {
                                try {
                                    val researchContext = if (tool.title == "Research Assistant") {
                                        researchResults.joinToString("\n") { source ->
                                            "- ${source.title}; ${source.authors}; ${source.year}; DOI: ${source.doi}; Crossref metadata verified: ${source.verified}; URL: ${source.url}"
                                        }
                                    } else ""
                                    val fullPrompt = buildString {
                                        append(userPrompt)
                                        if (researchContext.isNotBlank()) {
                                            append("\n\nCROSSREF SEARCH RESULTS (metadata only; do not infer findings):\n")
                                            append(researchContext)
                                        }
                                    }
                                    val language = if (tool.title == "Hausa Translator")
                                        "Translate in the direction explicitly requested by the user. Preserve Hausa characters ƙ, ɗ and ɓ."
                                    else ""
                                    aiStage = if (attachment != null) "Reading " + attachment!!.name + "…" else "Sending your question to AI…"
                                    val selected = attachment
                                    val generated = if (selected != null) {
                                        val bytes = context.contentResolver.openInputStream(selected.uri)?.use { input ->
                                            val output = ByteArrayOutputStream()
                                            val buffer = ByteArray(8192)
                                            var total = 0
                                            while (true) {
                                                val count = input.read(buffer)
                                                if (count < 0) break
                                                total += count
                                                if (total > 8 * 1024 * 1024) throw IllegalStateException("Attachment exceeds the 8 MB limit.")
                                                output.write(buffer, 0, count)
                                            }
                                            output.toByteArray()
                                        } ?: throw IllegalStateException("Could not read the selected attachment.")
                                        if (selected.mimeType == "text/plain" || selected.mimeType == "text/csv") {
                                            val extracted = bytes.toString(Charsets.UTF_8)
                                            if (extracted.isBlank()) throw IllegalStateException("The attached text file is empty.")
                                            aiStage = "Reading text from " + selected.name + "…"
                                            val clippedPrompt = fullPrompt.take(3500)
                                            val clippedFile = extracted.take(8000) + if (extracted.length > 8000) "\n[Only the first 8,000 characters were included. Attach a smaller file for complete analysis.]" else ""
                                            SupabaseAiClient.generate(context, tool.title, clippedPrompt + "\n\nATTACHED FILE: " + selected.name + "\n\n" + clippedFile, language)
                                        } else {
                                            aiStage = "Analysing " + selected.name + " with multimodal AI…"
                                            SupabaseAiClient.generate(context, tool.title, fullPrompt, language, selected.mimeType, Base64.encodeToString(bytes, Base64.NO_WRAP))
                                        }
                                    } else {
                                        aiStage = if (tool.title == "Research Assistant") "Reviewing research metadata…" else "Generating your response…"
                                        SupabaseAiClient.generate(context, tool.title, fullPrompt, language)
                                    }
                                    body = body.trimEnd() + (if (body.isBlank()) "" else "\n\n") +
                                        "AI DRAFT — REVIEW BEFORE USE\n\n" + generated
                                    saved = false
                                } catch (error: Exception) {
                                    aiError = error.message ?: "AI generation failed. Please try again."
                                } finally {
                                    aiLoading = false
                                }
                            }
                        }
                    }
                },
                enabled = !aiLoading,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (aiLoading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Icon(Icons.Default.AutoAwesome, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (aiLoading) "Generating…" else if (tool.title == "Hausa Translator") "Translate with AI" else "Generate with AI")
            }
            if (aiLoading) {
                Surface(color = if (darkMode) NavySoft else Color(0xFFEFF3F8), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.5.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(aiStage, color = if (darkMode) Color.White else Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Text("Please keep this screen open while the request is processed.", color = Muted, fontSize = 11.sp)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        Text("Elapsed time: " + (aiElapsedSeconds / 60).toString() + ":" + (aiElapsedSeconds % 60).toString().padStart(2, '0'), color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            aiError?.let { Text(it, color = Color(0xFFB54747), fontSize = 12.sp, modifier = Modifier.padding(vertical = 6.dp)) }
            Text(
                "AI requires your own configured Supabase backend and Gemini free-tier access. No provider key is stored in this app.",
                color = Muted, fontSize = 11.sp, lineHeight = 16.sp
            )
        } else {
            Text("Describe the image you want. Gemini image generation runs securely through your Supabase backend.", color = Muted, fontSize = 12.sp, lineHeight = 17.sp)
            Button(
                onClick = {
                    val prompt = body.trim().ifBlank { title.trim() }
                    if (prompt.length < 5) aiError = "Describe the image in at least 5 characters."
                    else {
                        aiError = null
                        aiLoading = true
                        aiStage = "Preparing your image prompt…"
                        researchScope.launch {
                            try {
                                aiStage = "Generating image with Gemini…"
                                val result = SupabaseAiClient.generateImage(context, prompt)
                                val encoded = result.optString("imageBase64")
                                val mime = result.optString("mimeType")
                                if (encoded.isBlank() || !mime.startsWith("image/")) throw IllegalStateException(result.optString("error").ifBlank { "Image provider returned no image." })
                                val bytes = Base64.decode(encoded, Base64.DEFAULT)
                                val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                    ?: throw IllegalStateException("Generated image could not be decoded.")
                                generatedImageBase64 = encoded
                                generatedImage = bitmap
                                saved = false
                            } catch (error: Exception) {
                                aiError = error.message ?: "Image generation failed."
                            } finally {
                                aiLoading = false
                            }
                        }
                    }
                },
                enabled = !aiLoading,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (aiLoading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Icon(Icons.Default.AutoAwesome, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (aiLoading) "Generating image…" else "Generate image with AI")
            }
            if (aiLoading) {
                Surface(color = if (darkMode) NavySoft else Color(0xFFEFF3F8), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.5.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(aiStage, color = if (darkMode) Color.White else Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        Text("Elapsed time: " + (aiElapsedSeconds / 60).toString() + ":" + (aiElapsedSeconds % 60).toString().padStart(2, '0'), color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            generatedImage?.let { bitmap ->
                Surface(color = if (darkMode) NavySoft else Color.White, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Image(bitmap = bitmap.asImageBitmap(), contentDescription = "AI-generated image", modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp), contentScale = ContentScale.Fit)
                }
                OutlinedButton(onClick = { imageSaveLauncher.launch((title.ifBlank { "eduresearch-ai-image" }).take(40) + ".png") }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Download, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Save generated image")
                }
            }
            aiError?.let { Text(it, color = Color(0xFFB54747), fontSize = 12.sp, modifier = Modifier.padding(vertical = 6.dp)) }
        }
        OutlinedButton(
            onClick = { showTemplatePicker = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Default.LibraryBooks, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Choose a writing template")
        }
        Button(onClick = {
            val cleanTitle = title.trim().ifBlank { tool.title }
            title = cleanTitle
            saved = false
            onSave(cleanTitle, body) {
                savedTitle = cleanTitle
                savedBody = body
                saved = true
            }
        },
            enabled = title.isNotBlank() || body.isNotBlank(),
            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
            Icon(Icons.Default.Save, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Save to My Projects")
        }
        if (saved) Text("Saved on this device.", color = Color(0xFF26734D), fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = { textLauncher.launch((title.ifBlank { tool.title }).take(50) + ".txt") },
            enabled = body.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Default.TextSnippet, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Export as TXT")
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = { pdfLauncher.launch((title.ifBlank { tool.title }).replace(Regex("[^A-Za-z0-9 _-]"), "").take(50) + ".pdf") },
            enabled = body.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Default.PictureAsPdf, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Export as PDF")
        }
        Spacer(Modifier.height(12.dp))

        Spacer(Modifier.height(24.dp))
    }
    if (showAiSetup) {
        AlertDialog(
            onDismissRequest = { showAiSetup = false },
            title = { Text("Connect your AI backend") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Enter your Supabase project URL and public anon/publishable key. Never enter your Gemini API key here.", fontSize = 12.sp)
                    OutlinedTextField(value = aiSetupUrl, onValueChange = { aiSetupUrl = it.trim() }, label = { Text("Supabase project URL") }, placeholder = { Text("https://your-project.supabase.co") }, singleLine = true)
                    OutlinedTextField(value = aiSetupKey, onValueChange = { aiSetupKey = it.trim() }, label = { Text("Supabase public anon / publishable key") }, singleLine = true)
                    Text("The Edge Function must be deployed and anonymous sign-in enabled. Gemini key stays in Supabase server secrets.", fontSize = 11.sp, color = Muted)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val url = aiSetupUrl.trim().trimEnd('/')
                    if (!url.startsWith("https://") || aiSetupKey.isBlank()) {
                        aiError = "Enter a valid HTTPS Supabase URL and public key."
                    } else {
                        context.getSharedPreferences("eduresearch_local", Context.MODE_PRIVATE).edit()
                            .putString("supabase_url", url)
                            .putString("supabase_anon_key", aiSetupKey.trim())
                            .remove("supabase_ai_access_token")
                            .apply()
                        showAiSetup = false
                        aiError = "Backend settings saved. Try Generate with AI again."
                    }
                }) { Text("Save settings") }
            },
            dismissButton = { TextButton(onClick = { showAiSetup = false }) { Text("Cancel") } }
        )
    }
    if (showTemplatePicker) {
        AlertDialog(
            onDismissRequest = { showTemplatePicker = false },
            title = { Text("Choose a template for " + tool.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    templatesFor(tool.title).forEach { template ->
                        OutlinedButton(
                            onClick = {
                                body = if (body.isBlank()) template.content else body.trimEnd() + "\n\n" + template.content
                                saved = false
                                showTemplatePicker = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(template.name, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTemplatePicker = false }) { Text("Close") }
            }
        )
    }
    if (showExitConfirmation) {
        AlertDialog(
            onDismissRequest = { showExitConfirmation = false },
            title = { Text("Unsaved changes") },
            text = { Text("You have changes that have not been saved. Save this project before leaving?") },
            confirmButton = {
                TextButton(onClick = {
                    val cleanTitle = title.trim().ifBlank { tool.title }
                    title = cleanTitle
                    saved = false
                    onSave(cleanTitle, body) {
                        savedTitle = cleanTitle
                        savedBody = body
                        saved = true
                        showExitConfirmation = false
                        onBack()
                    }
                }, enabled = title.isNotBlank() || body.isNotBlank()) { Text("Save and leave") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        showExitConfirmation = false
                        onBack()
                    }) { Text("Discard") }
                    TextButton(onClick = { showExitConfirmation = false }) { Text("Stay") }
                }
            }
        )
    }
}

@Composable
private fun ProjectsScreen(
    drafts: List<SavedDraft>,
    onBack: () -> Unit,
    onOpen: (SavedDraft) -> Unit,
    onRename: (SavedDraft, String) -> Unit,
    onDelete: (SavedDraft) -> Unit,
    onDuplicate: (SavedDraft) -> Unit,
    onToggleFavorite: (SavedDraft) -> Unit,
    onImport: (List<SavedDraft>) -> Unit,
    darkMode: Boolean
) {
    var searchText by remember { mutableStateOf("") }
    var oldestFirst by remember { mutableStateOf(false) }
    var selectedToolFilter by remember { mutableStateOf("All tools") }
    var favoritesOnly by remember { mutableStateOf(false) }
    var showToolFilter by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<SavedDraft?>(null) }
    var pendingRename by remember { mutableStateOf<SavedDraft?>(null) }
    var renameTitle by remember { mutableStateOf("") }
    val context = LocalContext.current
    val recoveryRaw = remember {
        context.getSharedPreferences("eduresearch_local", Context.MODE_PRIVATE).getString("drafts_recovery", null)
    }
    val recoveryExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null && recoveryRaw != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(recoveryRaw) }
                    ?: throw IllegalStateException("Unable to open recovery destination")
                Toast.makeText(context, "Recovery copy exported. Keep this file safe.", Toast.LENGTH_LONG).show()
            } catch (error: Exception) {
                Toast.makeText(context, "Recovery export failed: ${error.localizedMessage ?: "unknown error"}", Toast.LENGTH_LONG).show()
            }
        }
    }
    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            try {
                val root = JSONObject().put("format", "eduresearchhub-backup").put("version", 1)
                val array = JSONArray()
                drafts.forEach { item ->
                    array.put(JSONObject().put("id", item.id).put("tool", item.tool)
                        .put("title", item.title).put("body", item.body).put("updatedAt", item.updatedAt).put("favorite", item.favorite))
                }
                root.put("projects", array)
                context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(root.toString(2)) }
                    ?: throw IllegalStateException("Unable to open backup destination")
                Toast.makeText(context, "Backup exported successfully", Toast.LENGTH_SHORT).show()
            } catch (error: Exception) {
                Toast.makeText(context, "Backup failed: ${error.localizedMessage ?: "unknown error"}", Toast.LENGTH_LONG).show()
            }
        }
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                val json = context.contentResolver.openInputStream(uri)?.use { input ->
                    val output = ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    var totalBytes = 0
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        totalBytes += count
                        if (totalBytes > 5_000_000) throw IllegalArgumentException("Backup file is too large")
                        output.write(buffer, 0, count)
                    }
                    output.toString("UTF-8")
                } ?: throw IllegalStateException("Unable to read backup file")
                val root = JSONObject(json)
                if (root.optString("format") != "eduresearchhub-backup" || root.optInt("version") != 1) {
                    throw IllegalArgumentException("This is not a supported EdureSearch Hub backup")
                }
                val array = root.optJSONArray("projects") ?: throw IllegalArgumentException("Backup projects are missing")
                if (array.length() > 10000) throw IllegalArgumentException("Backup contains too many projects")
                val importedIds = mutableSetOf<Long>()
                val imported = (0 until array.length()).map { index ->
                    val item = array.getJSONObject(index)
                    val id = item.getLong("id")
                    val tool = item.getString("tool")
                    val title = item.getString("title")
                    val body = item.getString("body")
                    val updatedAt = item.optLong("updatedAt", System.currentTimeMillis())
                    validateBackupDraftRecord(id, tool, title, body, updatedAt, importedIds)?.let { reason ->
                        throw IllegalArgumentException("Backup contains invalid project data: $reason")
                    }
                    importedIds.add(id)
                    SavedDraft(id, tool, title, body, updatedAt, item.optBoolean("favorite", false))
                }
                onImport(imported)
            } catch (error: Exception) {
                Toast.makeText(context, "Restore failed: ${error.localizedMessage ?: "invalid backup"}", Toast.LENGTH_LONG).show()
            }
        }
    }
    val availableTools = listOf("All tools") + drafts.map { it.tool }.distinct().sorted()
    val visibleDrafts = drafts.filter {
        (!favoritesOnly || it.favorite) && (selectedToolFilter == "All tools" || it.tool == selectedToolFilter) &&
            (it.title.contains(searchText, ignoreCase = true) ||
                it.tool.contains(searchText, ignoreCase = true) ||
                it.body.contains(searchText, ignoreCase = true))
    }.let { matches ->
        if (oldestFirst) matches.sortedBy { it.updatedAt } else matches.sortedByDescending { it.updatedAt }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).background(if (darkMode) Navy else Canvas).padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") }
            Column {
                Text("My Projects", color = if (darkMode) Color.White else Ink, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Text("${drafts.size} saved locally on this device", color = if (darkMode) Color(0xFFB7C1D0) else Muted, fontSize = 12.sp)
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { backupLauncher.launch("eduresearchhub-backup.json") }, enabled = drafts.isNotEmpty()) {
                Icon(Icons.Default.FileDownload, contentDescription = "Export backup", tint = if (darkMode) Gold else Navy)
            }
            if (recoveryRaw != null) {
                IconButton(onClick = { recoveryExportLauncher.launch("eduresearchhub-drafts-recovery.json") }) {
                    Icon(Icons.Default.Warning, contentDescription = "Export preserved recovery copy", tint = if (darkMode) Gold else Color(0xFFB7791F))
                }
            }
            IconButton(onClick = { restoreLauncher.launch(arrayOf("application/json", "text/json", "text/plain")) }) {
                Icon(Icons.Default.FileUpload, contentDescription = "Restore backup", tint = if (darkMode) Gold else Navy)
            }
        }
        if (recoveryRaw != null) {
            Card(colors = CardDefaults.cardColors(containerColor = if (darkMode) Color(0xFF40351F) else Color(0xFFFFF3D6))) {
                Text(
                    "A preserved copy of unreadable draft data is available. Use the warning icon above to export it before making further changes. This file may need technical recovery; it is not automatically restored.",
                    modifier = Modifier.padding(12.dp),
                    color = if (darkMode) Color.White else Ink,
                    fontSize = 12.sp
                )
            }
            Spacer(Modifier.height(12.dp))
        }
        Spacer(Modifier.height(16.dp))
        if (drafts.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                placeholder = { Text("Search saved projects…") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchText.isNotEmpty()) {
                        IconButton(onClick = { searchText = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f),
                colors = if (darkMode) OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Gold, unfocusedBorderColor = Color(0xFF66738A), focusedLabelColor = Gold, unfocusedLabelColor = Color(0xFFB7C1D0), cursorColor = Gold) else OutlinedTextFieldDefaults.colors()
            )
                Spacer(Modifier.width(8.dp))
                IconButton(onClick = { oldestFirst = !oldestFirst }) {
                    Icon(
                        if (oldestFirst) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                        contentDescription = if (oldestFirst) "Oldest first" else "Newest first",
                        tint = if (darkMode) Gold else Navy
                    )
                }
                Box {
                    IconButton(onClick = { showToolFilter = true }) {
                        Icon(Icons.Default.FilterList, contentDescription = "Filter by tool", tint = if (darkMode) Gold else Navy)
                    }
                    DropdownMenu(expanded = showToolFilter, onDismissRequest = { showToolFilter = false }) {
                        availableTools.forEach { toolName ->
                            DropdownMenuItem(
                                text = { Text(toolName) },
                                onClick = { selectedToolFilter = toolName; showToolFilter = false }
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Showing ${visibleDrafts.size} of ${drafts.size} projects • ${selectedToolFilter}", color = if (darkMode) Color(0xFFB7C1D0) else Muted, fontSize = 11.sp, modifier = Modifier.weight(1f))
                TextButton(onClick = { favoritesOnly = !favoritesOnly }) {
                    Icon(if (favoritesOnly) Icons.Default.Star else Icons.Default.StarBorder, contentDescription = null, tint = Gold, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (favoritesOnly) "Favourites" else "All", fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(14.dp))
        }
        if (drafts.isEmpty()) {
            Surface(color = if (darkMode) NavySoft else Color.White, shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, tint = Gold, modifier = Modifier.size(38.dp))
                    Spacer(Modifier.height(10.dp))
                    Text("No saved projects yet", color = if (darkMode) Color.White else Ink, fontWeight = FontWeight.Bold)
                    Text("Open any studio tool and save your first draft.", color = if (darkMode) Color(0xFFB7C1D0) else Muted, fontSize = 12.sp)
                }
            }
        } else if (visibleDrafts.isEmpty()) {
            Column(
                Modifier.fillMaxWidth().padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.SearchOff, contentDescription = null, tint = Muted, modifier = Modifier.size(30.dp))
                Spacer(Modifier.height(8.dp))
                Text("No projects match these filters.", color = if (darkMode) Color(0xFFB7C1D0) else Muted)
                TextButton(onClick = {
                    searchText = ""
                    selectedToolFilter = "All tools"
                    favoritesOnly = false
                }) { Text("Clear all filters") }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                visibleDrafts.forEach { draft ->
                    Surface(color = if (darkMode) NavySoft else Color.White, shape = RoundedCornerShape(16.dp)) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Description, contentDescription = null, tint = Gold)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f).clickable { onOpen(draft) }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(draft.title, color = if (darkMode) Color.White else Ink, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                    if (draft.favorite) Icon(Icons.Default.Star, contentDescription = "Favourite", tint = Gold, modifier = Modifier.size(15.dp))
                                }
                                Text(draft.tool, color = if (darkMode) Color(0xFFB7C1D0) else Muted, fontSize = 11.sp)
                                val projectWords = draft.body.trim().split(Regex("\\s+")).count { it.isNotBlank() }
                                val updatedLabel = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(draft.updatedAt))
                                Text("$projectWords words  •  Updated $updatedLabel", color = Muted, fontSize = 10.sp)
                                Text(draft.body.take(75).ifBlank { "Empty draft" }, color = if (darkMode) Color(0xFFB7C1D0) else Muted, fontSize = 11.sp, maxLines = 2)
                            }
                            var showActions by remember(draft.id) { mutableStateOf(false) }
                            Box {
                                IconButton(onClick = { showActions = true }) {
                                    Icon(Icons.Default.MoreVert, contentDescription = "Project actions", tint = if (darkMode) Gold else Navy)
                                }
                                DropdownMenu(expanded = showActions, onDismissRequest = { showActions = false }) {
                                    DropdownMenuItem(
                                        text = { Text(if (draft.favorite) "Remove from favourites" else "Add to favourites") },
                                        leadingIcon = { Icon(if (draft.favorite) Icons.Default.Star else Icons.Default.StarBorder, contentDescription = null) },
                                        onClick = { showActions = false; onToggleFavorite(draft) }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Rename") },
                                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                        onClick = { showActions = false; pendingRename = draft; renameTitle = draft.title }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Duplicate") },
                                        leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                                        onClick = { showActions = false; onDuplicate(draft) }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Share") },
                                        leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                                        onClick = {
                                            showActions = false
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_SUBJECT, draft.title)
                                                putExtra(Intent.EXTRA_TEXT, "${draft.title}\n${draft.tool}\n\n${draft.body}")
                                            }
                                            context.startActivity(Intent.createChooser(shareIntent, "Share project"))
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Delete", color = Color(0xFFB54747)) },
                                        leadingIcon = { Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = Color(0xFFB54747)) },
                                        onClick = { showActions = false; pendingDelete = draft }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    pendingRename?.let { draft ->
        AlertDialog(
            onDismissRequest = { pendingRename = null },
            title = { Text("Rename project") },
            text = {
                OutlinedTextField(
                    value = renameTitle,
                    onValueChange = { value -> if (value.length <= 300) renameTitle = value },
                    label = { Text("Project title") },
                    supportingText = { Text("${renameTitle.length}/300 characters") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    enabled = renameTitle.isNotBlank() && renameTitle.trim().length <= 300,
                    onClick = {
                        onRename(draft, renameTitle.trim())
                        pendingRename = null
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { pendingRename = null }) { Text("Cancel") }
            }
        )
    }
    pendingDelete?.let { draft ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete project?") },
            text = { Text("“${draft.title}” will be removed from this device. This action cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(draft)
                    pendingDelete = null
                }) { Text("Delete", color = Color(0xFFB54747)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            }
        )
    }
}


@Composable
private fun AuthScreen(
    darkMode: Boolean,
    session: SupabaseAuthClient.Session?,
    recoveryAccessToken: String?,
    onSessionChanged: (SupabaseAuthClient.Session?) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var createAccount by remember { mutableStateOf(false) }
    var fullName by remember { mutableStateOf("") }
    var academicLevel by remember { mutableStateOf("") }
    var programme by remember { mutableStateOf("") }
    var interests by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("Nigeria") }
    var email by remember { mutableStateOf(session?.email.orEmpty()) }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var recoveryFinished by remember { mutableStateOf(false) }
    val foreground = if (darkMode) Color.White else Ink

    LaunchedEffect(session?.userId) {
        if (session != null && recoveryAccessToken == null) {
            try {
                val profile = SupabaseAuthClient.fetchProfile(context)
                if (profile != null) {
                    fullName = profile.fullName
                    academicLevel = profile.academicLevel
                    programme = profile.programme
                    interests = profile.researchInterests
                    country = profile.country
                }
            } catch (error: Exception) {
                message = error.message ?: "Your profile could not be loaded. You can still edit and save it."
            }
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TextButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = null); Text(" Back") }
        Text("Your EduResearch Hub account", color = foreground, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Text("Sign in to prepare your account for secure cloud projects. Your existing projects remain on this device.", color = Muted, fontSize = 13.sp)
        if (recoveryAccessToken != null && !recoveryFinished) {
            Text("Create a new password", color = foreground, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Text("Choose a new password for your EduResearch Hub account.", color = Muted, fontSize = 13.sp)
            OutlinedTextField(
                value = newPassword, onValueChange = { newPassword = it.take(128) },
                label = { Text("New password (minimum 8 characters)") },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                visualTransformation = PasswordVisualTransformation()
            )
            OutlinedTextField(
                value = confirmPassword, onValueChange = { confirmPassword = it.take(128) },
                label = { Text("Confirm new password") },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                visualTransformation = PasswordVisualTransformation()
            )
            Button(
                enabled = !busy && newPassword.length >= 8 && newPassword == confirmPassword,
                onClick = {
                    busy = true
                    message = null
                    scope.launch {
                        try {
                            SupabaseAuthClient.updatePassword(recoveryAccessToken, newPassword)
                            recoveryFinished = true
                            newPassword = ""
                            confirmPassword = ""
                            message = "Password updated successfully. Sign in with your new password."
                        } catch (error: Exception) {
                            message = error.message ?: "Password update failed. Request a new reset link if this one expired."
                        } finally { busy = false }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text(if (busy) "Updating…" else "Update password") }
        } else if (session != null) {
            Surface(color = if (darkMode) NavySoft else Color.White, shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = Gold, modifier = Modifier.size(30.dp))
                    Text("You are signed in", color = foreground, fontWeight = FontWeight.Bold)
                    Text(session.email ?: session.userId, color = Muted, fontSize = 12.sp)
                    Text("Complete your academic profile", color = foreground, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it.take(120) }, label = { Text("Full name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = academicLevel, onValueChange = { academicLevel = it.take(80) }, label = { Text("Academic level") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = programme, onValueChange = { programme = it.take(160) }, label = { Text("Programme / course") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = interests, onValueChange = { interests = it.take(1000) }, label = { Text("Research interests (separate with commas)") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                    OutlinedTextField(value = country, onValueChange = { country = it.take(80) }, label = { Text("Country") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Button(
                        enabled = !busy && fullName.isNotBlank() && country.isNotBlank(),
                        onClick = {
                            busy = true
                            scope.launch {
                                try {
                                    SupabaseAuthClient.updateProfile(context, fullName, academicLevel, programme, interests, country)
                                    message = "Your academic profile has been saved."
                                } catch (error: Exception) {
                                    message = error.message ?: "Profile could not be saved."
                                } finally { busy = false }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (busy) "Saving…" else "Save academic profile") }
                    Button(
                        enabled = !busy,
                        onClick = {
                            busy = true
                            scope.launch {
                                try {
                                    SupabaseAuthClient.signOut(context)
                                    onSessionChanged(null)
                                    message = "You have signed out."
                                } catch (error: Exception) {
                                    message = error.message ?: "Sign-out failed."
                                } finally { busy = false }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (busy) "Please wait…" else "Sign out") }
                }
            }
        } else {
            if (createAccount) {
                OutlinedTextField(
                    value = fullName, onValueChange = { fullName = it.take(120) },
                    label = { Text("Full name") }, modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
            OutlinedTextField(
                value = email, onValueChange = { email = it.take(254) },
                label = { Text("Email address") }, modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = password, onValueChange = { password = it.take(128) },
                label = { Text("Password (minimum 8 characters)") },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                visualTransformation = PasswordVisualTransformation()
            )
            Button(
                enabled = !busy && email.isNotBlank() && password.length >= 8 && (!createAccount || fullName.isNotBlank()),
                onClick = {
                    busy = true
                    message = null
                    scope.launch {
                        try {
                            if (createAccount) {
                                val result = SupabaseAuthClient.signUp(context, email, password, fullName)
                                onSessionChanged(result.session)
                                message = if (result.confirmationRequired) {
                                    "Account created. Check your email and confirm the address before signing in."
                                } else "Account created and signed in successfully."
                            } else {
                                onSessionChanged(SupabaseAuthClient.signIn(context, email, password))
                                message = "You are now signed in."
                            }
                            password = ""
                        } catch (error: Exception) {
                            message = error.message ?: "Authentication failed. Please try again."
                        } finally { busy = false }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(when { busy -> "Please wait…"; createAccount -> "Create account"; else -> "Sign in" })
            }
            TextButton(onClick = { createAccount = !createAccount; message = null }) {
                Text(if (createAccount) "Already have an account? Sign in" else "New here? Create an account")
            }
            if (!createAccount) {
                TextButton(enabled = !busy && email.isNotBlank(), onClick = {
                    busy = true
                    message = null
                    scope.launch {
                        try {
                            SupabaseAuthClient.requestPasswordReset(email)
                            message = "If the address is registered, Supabase will send a password reset email."
                        } catch (error: Exception) {
                            message = error.message ?: "Password reset request failed."
                        } finally { busy = false }
                    }
                }) { Text("Forgot password? Send reset email") }
            }
        }
        message?.let {
            Text(it, color = if (it.contains("successfully") || it.contains("created")) Color(0xFF2E8B57) else foreground, fontSize = 12.sp)
        }
        Text(
            "Security: passwords are sent only to Supabase Auth over HTTPS. Session tokens are encrypted with Android Keystore. The app never asks for your Gemini secret or Supabase service-role key.",
            color = Muted, fontSize = 11.sp, lineHeight = 16.sp
        )
    }
}
