private fun loadDrafts(context: Context): List<SavedDraft> {
    val raw = context.getSharedPreferences("eduresearch_local", Context.MODE_PRIVATE)
        .getString("drafts", "[]") ?: "[]"
    return try {
        val array = JSONArray(raw)
        (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            SavedDraft(item.getLong("id"), item.getString("tool"), item.getString("title"),
                item.getString("body"), item.getLong("updatedAt"))
        }.sortedByDescending { it.updatedAt }
    } catch (_: Exception) { emptyList() }
}

private fun storeDrafts(context: Context, drafts: List<SavedDraft>) {
    val array = JSONArray()
    drafts.forEach { draft ->
        array.put(JSONObject().put("id", draft.id).put("tool", draft.tool)
            .put("title", draft.title).put("body", draft.body).put("updatedAt", draft.updatedAt))
    }
    context.getSharedPreferences("eduresearch_local", Context.MODE_PRIVATE)
        .edit().putString("drafts", array.toString()).apply()
}

@Composable
private fun EdureSearchApp() {
    val context = LocalContext.current
    var selectedTool by remember { mutableStateOf<StudioTool?>(null) }
    var selectedDraftId by remember { mutableStateOf<Long?>(null) }
    var showProjects by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var darkMode by remember { mutableStateOf(false) }
    var drafts by remember { mutableStateOf(loadDrafts(context)) }

    MaterialTheme(
        colorScheme = if (darkMode) darkColorScheme(primary = Gold, background = Navy, surface = NavySoft)
        else lightColorScheme(primary = Navy, secondary = Gold, background = Canvas, surface = Color.White)
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            when {
                selectedTool != null -> ToolDetail(
                    tool = selectedTool!!,
                    existingDrafts = drafts,
                    selectedDraftId = selectedDraftId,
                    onSave = { title, body, existingId ->
                        val item = SavedDraft(existingId ?: System.currentTimeMillis(), selectedTool!!.title,
                            title.ifBlank { selectedTool!!.title }, body, System.currentTimeMillis())
                        drafts = (listOf(item) + drafts.filterNot { it.id == item.id }).sortedByDescending { it.updatedAt }
                        storeDrafts(context, drafts)
                    },
                    onBack = { selectedTool = null; selectedDraftId = null }
                )
                showProjects -> ProjectsScreen(
                    drafts = drafts,
                    onBack = { showProjects = false },
                    onOpen = { draft ->
                        selectedDraftId = draft.id
                        selectedTool = studioTools.firstOrNull { it.title == draft.tool }
                        showProjects = false
                    },
                    onDelete = { draft ->
                        drafts = drafts.filterNot { it.id == draft.id }
                        storeDrafts(context, drafts)
                    }
                )
                else -> Dashboard(
                    query = query,
                    onQueryChange = { query = it },
                    onToolClick = { selectedDraftId = null; selectedTool = it },
                    darkMode = darkMode,
                    onThemeChange = { darkMode = it },
                    projectCount = drafts.size,
                    onProjectsClick = { showProjects = true }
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
    onProjectsClick: () -> Unit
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
        Spacer(Modifier.height(16.dp))
        Surface(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onProjectsClick),
            color = if (darkMode) NavySoft else Color.White,
            shape = RoundedCornerShape(16.dp),
            shadowElevation = 1.dp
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
private fun ToolDetail(
    tool: StudioTool,
    existingDrafts: List<SavedDraft>,
    selectedDraftId: Long?,
    onSave: (String, String, Long?) -> Unit,
    onBack: () -> Unit
) {
    val existing = existingDrafts.firstOrNull { it.id == selectedDraftId }
        ?: if (selectedDraftId == null) existingDrafts.firstOrNull { it.tool == tool.title } else null
    var title by remember(tool.title) { mutableStateOf(existing?.title ?: "") }
    var body by remember(tool.title) { mutableStateOf(existing?.body ?: "") }
    var saved by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).background(Canvas).padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") }
            Text("Studio workspace", color = Muted, fontSize = 13.sp)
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
        Text("Workspace", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(tool.description, color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = title,
            onValueChange = { title = it; saved = false },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Project title") },
            placeholder = { Text("Enter a title for your work") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp)
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = body,
            onValueChange = { body = it; saved = false },
            modifier = Modifier.fillMaxWidth().heightIn(min = 190.dp),
            label = { Text("Your notes or content") },
            placeholder = { Text("Write, paste or organise your content here…") },
            shape = RoundedCornerShape(14.dp)
        )
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = {
                onSave(title, body, existing?.id)
                saved = true
            },
            enabled = title.isNotBlank() || body.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Default.Save, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Save to My Projects")
        }
        if (saved) {
            Text("Saved on this device.", color = Color(0xFF26734D), fontSize = 12.sp,
                modifier = Modifier.padding(top = 8.dp))
        }
        Spacer(Modifier.height(12.dp))
        Surface(color = Color(0xFFFFF5E2), shape = RoundedCornerShape(16.dp)) {
            Row(Modifier.padding(15.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Default.Info, contentDescription = null, tint = Navy)
                Spacer(Modifier.width(10.dp))
                Text(
                    "AI generation is not connected yet. This workspace currently lets you write and save drafts locally; it will not pretend to generate AI results.",
                    color = Navy, fontSize = 12.sp, lineHeight = 18.sp
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ProjectsScreen(
    drafts: List<SavedDraft>,
    onBack: () -> Unit,
    onOpen: (SavedDraft) -> Unit,
    onDelete: (SavedDraft) -> Unit
) {
    Column(Modifier.fillMaxSize().background(Canvas).padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") }
            Column {
                Text("My Projects", color = Ink, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Text("Saved privately on this device", color = Muted, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(16.dp))
        if (drafts.isEmpty()) {
            Surface(color = Color.White, shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, tint = Gold, modifier = Modifier.size(38.dp))
                    Spacer(Modifier.height(10.dp))
                    Text("No saved projects yet", color = Ink, fontWeight = FontWeight.Bold)
                    Text("Open any studio tool and save your first draft.", color = Muted, fontSize = 12.sp)
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                drafts.forEach { draft ->
                    Surface(color = Color.White, shape = RoundedCornerShape(16.dp)) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Description, contentDescription = null, tint = Gold)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f).clickable { onOpen(draft) }) {
                                Text(draft.title, color = Ink, fontWeight = FontWeight.SemiBold)
                                Text(draft.tool, color = Muted, fontSize = 11.sp)
                                Text(draft.body.take(75).ifBlank { "Empty draft" }, color = Muted, fontSize = 11.sp, maxLines = 2)
                            }
                            IconButton(onClick = { onDelete(draft) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete project", tint = Color(0xFFB54747))
                            }
                        }
                    }
                }
            }
        }
    }
}
