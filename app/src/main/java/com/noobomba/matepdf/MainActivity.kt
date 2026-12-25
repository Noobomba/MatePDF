package com.noobomba.matepdf

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.content.res.Configuration
import android.os.LocaleList
import java.util.Locale
import android.graphics.Bitmap
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.DocumentsContract
import android.util.LruCache
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import kotlinx.coroutines.launch
import androidx.compose.runtime.*
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noobomba.matepdf.ui.theme.MatePDFTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

private enum class SettingsPage { Home, Appearance, Language, About }

private enum class HomeTab(val labelRes: Int) {
    Recent(R.string.tab_recent), Favorites(R.string.tab_favorites), Documents(R.string.tab_documents)
}

private val sortOptions = listOf(
    "recent" to R.string.sort_recent,
    "name_asc" to R.string.sort_name_asc,
    "name_desc" to R.string.sort_name_desc,
    "oldest" to R.string.sort_oldest,
    "modified" to R.string.sort_modified,
    "size_desc" to R.string.sort_size_desc,
    "size_asc" to R.string.sort_size_asc
)

private fun normalizeSortKey(value: String): String = when (value) {
    "Dosya adı (A-Z)", "Dosya adı (A–Z)" -> "name_asc"
    "Dosya adı (Z-A)", "Dosya adı (Z–A)" -> "name_desc"
    "En eski açılanlar" -> "oldest"
    "En son değiştirilenler" -> "modified"
    "Boyut (büyükten küçüğe)", "Dosya boyutu (büyükten küçüğe)" -> "size_desc"
    "Boyut (küçükten büyüğe)", "Dosya boyutu (küçükten büyüğe)" -> "size_asc"
    else -> "recent"
}

@Immutable
private data class PdfEntry(val uri: Uri, val name: String, val size: Long, val modified: Long)

private data class LibraryStartupSnapshot(
    val entries: List<PdfEntry>,
    val favorites: List<String>,
    val recent: List<String>,
    val treeRoots: List<String>,
    val sortKey: String
)

private object PdfPreviewCache {
    private val cache = object : LruCache<String, Bitmap>(4 * 1024) {
        override fun sizeOf(key: String, bitmap: Bitmap): Int = bitmap.byteCount / 1024
    }
    fun get(key: String): Bitmap? = cache[key]
    fun put(key: String, bitmap: Bitmap) { cache.put(key, bitmap) }
}

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        val savedLanguage = newBase.getSharedPreferences("matepdf_settings", Context.MODE_PRIVATE)
            .getString("language", "system") ?: "system"
        val systemLocale = newBase.resources.configuration.locales[0]
        val locale = when (savedLanguage) {
            "tr" -> Locale.forLanguageTag("tr")
            "en" -> Locale.ENGLISH
            else -> if (systemLocale.language == "tr") Locale.forLanguageTag("tr") else Locale.ENGLISH
        }
        val configuration = Configuration(newBase.resources.configuration).apply {
            setLocales(LocaleList(locale))
        }
        super.attachBaseContext(newBase.createConfigurationContext(configuration))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings = remember { getSharedPreferences("matepdf_settings", Context.MODE_PRIVATE) }
            var themeChoice by remember { mutableStateOf(settings.getString("theme", "system") ?: "system") }
            var dynamicColor by remember { mutableStateOf(settings.getBoolean("dynamic_color", true)) }
            MatePDFTheme(
                darkTheme = when (themeChoice) {
                    "dark" -> true
                    "light" -> false
                    else -> androidx.compose.foundation.isSystemInDarkTheme()
                },
                dynamicColor = dynamicColor
            ) {
                MatePdfApp(
                    themeChoice = themeChoice,
                    dynamicColor = dynamicColor,
                    onThemeChange = { themeChoice = it; settings.edit().putString("theme", it).apply() },
                    onDynamicColorChange = { dynamicColor = it; settings.edit().putBoolean("dynamic_color", it).apply() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MatePdfApp(
    themeChoice: String,
    dynamicColor: Boolean,
    onThemeChange: (String) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val scanUnavailableMessage = stringResource(R.string.scan_unavailable)
    val exitToastMessage = stringResource(R.string.exit_toast)
    val sharePdfTitle = stringResource(R.string.share_pdf)
    val shareFailedMessage = stringResource(R.string.share_failed)
    val renameUnsupportedMessage = stringResource(R.string.provider_rename_unsupported)
    val deleteUnsupportedMessage = stringResource(R.string.provider_delete_unsupported)
    val scanFailedMessage = stringResource(R.string.pdf_scan_failed)
    val newPdfFileName = stringResource(R.string.new_pdf)
    val accessErrorMessage = stringResource(R.string.access_error)
    val pdfOpenFailedPrefix = stringResource(R.string.pdf_open_failed, "")
    val pdfSaveFailedPrefix = stringResource(R.string.pdf_save_failed, "")
    val fileWriteFailedMessage = stringResource(R.string.file_write_failed)
    val prefs = remember { context.getSharedPreferences("matepdf_library", Context.MODE_PRIVATE) }
    val entries = remember { mutableStateListOf<PdfEntry>() }
    var isLibraryLoading by remember { mutableStateOf(true) }
    val favorites = remember { mutableStateListOf<String>() }
    val recent = remember { mutableStateListOf<String>() }
    var tab by rememberSaveable { mutableStateOf(HomeTab.Recent) }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var sort by rememberSaveable { mutableStateOf("recent") }
    var sortMenu by remember { mutableStateOf(false) }
    var fabMenuExpanded by rememberSaveable { mutableStateOf(false) }
    var settingsPage by remember { mutableStateOf<SettingsPage?>(null) }
    var lastBackPress by remember { mutableLongStateOf(0L) }
    var pendingDelete by remember { mutableStateOf<PdfEntry?>(null) }
    var pendingRename by remember { mutableStateOf<PdfEntry?>(null) }
    var renameText by rememberSaveable { mutableStateOf("") }
    var infoEntry by remember { mutableStateOf<PdfEntry?>(null) }
    var viewer by remember { mutableStateOf<PdfEntry?>(null) }
    var creating by remember { mutableStateOf(false) }
    var createText by rememberSaveable { mutableStateOf("") }
    var toast by remember { mutableStateOf<String?>(null) }
    val snackbarHost = remember { SnackbarHostState() }
    BackHandler {
        when {
            settingsPage == SettingsPage.Language -> settingsPage = SettingsPage.Appearance
            settingsPage == SettingsPage.Appearance || settingsPage == SettingsPage.About -> settingsPage = SettingsPage.Home
            settingsPage != null -> settingsPage = null
            viewer != null -> viewer = null
            creating -> creating = false
            fabMenuExpanded -> fabMenuExpanded = false
            else -> {
                val now = SystemClock.elapsedRealtime()
                if (now - lastBackPress < 2000L) (context as? Activity)?.finish()
                else {
                    lastBackPress = now
                    toast = exitToastMessage
                }
            }
        }
    }
    val treeRoots = remember { mutableStateListOf<String>() }
    var isRefreshing by remember { mutableStateOf(false) }
    var scanError by remember { mutableStateOf<String?>(null) }
    val coroutineScope = rememberCoroutineScope()

    fun persist() {
        prefs.edit()
            .putStringSet("documents", entries.map { it.uri.toString() }.toSet())
            .putStringSet("favorites", favorites.toSet())
            .putString("recent_order", recent.joinToString("\n"))
            .apply()
    }

    fun refreshDocuments() {
        if (isRefreshing) return
        isRefreshing = true
        coroutineScope.launch {
            try {
                val discovered = withContext(Dispatchers.IO) {
                    discoverPdfEntries(context, treeRoots.toList())
                }
                val merged = (entries.toList() + discovered).associateBy { it.uri.toString() }.values
                entries.clear()
                entries.addAll(merged)
                persist()
                scanError = null
            } catch (exception: Exception) {
                scanError = exception.localizedMessage ?: scanFailedMessage
                toast = scanError
            } finally {
                isRefreshing = false
            }
        }
    }

    LaunchedEffect(Unit) {
        val startup = withContext(Dispatchers.IO) {
            runCatching {
                val savedDocumentUris = prefs.getStringSet("documents", emptySet()).orEmpty().toList()
                val savedFavorites = prefs.getStringSet("favorites", emptySet()).orEmpty().toList()
                val savedRecent = prefs.getString("recent_order", null)?.split("\n")?.filter(String::isNotBlank)
                    ?: prefs.getStringSet("recent", emptySet()).orEmpty().toList()
                val savedTreeRoots = prefs.getStringSet("tree_roots", emptySet()).orEmpty().toList()
                val savedSort = normalizeSortKey(prefs.getString("sort", "recent") ?: "recent")
                val restored = savedDocumentUris.mapNotNull { raw ->
                    runCatching { readEntry(context, Uri.parse(raw)) }.getOrNull()
                }
                LibraryStartupSnapshot(restored, savedFavorites, savedRecent, savedTreeRoots, savedSort)
            }.getOrElse {
                LibraryStartupSnapshot(emptyList(), emptyList(), emptyList(), emptyList(), "recent")
            }
        }
        entries.addAll(startup.entries)
        favorites.addAll(startup.favorites)
        recent.addAll(startup.recent)
        treeRoots.addAll(startup.treeRoots)
        sort = startup.sortKey
        isLibraryLoading = false
    }

    LaunchedEffect(tab, isLibraryLoading) {
        if (tab == HomeTab.Documents && !isLibraryLoading) refreshDocuments()
    }

    val importPdf = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val uri = result.data?.data
        if (uri != null) {
            val returnedFlags = result.data?.flags ?: 0
            val returnedAccess = returnedFlags and (
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
            val grantFlags = when (returnedAccess) {
                Intent.FLAG_GRANT_READ_URI_PERMISSION -> Intent.FLAG_GRANT_READ_URI_PERMISSION
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION -> Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION ->
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                else -> Intent.FLAG_GRANT_READ_URI_PERMISSION
            }
            runCatching { context.contentResolver.takePersistableUriPermission(uri, grantFlags) }
            runCatching {
                val entry = readEntry(context, uri)
                entries.removeAll { it.uri == uri }
                entries.add(0, entry)
                recent.remove(uri.toString())
                recent.add(0, uri.toString())
                persist()
                viewer = entry
            }.onFailure { toast = pdfOpenFailedPrefix + (it.localizedMessage ?: accessErrorMessage) }
        }
    }
    val createPdf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { output ->
                    val pdf = PdfDocument()
                    val page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
                    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        textSize = 18f
                        color = android.graphics.Color.BLACK
                    }
                    createText.lines().forEachIndexed { index, line -> page.canvas.drawText(line.take(90), 42f, 54f + index * 26f, paint) }
                    pdf.finishPage(page)
                    pdf.writeTo(output)
                    pdf.close()
                } ?: error(fileWriteFailedMessage)
                val entry = readEntry(context, uri)
                entries.add(0, entry)
                recent.add(0, uri.toString())
                persist()
                creating = false
                viewer = entry
            }.onFailure { toast = pdfSaveFailedPrefix + (it.localizedMessage ?: accessErrorMessage) }
        }
    }

    LaunchedEffect(toast) {
        val message = toast ?: return@LaunchedEffect
        snackbarHost.showSnackbar(message)
        toast = null
    }

    AnimatedContent(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        targetState = settingsPage,
        transitionSpec = {
            val isBack =
                (initialState != null && targetState == null) ||
                    (initialState in setOf(SettingsPage.Appearance, SettingsPage.About) && targetState == SettingsPage.Home) ||
                    (initialState == SettingsPage.Language && targetState == SettingsPage.Appearance)
            val enterOffset: (Int) -> Int = { width -> if (isBack) -width / 16 else width / 16 }
            val exitOffset: (Int) -> Int = { width -> if (isBack) width / 16 else -width / 16 }
            (fadeIn(tween(190)) + slideInHorizontally(animationSpec = tween(190), initialOffsetX = enterOffset)) togetherWith
                (fadeOut(tween(150)) + slideOutHorizontally(animationSpec = tween(150), targetOffsetX = exitOffset))
        },
        label = "settings-navigation"
    ) { currentSettingsPage ->
        when {
        currentSettingsPage == SettingsPage.Home -> SettingsHomeScreen(
            onAppearance = { settingsPage = SettingsPage.Appearance },
            onAbout = { settingsPage = SettingsPage.About },
            onBack = { settingsPage = null }
        )
        currentSettingsPage == SettingsPage.Appearance -> AppearanceSettingsScreen(
            selectedLanguage = context.getSharedPreferences("matepdf_settings", Context.MODE_PRIVATE)
                .getString("language", "system") ?: "system",
            themeChoice = themeChoice,
            dynamicColor = dynamicColor,
            onThemeChange = onThemeChange,
            onDynamicColorChange = onDynamicColorChange,
            onLanguage = { settingsPage = SettingsPage.Language },
            onBack = { settingsPage = SettingsPage.Home }
        )
        currentSettingsPage == SettingsPage.Language -> LanguageSettingsScreen(
            selectedLanguage = context.getSharedPreferences("matepdf_settings", Context.MODE_PRIVATE)
                .getString("language", "system") ?: "system",
            onSelect = { language ->
                context.getSharedPreferences("matepdf_settings", Context.MODE_PRIVATE)
                    .edit().putString("language", language).apply()
                (context as? Activity)?.recreate()
            },
            onBack = { settingsPage = SettingsPage.Appearance }
        )
        currentSettingsPage == SettingsPage.About -> AboutScreen(onBack = { settingsPage = SettingsPage.Home })
        viewer != null -> PdfViewer(
            entry = viewer!!,
            snackbarHost = snackbarHost,
            onBack = { viewer = null },
            onMessage = { toast = it }
        )
        creating -> CreatePdfScreen(
            text = createText,
            onTextChange = { createText = it },
            onBack = { creating = false },
            onSave = { createPdf.launch("$newPdfFileName.pdf") }
        )
        else -> {
            val filtered by remember(tab, query, sort) {
                derivedStateOf {
                    val tabEntries = when (tab) {
                        HomeTab.Recent -> recent.mapNotNull { uri -> entries.find { it.uri.toString() == uri } }
                        HomeTab.Favorites -> entries.filter { it.uri.toString() in favorites }
                        HomeTab.Documents -> entries.toList()
                    }
                    val matching = tabEntries.filter { it.name.contains(query, ignoreCase = true) }
                    when (sort) {
                        "name_asc" -> matching.sortedBy { it.name.lowercase(Locale.ROOT) }
                        "name_desc" -> matching.sortedByDescending { it.name.lowercase(Locale.ROOT) }
                        "modified" -> matching.sortedByDescending { it.modified }
                        "size_desc" -> matching.sortedByDescending { it.size }
                        "size_asc" -> matching.sortedBy { it.size }
                        "oldest" -> matching.reversed()
                        else -> matching
                    }
                }
            }

            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHost) },
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    FloatingNavigation(
                        selected = tab,
                        onSelect = {
                            tab = it
                            fabMenuExpanded = false
                        },
                        onImport = { importPdf.launch(pdfOpenIntent()) },
                        onScan = { toast = scanUnavailableMessage },
                        showAddActions = true,
                        expanded = fabMenuExpanded,
                        onExpandedChange = { fabMenuExpanded = it }
                    )
                }
            ) { padding ->
                Column(Modifier.fillMaxSize().padding(padding)) {
                    TopAppBar(
                        title = {
                            if (searchOpen) {
                                TextField(
                                    value = query,
                                    onValueChange = { query = it },
                                    placeholder = { Text(stringResource(R.string.search_pdf)) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = TextFieldDefaults.colors(
                                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                        focusedContainerColor = MaterialTheme.colorScheme.surface
                                    )
                                )
                            } else {
                                Text(stringResource(tab.labelRes), fontWeight = FontWeight.SemiBold)
                            }
                        },
                        actions = {
                            Box {
                                IconButton(onClick = { sortMenu = true }) {
                                    Icon(Icons.Default.FilterList, contentDescription = stringResource(R.string.sort_filter))
                                }
                                DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                                    sortOptions.forEach { (sortKey, labelRes) ->
                                        DropdownMenuItem(
                                            text = { Text(stringResource(labelRes)) },
                                            leadingIcon = {
                                                Icon(
                                                    if (sort == sortKey) Icons.Default.RadioButtonChecked else Icons.Default.RadioButtonUnchecked,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            },
                                            onClick = { sort = sortKey; prefs.edit().putString("sort", sortKey).apply(); sortMenu = false }
                                        )
                                    }
                                }
                            }
                            IconButton(onClick = {
                                searchOpen = !searchOpen
                                if (!searchOpen) query = ""
                            }) { Icon(Icons.Default.Search, contentDescription = stringResource(R.string.search)) }
                            IconButton(onClick = { fabMenuExpanded = false; settingsPage = SettingsPage.Home }) {
                                Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.settings))
                            }
                        }
                    )
                    val listContent: @Composable () -> Unit = {
                        if (filtered.isEmpty()) {
                            LazyColumn(Modifier.fillMaxSize()) {
                                item(key = "empty-state") {
                                    Box(Modifier.fillParentMaxSize()) {
                                        EmptyState(
                                            title = stringResource(
                                                when {
                                                    query.isNotBlank() -> R.string.no_results
                                                    tab == HomeTab.Favorites -> R.string.no_favorites
                                                    tab == HomeTab.Recent -> R.string.no_recent
                                                    else -> R.string.no_pdf_folder
                                                }
                                            ),
                                            detail = stringResource(
                                                when {
                                                    query.isNotBlank() -> R.string.try_another_name
                                                    tab == HomeTab.Documents -> R.string.choose_pdf_folder_detail
                                                    else -> R.string.add_pdf_detail
                                                }
                                            ),
                                            actionLabel = stringResource(
                                                if (tab == HomeTab.Documents) R.string.choose_pdf_folder else R.string.add_pdf
                                            ),
                                            showAction = query.isBlank() && tab != HomeTab.Favorites,
                                            onAdd = { importPdf.launch(pdfOpenIntent()) }
                                        )
                                    }
                                }
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(filtered, key = { it.uri.toString() }) { entry ->
                                    PdfCard(
                                        entry = entry,
                                        favorite = entry.uri.toString() in favorites,
                                        showRemoveFromRecent = tab != HomeTab.Documents,
                                        onOpen = {
                                            recent.remove(entry.uri.toString())
                                            recent.add(0, entry.uri.toString())
                                            persist()
                                            viewer = entry
                                        },
                                        onFavorite = {
                                            if (!favorites.remove(entry.uri.toString())) favorites.add(entry.uri.toString())
                                            persist()
                                        },
                                        onRemoveRecent = {
                                            recent.remove(entry.uri.toString())
                                            persist()
                                        },
                                        onInfo = { infoEntry = entry },
                                        onRename = { pendingRename = entry; renameText = entry.name.substringBeforeLast('.', entry.name) },
                                        onDelete = { pendingDelete = entry },
                                        onShare = {
                                            runCatching {
                                                val intent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "application/pdf"
                                                    putExtra(Intent.EXTRA_STREAM, entry.uri)
                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                }
                                                context.startActivity(Intent.createChooser(intent, sharePdfTitle))
                                            }.onFailure { toast = shareFailedMessage }
                                        }
                                    )
                                }
                            }
                        }
                    }
                    Box(Modifier.weight(1f)) {
                        when {
                            isLibraryLoading || (isRefreshing && entries.isEmpty()) -> {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator()
                                }
                            }
                            fabMenuExpanded -> {
                                Box(Modifier.fillMaxSize()) {
                                    listContent()
                                    Box(
                                        Modifier
                                            .fillMaxSize()
                                            .zIndex(1f)
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null
                                            ) { fabMenuExpanded = false }
                                    )
                                }
                            }
                            else -> listContent()
                        }
                    }
                }
            }
        }
    }

            infoEntry?.let { entry ->
                AlertDialog(
                    onDismissRequest = { infoEntry = null },
                    title = { Text(stringResource(R.string.file_info)) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(stringResource(R.string.name_value, entry.name))
                            Text(stringResource(R.string.size_value, formatSize(context, entry.size)))
                            Text(stringResource(R.string.location_value, documentLocation(context, entry.uri)))
                            Text(stringResource(R.string.modified_value, DateFormat.getDateTimeInstance(DateFormat.DEFAULT, DateFormat.DEFAULT, locale).format(Date(entry.modified))))
                            Text(stringResource(R.string.page_count_unavailable))
                        }
                    },
                    confirmButton = { TextButton(onClick = { infoEntry = null }) { Text(stringResource(R.string.close)) } }
                )
            }

            pendingRename?.let { entry ->
                AlertDialog(
                    onDismissRequest = { pendingRename = null },
                    title = { Text(stringResource(R.string.rename)) },
                    text = {
                        OutlinedTextField(
                            value = renameText,
                            onValueChange = { renameText = it },
                            singleLine = true,
                            label = { Text(stringResource(R.string.file_name)) },
                            suffix = { Text(stringResource(R.string.pdf_extension)) }
                        )
                    },
                    confirmButton = {
                        TextButton(enabled = renameText.isNotBlank(), onClick = {
                            val renamed = runCatching {
                                val enteredName = renameText.trim()
                                val pdfName = if (enteredName.endsWith(".pdf", ignoreCase = true)) {
                                    enteredName
                                } else {
                                    "$enteredName.pdf"
                                }
                                DocumentsContract.renameDocument(
                                    context.contentResolver,
                                    entry.uri,
                                    pdfName
                                )
                            }.getOrNull()
                            if (renamed != null) {
                                val updated = readEntry(context, renamed)
                                val index = entries.indexOf(entry)
                                if (index >= 0) entries[index] = updated
                                if (favorites.remove(entry.uri.toString())) favorites.add(updated.uri.toString())
                                if (recent.remove(entry.uri.toString())) recent.add(0, updated.uri.toString())
                                persist()
                            } else {
                                toast = renameUnsupportedMessage
                            }
                            pendingRename = null
                        }) { Text(stringResource(R.string.save)) }
                    },
                    dismissButton = { TextButton(onClick = { pendingRename = null }) { Text(stringResource(R.string.cancel)) } }
                )
            }

            pendingDelete?.let { entry ->
                AlertDialog(
                    onDismissRequest = { pendingDelete = null },
                    title = { Text(stringResource(R.string.delete_pdf_title)) },
                    text = { Text(stringResource(R.string.delete_pdf_message, entry.name)) },
                    confirmButton = {
                        TextButton(onClick = {
                            val removed = runCatching {
                                android.provider.DocumentsContract.deleteDocument(context.contentResolver, entry.uri)
                            }.getOrDefault(false)
                            if (removed) {
                                entries.remove(entry)
                                favorites.remove(entry.uri.toString())
                                recent.remove(entry.uri.toString())
                                persist()
                            } else {
                                toast = deleteUnsupportedMessage
                            }
                            pendingDelete = null
                        }) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
                    },
                    dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text(stringResource(R.string.cancel)) } }
                )
            }
        }
    }

private class AboveFabPopupPositionProvider(
    private val gapPx: Int,
    private val topInsetPx: Int
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val maxX = (windowSize.width - popupContentSize.width).coerceAtLeast(0)
        val x = (anchorBounds.right - popupContentSize.width).coerceIn(0, maxX)
        val minY = topInsetPx.coerceAtLeast(0)
        val y = (anchorBounds.top - popupContentSize.height - gapPx).coerceAtLeast(minY)
        return IntOffset(x, y)
    }
}

@Composable
private fun FloatingNavigation(
    selected: HomeTab,
    onSelect: (HomeTab) -> Unit,
    onImport: () -> Unit,
    onScan: () -> Unit,
    showAddActions: Boolean,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().navigationBarsPadding().imePadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp, top = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 3.dp,
            shadowElevation = 5.dp
        ) {
            Row(Modifier.padding(5.dp), verticalAlignment = Alignment.CenterVertically) {
                HomeTab.entries.forEach { item ->
                    val active = selected == item
                    val icon = when (item) {
                        HomeTab.Recent -> Icons.Default.History
                        HomeTab.Favorites -> Icons.Default.FavoriteBorder
                        HomeTab.Documents -> Icons.Default.Description
                    }
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable { onSelect(item) }
                            .animateContentSize(animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing))
                            .padding(horizontal = if (active) 16.dp else 13.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val label = stringResource(item.labelRes)
                        Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp))
                        if (active) Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
            }
        }
        if (showAddActions) {
            Spacer(Modifier.width(10.dp))
            Box(Modifier.size(54.dp)) {
                val density = LocalDensity.current
                var fabTopInWindowPx by remember { mutableIntStateOf(0) }
                val gapPx = with(density) { 12.dp.roundToPx() }
                val topInsetPx = WindowInsets.statusBars.getTop(density)
                val maxMenuHeight = with(density) {
                    (fabTopInWindowPx - gapPx - topInsetPx).coerceAtLeast(0).toDp()
                }
                val rotation by animateFloatAsState(
                    targetValue = if (expanded) 45f else 0f,
                    animationSpec = tween(180),
                    label = "fab-icon-rotation"
                )
                val menuTransition = remember { MutableTransitionState(false) }
                menuTransition.targetState = expanded
                FloatingActionButton(
                    onClick = { onExpandedChange(!expanded) },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .size(54.dp)
                        .onGloballyPositioned { fabTopInWindowPx = it.boundsInWindow().top.toInt() },
                    shape = CircleShape
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = if (expanded) stringResource(R.string.close_menu) else stringResource(R.string.add_document),
                        modifier = Modifier.graphicsLayer { rotationZ = rotation }
                    )
                    if (menuTransition.currentState || menuTransition.targetState) {
                        Popup(
                            popupPositionProvider = AboveFabPopupPositionProvider(gapPx, topInsetPx),
                            properties = PopupProperties(focusable = false)
                        ) {
                            BoxWithConstraints {
                                val menuMaxWidth = maxWidth
                                Column(
                                    modifier = Modifier
                                        .width(IntrinsicSize.Max)
                                        .widthIn(max = menuMaxWidth)
                                        .heightIn(max = maxMenuHeight)
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AnimatedVisibility(
                                        visibleState = menuTransition,
                                        enter = fadeIn(
                                            animationSpec = tween(150, easing = FastOutSlowInEasing)
                                        ) + scaleIn(
                                            initialScale = 0.92f,
                                            animationSpec = tween(190, easing = FastOutSlowInEasing),
                                            transformOrigin = TransformOrigin(0.5f, 1f)
                                        ),
                                        exit = fadeOut(
                                            animationSpec = tween(110, easing = FastOutLinearInEasing)
                                        ) + scaleOut(
                                            targetScale = 0.96f,
                                            animationSpec = tween(130, easing = FastOutLinearInEasing),
                                            transformOrigin = TransformOrigin(0.5f, 1f)
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier.width(IntrinsicSize.Max).widthIn(max = menuMaxWidth),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            FilledTonalButton(
                                                onClick = { onExpandedChange(false); onScan() },
                                                modifier = Modifier.fillMaxWidth().height(56.dp),
                                                shape = RoundedCornerShape(28.dp),
                                                contentPadding = PaddingValues(horizontal = 16.dp)
                                            ) {
                                                Icon(Icons.Default.CameraAlt, contentDescription = null)
                                                Spacer(Modifier.width(12.dp))
                                                Text(
                                                    stringResource(R.string.pdf_scan),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    maxLines = 1
                                                )
                                            }
                                            FilledTonalButton(
                                                onClick = { onExpandedChange(false); onImport() },
                                                modifier = Modifier.fillMaxWidth().height(56.dp),
                                                shape = RoundedCornerShape(28.dp),
                                                contentPadding = PaddingValues(horizontal = 16.dp)
                                            ) {
                                                Icon(Icons.Default.NoteAdd, contentDescription = null)
                                                Spacer(Modifier.width(12.dp))
                                                Text(
                                                    stringResource(R.string.open_import_pdf),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfCard(
    entry: PdfEntry,
    favorite: Boolean,
    showRemoveFromRecent: Boolean,
    onOpen: () -> Unit,
    onFavorite: () -> Unit,
    onRemoveRecent: () -> Unit,
    onInfo: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit
) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val previewOpenError = stringResource(R.string.pdf_error)
    var preview by remember(entry.uri) { mutableStateOf(PdfPreviewCache.get(entry.uri.toString())) }
    var previewLoading by remember(entry.uri) { mutableStateOf(preview == null) }
    LaunchedEffect(entry.uri) {
        if (preview == null) {
            previewLoading = true
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val descriptor = context.contentResolver.openFileDescriptor(entry.uri, "r") ?: error(previewOpenError)
                    descriptor.use { file ->
                        PdfRenderer(file).use { renderer ->
                            if (renderer.pageCount == 0) null
                            else renderer.openPage(0).use { page ->
                                val width = 180
                                val height = (width.toFloat() * page.height / page.width).toInt().coerceAtMost(280)
                                Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also {
                                    it.eraseColor(android.graphics.Color.WHITE)
                                    page.render(it, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                    PdfPreviewCache.put(entry.uri.toString(), it)
                                }
                            }
                        }
                    }
                }
            }
            preview = result.getOrNull()
            previewLoading = false
        }
    }
    var menu by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(
                modifier = Modifier.size(width = 62.dp, height = 78.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                if (preview != null) {
                    Image(
                        bitmap = preview!!.asImageBitmap(),
                        contentDescription = stringResource(R.string.preview_of, entry.name),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(contentAlignment = Alignment.Center) {
                        if (previewLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                Icons.Default.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(entry.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(5.dp))
                Text(formatSize(context, entry.size), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(DateFormat.getDateInstance(DateFormat.MEDIUM, locale).format(Date(entry.modified)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Box {
                IconButton(onClick = { menu = true }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.document_actions))
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.open)) }, onClick = { menu = false; onOpen() })
                    DropdownMenuItem(text = { Text(stringResource(if (favorite) R.string.remove_favorite else R.string.add_favorite)) }, onClick = { menu = false; onFavorite() })
                    DropdownMenuItem(text = { Text(stringResource(R.string.rename)) }, onClick = { menu = false; onRename() })
                    DropdownMenuItem(text = { Text(stringResource(R.string.file_info)) }, onClick = { menu = false; onInfo() })
                    if (showRemoveFromRecent) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.remove_recent)) }, onClick = { menu = false; onRemoveRecent() })
                    }
                    DropdownMenuItem(text = { Text(stringResource(R.string.share)) }, onClick = { menu = false; onShare() })
                    DropdownMenuItem(text = { Text(stringResource(R.string.delete)) }, onClick = { menu = false; onDelete() })
                }
            }
        }
    }
}

@Composable
private fun EmptyState(title: String, detail: String, actionLabel: String, showAction: Boolean = true, onAdd: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.size(88.dp)) {
            Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Description, null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer) }
        }
        Spacer(Modifier.height(22.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(20.dp))
        if (showAction) {
            FilledTonalButton(onClick = onAdd) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(8.dp)); Text(actionLabel) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsHomeScreen(onAppearance: () -> Unit, onAbout: () -> Unit, onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, stringResource(R.string.back)) } }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(shape = RoundedCornerShape(20.dp)) {
                ListItem(
                    modifier = Modifier.clickable(onClick = onAppearance),
                    leadingContent = { Icon(Icons.Default.Palette, null) },
                    headlineContent = { Text(stringResource(R.string.settings_appearance)) },
                    supportingContent = { Text(stringResource(R.string.theme_color_preferences)) },
                    trailingContent = { Icon(Icons.Default.ChevronRight, null) }
                )
            }
            Card(shape = RoundedCornerShape(20.dp)) {
                ListItem(
                    modifier = Modifier.clickable(onClick = onAbout),
                    leadingContent = { Icon(Icons.Default.Info, null) },
                    headlineContent = { Text(stringResource(R.string.about)) },
                    supportingContent = { Text(stringResource(R.string.about_project_info)) },
                    trailingContent = { Icon(Icons.Default.ChevronRight, null) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppearanceSettingsScreen(
    selectedLanguage: String,
    themeChoice: String,
    dynamicColor: Boolean,
    onThemeChange: (String) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onLanguage: () -> Unit,
    onBack: () -> Unit
) {
    var themeMenuExpanded by remember { mutableStateOf(false) }
    val themeLabelRes = when (themeChoice) {
        "light" -> R.string.light
        "dark" -> R.string.dark
        else -> R.string.system_default
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_appearance)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, stringResource(R.string.back)) } }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(shape = RoundedCornerShape(20.dp)) {
                Box {
                    ListItem(
                        modifier = Modifier.clickable { themeMenuExpanded = true },
                        headlineContent = { Text(stringResource(R.string.theme)) },
                        supportingContent = { Text(stringResource(themeLabelRes)) },
                        trailingContent = { Icon(Icons.Default.ExpandMore, contentDescription = stringResource(R.string.theme_options)) }
                    )
                    DropdownMenu(expanded = themeMenuExpanded, onDismissRequest = { themeMenuExpanded = false }) {
                        listOf(
                            Triple("light", R.string.light, Icons.Default.LightMode),
                            Triple("dark", R.string.dark, Icons.Default.DarkMode),
                            Triple("system", R.string.system_default, Icons.Default.BrightnessAuto)
                        ).forEach { (value, labelRes, icon) ->
                            DropdownMenuItem(
                                text = { Text(stringResource(labelRes)) },
                                leadingIcon = { Icon(icon, contentDescription = null) },
                                trailingIcon = { if (themeChoice == value) Icon(Icons.Default.Check, contentDescription = stringResource(R.string.theme_selected)) },
                                onClick = { onThemeChange(value); themeMenuExpanded = false }
                            )
                        }
                    }
                }
            }
            Card(shape = RoundedCornerShape(20.dp)) {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.dynamic_color)) },
                    supportingContent = { Text(stringResource(R.string.dynamic_color_summary)) },
                    trailingContent = { Switch(checked = dynamicColor, onCheckedChange = onDynamicColorChange) }
                )
            }
            Card(shape = RoundedCornerShape(20.dp)) {
                ListItem(
                    modifier = Modifier.clickable(onClick = onLanguage),
                    headlineContent = { Text(stringResource(R.string.language)) },
                    supportingContent = {
                        Text(
                            when (selectedLanguage) {
                                "en" -> "English"
                                "tr" -> "Türkçe"
                                else -> stringResource(R.string.use_system_language)
                            }
                        )
                    },
                    trailingContent = { Icon(Icons.Default.ChevronRight, contentDescription = null) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguageSettingsScreen(
    selectedLanguage: String,
    onSelect: (String) -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.language)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, stringResource(R.string.back))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "system" to stringResource(R.string.use_system_language),
                "en" to "English",
                "tr" to "Türkçe"
            ).forEach { (code, label) ->
                Card(shape = RoundedCornerShape(18.dp)) {
                    ListItem(
                        modifier = Modifier.clickable { onSelect(code) },
                        headlineContent = { Text(label) },
                        trailingContent = {
                            if (selectedLanguage == code) Icon(
                                Icons.Default.Check,
                                contentDescription = stringResource(R.string.theme_selected)
                            )
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.about)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, stringResource(R.string.back)) } }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.weight(0.55f))
            Image(
                painter = painterResource(R.drawable.matepdf_about_logo),
                contentDescription = stringResource(R.string.pdf_logo),
                modifier = Modifier.size(168.dp),
                contentScale = ContentScale.Fit
            )
            Spacer(Modifier.height(14.dp))
            Text("MatePDF", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1.45f))
            Card(shape = RoundedCornerShape(20.dp)) {
                ListItem(
                    modifier = Modifier.clickable {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Noobomba/MatePDF")))
                        }
                    },
                    leadingContent = { Icon(painterResource(R.drawable.ic_github), contentDescription = stringResource(R.string.github_logo)) },
                    headlineContent = { Text("GitHub") },
                    supportingContent = { Text("Noobomba/MatePDF") },
                    trailingContent = {
                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreatePdfScreen(text: String, onTextChange: (String) -> Unit, onBack: () -> Unit, onSave: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.new_pdf)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, stringResource(R.string.back)) } },
                actions = { TextButton(onClick = onSave, enabled = text.isNotBlank()) { Text(stringResource(R.string.save)) } }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(20.dp)) {
            Text(stringResource(R.string.document_content), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = text,
                onValueChange = onTextChange,
                modifier = Modifier.fillMaxWidth().weight(1f),
                placeholder = { Text(stringResource(R.string.pdf_text_hint)) },
                minLines = 8
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PdfViewer(entry: PdfEntry, snackbarHost: SnackbarHostState, onBack: () -> Unit, onMessage: (String) -> Unit) {
    val context = LocalContext.current
    val documentOpenError = stringResource(R.string.pdf_open_error)
    val emptyPdfError = stringResource(R.string.empty_pdf)
    val pdfOpenError = stringResource(R.string.pdf_error)
    val prefs = remember { context.getSharedPreferences("matepdf_reading", Context.MODE_PRIVATE) }
    var pageIndex by remember(entry.uri) { mutableIntStateOf(prefs.getInt(entry.uri.toString(), 0)) }
    var pageCount by remember(entry.uri) { mutableIntStateOf(0) }
    var bitmap by remember(entry.uri) { mutableStateOf<Bitmap?>(null) }
    var error by remember(entry.uri) { mutableStateOf<String?>(null) }
    var zoom by remember(entry.uri) { mutableFloatStateOf(1f) }
    var rotation by remember(entry.uri) { mutableIntStateOf(0) }
    val transformState = rememberTransformableState { zoomChange, _, _ ->
        zoom = (zoom * zoomChange).coerceIn(0.6f, 5f)
    }

    LaunchedEffect(entry.uri, pageIndex) {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val descriptor = context.contentResolver.openFileDescriptor(entry.uri, "r") ?: error(documentOpenError)
                descriptor.use { file ->
                    PdfRenderer(file).use { renderer ->
                        if (renderer.pageCount == 0) error(emptyPdfError)
                        val validIndex = pageIndex.coerceIn(0, renderer.pageCount - 1)
                        renderer.openPage(validIndex).use { page ->
                            val width = 1200
                            val height = (width.toFloat() * page.height / page.width).toInt().coerceAtMost(2400)
                            val rendered = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                            rendered.eraseColor(android.graphics.Color.WHITE)
                            page.render(rendered, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            Triple(rendered, renderer.pageCount, validIndex)
                        }
                    }
                }
            }
        }
        result.onSuccess { (rendered, count, validIndex) ->
            bitmap?.recycle()
            bitmap = rendered
            pageCount = count
            pageIndex = validIndex
            prefs.edit().putInt(entry.uri.toString(), validIndex).apply()
            error = null
        }.onFailure { error = it.localizedMessage ?: pdfOpenError }
    }
    DisposableEffect(Unit) {
        onDispose { bitmap?.recycle() }
    }

    var menuExpanded by remember { mutableStateOf(false) }
    var pagePickerVisible by remember { mutableStateOf(false) }
    val editUnavailable = stringResource(R.string.pdf_edit_unavailable)
    val saveUnavailable = stringResource(R.string.pdf_save_unavailable)

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHost) },
        topBar = {
            TopAppBar(
                title = { Text(entry.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, stringResource(R.string.back))
                    }
                },
                actions = {
                    IconButton(onClick = { onMessage(editUnavailable) }) {
                        Icon(Icons.Default.Edit, stringResource(R.string.edit_pdf))
                    }
                    IconButton(onClick = { zoom = (zoom / 1.2f).coerceAtLeast(0.6f) }, enabled = zoom > 0.6f) {
                        Icon(Icons.Default.ZoomOut, stringResource(R.string.zoom_out))
                    }
                    IconButton(onClick = { zoom = (zoom * 1.2f).coerceAtMost(5f) }, enabled = zoom < 5f) {
                        Icon(Icons.Default.ZoomIn, stringResource(R.string.zoom_in))
                    }
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Default.MoreVert, stringResource(R.string.more_options))
                        }
                        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.rotate)) },
                                leadingIcon = { Icon(Icons.Default.RotateRight, null) },
                                onClick = {
                                    menuExpanded = false
                                    rotation = (rotation + 90) % 360
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.save)) },
                                leadingIcon = { Icon(Icons.Default.Save, null) },
                                onClick = {
                                    menuExpanded = false
                                    onMessage(saveUnavailable)
                                }
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                when {
                    bitmap != null -> Image(
                        bitmap!!.asImageBitmap(),
                        contentDescription = stringResource(R.string.page_description, entry.name, pageIndex + 1),
                        modifier = Modifier.fillMaxSize().padding(12.dp)
                            .graphicsLayer(scaleX = zoom, scaleY = zoom, rotationZ = rotation.toFloat())
                            .transformable(transformState),
                        contentScale = ContentScale.Fit
                    )
                    error != null -> Text(error!!, color = MaterialTheme.colorScheme.error)
                    else -> CircularProgressIndicator()
                }
            }
            if (pageCount > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalIconButton(
                        onClick = { pageIndex = (pageIndex - 1).coerceAtLeast(0) },
                        enabled = pageIndex > 0
                    ) { Icon(Icons.Default.ChevronLeft, stringResource(R.string.previous_page)) }
                    Spacer(Modifier.width(16.dp))
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.clickable { pagePickerVisible = true }
                    ) {
                        Text(
                            text = "${pageIndex + 1} / $pageCount",
                            modifier = Modifier.padding(horizontal = 26.dp, vertical = 10.dp),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    FilledTonalIconButton(
                        onClick = { pageIndex = (pageIndex + 1).coerceAtMost(pageCount - 1) },
                        enabled = pageIndex < pageCount - 1
                    ) { Icon(Icons.Default.ChevronRight, stringResource(R.string.next_page)) }
                }
            }
        }
    }

    if (pagePickerVisible && pageCount > 0) {
        Dialog(onDismissRequest = { pagePickerVisible = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(
                modifier = Modifier.fillMaxSize().padding(12.dp),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.select_page), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                        IconButton(onClick = { pagePickerVisible = false }) {
                            Icon(Icons.Default.Close, stringResource(R.string.close))
                        }
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            count = pageCount,
                            span = { index ->
                                if (pageCount % 2 == 1 && index == pageCount - 1) GridItemSpan(maxLineSpan) else GridItemSpan(1)
                            },
                            key = { it }
                        ) { index ->
                            val lastOddPage = pageCount % 2 == 1 && index == pageCount - 1
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = if (lastOddPage) Alignment.Center else Alignment.TopCenter
                            ) {
                                PagePickerItem(
                                    uri = entry.uri,
                                    pageIndex = index,
                                    selected = index == pageIndex,
                                    onClick = {
                                        pageIndex = index
                                        pagePickerVisible = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PagePickerItem(uri: Uri, pageIndex: Int, selected: Boolean, onClick: () -> Unit) {
    val context = LocalContext.current
    val documentOpenError = stringResource(R.string.pdf_open_error)
    val cacheKey = remember(uri, pageIndex) { "${uri}#page-picker:$pageIndex" }
    var thumbnail by remember(cacheKey) { mutableStateOf(PdfPreviewCache.get(cacheKey)) }
    var loading by remember(cacheKey) { mutableStateOf(thumbnail == null) }

    LaunchedEffect(cacheKey) {
        if (thumbnail == null) {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val descriptor = context.contentResolver.openFileDescriptor(uri, "r")
                        ?: error(documentOpenError)
                    descriptor.use { file ->
                        PdfRenderer(file).use { renderer ->
                            renderer.openPage(pageIndex).use { page ->
                                val width = 260
                                val height = (width.toFloat() * page.height / page.width).toInt().coerceAtMost(420)
                                Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also {
                                    it.eraseColor(android.graphics.Color.WHITE)
                                    page.render(it, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                }
                            }
                        }
                    }
                }
            }
            result.onSuccess {
                PdfPreviewCache.put(cacheKey, it)
                thumbnail = it
            }
        }
        loading = false
    }

    Card(
        onClick = onClick,
        modifier = Modifier.widthIn(max = 240.dp),
        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(Modifier.fillMaxWidth().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth().height(190.dp), contentAlignment = Alignment.Center) {
                if (thumbnail != null) {
                    Image(
                        bitmap = thumbnail!!.asImageBitmap(),
                        contentDescription = stringResource(R.string.page_preview, pageIndex + 1),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                } else if (loading) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.Description, contentDescription = null)
                }
            }
            Text(
                text = stringResource(R.string.page_number, pageIndex + 1),
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

private fun pdfOpenIntent(): Intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
    addCategory(Intent.CATEGORY_OPENABLE)
    type = "application/pdf"
    addFlags(
        Intent.FLAG_GRANT_READ_URI_PERMISSION or
            Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
            Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
    )
}

private fun documentLocation(context: Context, uri: Uri): String {
    if (uri.scheme == "file") {
        return uri.path?.substringBeforeLast('/') ?: context.getString(R.string.device_storage)
    }

    val authority = uri.authority ?: return context.getString(R.string.location_unavailable)
    if (authority == "com.android.externalstorage.documents") {
        val documentId = runCatching { DocumentsContract.getDocumentId(uri) }.getOrNull()
        if (documentId != null) {
            val volume = documentId.substringBefore(':', "")
            val relativePath = documentId.substringAfter(':', "").substringBeforeLast('/', "")
            val root = if (volume.equals("primary", ignoreCase = true)) {
                context.getString(R.string.internal_storage)
            } else if (volume.isNotBlank()) {
                context.getString(R.string.external_storage)
            } else {
                context.getString(R.string.device_storage)
            }
            return if (relativePath.isBlank()) root else "$root/$relativePath"
        }
        return context.getString(R.string.saf_device_storage)
    }

    val providerName = runCatching {
        context.packageManager.resolveContentProvider(authority, 0)?.loadLabel(context.packageManager)?.toString()
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: context.getString(R.string.document_provider)
    val path = if (runCatching { DocumentsContract.isDocumentUri(context, uri) }.getOrDefault(false)) {
        runCatching { DocumentsContract.getDocumentId(uri) }.getOrNull()
            ?.substringAfter(':', "")
            ?.substringBeforeLast('/', "")
            .orEmpty()
    } else {
        ""
    }
    return if (path.isBlank()) "$providerName (SAF)" else "$providerName/$path"
}

private fun readEntry(context: android.content.Context, uri: Uri): PdfEntry {
    var name = uri.lastPathSegment?.substringAfterLast('/') ?: context.getString(R.string.pdf_document)
    var size = 0L
    var modified = System.currentTimeMillis()
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME).takeIf { it >= 0 }?.let { name = cursor.getString(it) ?: name }
            cursor.getColumnIndex(android.provider.OpenableColumns.SIZE).takeIf { it >= 0 }?.let { if (!cursor.isNull(it)) size = cursor.getLong(it) }
            cursor.getColumnIndex(android.provider.DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                .takeIf { it >= 0 }?.let { if (!cursor.isNull(it)) modified = cursor.getLong(it) }
        }
    }
    return PdfEntry(uri, name, size, modified)
}

private fun discoverPdfEntries(context: Context, treeRoots: List<String>): List<PdfEntry> {
    val resolver = context.contentResolver
    val discovered = linkedMapOf<String, PdfEntry>()
    val projection = arrayOf(
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        DocumentsContract.Document.COLUMN_MIME_TYPE,
        DocumentsContract.Document.COLUMN_SIZE,
        DocumentsContract.Document.COLUMN_LAST_MODIFIED
    )
    treeRoots.forEach { rawTreeUri ->
        runCatching {
            val treeUri = Uri.parse(rawTreeUri)
            val rootId = DocumentsContract.getTreeDocumentId(treeUri)
            val visited = hashSetOf<String>()
            fun visit(parentId: String) {
                if (!visited.add(parentId)) return
                val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentId)
                resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idIndex = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameIndex = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeIndex = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    val sizeIndex = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                    val modifiedIndex = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                    if (idIndex < 0 || nameIndex < 0 || mimeIndex < 0) return@use
                    while (cursor.moveToNext()) {
                        val documentId = cursor.getString(idIndex) ?: continue
                        val name = cursor.getString(nameIndex) ?: context.getString(R.string.pdf_document)
                        val mimeType = cursor.getString(mimeIndex)
                        if (mimeType == DocumentsContract.Document.MIME_TYPE_DIR) {
                            visit(documentId)
                        } else if (mimeType == "application/pdf" || name.endsWith(".pdf", ignoreCase = true)) {
                            val uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId)
                            val size = sizeIndex.takeIf { it >= 0 && !cursor.isNull(it) }?.let(cursor::getLong) ?: 0L
                            val modified = modifiedIndex.takeIf { it >= 0 && !cursor.isNull(it) }?.let(cursor::getLong) ?: 0L
                            discovered[uri.toString()] = PdfEntry(uri, name, size, modified)
                        }
                    }
                }
            }
            visit(rootId)
        }
    }
    return discovered.values.toList()
}

private fun formatSize(context: Context, bytes: Long): String {
    val locale = context.resources.configuration.locales[0]
    return when {
        bytes >= 1024 * 1024 -> String.format(locale, "%.1f MB", bytes / (1024f * 1024f))
        bytes >= 1024 -> String.format(locale, "%.0f KB", bytes / 1024f)
        bytes > 0 -> String.format(locale, "%d B", bytes)
        else -> context.getString(R.string.pdf_unavailable_size)
    }
}
