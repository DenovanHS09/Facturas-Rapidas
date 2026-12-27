package com.empa.facturasrapidas

import android.os.Bundle
import android.content.Intent
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.print.PrintManager
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.core.view.WindowCompat
import java.util.Calendar
import androidx.compose.material.icons.filled.Event
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.platform.LocalView
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.room.Room
import com.empa.facturasrapidas.data.local.AppDatabase
import com.empa.facturasrapidas.data.local.C3XlsxImporter
import com.empa.facturasrapidas.data.local.BillingRules
import com.empa.facturasrapidas.data.local.DatabaseBackup
import com.empa.facturasrapidas.data.local.C3BatchEntity
import com.empa.facturasrapidas.data.local.ClientEntity
import com.empa.facturasrapidas.data.local.DocumentDetails
import com.empa.facturasrapidas.data.local.DocumentDraft
import com.empa.facturasrapidas.data.local.DocumentRepository
import com.empa.facturasrapidas.data.local.DraftLine
import com.empa.facturasrapidas.data.local.ProductEntity
import com.empa.facturasrapidas.ui.theme.FacturasRapidasTheme
import com.empa.facturasrapidas.ui.theme.PlexMonoFontFamily
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.UUID
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val LocalAppLanguage = compositionLocalOf { "es" }

@Composable
private fun L(es: String, en: String): String = if (LocalAppLanguage.current == "en") en else es

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        DatabaseBackup.recoverInterruptedRestore(applicationContext)
        DatabaseBackup.sanitizeStoredProfileImages(applicationContext)
        val database = Room.databaseBuilder(applicationContext, AppDatabase::class.java, "facturas-rapidas.db")
            .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3, AppDatabase.MIGRATION_3_4, AppDatabase.MIGRATION_4_5, AppDatabase.MIGRATION_5_6, AppDatabase.MIGRATION_6_7)
            .build()
        setContent {
            val preferences = androidx.compose.runtime.remember {
                getSharedPreferences("app_preferences", android.content.Context.MODE_PRIVATE)
            }
            var language by androidx.compose.runtime.remember { mutableStateOf(preferences.getString("app_language", "es") ?: "es") }
            var themeMode by androidx.compose.runtime.remember {
                mutableStateOf(preferences.getString("theme_mode", "adaptivo") ?: "adaptivo")
            }
            FacturasRapidasTheme(themeMode = themeMode) {
                val view = LocalView.current
                val systemDarkTheme = androidx.compose.foundation.isSystemInDarkTheme()
                SideEffect {
                    val window = (view.context as? android.app.Activity)?.window
                    window?.let {
                        val lightBars = themeMode == "claro" ||
                            (themeMode == "adaptivo" && !systemDarkTheme)
                        it.statusBarColor = android.graphics.Color.TRANSPARENT
                        it.navigationBarColor = android.graphics.Color.TRANSPARENT
                        if (android.os.Build.VERSION.SDK_INT >= 29) {
                            it.isStatusBarContrastEnforced = false
                            it.isNavigationBarContrastEnforced = false
                        }
                        WindowCompat.setDecorFitsSystemWindows(it, false)
                        WindowCompat.getInsetsController(it, view).isAppearanceLightStatusBars = lightBars
                        WindowCompat.getInsetsController(it, view).isAppearanceLightNavigationBars = lightBars
                    }
                }
                FacturasRapidasApp(database, themeMode, language, onLanguageChange = { value -> language = value; preferences.edit().putString("app_language", value).apply() }, onThemeModeChange = {
                    themeMode = it
                    preferences.edit().putString("theme_mode", it).apply()
                })
            }
        }
    }
}

private data class DocumentRow(val id: String, val number: String, val total: String, val clientId: String?, val date: String)

private data class LineForm(
    val id: String = UUID.randomUUID().toString(),
    val productId: String? = null,
    val description: String = "",
    val quantity: String = "1",
    val unitPrice: String = "",
    val productCode: String = "",
    val unit: String = "",
    val warehouse: String = "",
    val surchargePercent: String = "0"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FacturasRapidasApp(db: AppDatabase, themeMode: String, language: String, onLanguageChange: (String) -> Unit, onThemeModeChange: (String) -> Unit) {
    val invoices by db.invoiceDao().observeAll().collectAsState(initial = emptyList())
    val c3Batches by db.c3BatchDao().observeAll().collectAsState(initial = emptyList())
    val offers by db.offerDao().observeAll().collectAsState(initial = emptyList())
    val clients by db.clientDao().observeAll().collectAsState(initial = emptyList())
    val products by db.productDao().observeAll().collectAsState(initial = emptyList())
    val companyProfile by db.companyProfileDao().observe().collectAsState(initial = null)
    val repository = remember(db) { DocumentRepository(db) }
    val context = LocalContext.current
    val billingPreferences = remember(context) { context.getSharedPreferences("billing_preferences", android.content.Context.MODE_PRIVATE) }
    var roundToTwoDecimals by remember {
        mutableStateOf(billingPreferences.getBoolean("round_prices_to_two_decimals", false))
    }
    var documentFontColor by remember { mutableStateOf(billingPreferences.getString("document_font_color", "negro") ?: "negro") }
    var dateFormat by remember { mutableStateOf(billingPreferences.getString("date_format", "dd/MM/yyyy") ?: "dd/MM/yyyy") }
    val scope = rememberCoroutineScope()
    var error by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    var restoreUri by remember { mutableStateOf<android.net.Uri?>(null) }
    val backupSavePicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) scope.launch {
            runCatching { withContext(Dispatchers.IO) { DatabaseBackup.export(context, db, uri) } }
                .onSuccess { notice = if (language == "en") "Backup created successfully." else "Respaldo creado correctamente." }
                .onFailure { error = it.message ?: if (language == "en") "Could not create the backup." else "No se pudo crear el respaldo." }
        }
    }
    val backupOpenPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) restoreUri = uri
    }
        val c3Picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                val imported = withContext(Dispatchers.IO) { C3XlsxImporter.read(context, uri) }
                var created = 0
                var skipped = 0
                var unmatched = 0
                val importedBatches = mutableMapOf<String, C3BatchEntity>()
                imported.forEach { item ->
                    val reference = "C3 ${item.c3Number} · ${item.warehouse} · ${item.productCode}".trim()
                    if (db.invoiceDao().findByC3Reference(reference) != null) {
                        skipped++
                    } else {
                        val client = clients.firstOrNull { item.clientName.isNotBlank() && it.name.trim().equals(item.clientName.trim(), ignoreCase = true) }
                            ?: clients.firstOrNull { item.accountCode.isNotBlank() && it.taxCode.trim() == item.accountCode.trim() }
                        if (client == null || item.c3Number.isBlank()) {
                            unmatched++
                            return@forEach
                        }
                        val batchKey = listOf(item.c3Number.trim(), client.id, item.issueDate).joinToString("|")
                        val batch = importedBatches[batchKey] ?: repository.findOrCreateImportedC3(
                            item.c3Number, client.id, item.issueDate
                        ).also { importedBatches[batchKey] = it }
                        val product = products.firstOrNull {
                            (item.productCode.isNotBlank() && it.code.equals(item.productCode, ignoreCase = true)) ||
                                it.name.equals(item.productName, ignoreCase = true)
                        }
                        repository.saveDocument(false, null, DocumentDraft(
                            clientId = client.id,
                            c3Id = batch.id,
                            lines = listOf(DraftLine(
                                productId = product?.id,
                                description = item.productName,
                                quantity = item.quantity,
                                unitPrice = item.unitPrice,
                                productCode = item.productCode,
                                unit = item.unit.ifBlank { product?.unit.orEmpty() },
                                warehouse = item.warehouse,
                                surchargePercent = item.surchargePercent
                            )),
                            issueDate = item.issueDate,
                            notes = listOf(item.comment, item.accountCode.takeIf { it.isNotBlank() }?.let { "Cuenta C3: $it" }).filterNotNull().joinToString("\n"),
                            c3Reference = reference
                        ), roundToTwoDecimals)
                        created++
                    }
                }
                if (language == "en") "C3 import completed: $created invoice(s) created, $skipped already existed, and $unmatched had no matching customer or valid C3 number." else "Importación C3 terminada: $created factura(s) creada(s), $skipped ya existían y $unmatched sin cliente o número C3 válido."
            }.onSuccess { notice = it }.onFailure { error = it.message ?: if (language == "en") "Could not import the C3 file." else "No se pudo importar el archivo C3." }
        }
    }
    var section by remember { mutableStateOf("Inicio") }
    val navigationHistory = remember { mutableStateListOf("Inicio") }
    LaunchedEffect(section) { if (navigationHistory.lastOrNull() != section) navigationHistory.add(section) }
    fun navigateBack() { if (navigationHistory.size > 1) { navigationHistory.removeAt(navigationHistory.lastIndex); section = navigationHistory.last() } else section = "Inicio" }
    var editorOffer by remember { mutableStateOf(false) }
    var editorDetails by remember { mutableStateOf<DocumentDetails?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var details by remember { mutableStateOf<DocumentDetails?>(null) }
    var pendingDelete by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var confirmExit by remember { mutableStateOf(false) }
    var selectedC3 by remember { mutableStateOf<C3BatchEntity?>(null) }
    var editorC3 by remember { mutableStateOf<C3BatchEntity?>(null) }
    var showNewInvoiceChoice by remember { mutableStateOf(false) }
    var newInvoiceChoice by remember { mutableStateOf("factura") }
    var convertingOffer by remember { mutableStateOf<DocumentDetails?>(null) }
    var conversionNumber by remember { mutableStateOf("") }
    var conversionDate by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())) }
    var editingC3Batch by remember { mutableStateOf<C3BatchEntity?>(null) }

    fun openDetails(id: String, isOffer: Boolean) {
        scope.launch {
            runCatching { repository.getDetails(id, isOffer) }
                .onSuccess { details = it }
                .onFailure { error = it.message ?: if (language == "en") "Could not open the document." else "No se pudo abrir el documento" }
        }
    }

    fun editDocument(id: String, isOffer: Boolean) {
        scope.launch {
            runCatching { repository.getDetails(id, isOffer) }
                .onSuccess { document ->
                    editorOffer = isOffer
                    editorDetails = document
                    val c3Id = document.invoice?.c3Id ?: document.offer?.c3Id
                    editorC3 = c3Id?.let { value -> c3Batches.firstOrNull { it.id == value } }
                    details = null
                    showEditor = true
                }
                .onFailure { error = it.message ?: if (language == "en") "Could not open the editor." else "No se pudo abrir el editor." }
        }
    }

    fun duplicateDocument(id: String, isOffer: Boolean) {
        scope.launch {
            runCatching { repository.duplicateDocument(id, isOffer, roundToTwoDecimals) }
                .onSuccess { newId ->
                    val copy = repository.getDetails(newId, isOffer)
                    editorOffer = isOffer
                    editorDetails = copy
                    val c3Id = copy.invoice?.c3Id ?: copy.offer?.c3Id
                    editorC3 = c3Id?.let { value -> c3Batches.firstOrNull { it.id == value } }
                    details = null
                    showEditor = true
                    notice = if (language == "en") "Copy created. Make the necessary changes and save." else "Copia creada. Modifica lo necesario y guarda."
                }
                .onFailure { error = it.message ?: if (language == "en") "Could not duplicate the document." else "No se pudo duplicar el documento." }
        }
    }

    BackHandler(enabled = section != "Inicio" || showEditor || details != null) {
        when { showEditor -> showEditor = false; details != null -> details = null; section != "Inicio" -> navigateBack() }
    }
    BackHandler(enabled = section == "Inicio" && !showEditor && details == null) { confirmExit = true }

    androidx.compose.runtime.CompositionLocalProvider(LocalAppLanguage provides language) {
    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            TopAppBar(
                title = {
                    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                        Text(if (language == "en") when (section) { "Inicio" -> "Home"; "Facturas" -> "Invoices"; "Ofertas" -> "Offers"; "C3" -> "C3"; "Clientes" -> "Clients"; "Productos" -> "Products"; "Empresa" -> "Company"; "Configuración" -> "Settings"; "Acerca de" -> "About"; else -> section } else if (section == "Acerca de") "Info" else section, style = MaterialTheme.typography.titleLarge)
                        Text(
                            when (section) {
                                "Inicio" -> if (language == "en") "Your workspace" else "Tu espacio de trabajo"
                                "Facturas" -> if (language == "en") "Invoices and receipts" else "Documentos y comprobantes"
                                "Ofertas" -> if (language == "en") "Proposals for your customers" else "Propuestas para tus clientes"
                                "C3" -> if (language == "en") "Grouped lists" else "Listados agrupados"
                                "Configuración" -> if (language == "en") "Customize your experience" else "Personaliza tu experiencia"
                                "Acerca de" -> if (language == "en") "Project information and licenses" else "Información del proyecto y licencias"
                                else -> if (language == "en") "Manage your information" else "Gestiona tu información"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    if (section != "Inicio") {
                        IconButton(onClick = { navigateBack() }) {
                            Icon(Icons.Default.ArrowBack, contentDescription = L("Volver", "Back"))
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (!showEditor && details == null) {
                val destinations = listOf(
                    Triple(if (language == "en") "Home" else "Inicio", Icons.Default.Home, section == "Inicio"),
                    Triple(if (language == "en") "Docs" else "Docs", Icons.Default.ReceiptLong, section in listOf("Facturas", "Ofertas", "C3", "Detalle C3")),
                    Triple(if (language == "en") "Settings" else "Ajustes", Icons.Default.Settings, section == "Configuración"),
                    Triple(if (language == "en") "About" else "Info", Icons.Default.Info, section == "Acerca de")
                )
                val selectedIndex = destinations.indexOfFirst { it.third }.coerceAtLeast(0)
                val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
                Box(
                    Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) {
                    BoxWithConstraints(Modifier.widthIn(max = 368.dp).fillMaxWidth()) {
                        val innerWidth = (maxWidth - 10.dp).coerceAtLeast(0.dp)
                        val slotWidth = innerWidth / destinations.size
                        val indicatorWidth = minOf(96.dp, slotWidth * 0.92f)
                        val targetOffset = (slotWidth * selectedIndex + (slotWidth - indicatorWidth) / 2)
                            .coerceIn(0.dp, innerWidth - indicatorWidth)
                        val indicatorOffset by androidx.compose.animation.core.animateDpAsState(
                            targetValue = targetOffset,
                            animationSpec = androidx.compose.animation.core.spring(
                                dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
                                stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
                            ),
                            label = "navigation-indicator-position"
                        )
                        Surface(
                            modifier = Modifier.fillMaxWidth().height(68.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            shadowElevation = 2.dp
                        ) {
                            Box(Modifier.fillMaxSize().padding(5.dp)) {
                                Surface(
                                    modifier = Modifier.offset(x = indicatorOffset).width(indicatorWidth).height(56.dp)
                                        .align(androidx.compose.ui.Alignment.CenterStart),
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {}
                                Row(Modifier.fillMaxSize(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                    destinations.forEachIndexed { index, destination ->
                                        val active = index == selectedIndex
                                        Box(
                                            modifier = Modifier.weight(1f).fillMaxSize()
                                                .clip(CircleShape)
                                                .clickable {
                                                    if (index != selectedIndex) haptics.performHapticFeedback(
                                                        androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove
                                                    )
                                                    when (index) {
                                                        0 -> section = "Inicio"
                                                        1 -> section = "Facturas"
                                                        2 -> section = "Configuración"
                                                        else -> section = "Acerca de"
                                                    }
                                                },
                                            contentAlignment = androidx.compose.ui.Alignment.Center
                                        ) {
                                            Row(
                                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                Icon(
                                                    destination.second,
                                                    contentDescription = destination.first,
                                                    tint = if (active) MaterialTheme.colorScheme.onPrimaryContainer
                                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(23.dp)
                                                )
                                                androidx.compose.animation.AnimatedVisibility(
                                                    visible = active,
                                                    enter = fadeIn(androidx.compose.animation.core.tween(140)) +
                                                        androidx.compose.animation.expandHorizontally(
                                                            animationSpec = androidx.compose.animation.core.spring(
                                                                dampingRatio = androidx.compose.animation.core.Spring.DampingRatioNoBouncy
                                                            )
                                                        ),
                                                    exit = fadeOut(androidx.compose.animation.core.tween(90)) +
                                                        androidx.compose.animation.shrinkHorizontally()
                                                ) {
                                                    Row {
                                                        Spacer(Modifier.width(6.dp))
                                                        Text(
                                                            destination.first,
                                                            style = MaterialTheme.typography.labelLarge,
                                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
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
        },
        floatingActionButton = {
            if (section == "Facturas" || section == "Ofertas" || section == "Detalle C3") {
                FloatingActionButton(onClick = {
                    if (section == "Facturas") { newInvoiceChoice = "factura"; showNewInvoiceChoice = true }
                    else {
                        editorOffer = section == "Ofertas"
                        editorDetails = null
                        editorC3 = if (section == "Detalle C3") selectedC3 else null
                        showEditor = true
                    }
                }) { Icon(Icons.Default.Add, contentDescription = L("Nuevo documento", "New document")) }
            }
        }
    ) { padding ->
        AnimatedContent(
            targetState = section,
            transitionSpec = {
                (slideInHorizontally(animationSpec = androidx.compose.animation.core.tween(180)) { it / 12 } + fadeIn(androidx.compose.animation.core.tween(180))) togetherWith
                    (slideOutHorizontally(animationSpec = androidx.compose.animation.core.tween(140)) { -it / 16 } + fadeOut(androidx.compose.animation.core.tween(140)))
            },
            label = "screen-navigation",
            modifier = Modifier.clipToBounds()
        ) { targetSection ->
        when (targetSection) {
            "Inicio" -> DashboardScreen(Modifier.padding(padding), onImportC3 = { c3Picker.launch(arrayOf("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "application/octet-stream")) }, onBackup = { backupSavePicker.launch("Facturas-Rapidas-Respaldo.frbk") }, onRestore = { backupOpenPicker.launch(arrayOf("application/octet-stream", "application/x-sqlite3", "*/*")) }) { section = it }
            "Facturas" -> DocumentList(
                Modifier.padding(padding), invoices.map { DocumentRow(it.id, it.number, it.total, it.clientId, it.issueDate) },
                clients, false, dateFormat, onOpen = { openDetails(it, false) },
                onEdit = { editDocument(it, false) }, onDuplicate = { duplicateDocument(it, false) },
                onDelete = { pendingDelete = it }
            )
            "Ofertas" -> DocumentList(
                Modifier.padding(padding), offers.map { DocumentRow(it.id, it.number, it.total, it.clientId, it.issueDate) },
                clients, true, dateFormat, onOpen = { openDetails(it, true) },
                onEdit = { editDocument(it, true) }, onDuplicate = { duplicateDocument(it, true) },
                onDelete = { pendingDelete = it }
            )
            "C3" -> C3ListScreen(
                Modifier.padding(padding), c3Batches, clients, dateFormat,
                onCreate = { clientId, date, name ->
                    val created = withContext(Dispatchers.IO) { repository.createC3(clientId, date, name) }
                    selectedC3 = created
                    section = "Detalle C3"
                },
                onOpen = { selectedC3 = it; section = "Detalle C3" },
                onEdit = { editingC3Batch = it },
                onRename = { batch, name -> scope.launch {
                    runCatching { repository.renameC3(batch.id, name) }
                        .onSuccess { selectedC3 = batch.copy(name = name.trim()) }
                        .onFailure { error = it.message ?: if (language == "en") "Could not rename the C3 group." else "No se pudo renombrar el C3." }
                } },
                onDelete = { batch -> scope.launch {
                    runCatching { repository.deleteC3(batch.id) }
                        .onSuccess { notice = if (language == "en") "C3 group deleted." else "Grupo C3 eliminado." }
                        .onFailure { error = it.message ?: if (language == "en") "Could not delete the C3 group." else "No se pudo eliminar el C3." }
                } }
            )
            "Detalle C3" -> selectedC3?.let { batch ->
                val batchInvoices = invoices.filter { it.c3Id == batch.id }
                val batchOffers = offers.filter { it.c3Id == batch.id }
                C3DetailScreen(
                    Modifier.padding(padding), batch, clients.firstOrNull { it.id == batch.clientId }?.name.orEmpty(), dateFormat,
                    batchInvoices, batchOffers,
                    onOpenInvoice = { openDetails(it, false) },
                    onOpenOffer = { openDetails(it, true) },
                    onNewInvoice = { editorOffer = false; editorDetails = null; editorC3 = batch; showEditor = true },
                    onNewOffer = { editorOffer = true; editorDetails = null; editorC3 = batch; showEditor = true },
                    onEditC3 = { editingC3Batch = batch },
                    onDeleteC3 = { scope.launch {
                        runCatching { repository.deleteC3(batch.id) }
                            .onSuccess { selectedC3 = null; section = "C3"; notice = if (language == "en") "C3 group deleted." else "Grupo C3 eliminado." }
                            .onFailure { error = it.message ?: if (language == "en") "Could not delete the C3 group." else "No se pudo eliminar el C3." }
                    } },
                    onEditInvoice = { editDocument(it, false) },
                    onDuplicateInvoice = { duplicateDocument(it, false) },
                    onDeleteInvoice = { pendingDelete = it to false },
                    onEditOffer = { editDocument(it, true) },
                    onDuplicateOffer = { duplicateDocument(it, true) },
                    onDeleteOffer = { pendingDelete = it to true },
                    onPrint = {
                        scope.launch {
                            runCatching {
                                val documents = batchInvoices.map { repository.getDetails(it.id, false) }
                                val client = clients.firstOrNull { it.id == batch.clientId }
                                withContext(Dispatchers.IO) { PdfExporter.createC3(context, batch.number, documents, companyProfile, client, documentFontColor, dateFormat) }
                            }.onSuccess { PdfExporter.print(context, it) }
                                .onFailure { error = it.message ?: if (language == "en") "Could not generate the C3 PDF." else "No se pudo generar el PDF del C3." }
                        }
                    }
                )
            }
            "Clientes" -> ClientCatalogScreen(Modifier.padding(padding), clients,
                onSave = { item -> scope.launch { runCatching { db.clientDao().upsert(item) }.onFailure { error = it.message ?: if (language == "en") "Could not save the customer." else "No se pudo guardar el cliente" } } },
                onDelete = { item -> scope.launch { runCatching {
                    require(db.clientDao().invoiceReferences(item.id) + db.clientDao().offerReferences(item.id) == 0) { if (language == "en") "Cannot delete: this customer is linked to invoices or offers." else "No se puede eliminar: el cliente está vinculado a facturas u ofertas." }
                    db.clientDao().deleteById(item.id)
                }.onFailure { error = it.message ?: if (language == "en") "Could not delete the customer." else "No se pudo eliminar el cliente" } } })
            "Productos" -> ProductCatalogScreen(Modifier.padding(padding), products,
                onSave = { item -> scope.launch { runCatching { db.productDao().upsert(item) }.onFailure { error = it.message ?: if (language == "en") "Could not save the product." else "No se pudo guardar el producto" } } },
                onDelete = { item -> scope.launch { runCatching {
                    require(db.productDao().documentReferences(item.id) == 0) { if (language == "en") "Cannot delete: this product is used in existing documents." else "No se puede eliminar: el producto aparece en documentos existentes." }
                    db.productDao().deleteById(item.id)
                }.onFailure { error = it.message ?: if (language == "en") "Could not delete the product." else "No se pudo eliminar el producto" } } })
            "Empresa" -> CompanyProfileScreen(Modifier.padding(padding), companyProfile ?: com.empa.facturasrapidas.data.local.CompanyProfileEntity(),
                onSave = { profile -> scope.launch { runCatching { db.companyProfileDao().save(profile) }.onFailure { error = it.message ?: if (language == "en") "Could not save the company profile." else "No se pudo guardar el perfil" } } })
             "Acerca de" -> AboutScreen(Modifier.padding(padding))
            "Configuración" -> BillingSettingsScreen(
                Modifier.padding(padding),
                roundToTwoDecimals = roundToTwoDecimals,
                onChange = { enabled ->
                    roundToTwoDecimals = enabled
                    billingPreferences.edit().putBoolean("round_prices_to_two_decimals", enabled).apply()
                },
                themeMode = themeMode,
                onThemeModeChange = onThemeModeChange,
                documentFontColor = documentFontColor,
                onDocumentFontColorChange = { value ->
                    documentFontColor = value
                    billingPreferences.edit().putString("document_font_color", value).apply()
                },
                dateFormat = dateFormat,
                onDateFormatChange = { value ->
                    dateFormat = value
                    billingPreferences.edit().putString("date_format", value).apply()
                },
                language = language,
                onLanguageChange = onLanguageChange
            )
        }
        }
    }

    if (showNewInvoiceChoice) AlertDialog(
        onDismissRequest = { showNewInvoiceChoice = false },
        title = { Text(L("¿Qué documento deseas crear?", "Which document would you like to create?")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingChoiceCard(
                    L("Factura simple", "Standard invoice"),
                    L("Crear una factura independiente.", "Create a standalone invoice."),
                    newInvoiceChoice == "factura"
                ) { newInvoiceChoice = "factura" }
                SettingChoiceCard(
                    L("Comprobante C3", "C3 batch"),
                    L("Agrupar varias facturas por cliente y fecha.", "Group multiple invoices by customer and date."),
                    newInvoiceChoice == "c3"
                ) { newInvoiceChoice = "c3" }
            }
        },
        confirmButton = {
            Button(onClick = {
                showNewInvoiceChoice = false
                if (newInvoiceChoice == "factura") {
                    editorOffer = false
                    editorDetails = null
                    editorC3 = null
                    showEditor = true
                } else {
                    section = "C3"
                }
            }) { Text(L("Continuar", "Continue")) }
        },
        dismissButton = { TextButton(onClick = { showNewInvoiceChoice = false }) { Text(L("Cancelar", "Cancel")) } }
    )

    editingC3Batch?.let { batch ->
        var name by remember(batch) { mutableStateOf(batch.name) }
        var clientId by remember(batch) { mutableStateOf(batch.clientId) }
        var issueDate by remember(batch, dateFormat) { mutableStateOf(formatDocumentDate(batch.issueDate, dateFormat)) }
        var clientMenu by remember { mutableStateOf(false) }
        var validation by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { editingC3Batch = null },
            title = { Text(L("Editar comprobante C3", "Edit C3 batch")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text(L("Nombre del grupo", "Group name")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Box {
                        OutlinedButton(onClick = { clientMenu = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(clients.firstOrNull { it.id == clientId }?.name ?: L("Seleccionar cliente", "Select customer"))
                        }
                        DropdownMenu(expanded = clientMenu, onDismissRequest = { clientMenu = false }) {
                            clients.forEach { client ->
                                DropdownMenuItem(text = { Text(client.name) }, onClick = { clientId = client.id; clientMenu = false })
                            }
                        }
                    }
                    DateInputField(issueDate, dateFormat, L("Fecha operativa", "Issue date")) { issueDate = it; validation = null }
                    validation?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (clientId.isBlank()) validation = if (language == "en") "Select a customer." else "Selecciona un cliente."
                    else if (parseDocumentDate(issueDate, dateFormat) == null) validation = if (language == "en") "Enter a valid date using the $dateFormat format." else "Introduce una fecha válida con el formato $dateFormat."
                    else scope.launch {
                        runCatching { repository.updateC3(batch.id, name, clientId, parseDocumentDate(issueDate, dateFormat) ?: issueDate) }
                            .onSuccess {
                                selectedC3 = batch.copy(name = name.trim(), clientId = clientId, issueDate = parseDocumentDate(issueDate, dateFormat) ?: issueDate)
                                editingC3Batch = null
                                notice = if (language == "en") "C3 details updated." else "Datos del C3 actualizados."
                            }
                            .onFailure { validation = it.message ?: if (language == "en") "Could not update the C3 group." else "No se pudo actualizar el C3." }
                    }
                }, enabled = name.isNotBlank()) { Text(L("Guardar cambios", "Save changes")) }
            },
            dismissButton = { TextButton(onClick = { editingC3Batch = null }) { Text(L("Cancelar", "Cancel")) } }
        )
    }

    if (showEditor) {
        DocumentEditor(
            isOffer = editorOffer,
            initial = editorDetails,
            initialC3 = editorC3,
            clients = clients,
            products = products,
            roundToTwoDecimals = roundToTwoDecimals,
            dateFormat = dateFormat,
            onDismiss = { showEditor = false },
            onSave = { draft ->
                if (draft.clientId.isNullOrBlank()) { error = if (language == "en") "Select a customer before saving the invoice or offer." else "Debes seleccionar un cliente antes de guardar la factura o la oferta." } else scope.launch {
                    runCatching { repository.saveDocument(editorOffer, editorDetails?.id, draft, roundToTwoDecimals) }
                        .onSuccess {
                            showEditor = false
                            editorDetails = null
                            openDetails(it, editorOffer)
                        }
                        .onFailure { error = it.message ?: if (language == "en") "Could not save the document." else "No se pudo guardar el documento" }
                }
            }
        )
    }

    details?.let { document ->
        DocumentDetailDialog(
            details = document,
            clients = clients,
            dateFormat = dateFormat,
            onDismiss = { details = null },
            onEdit = {
                editorOffer = document.type == "OFERTA"
                editorDetails = document
                val c3Id = document.invoice?.c3Id ?: document.offer?.c3Id
                editorC3 = c3Id?.let { id -> c3Batches.firstOrNull { it.id == id } }
                details = null
                showEditor = true
            },
            onDelete = { pendingDelete = document.id to (document.type == "OFERTA") },
            onDuplicate = { duplicateDocument(document.id, document.type == "OFERTA") },
            onConvert = {
                scope.launch {
                    runCatching { repository.nextInvoiceNumberPreview() }
                        .onSuccess { suggested ->
                            conversionNumber = suggested
                            conversionDate = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())
                            convertingOffer = document
                        }
                        .onFailure { error = it.message ?: if (language == "en") "Could not suggest the invoice number." else "No se pudo proponer el número de factura." }
                }
            },
            onPdfAction = { action ->
                scope.launch {
                    runCatching {
                        val clientId = document.invoice?.clientId ?: document.offer?.clientId
                        val client = clients.firstOrNull { it.id == clientId }
                        val file = withContext(Dispatchers.IO) {
                            PdfExporter.create(context, document, companyProfile, client, documentFontColor, dateFormat)
                        }
                        when (action) {
                            "preview" -> PdfExporter.preview(context, file)
                            "share" -> PdfExporter.share(context, file)
                            "print" -> PdfExporter.print(context, file)
                        }
                    }.onFailure { error = it.message ?: if (language == "en") "Could not generate the PDF." else "No se pudo generar el PDF" }
                }
            }
        )
    }

    convertingOffer?.let { offerDetails ->
        var displayedDate by remember(offerDetails.id, dateFormat) {
            mutableStateOf(formatDocumentDate(conversionDate, dateFormat))
        }
        var suggestedNumber by remember(offerDetails.id) { mutableStateOf(conversionNumber) }
        AlertDialog(
            onDismissRequest = { convertingOffer = null },
            title = { Text(L("Convertir a factura", "Convert to invoice")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(L("La oferta original se conservará. Revisa los datos de la nueva factura.", "The original offer will be kept. Review the new invoice details."))
                    OutlinedTextField(conversionNumber, { conversionNumber = it }, label = { Text(L("Número de factura", "Invoice number")) }, supportingText = { Text(L("Número recomendado; puedes modificarlo.", "Suggested number; you can change it.")) }, singleLine = true)
                    DateInputField(displayedDate, dateFormat, L("Fecha de emisión", "Issue date")) {
                        displayedDate = it
                        val rawDate = parseDocumentDate(it, dateFormat)
                        if (rawDate != null) scope.launch {
                            runCatching { repository.nextInvoiceNumberPreview(rawDate) }
                                .onSuccess { next ->
                                    if (conversionNumber == suggestedNumber) conversionNumber = next
                                    suggestedNumber = next
                                }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val rawDate = parseDocumentDate(displayedDate, dateFormat)
                    if (rawDate == null) error = if (language == "en") "The conversion date is invalid." else "La fecha de conversión no es válida."
                    else scope.launch {
                        runCatching { repository.convertOffer(offerDetails.id, conversionNumber, rawDate) }
                            .onSuccess { invoiceId ->
                                convertingOffer = null
                                details = null
                                section = "Facturas"
                                openDetails(invoiceId, false)
                            }
                            .onFailure { error = it.message ?: if (language == "en") "Could not convert the offer." else "No se pudo convertir la oferta." }
                    }
                }) { Text(L("Convertir", "Convert")) }
            },
            dismissButton = { TextButton(onClick = { convertingOffer = null }) { Text(L("Cancelar", "Cancel")) } }
        )
    }

    pendingDelete?.let { (id, isOffer) ->
        AlertDialog(onDismissRequest = { pendingDelete = null }, title = { Text(L("Eliminar documento", "Delete document")) }, text = { Text(L("Esta acción eliminará definitivamente el documento y sus conceptos. ¿Continuar?", "This will permanently delete the document and its line items. Continue?")) }, confirmButton = { TextButton(onClick = { pendingDelete = null; scope.launch { runCatching { repository.deleteDocument(id, isOffer) }.onFailure { error = it.message ?: if (language == "en") "Could not delete the document." else "No se pudo eliminar el documento" } } }) { Text(L("Eliminar", "Delete")) } }, dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text(L("Cancelar", "Cancel")) } })
    }
    if (confirmExit) AlertDialog(onDismissRequest = { confirmExit = false }, title = { Text(L("Salir de Facturas Rápidas", "Exit Facturas Rápidas")) }, text = { Text(L("¿Deseas cerrar la aplicación?", "Do you want to close the app?")) }, confirmButton = { TextButton(onClick = { confirmExit = false; (context as? ComponentActivity)?.finish() }) { Text(L("Salir", "Exit")) } }, dismissButton = { TextButton(onClick = { confirmExit = false }) { Text(L("Seguir trabajando", "Keep working")) } })

    restoreUri?.let { selectedUri ->
        AlertDialog(
            onDismissRequest = { restoreUri = null },
            title = { Text(L("Restaurar respaldo", "Restore backup")) },
            text = { Text(L("Esta operación sustituirá los datos actuales por los del respaldo seleccionado. Antes de continuar, crea una copia del estado actual. ¿Deseas restaurarlo?", "This will replace the current data with the selected backup. Before continuing, create a backup of the current data. Do you want to restore it?")) },
            confirmButton = {
                TextButton(onClick = {
                    restoreUri = null
                    scope.launch {
                        runCatching { withContext(Dispatchers.IO) { DatabaseBackup.restore(context, db, selectedUri) } }
                            .onSuccess {
                                notice = if (language == "en") "Backup restored successfully. The app will refresh its data." else "Respaldo restaurado correctamente. La aplicación actualizará sus datos."
                                (context as? ComponentActivity)?.recreate()
                            }
                            .onFailure {
                            error = it.message ?: if (language == "en") "Could not restore the backup." else "No se pudo restaurar el respaldo."
                            if (!db.isOpen) (context as? ComponentActivity)?.recreate()
                        }
                    }
                }) { Text(L("Restaurar", "Restore")) }
            },
            dismissButton = { TextButton(onClick = { restoreUri = null }) { Text(L("Cancelar", "Cancel")) } }
        )
    }

    notice?.let {
        AlertDialog(onDismissRequest = { notice = null }, title = { Text(L("Importación C3", "C3 import")) }, text = { Text(it) },
            confirmButton = { TextButton(onClick = { notice = null }) { Text(L("Aceptar", "OK")) } })
    }

    error?.let {
        AlertDialog(
            onDismissRequest = { error = null },
            title = { Text(L("No se pudo completar", "Could not complete")) },
            text = { Text(it) },
            confirmButton = { TextButton(onClick = { error = null }) { Text(L("Aceptar", "OK")) } }
        )
    }
    }
}

@Composable
private fun DashboardScreen(modifier: Modifier = Modifier, onImportC3: () -> Unit, onBackup: () -> Unit, onRestore: () -> Unit, onOpen: (String) -> Unit) {
    LazyColumn(
        modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(Modifier.padding(top = 8.dp, bottom = 2.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(L("Facturación, sin complicaciones", "Invoicing, made simple"), style = MaterialTheme.typography.headlineSmall)
                Text(L("Todo lo que necesitas para tu trabajo diario.", "Everything you need for your daily work."), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            DashboardModuleGroup(
                title = L("Documentos", "Documents"),
                modules = listOf(
                    Triple("Facturas", L("Crear y consultar facturas", "Create and view invoices"), Icons.Default.ReceiptLong),
                    Triple("Ofertas", L("Preparar ofertas convertibles", "Prepare convertible offers"), Icons.Default.Description),
                    Triple("C3", L("Agrupar facturas por cliente y fecha", "Group invoices by customer and date"), Icons.Default.Description)
                ),
                onOpen = onOpen
            )
        }
        item {
            DashboardModuleGroup(
                title = L("Gestión", "Management"),
                modules = listOf(
                    Triple("Clientes", L("Directorio de clientes", "Customer directory"), Icons.Default.People),
                    Triple("Productos", L("Catálogo y precios unitarios", "Catalog and unit prices"), Icons.Default.Inventory2),
                    Triple("Empresa", L("Datos para tus documentos PDF", "Details for your PDF documents"), Icons.Default.Business)
                ),
                onOpen = onOpen
            )
        }
        item {
            DashboardModuleGroup(
                title = L("Sistema", "System"),
                modules = listOf(
                    Triple("Configuración", L("Precisión y presentación de precios", "Price precision and display"), Icons.Default.Settings)
                ),
                onOpen = onOpen
            )
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(L("Herramientas", "Tools"), style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(onClick = onImportC3, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Description, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text(L("Importar facturas desde Excel C3", "Import invoices from C3 Excel"))
                    }
                    Text(
                        L("Cada hoja se procesa como una factura independiente, conservando bodega y recargo.", "Each worksheet is processed as a separate invoice, preserving warehouse and surcharge details."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onBackup, modifier = Modifier.weight(1f)) { Text(L("Crear respaldo", "Create backup")) }
                        OutlinedButton(onClick = onRestore, modifier = Modifier.weight(1f)) { Text(L("Restaurar", "Restore")) }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(144.dp)) }
    }
}

@Composable
private fun DashboardModuleGroup(
    title: String,
    modules: List<Triple<String, String, androidx.compose.ui.graphics.vector.ImageVector>>,
    onOpen: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(L(title, when (title) { "Documentos" -> "Documents"; "Gestión" -> "Management"; "Sistema" -> "System"; else -> title }), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            Column(Modifier.padding(horizontal = 14.dp)) {
                modules.forEachIndexed { index, module ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onOpen(module.first) }.padding(vertical = 11.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(13.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (index % 2 == 0) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Box(Modifier.size(44.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
                                Icon(
                                    module.third,
                                    contentDescription = null,
                                    tint = if (index % 2 == 0) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(L(module.first, when (module.first) { "Facturas" -> "Invoices"; "Ofertas" -> "Offers"; "Clientes" -> "Customers"; "Productos" -> "Products"; "Empresa" -> "Company"; "Configuración" -> "Settings"; else -> module.first }), style = MaterialTheme.typography.titleMedium)
                            Text(L(module.second, when (module.second) { "Crear y consultar facturas" -> "Create and view invoices"; "Preparar ofertas convertibles" -> "Prepare convertible offers"; "Agrupar facturas por cliente y fecha" -> "Group invoices by customer and date"; "Directorio de clientes" -> "Customer directory"; "Catálogo y precios unitarios" -> "Catalog and unit prices"; "Datos para tus documentos PDF" -> "Details for your PDF documents"; "Precisión y presentación de precios" -> "Price precision and display"; else -> module.second }), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    }
                    if (index != modules.lastIndex) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.padding(start = 57.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingChoiceCard(
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth()
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer
            else MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall,
                    color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface)
                Text(description, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (selected) Icon(Icons.Default.ChevronRight, contentDescription = L("Opción seleccionada", "Selected option"), tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun BillingSettingsScreen(
    modifier: Modifier,
    roundToTwoDecimals: Boolean,
    onChange: (Boolean) -> Unit,
    themeMode: String,
    onThemeModeChange: (String) -> Unit,
    documentFontColor: String,
    onDocumentFontColorChange: (String) -> Unit,
    dateFormat: String,
    onDateFormatChange: (String) -> Unit,
    language: String,
    onLanguageChange: (String) -> Unit
) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(if (language == "en") "Language" else "Idioma", style = MaterialTheme.typography.titleLarge)
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (language == "en") "Application language" else "Idioma de la aplicación", style = MaterialTheme.typography.titleMedium)
                SettingChoiceCard(if (language == "en") "Spanish" else "Español", if (language == "en") "Default language." else "Idioma predeterminado.", language == "es") { onLanguageChange("es") }
                SettingChoiceCard("English", if (language == "en") "Use English in the application." else "Utilizar inglés en la aplicación.", language == "en") { onLanguageChange("en") }
            }
        }
        Text(if (language == "en") "Appearance" else "Apariencia", style = MaterialTheme.typography.titleLarge)
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (language == "en") "App theme" else "Tema de la aplicación", style = MaterialTheme.typography.titleMedium)
                listOf(
                    Triple("claro", L("Claro", "Light"), L("Mantiene siempre la apariencia clara.", "Always use the light appearance.")),
                    Triple("oscuro", L("Oscuro", "Dark"), L("Mantiene siempre la apariencia oscura.", "Always use the dark appearance.")),
                    Triple("adaptivo", L("Adaptativo", "System default"), L("Sigue automáticamente el tema del teléfono.", "Automatically follow your phone theme."))
                ).forEach { (value, label, description) ->
                    SettingChoiceCard(label, description, themeMode == value) { onThemeModeChange(value) }
                }
                Text(L("En Android 12 o superior se utilizan colores dinámicos cuando están disponibles.", "On Android 12 and later, dynamic colors are used when available."),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Text(if (language == "en") "PDF documents" else "Documentos PDF", style = MaterialTheme.typography.titleLarge)
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (language == "en") "Font color" else "Color de fuente", style = MaterialTheme.typography.titleMedium)
                listOf("negro" to "Negro", "azul" to "Azul", "rojo" to "Rojo").forEach { (value, label) ->
                    SettingChoiceCard(L(label, when (value) { "negro" -> "Black"; "azul" -> "Blue"; else -> "Red" }), L("Color utilizado en los documentos PDF.", "Color used in PDF documents."), documentFontColor == value) {
                        onDocumentFontColorChange(value)
                    }
                }
            }
        }
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (language == "en") "Date format" else "Formato de fecha", style = MaterialTheme.typography.titleMedium)
                listOf(
                    "dd/MM/yyyy" to "DD/MM/AAAA",
                    "yyyy/MM/dd" to "AAAA/MM/DD",
                    "MM/dd/yyyy" to "MM/DD/AAAA",
                    "yyyy/dd/MM" to "AAAA/DD/MM"
                ).forEach { (value, label) ->
                    SettingChoiceCard(label, L("Ejemplo: ${formatDocumentDate("2026-12-17", value)}", "Example: ${formatDocumentDate("2026-12-17", value)}"), dateFormat == value) {
                        onDateFormatChange(value)
                    }
                }
            }
        }

        Text(if (language == "en") "Price precision" else "Precisión de precios", style = MaterialTheme.typography.titleLarge)
        Text(L("La preferencia se aplica al precio unitario de los productos. Los importes, recargos y totales siempre se expresan con dos decimales.", "This preference applies to product unit prices. Amounts, surcharges and totals are always shown with two decimal places."),
            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingChoiceCard(
                    L("Sin redondeo", "No rounding"),
                    L("Conserva todos los decimales configurados en el precio unitario.", "Keep all configured decimal places in unit prices."),
                    !roundToTwoDecimals
                ) { onChange(false) }
                SettingChoiceCard(
                    L("Redondear a dos decimales", "Round to two decimal places"),
                    L("Ejemplo: 125,678 → 125,68.", "Example: 125.678 → 125.68."),
                    roundToTwoDecimals
                ) { onChange(true) }
            }
        }
        PdfImageLayoutSettingsCard(language)
    }
}

@Composable
private fun PdfImageLayoutSettingsCard(language: String) {
    val context = LocalContext.current
    val preferences = remember(context) { context.getSharedPreferences("pdf_layout_preferences", android.content.Context.MODE_PRIVATE) }
    val defaults = remember { mapOf("signature_x" to 45, "signature_y" to 735, "signature_width" to 110, "signature_height" to 45, "stamp_x" to 170, "stamp_y" to 720, "stamp_width" to 75, "stamp_height" to 75) }
    val values = remember { androidx.compose.runtime.mutableStateMapOf<String, Int>().apply { defaults.forEach { (key, value) -> put(key, preferences.getInt(key, value)) } } }
    var selected by remember { mutableStateOf("signature") }
    var resizing by remember { mutableStateOf(false) }
    fun save(key: String, value: Int) {
        val safe = value.coerceIn(0, if (key.endsWith("_width")) 595 else if (key.endsWith("_height")) 842 else if (key.endsWith("_x")) 595 else 842)
        values[key] = safe
        preferences.edit().putInt(key, safe).apply()
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(if (language == "en") "Signature and stamp position and size" else "Ubicación y tamaño de firma y cuño", style = MaterialTheme.typography.titleLarge)
        Text(L("Arrastra cada elemento para moverlo. Usa el pequeño tirador de su esquina inferior derecha para cambiar el tamaño. Los campos numéricos permiten un ajuste preciso.", "Drag each element to move it. Use the small handle in its lower-right corner to resize it. Numeric fields allow precise adjustments."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(L("Factura / oferta de ejemplo", "Sample invoice / offer"), style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = selected == "signature", onClick = { selected = "signature" }, label = { Text(L("Firma", "Signature")) })
                    FilterChip(selected = selected == "stamp", onClick = { selected = "stamp" }, label = { Text(L("Cuño", "Stamp")) })
                }
                Canvas(Modifier.fillMaxWidth().height(330.dp).pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { point ->
                            val sx = size.width / 595f; val sy = size.height / 842f
                            fun hit(prefix: String): Boolean {
                                val x = (values["${prefix}_x"] ?: defaults.getValue("${prefix}_x")) * sx
                                val y = (values["${prefix}_y"] ?: defaults.getValue("${prefix}_y")) * sy
                                val w = (values["${prefix}_width"] ?: defaults.getValue("${prefix}_width")) * sx
                                val h = (values["${prefix}_height"] ?: defaults.getValue("${prefix}_height")) * sy
                                return point.x in x..(x + w) && point.y in y..(y + h)
                            }
                            selected = when { hit("stamp") -> "stamp"; hit("signature") -> "signature"; else -> selected }
                            val x = (values["${selected}_x"] ?: defaults.getValue("${selected}_x")) * sx
                            val y = (values["${selected}_y"] ?: defaults.getValue("${selected}_y")) * sy
                            val w = (values["${selected}_width"] ?: defaults.getValue("${selected}_width")) * sx
                            val h = (values["${selected}_height"] ?: defaults.getValue("${selected}_height")) * sy
                            resizing = point.x >= x + w - 24f && point.y >= y + h - 24f
                        },
                        onDrag = { change, drag ->
                            change.consume()
                            val sx = size.width / 595f; val sy = size.height / 842f
                            val xKey = "${selected}_x"; val yKey = "${selected}_y"
                            val wKey = "${selected}_width"; val hKey = "${selected}_height"
                            val x = values[xKey] ?: defaults.getValue(xKey); val y = values[yKey] ?: defaults.getValue(yKey)
                            val w = values[wKey] ?: defaults.getValue(wKey); val h = values[hKey] ?: defaults.getValue(hKey)
                            if (resizing) {
                                save(wKey, (w + (drag.x / sx).toInt()).coerceIn(20, (595 - x).coerceAtLeast(20)))
                                save(hKey, (h + (drag.y / sy).toInt()).coerceIn(20, (842 - y).coerceAtLeast(20)))
                            } else {
                                save(xKey, (x + (drag.x / sx).toInt()).coerceIn(0, (595 - w).coerceAtLeast(0)))
                                save(yKey, (y + (drag.y / sy).toInt()).coerceIn(0, (842 - h).coerceAtLeast(0)))
                            }
                        }
                    )
                }) {
                    val sx = size.width / 595f; val sy = size.height / 842f
                    drawRect(Color.White)
                    drawRect(Color(0xFFDDDDDD), androidx.compose.ui.geometry.Offset(0f, 0f), size, style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
                    drawRect(Color(0xFFE9E9E9), androidx.compose.ui.geometry.Offset(22f*sx, 22f*sy), androidx.compose.ui.geometry.Size(551f*sx, 78f*sy))
                    drawRect(Color(0xFF777777), androidx.compose.ui.geometry.Offset(30f*sx, 43f*sy), androidx.compose.ui.geometry.Size(190f*sx, 5f*sy))
                    drawRect(Color(0xFFAAAAAA), androidx.compose.ui.geometry.Offset(30f*sx, 62f*sy), androidx.compose.ui.geometry.Size(260f*sx, 4f*sy))
                    drawRect(Color(0xFFBBBBBB), androidx.compose.ui.geometry.Offset(30f*sx, 122f*sy), androidx.compose.ui.geometry.Size(280f*sx, 5f*sy))
                    drawRect(Color(0xFFDDDDDD), androidx.compose.ui.geometry.Offset(30f*sx, 155f*sy), androidx.compose.ui.geometry.Size(535f*sx, 3f*sy))
                    repeat(6) { i -> drawRect(Color(0xFFE5E5E5), androidx.compose.ui.geometry.Offset(30f*sx, (180f + i*35f)*sy), androidx.compose.ui.geometry.Size(535f*sx, 2f*sy)) }
                    drawRect(Color(0xFF888888), androidx.compose.ui.geometry.Offset(350f*sx, 410f*sy), androidx.compose.ui.geometry.Size(215f*sx, 5f*sy))
                    drawRect(Color(0xFFBBBBBB), androidx.compose.ui.geometry.Offset(30f*sx, 485f*sy), androidx.compose.ui.geometry.Size(360f*sx, 4f*sy))
                    listOf("signature" to Color(0xFF6750A4), "stamp" to Color(0xFFB58B38)).forEach { (prefix, color) ->
                        val x = (values["${prefix}_x"] ?: defaults.getValue("${prefix}_x")) * sx
                        val y = (values["${prefix}_y"] ?: defaults.getValue("${prefix}_y")) * sy
                        val w = (values["${prefix}_width"] ?: defaults.getValue("${prefix}_width")) * sx
                        val h = (values["${prefix}_height"] ?: defaults.getValue("${prefix}_height")) * sy
                        drawRect(color.copy(alpha = 0.18f), androidx.compose.ui.geometry.Offset(x, y), androidx.compose.ui.geometry.Size(w, h))
                        drawRect(if (selected == prefix) color else color.copy(alpha = 0.8f), androidx.compose.ui.geometry.Offset(x, y), androidx.compose.ui.geometry.Size(w, h), style = androidx.compose.ui.graphics.drawscope.Stroke(if (selected == prefix) 2.dp.toPx() else 1.dp.toPx()))
                        drawCircle(color, 5.dp.toPx(), androidx.compose.ui.geometry.Offset(x + w, y + h))
                    }
                }
                Text(L("Morado: firma · Dorado: cuño · Toca o arrastra para seleccionar.", "Purple: signature · Gold: stamp · Tap or drag to select."), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        listOf("signature" to "Firma", "stamp" to "Cuño").forEach { (prefix, title) ->
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    listOf("x" to "Horizontal", "y" to "Vertical", "width" to L("Ancho", "Width"), "height" to L("Alto", "Height")).chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { (field, label) ->
                                val key = "${prefix}_${field}"; val value = values[key] ?: defaults.getValue(key)
                                OutlinedTextField(value = value.toString(), onValueChange = { raw -> raw.filter { it.isDigit() }.take(4).toIntOrNull()?.let { save(key, it) } }, label = { Text(label) }, modifier = Modifier.weight(1f), singleLine = true)
                            }
                        }
                    }
                }
            }
        }
        OutlinedButton(onClick = { values.clear(); values.putAll(defaults); val editor = preferences.edit(); defaults.forEach { (key, value) -> editor.putInt(key, value) }; editor.apply() }, modifier = Modifier.fillMaxWidth()) { Text(L("Restaurar posiciones predeterminadas", "Restore default positions")) }
    }
}
internal fun parseDocumentDate(value: String, pattern: String): String? {
    if (value.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
        val iso = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT).apply { isLenient = false }
        return runCatching { iso.parse(value)?.let { iso.format(it) } }.getOrNull()
    }
    return runCatching {
        val parser = SimpleDateFormat(pattern, Locale("es")).apply { isLenient = false }
        val parsed = parser.parse(value) ?: return null
        SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(parsed)
    }.getOrNull()
}

internal fun formatDocumentDate(raw: String, pattern: String): String {
    return runCatching {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).parse(raw) ?: return raw
        SimpleDateFormat(pattern, Locale("es")).format(parsed)
    }.getOrDefault(raw)
}

private fun currentMonthKey(): String = java.text.SimpleDateFormat("yyyy-MM", java.util.Locale.ROOT).format(Calendar.getInstance().time)

private fun monthKey(year: Int, month: Int): String {
    val calendar = Calendar.getInstance().apply { clear(); set(year, month - 1, 1) }
    return java.text.SimpleDateFormat("yyyy-MM", java.util.Locale.ROOT).format(calendar.time)
}

private fun shiftMonthKey(monthKey: String, amount: Int): String {
    val calendar = Calendar.getInstance()
    val parsed = runCatching { java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT).parse("$monthKey-01") }.getOrNull()
    if (parsed != null) calendar.time = parsed
    calendar.add(Calendar.MONTH, amount)
    return java.text.SimpleDateFormat("yyyy-MM", java.util.Locale.ROOT).format(calendar.time)
}

private fun monthLabel(monthKey: String, language: String): String {
    return runCatching {
        val parsed = SimpleDateFormat("yyyy-MM", Locale.ROOT).parse(monthKey) ?: return monthKey
        SimpleDateFormat("MMMM yyyy", Locale(if (language == "en") "en" else "es")).format(parsed).replaceFirstChar { it.uppercase() }
    }.getOrDefault(monthKey)
}

@Composable
private fun DocumentList(
    modifier: Modifier,
    documents: List<DocumentRow>,
    clients: List<ClientEntity>,
    isOffer: Boolean,
    dateFormat: String,
    onOpen: (String) -> Unit,
    onEdit: (String) -> Unit,
    onDuplicate: (String) -> Unit,
    onDelete: (Pair<String, Boolean>) -> Unit
) {
    val context = LocalContext.current
    val language = LocalAppLanguage.current
    var searchText by remember { mutableStateOf("") }
    var selectedClientId by remember { mutableStateOf<String?>(null) }
    var clientMenu by remember { mutableStateOf(false) }
    var selectedMonth by remember(documents) {
        mutableStateOf(documents.maxOfOrNull { it.date.take(7) } ?: currentMonthKey())
    }
    val filteredDocuments = remember(documents, clients, searchText, selectedClientId, selectedMonth) {
        val query = searchText.trim().lowercase()
        documents.filter { document ->
            val clientName = clients.firstOrNull { it.id == document.clientId }?.name.orEmpty()
            document.date.take(7) == selectedMonth &&
                (query.isBlank() || document.number.lowercase().contains(query) || clientName.lowercase().contains(query)) &&
                (selectedClientId == null || document.clientId == selectedClientId)
        }
    }
    val grouped = filteredDocuments.groupBy { it.date.take(7) }.toSortedMap(compareByDescending { it })
    Column(modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        OutlinedTextField(
            value = searchText,
            onValueChange = { searchText = it },
            label = { Text(if (isOffer) L("Buscar oferta o cliente", "Search offers or customers") else L("Buscar factura o cliente", "Search invoices or customers")) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                OutlinedButton(onClick = { clientMenu = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(clients.firstOrNull { it.id == selectedClientId }?.name ?: L("Todos los clientes", "All customers"), maxLines = 1)
                }
                DropdownMenu(expanded = clientMenu, onDismissRequest = { clientMenu = false }) {
                    DropdownMenuItem(text = { Text(L("Todos los clientes", "All customers")) }, onClick = { selectedClientId = null; clientMenu = false })
                    clients.forEach { client ->
                        DropdownMenuItem(text = { Text(client.name) }, onClick = { selectedClientId = client.id; clientMenu = false })
                    }
                }
            }
            val monthValue = Calendar.getInstance().apply {
                val parsed = runCatching { java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT).parse("$selectedMonth-01") }.getOrNull()
                if (parsed != null) time = parsed
            }
            OutlinedButton(onClick = {
                android.app.DatePickerDialog(
                    localizedContext(context, language),
                    { _, year, month, _ -> selectedMonth = monthKey(year, month + 1) },
                    monthValue.get(Calendar.YEAR), monthValue.get(Calendar.MONTH), 1
                ).show()
            }) { Text(L("Cambiar mes", "Change month")) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text(monthLabel(selectedMonth, language), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Row {
                TextButton(onClick = { selectedMonth = shiftMonthKey(selectedMonth, -1) }) { Text("‹") }
                TextButton(onClick = { selectedMonth = shiftMonthKey(selectedMonth, 1) }) { Text("›") }
            }
        }
        if (documents.isEmpty()) {
            Text(if (isOffer) L("Todavía no hay ofertas. Pulsa + para crear la primera.", "No offers yet. Tap + to create the first one.") else L("Todavía no hay facturas. Pulsa + para crear la primera.", "No invoices yet. Tap + to create the first one."), style = MaterialTheme.typography.bodyMedium)
        } else if (filteredDocuments.isEmpty()) {
            Text(L("No hay documentos que coincidan con esos filtros.", "No documents match these filters."), style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = { searchText = ""; selectedClientId = null; selectedMonth = documents.maxOfOrNull { it.date.take(7) } ?: currentMonthKey() }) { Text(L("Limpiar filtros", "Clear filters")) }
        } else {
            Text(L("${filteredDocuments.size} resultado(s)", "${filteredDocuments.size} result(s)"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                grouped.forEach { (monthKey, monthDocuments) ->
                    item(key = "month-$monthKey") {
                        Text(monthLabel(monthKey, language), style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp, bottom = 2.dp))
                    }
                    items(monthDocuments, key = { it.id }) { document ->
                        Card(Modifier.fillMaxWidth().clickable { onOpen(document.id) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                            Column(Modifier.padding(horizontal = 14.dp, vertical = 11.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                    Text(document.number, style = MaterialTheme.typography.titleMedium)
                                }
                                Text(clients.firstOrNull { it.id == document.clientId }?.name ?: L("Sin cliente asignado", "No customer assigned"))
                                Text(L("Fecha: ${formatDocumentDate(document.date, dateFormat)}", "Date: ${formatDocumentDate(document.date, dateFormat)}"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(L("Total: ${document.total}", "Total: ${document.total}"), style = MaterialTheme.typography.titleSmall)
                                Row {
                                    TextButton(onClick = { onOpen(document.id) }) { Text(L("Detalles", "Details")) }
                                    TextButton(onClick = { onEdit(document.id) }) { Text(L("Editar", "Edit")) }
                                    TextButton(onClick = { onDuplicate(document.id) }) { Text(L("Duplicar", "Duplicate")) }
                                    TextButton(onClick = { onDelete(document.id to isOffer) }) { Text(L("Eliminar", "Delete")) }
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
private fun SimpleCatalogScreen(modifier: Modifier, title: String, values: List<String>) {
    Column(modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        values.forEach { Text(it) }
        Text(L("La gestión completa de este catálogo se incorporará en el bloque correspondiente.", "Full management of this catalog will be added in the corresponding section."), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun localizedContext(context: android.content.Context, language: String): android.content.Context {
    val configuration = android.content.res.Configuration(context.resources.configuration)
    configuration.setLocale(Locale(if (language == "en") "en" else "es"))
    return context.createConfigurationContext(configuration)
}

@Composable
private fun DateInputField(value: String, dateFormat: String, label: String, onValueChange: (String) -> Unit) {
    val context = LocalContext.current
    val language = LocalAppLanguage.current
    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(value, onValueChange, label = { Text("$label ($dateFormat)") }, modifier = Modifier.weight(1f), singleLine = true)
        IconButton(onClick = {
            val raw = parseDocumentDate(value, dateFormat)
            val initial = raw?.let { SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).parse(it) } ?: Date()
            val cal = Calendar.getInstance().apply { time = initial }
            android.app.DatePickerDialog(localizedContext(context, language), { _, year, month, day ->
                val chosen = Calendar.getInstance().apply { set(year, month, day) }.time
                onValueChange(SimpleDateFormat(dateFormat, Locale("es")).format(chosen))
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
        }) { Icon(Icons.Default.Event, contentDescription = L("Elegir fecha", "Choose date")) }
    }
}

@Composable
private fun DocumentEditor(
    isOffer: Boolean,
    initial: DocumentDetails?,
    initialC3: C3BatchEntity? = null,
    clients: List<ClientEntity>,
    products: List<ProductEntity>,
    roundToTwoDecimals: Boolean,
    dateFormat: String,
    onDismiss: () -> Unit,
    onSave: (DocumentDraft) -> Unit
) {
    val initialHeader = initial?.invoice
    val initialOffer = initial?.offer
    val lines = remember(initial) {
        mutableStateListOf<LineForm>().apply {
            initial?.lines?.forEach { add(LineForm(id = it.id, productId = it.productId, description = it.description, quantity = it.quantity, unitPrice = it.unitPrice, productCode = it.productCode, unit = it.unit, warehouse = it.warehouse, surchargePercent = it.surchargePercent)) }
            if (isEmpty()) add(LineForm())
        }
    }
    var invoiceNumber by remember(initial) { mutableStateOf(initialHeader?.number ?: "") }
    var offerNumber by remember(initial) { mutableStateOf(initialOffer?.number ?: "") }
    var clientId by remember(initial, initialC3) { mutableStateOf(initialC3?.clientId ?: initialHeader?.clientId ?: initialOffer?.clientId) }
    var issueDate by remember(initial, initialC3, dateFormat) { mutableStateOf(formatDocumentDate(initialC3?.issueDate ?: initialHeader?.issueDate ?: initialOffer?.issueDate ?: SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date()), dateFormat)) }
    var dueDate by remember(initial, dateFormat) { mutableStateOf(initialHeader?.dueDate?.takeIf { it.isNotBlank() }?.let { formatDocumentDate(it, dateFormat) } ?: "") }
    var validUntil by remember(initial, dateFormat) { mutableStateOf(initialOffer?.validUntil?.takeIf { it.isNotBlank() }?.let { formatDocumentDate(it, dateFormat) } ?: "") }
    var notes by remember(initial) { mutableStateOf(initialHeader?.notes ?: initialOffer?.notes ?: "") }
    var paymentTerms by remember(initial) { mutableStateOf(initialHeader?.paymentTerms ?: initialOffer?.paymentTerms ?: "") }
    var paymentMethod by remember(initial) { mutableStateOf(initialHeader?.paymentMethod ?: initialOffer?.paymentMethod ?: "") }
    var operation by remember(initial) { mutableStateOf(initialHeader?.operation ?: initialOffer?.operation ?: "MAYORISTA") }
    var contract by remember(initial) { mutableStateOf(initialHeader?.contract ?: initialOffer?.contract ?: "") }
    var c3Reference by remember(initial) { mutableStateOf(initialHeader?.c3Reference ?: "") }
    var clientMenu by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), shape = RoundedCornerShape(0.dp), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().navigationBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (initial == null) if (isOffer) L("Nueva oferta", "New offer") else L("Nueva factura", "New invoice") else L("Editar ${if (isOffer) "oferta" else "factura"}", "Edit ${if (isOffer) "offer" else "invoice"}"), style = MaterialTheme.typography.titleLarge)
                        Text(L("Edición de documento", "Document editor"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.ArrowBack, contentDescription = L("Cerrar editor", "Close editor")) }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = if (isOffer) offerNumber else invoiceNumber,
                    onValueChange = { if (isOffer) offerNumber = it else invoiceNumber = it },
                    label = { Text(if (isOffer) L("Número de oferta", "Offer number") else L("Número de factura (vacío = automático)", "Invoice number (blank = automatic)")) },
                    modifier = Modifier.fillMaxWidth(), singleLine = true
                )
                if (initialC3 == null) {
                    Box {
                        OutlinedButton(onClick = { clientMenu = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(clients.firstOrNull { it.id == clientId }?.name ?: L("Seleccionar cliente (obligatorio)", "Select customer (required)"))
                        }
                        DropdownMenu(expanded = clientMenu, onDismissRequest = { clientMenu = false }) {
                            clients.forEach { client -> DropdownMenuItem(text = { Text(client.name) }, onClick = { clientId = client.id; clientMenu = false }) }
                        }
                    }
                    DateInputField(issueDate, dateFormat, L("Fecha de emisión", "Issue date")) { issueDate = it }
                } else {
                    Text(L("C3: ", "C3: ") + initialC3.number + " · " + clients.firstOrNull { it.id == initialC3.clientId }?.name.orEmpty() + " · " + formatDocumentDate(initialC3.issueDate, dateFormat))
                }
                if (isOffer) {
                    DateInputField(validUntil, dateFormat, L("Válida hasta", "Valid until")) { validUntil = it }
                } else {
                    DateInputField(dueDate, dateFormat, L("Fecha de vencimiento", "Due date")) { dueDate = it }
                }
                Text(L("Conceptos", "Line items"), style = MaterialTheme.typography.titleMedium)
                lines.forEachIndexed { index, line ->
                    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(L("Concepto ${index + 1}", "Item ${index + 1}"), style = MaterialTheme.typography.labelLarge)
                            var productMenu by remember(line.id) { mutableStateOf(false) }
                            if (products.isNotEmpty()) {
                                Box {
                                    TextButton(onClick = { productMenu = true }) { Text(L("Elegir del catálogo", "Choose from catalog")) }
                                    DropdownMenu(expanded = productMenu, onDismissRequest = { productMenu = false }) {
                                        products.forEach { product ->
                                            DropdownMenuItem(text = { Text("${product.code} · ${product.name}") }, onClick = {
                                                lines[index] = line.copy(productId = product.id, description = product.name, unitPrice = product.unitPrice, productCode = product.code, unit = product.unit)
                                                productMenu = false
                                            })
                                        }
                                    }
                                }
                            }
                            OutlinedTextField(line.productCode, { lines[index] = line.copy(productCode = it) }, label = { Text(L("Código", "Code")) }, modifier = Modifier.fillMaxWidth(), singleLine = true, textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = PlexMonoFontFamily))
                            OutlinedTextField(line.description, { lines[index] = line.copy(description = it) }, label = { Text(L("Descripción", "Description")) }, modifier = Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(line.quantity, { lines[index] = line.copy(quantity = it) }, label = { Text(L("Cantidad", "Quantity")) }, modifier = Modifier.weight(1f), singleLine = true, textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = PlexMonoFontFamily))
                                OutlinedTextField(line.unitPrice, { lines[index] = line.copy(unitPrice = it) }, label = { Text(L("Precio unitario", "Unit price")) }, modifier = Modifier.weight(1f), singleLine = true, textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = PlexMonoFontFamily))
                            }
                            OutlinedTextField(line.unit, { lines[index] = line.copy(unit = it) }, label = { Text(L("Unidad de medida", "Unit of measure")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                                            OutlinedTextField(line.surchargePercent, { lines[index] = line.copy(surchargePercent = it) }, label = { Text(L("Recargo de este producto (%) — 0 = sin recargo", "Item surcharge (%) — 0 = no surcharge")) }, supportingText = { Text(L("Se aplica únicamente a este concepto.", "Applies only to this line item.")) }, modifier = Modifier.fillMaxWidth(), singleLine = true, textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = PlexMonoFontFamily))
                            val lineBase = lineTotal(line.quantity, line.unitPrice, roundToTwoDecimals).toBigDecimalOrNull() ?: BigDecimal.ZERO
                            val linePercent = line.surchargePercent.trim().replace(',', '.').toBigDecimalOrNull()?.takeIf { it >= BigDecimal.ZERO }
                            val lineSurcharge = linePercent?.let { BillingRules.surchargeAmount(lineBase, it) } ?: BigDecimal.ZERO.setScale(2)
                            Text(buildAnnotatedString {
                                append(L("Importe base: ", "Base amount: "))
                                withStyle(SpanStyle(fontFamily = PlexMonoFontFamily)) { append(formatMoney(lineBase)) }
                                append(L(" · Recargo: ", " · Surcharge: "))
                                withStyle(SpanStyle(fontFamily = PlexMonoFontFamily)) { append(formatMoney(lineSurcharge)) }
                                append(L(" · Total línea: ", " · Line total: "))
                                withStyle(SpanStyle(fontFamily = PlexMonoFontFamily)) { append(formatMoney(lineBase.add(lineSurcharge))) }
                            })
                            if (lines.size > 1) TextButton(onClick = { lines.removeAt(index) }) { Text(L("Eliminar concepto", "Remove item")) }
                        }
                    }
                }
                OutlinedButton(onClick = { lines.add(LineForm()) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text(L("Agregar concepto", "Add item"))
                }
                val baseTotalRaw = lines.map { lineTotal(it.quantity, it.unitPrice, roundToTwoDecimals).toBigDecimalOrNull() ?: BigDecimal.ZERO }.fold(BigDecimal.ZERO, BigDecimal::add)
                val baseTotal = baseTotalRaw.setScale(2, RoundingMode.HALF_UP)
                val surchargeRaw = lines.fold(BigDecimal.ZERO) { sum, item ->
                    val base = lineTotal(item.quantity, item.unitPrice, roundToTwoDecimals).toBigDecimalOrNull() ?: BigDecimal.ZERO
                    val percent = item.surchargePercent.trim().replace(',', '.').toBigDecimalOrNull()?.takeIf { it >= BigDecimal.ZERO } ?: BigDecimal.ZERO
                    sum.add(BillingRules.surchargeAmount(base, percent))
                }
                val surchargeValue = surchargeRaw.setScale(2, RoundingMode.HALF_UP)
                MoneyValueText(L("Subtotal", "Subtotal"), formatMoney(baseTotal))
                MoneyValueText(L("Recargos por conceptos", "Item surcharges"), formatMoney(surchargeValue))
                MoneyValueText(L("Total", "Total"), formatMoney(baseTotal.add(surchargeValue)), MaterialTheme.typography.titleMedium)
                OutlinedTextField(paymentMethod, { paymentMethod = it }, label = { Text(L("Forma de pago", "Payment method")) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(operation, { operation = it }, label = { Text(L("Operación (MAYORISTA / MINORISTA)", "Operation (WHOLESALE / RETAIL)")) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(contract, { contract = it }, label = { Text(L("Contrato", "Contract")) }, modifier = Modifier.fillMaxWidth())
                if (!isOffer) OutlinedTextField(c3Reference, { c3Reference = it }, label = { Text(L("Referencia C3", "C3 reference")) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(paymentTerms, { paymentTerms = it }, label = { Text(L("Condiciones de pago", "Payment terms")) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(notes, { notes = it }, label = { Text(if (isOffer) L("Comentario / Observaciones de la oferta", "Offer notes / comments") else L("Comentario / Observaciones de la factura", "Invoice notes / comments")) }, modifier = Modifier.fillMaxWidth(), minLines = 3)
            }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer).padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text(L("Cancelar", "Cancel")) }
                    Button(onClick = {
                        onSave(DocumentDraft(
                            clientId = clientId,
                            lines = lines.map { DraftLine(it.productId, it.description, it.quantity, it.unitPrice, it.productCode, it.unit, it.warehouse, it.surchargePercent.trim().ifBlank { "0" }) },
                            issueDate = parseDocumentDate(issueDate.trim(), dateFormat) ?: issueDate.trim(),
                            dueDate = dueDate.trim().takeIf { it.isNotBlank() }?.let { parseDocumentDate(it, dateFormat) ?: it }.orEmpty(),
                            validUntil = validUntil.trim().takeIf { it.isNotBlank() }?.let { parseDocumentDate(it, dateFormat) ?: it }.orEmpty(),
                            notes = notes.trim(), paymentTerms = paymentTerms.trim(), paymentMethod = paymentMethod.trim(),
                            operation = operation.trim(), contract = contract.trim(), c3Reference = c3Reference.trim(),
                            c3Id = initialC3?.id ?: initialHeader?.c3Id ?: initialOffer?.c3Id,
                            number = if (isOffer) offerNumber.trim() else invoiceNumber.trim()
                        ))
                    }, modifier = Modifier.weight(1f)) { Text(L("Guardar", "Save")) }
                }
            }
        }
    }
}

@Composable
private fun UpdateSection(language: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var latest by remember { mutableStateOf<UpdateManager.ReleaseInfo?>(null) }
    var status by remember(language) { mutableStateOf(if (language == "en") "Check whether a newer version is available." else "Consulta si existe una versión más reciente.") }
    var checking by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }
    var showReleaseNotes by remember { mutableStateOf(false) }
    val currentVersion = BuildConfig.VERSION_NAME

    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(L("Actualizaciones", "Updates"), style = MaterialTheme.typography.titleMedium)
        Text(L("Versión instalada: $currentVersion", "Installed version: $currentVersion"), style = MaterialTheme.typography.bodyMedium)
        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (downloading) LinearProgressIndicator(progress = progress, modifier = Modifier.fillMaxWidth())
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                modifier = Modifier.fillMaxWidth(),
                enabled = !checking && !downloading,
                onClick = {
                    scope.launch {
                        checking = true
                        status = if (language == "en") "Checking for available versions…" else "Comprobando versiones disponibles…"
                        runCatching { withContext(Dispatchers.IO) { UpdateManager.checkLatestRelease() } }
                            .onSuccess { release ->
                                latest = release
                                status = if (UpdateManager.isNewer(release.version, currentVersion))
                                    if (language == "en") "New version available: ${release.version}" else "Nueva versión disponible: ${release.version}"
                                else if (language == "en") "The application is up to date." else "La aplicación está actualizada."
                            }
                            .onFailure {
                                latest = null
                                status = if (language == "en") "Could not check for updates. Check your connection and try again." else "No se pudo comprobar la versión. Comprueba tu conexión e inténtalo de nuevo."
                            }
                        checking = false
                    }
                }
            ) { Text(if (checking) { if (language == "en") "Checking…" else "Comprobando…" } else L("Buscar actualizaciones", "Check for updates")) }

            val release = latest
            if (release != null && UpdateManager.isNewer(release.version, currentVersion)) {
                Button(
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !checking && !downloading,
                    onClick = {
                        scope.launch {
                            downloading = true
                            progress = 0f
                            status = if (language == "en") "Downloading and verifying Facturas Rápidas…" else "Descargando y verificando Facturas Rápidas…"
                            val updateDirectory = context.cacheDir.resolve("documentos").apply { mkdirs() }
                            val file = updateDirectory.resolve("Facturas-Rapidas-${release.version}.apk")
                            val result = runCatching {
                                withContext(Dispatchers.IO) {
                                    val downloaded = UpdateManager.downloadApk(
                                        release.apkUrl,
                                        file,
                                        release.sha256
                                    ) { received, total ->
                                        if (total > 0L) scope.launch {
                                            progress = (received.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                                        }
                                    }
                                    UpdateManager.validateDownloadedApk(context, downloaded, release.version)
                                    downloaded
                                }
                            }
                            downloading = false
                            result.onSuccess { verifiedApk ->
                                status = if (language == "en") "APK verified. Preparing installation…" else "APK verificado. Preparando instalación…"
                                val canInstall = android.os.Build.VERSION.SDK_INT < 26 ||
                                    context.packageManager.canRequestPackageInstalls()
                                if (!canInstall) {
                                    status = if (language == "en") "Allow installs from this source, then tap Download again." else "Permite instalar aplicaciones desde esta fuente y vuelve a pulsar Descargar."
                                    val settingsIntent = Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                                        data = android.net.Uri.parse("package:${context.packageName}")
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(settingsIntent)
                                } else {
                                    val uri = FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.fileprovider",
                                        verifiedApk
                                    )
                                    val installIntent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(uri, "application/vnd.android.package-archive")
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(installIntent)
                                }
                            }.onFailure {
                                status = if (language == "en") "Update blocked: ${it.message ?: "the file could not be verified"}" else "Actualización bloqueada: ${it.message ?: "no se pudo verificar el archivo"}"
                            }
                        }
                    }
                ) { Text(if (downloading) { if (language == "en") "Downloading…" else "Descargando…" } else L("Descargar actualización", "Download update")) }
            }
            if (release != null) {
                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !checking,
                    onClick = { showReleaseNotes = true }
                ) { Text(L("Notas de versión", "Release notes")) }
            }
        }
    }

    if (showReleaseNotes) {
        latest?.let { release ->
            ReleaseNotesDialog(release = release, onDismiss = { showReleaseNotes = false })
        }
    }
}

private sealed class ReleaseMarkdownBlock {
    data class Heading(val level: Int, val text: String) : ReleaseMarkdownBlock()
    data class Paragraph(val text: String) : ReleaseMarkdownBlock()
    data class ListItem(val ordered: Boolean, val number: Int, val text: String) : ReleaseMarkdownBlock()
    data class Quote(val text: String) : ReleaseMarkdownBlock()
    data class Code(val text: String) : ReleaseMarkdownBlock()
    object Divider : ReleaseMarkdownBlock()
}

private fun parseReleaseMarkdown(markdown: String): List<ReleaseMarkdownBlock> {
    val blocks = mutableListOf<ReleaseMarkdownBlock>()
    val paragraph = mutableListOf<String>()
    val lines = markdown.replace("\r\n", "\n").replace('\r', '\n').lines()
    val headingPattern = Regex("^(#{1,6})\\s+(.+?)\\s*#*\\s*$")
    val unorderedPattern = Regex("^\\s*[-*+]\\s+(.+)$")
    val orderedPattern = Regex("^\\s*(\\d+)[.)]\\s+(.+)$")
    val dividerPattern = Regex("^(?:-{3,}|_{3,}|\\*{3,})$")
    fun flushParagraph() {
        if (paragraph.isNotEmpty()) {
            blocks += ReleaseMarkdownBlock.Paragraph(paragraph.joinToString(" ").trim())
            paragraph.clear()
        }
    }

    var index = 0
    while (index < lines.size) {
        val line = lines[index].trim()
        when {
            line.startsWith("```") || line.startsWith("~~~") -> {
                flushParagraph()
                val fence = line.takeWhile { it == '`' || it == '~' }
                val code = mutableListOf<String>()
                index++
                while (index < lines.size && !lines[index].trimStart().startsWith(fence)) {
                    code += lines[index]
                    index++
                }
                if (index < lines.size) index++
                blocks += ReleaseMarkdownBlock.Code(code.joinToString("\n"))
            }
            line.isBlank() -> {
                flushParagraph()
                index++
            }
            headingPattern.matches(line) -> {
                flushParagraph()
                val match = headingPattern.matchEntire(line)!!
                blocks += ReleaseMarkdownBlock.Heading(match.groupValues[1].length, match.groupValues[2])
                index++
            }
            dividerPattern.matches(line) -> {
                flushParagraph()
                blocks += ReleaseMarkdownBlock.Divider
                index++
            }
            line.startsWith(">") -> {
                flushParagraph()
                val quote = mutableListOf<String>()
                while (index < lines.size && lines[index].trimStart().startsWith(">")) {
                    quote += lines[index].trim().removePrefix(">").trim()
                    index++
                }
                blocks += ReleaseMarkdownBlock.Quote(quote.joinToString(" "))
            }
            unorderedPattern.matches(line) -> {
                flushParagraph()
                blocks += ReleaseMarkdownBlock.ListItem(false, 0, unorderedPattern.matchEntire(line)!!.groupValues[1])
                index++
            }
            orderedPattern.matches(line) -> {
                flushParagraph()
                val match = orderedPattern.matchEntire(line)!!
                blocks += ReleaseMarkdownBlock.ListItem(true, match.groupValues[1].toIntOrNull() ?: 1, match.groupValues[2])
                index++
            }
            else -> {
                paragraph += line
                index++
            }
        }
    }
    flushParagraph()
    return blocks
}

private fun formatReleaseMarkdown(value: String): androidx.compose.ui.text.AnnotatedString =
    androidx.compose.ui.text.buildAnnotatedString {
        val token = Regex("""(\*\*(.+?)\*\*|__(.+?)__|~~(.+?)~~|`([^`]+)`|\*([^*]+)\*|_([^_]+)_|\[([^\]]+)\]\((https?://[^)\s]+)\)|(https?://\S+))""")
        var cursor = 0
        token.findAll(value).forEach { match ->
            append(value.substring(cursor, match.range.first))
            when {
                match.groupValues[2].isNotEmpty() || match.groupValues[3].isNotEmpty() -> {
                    pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold))
                    append(if (match.groupValues[2].isNotEmpty()) match.groupValues[2] else match.groupValues[3])
                    pop()
                }
                match.groupValues[4].isNotEmpty() -> {
                    pushStyle(androidx.compose.ui.text.SpanStyle(textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough))
                    append(match.groupValues[4])
                    pop()
                }
                match.groupValues[5].isNotEmpty() -> {
                    pushStyle(androidx.compose.ui.text.SpanStyle(
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        color = androidx.compose.ui.graphics.Color(0xFF16838C)
                    ))
                    append(match.groupValues[5])
                    pop()
                }
                match.groupValues[6].isNotEmpty() || match.groupValues[7].isNotEmpty() -> {
                    pushStyle(androidx.compose.ui.text.SpanStyle(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic))
                    append(if (match.groupValues[6].isNotEmpty()) match.groupValues[6] else match.groupValues[7])
                    pop()
                }
                match.groupValues[8].isNotEmpty() -> {
                    pushStyle(androidx.compose.ui.text.SpanStyle(
                        color = androidx.compose.ui.graphics.Color(0xFF16838C),
                        textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline
                    ))
                    append(match.groupValues[8])
                    pop()
                    append(" (")
                    append(match.groupValues[9])
                    append(")")
                }
                else -> {
                    pushStyle(androidx.compose.ui.text.SpanStyle(
                        color = androidx.compose.ui.graphics.Color(0xFF16838C),
                        textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline
                    ))
                    append(match.groupValues[10])
                    pop()
                }
            }
            cursor = match.range.last + 1
        }
        append(value.substring(cursor))
    }

@Composable
private fun ReleaseNotesDialog(release: UpdateManager.ReleaseInfo, onDismiss: () -> Unit) {
    val blocks = remember(release.notes) { parseReleaseMarkdown(release.notes) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(L("Notas de versión", "Release notes"))
                Text(
                    "Facturas Rápidas · v${release.version}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (blocks.isEmpty()) {
                    Text(L("Esta publicación no incluye notas de versión.", "This release has no release notes."))
                } else {
                    blocks.forEach { block ->
                        when (block) {
                            is ReleaseMarkdownBlock.Heading -> {
                                val style = when (block.level) {
                                    1 -> MaterialTheme.typography.headlineSmall
                                    2 -> MaterialTheme.typography.titleLarge
                                    3 -> MaterialTheme.typography.titleMedium
                                    else -> MaterialTheme.typography.titleSmall
                                }
                                Text(formatReleaseMarkdown(block.text), style = style, color = MaterialTheme.colorScheme.primary)
                            }
                            is ReleaseMarkdownBlock.Paragraph ->
                                Text(formatReleaseMarkdown(block.text), style = MaterialTheme.typography.bodyMedium)
                            is ReleaseMarkdownBlock.ListItem -> Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(9.dp),
                                verticalAlignment = androidx.compose.ui.Alignment.Top
                            ) {
                                Text(
                                    if (block.ordered) "${block.number}." else "•",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    formatReleaseMarkdown(block.text),
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            is ReleaseMarkdownBlock.Quote -> Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer
                            ) {
                                Text(
                                    formatReleaseMarkdown(block.text),
                                    modifier = Modifier.padding(12.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            is ReleaseMarkdownBlock.Code -> Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                Text(
                                    block.text,
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(12.dp),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                )
                            }
                            ReleaseMarkdownBlock.Divider ->
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(L("Cerrar", "Close")) } }
    )
}

@Composable
private fun AboutScreen(modifier: Modifier = Modifier) {
    var selectedLicense by remember { mutableStateOf<Pair<String, String>?>(null) }
    val context = LocalContext.current
    val english = LocalAppLanguage.current == "en"
    val apache = remember(context, english) {
        runCatching { context.assets.open("licenses/Apache-2.0.txt").bufferedReader().use { it.readText() } }
            .getOrDefault(if (english) "Apache License 2.0. The included full text could not be loaded." else "Apache License 2.0. No se pudo cargar el texto completo incluido.")
    }
    val sqlitePublicDomain = remember(context, english) {
        runCatching { context.assets.open("licenses/Public-Domain-SQLite.txt").bufferedReader().use { it.readText() } }
            .getOrDefault(if (english) "SQLite is in the public domain." else "SQLite se encuentra en el dominio público.")
    }
    val epl = """Eclipse Public License - v 1.0

THE ACCOMPANYING PROGRAM IS PROVIDED UNDER THE TERMS OF THIS ECLIPSE PUBLIC LICENSE ("AGREEMENT"). ANY USE, REPRODUCTION OR DISTRIBUTION OF THE PROGRAM CONSTITUTES RECIPIENT'S ACCEPTANCE OF THIS AGREEMENT.

1. DEFINITIONS

"Contribution" means:
a) in the case of the initial Contributor, the initial code and documentation distributed under this Agreement, and
b) in the case of each subsequent Contributor:
i) changes to the Program, and
ii) additions to the Program;
where such changes and/or additions to the Program originate from and are distributed by that particular Contributor. A Contribution 'originates' from a Contributor if it was added to the Program by such Contributor itself or anyone acting on such Contributor's behalf. Contributions do not include additions to the Program which: (i) are separate modules of software distributed in conjunction with the Program under their own license agreement, and (ii) are not derivative works of the Program.
"Contributor" means any person or entity that distributes the Program.
"Licensed Patents" mean patent claims licensable by a Contributor which are necessarily infringed by the use or sale of its Contribution alone or when combined with the Program.
"Program" means the Contributions distributed in accordance with this Agreement.
"Recipient" means anyone who receives the Program under this Agreement, including all Contributors.

2. GRANT OF RIGHTS
a) Subject to the terms of this Agreement, each Contributor hereby grants Recipient a non-exclusive, worldwide, royalty-free copyright license to reproduce, prepare derivative works of, publicly display, publicly perform, distribute and sublicense the Contribution of such Contributor, if any, and such derivative works, in source code and object code form.
b) Subject to the terms of this Agreement, each Contributor hereby grants Recipient a non-exclusive, worldwide, royalty-free patent license under Licensed Patents to make, use, sell, offer to sell, import and otherwise transfer the Contribution of such Contributor, if any, in source code and object code form.
This patent license shall apply to the combination of the Contribution and the Program if, at the time the Contribution is added by the Contributor, such addition of the Contribution causes such combination to be covered by the Licensed Patents. The patent license shall not apply to any other combinations which include the Contribution. No hardware per se is licensed hereunder.
c) Recipient understands that although each Contributor grants the licenses to its Contributions set forth herein, no assurances are provided by any Contributor that the Program does not infringe the patent or other intellectual property rights of any other entity. Each Contributor disclaims any liability to Recipient for claims brought by any other entity based on infringement of intellectual property rights or otherwise.
As a condition to exercising the rights and licenses granted hereunder, each Recipient hereby assumes sole responsibility to secure any other intellectual property rights needed, if any. For example, if a third party patent license is required to allow Recipient to distribute the Program, it is Recipient's responsibility to acquire that license before distributing the Program.
d) Each Contributor represents that to its knowledge it has sufficient copyright rights in its Contribution, if any, to grant the copyright license set forth in this Agreement.

3. REQUIREMENTS
A Contributor may choose to distribute the Program in object code form under its own license agreement, provided that:
a) it complies with the terms and conditions of this Agreement; and
b) its license agreement:
i) effectively disclaims on behalf of all Contributors all warranties and conditions, express and implied, including warranties or conditions of title and non-infringement, and implied warranties or conditions of merchantability and fitness for a particular purpose;
ii) effectively excludes on behalf of all Contributors all liability for damages, including direct, indirect, special, incidental and consequential damages, such as lost profits;
iii) states that any provisions which differ from this Agreement are offered by that Contributor alone and not by any other party; and
iv) states that source code for the Program is available from such Contributor, and informs licensees how to obtain it in a reasonable manner on or through a medium customarily used for software exchange.
When the Program is made available in source code form:
a) it must be made available under this Agreement; and
b) a copy of this Agreement must be included with each copy of the Program.
Contributors may not remove or alter any copyright notices contained within the Program.
Each Contributor must identify itself as the originator of its Contribution, if any, in a manner that reasonably allows subsequent Recipients to identify the originator of the Contribution.

4. COMMERCIAL DISTRIBUTION
Commercial distributors of software may accept certain responsibilities with respect to end users, business partners and the like. While this license is intended to facilitate the commercial use of the Program, the Contributor who includes the Program in a commercial product offering should do so in a manner that does not create potential liability for other Contributors.
Therefore, if a Contributor includes the Program in a commercial product offering, such Contributor ("Commercial Contributor") hereby agrees to defend and indemnify every other Contributor ("Indemnified Contributor") against any losses, damages and costs (collectively "Losses") arising from claims, lawsuits and other legal actions brought by a third party against the Indemnified Contributor to the extent caused by the acts or omissions of such Commercial Contributor in connection with its distribution of the Program in a commercial product offering.
The obligations in this section do not apply to any claims or Losses relating to any actual or alleged intellectual property infringement. In order to qualify, an Indemnified Contributor must: a) promptly notify the Commercial Contributor in writing of such claim, and b) allow the Commercial Contributor to control, and cooperate with the Commercial Contributor in, the defense and any related settlement negotiations. The Indemnified Contributor may participate in any such claim at its own expense.
For example, a Contributor might include the Program in a commercial product offering, Product X. That Contributor is then a Commercial Contributor. If that Commercial Contributor then makes performance claims, or offers warranties related to Product X, those performance claims and warranties are such Commercial Contributor's responsibility alone.
Under this section, the Commercial Contributor would have to defend claims against the other Contributors related to those performance claims and warranties, and if a court requires any other Contributor to pay any damages as a result, the Commercial Contributor must pay those damages.

5. NO WARRANTY
EXCEPT AS EXPRESSLY SET FORTH IN THIS AGREEMENT, THE PROGRAM IS PROVIDED ON AN "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, EITHER EXPRESS OR IMPLIED INCLUDING, WITHOUT LIMITATION, ANY WARRANTIES OR CONDITIONS OF TITLE, NON-INFRINGEMENT, MERCHANTABILITY OR FITNESS FOR A PARTICULAR PURPOSE.
Each Recipient is solely responsible for determining the appropriateness of using and distributing the Program and assumes all risks associated with its exercise of rights under this Agreement, including but not limited to the risks and costs of program errors, compliance with applicable laws, damage to or loss of data, programs or equipment, and unavailability or interruption of operations.

6. DISCLAIMER OF LIABILITY
EXCEPT AS EXPRESSLY SET FORTH IN THIS AGREEMENT, NEITHER RECIPIENT NOR ANY CONTRIBUTORS SHALL HAVE ANY LIABILITY FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING WITHOUT LIMITATION LOST PROFITS), HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE) ARISING IN ANY WAY OUT OF THE USE OR DISTRIBUTION OF THE PROGRAM OR THE EXERCISE OF ANY RIGHTS GRANTED HEREUNDER, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGES.

7. GENERAL
If any provision of this Agreement is invalid or unenforceable under applicable law, it shall not affect the validity or enforceability of the remainder of the terms of this Agreement, and without further action by the parties hereto, such provision shall be reformed to the minimum extent necessary to make such provision valid and enforceable.
If Recipient institutes patent litigation against any entity (including a cross-claim or counterclaim in a lawsuit) alleging that the Program itself (excluding combinations of the Program with other software or hardware) infringes such Recipient's patent(s), then such Recipient's rights granted under Section 2(b) shall terminate as of the date such litigation is filed.
All Recipient's rights under this Agreement shall terminate if it fails to comply with any of the material terms or conditions of this Agreement and does not cure such failure in a reasonable period of time after becoming aware of such noncompliance. If all Recipient's rights under this Agreement terminate, Recipient agrees to cease use and distribution of the Program as soon as reasonably practicable.
However, Recipient's obligations under this Agreement and any licenses granted by Recipient relating to the Program shall continue and survive.
Everyone is permitted to copy and distribute copies of this Agreement, but in order to avoid inconsistency the Agreement is copyrighted and may only be modified in the following manner. The Agreement Steward reserves the right to publish new versions (including revisions) of this Agreement from time to time. No one other than the Agreement Steward has the right to modify this Agreement. The Eclipse Foundation is the initial Agreement Steward.
The Eclipse Foundation may assign the responsibility to serve as the Agreement Steward to a suitable separate entity. Each new version of the Agreement will be given a distinguishing version number. The Program (including Contributions) may always be distributed subject to the version of the Agreement under which it was received. In addition, after a new version of the Agreement is published, Contributor may elect to distribute the Program (including its Contributions) under the new version.
Except as expressly stated in Sections 2(a) and 2(b) above, Recipient receives no rights or licenses to the intellectual property of any Contributor under this Agreement, whether expressly, by implication, estoppel or otherwise. All rights in the Program not expressly granted under this Agreement are reserved.
This Agreement is governed by the laws of the State of New York and the intellectual property laws of the United States of America. No party to this Agreement will bring a legal action under this Agreement more than one year after the cause of action arose. Each party waives its rights to a jury trial in any resulting litigation."""
    val ibmPlexOfl = remember(context, english) {
        runCatching {
            context.assets.open("licenses/IBM-Plex-OFL.txt").bufferedReader().use { it.readText() }
        }.getOrDefault(if (english) "SIL Open Font License 1.1. See the OFL file included with the app." else "SIL Open Font License 1.1. Consulta el archivo OFL incluido en la aplicación.")
    }
    val licenses = listOf(
        Triple("Apache License 2.0", L("Kotlin, AndroidX, Jetpack Compose, Material 3, Material Icons, Room y AndroidX Test / Espresso.", "Kotlin, AndroidX, Jetpack Compose, Material 3, Material Icons, Room, and AndroidX Test / Espresso."), apache),
        Triple("Eclipse Public License 1.0", "JUnit 4.", epl),
        Triple("SIL Open Font License 1.1", L("IBM Plex Sans y IBM Plex Mono.", "IBM Plex Sans and IBM Plex Mono."), ibmPlexOfl),
        Triple(L("Dominio público", "Public domain"), L("SQLite integrado en Android.", "SQLite bundled with Android."), sqlitePublicDomain)
    )
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Facturas Rápidas", style = MaterialTheme.typography.headlineSmall)
                Text(L("Herramienta de facturación local y sin conexión para organizar facturas, ofertas, comprobantes C3, clientes, productos y documentos PDF. Los datos se guardan en el dispositivo y pueden intercambiarse mediante copias de seguridad con la edición de Windows.", "An offline, local invoicing tool to manage invoices, offers, C3 groups, customers, products, and PDF documents. Data is stored on the device and can be exchanged with the Windows edition through backups."))
                HorizontalDivider()
                Text(L("Creado por", "Created by"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text("Daniel Antonio García Gutiérrez", style = MaterialTheme.typography.titleMedium)
            }
        }
        UpdateSection(if (english) "en" else "es")
        Text(L("Licencias de código abierto", "Open-source licenses"), style = MaterialTheme.typography.titleLarge)
        Text(L("Selecciona una licencia para consultar sus condiciones completas.", "Select a license to read its full terms."), color = MaterialTheme.colorScheme.onSurfaceVariant)
        licenses.forEach { (name, details, fullText) ->
            Card(Modifier.fillMaxWidth().clickable { selectedLicense = name to fullText }, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(name, style = MaterialTheme.typography.titleSmall)
                        Text(details, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.Default.ChevronRight, contentDescription = L("Ver licencia", "View license"))
                }
            }
        }
        Text(L("Facturas Rápidas es un proyecto independiente. Las marcas y bibliotecas de terceros pertenecen a sus respectivos titulares.", "Facturas Rápidas is an independent project. Third-party trademarks and libraries belong to their respective owners."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    selectedLicense?.let { (name, fullText) ->
        AlertDialog(
            onDismissRequest = { selectedLicense = null },
            title = { Text(name) },
            text = { Column(Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState())) { Text(fullText, style = MaterialTheme.typography.bodySmall) } },
            confirmButton = { TextButton(onClick = { selectedLicense = null }) { Text(L("Cerrar", "Close")) } }
        )
    }
}

internal fun lineTotal(quantity: String, price: String, roundToTwoDecimals: Boolean = true): String = runCatching {
    val quantityValue = quantity.trim().replace(',', '.').toBigDecimal()
    val priceValue = BillingRules.precise(price.trim().replace(',', '.').toBigDecimal(), roundToTwoDecimals)
    quantityValue.multiply(priceValue).setScale(2, RoundingMode.HALF_UP).toPlainString()
}.getOrDefault("0.00")

@Composable
private fun MoneyValueText(label: String, value: String, style: TextStyle = MaterialTheme.typography.bodyMedium) {
    Text(
        buildAnnotatedString {
            append("$label: ")
            withStyle(SpanStyle(fontFamily = PlexMonoFontFamily)) { append(value) }
        },
        style = style
    )
}

internal fun formatMoney(value: BigDecimal): String = BillingRules.money(value)

@Composable
private fun DocumentDetailDialog(
    details: DocumentDetails,
    clients: List<ClientEntity>,
    dateFormat: String,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onConvert: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onPdfAction: (String) -> Unit
) {
    val invoice = details.invoice
    val offer = details.offer
    val number = invoice?.number ?: offer?.number.orEmpty()
    val clientId = invoice?.clientId ?: offer?.clientId
    val total = invoice?.total ?: offer?.total.orEmpty()
    val canEdit = true
    val canConvert = offer != null && offer.convertedInvoiceId == null
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp)
                .heightIn(min = 300.dp, max = screenHeight * 0.86f),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp
        ) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(number, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text(L("Cerrar", "Close")) }
                }
                Column(
                    Modifier.fillMaxWidth().weight(1f, fill = true).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(L("Cliente: ${clients.firstOrNull { it.id == clientId }?.name ?: "No asignado"}", "Customer: ${clients.firstOrNull { it.id == clientId }?.name ?: "Unassigned"}"))
                    Text(L("Fecha: ${formatDocumentDate(invoice?.issueDate ?: offer?.issueDate.orEmpty(), dateFormat)}", "Date: ${formatDocumentDate(invoice?.issueDate ?: offer?.issueDate.orEmpty(), dateFormat)}"))
                    if (invoice?.dueDate?.isNotBlank() == true) Text(L("Vencimiento: ${formatDocumentDate(invoice.dueDate, dateFormat)}", "Due date: ${formatDocumentDate(invoice.dueDate, dateFormat)}"))
                    if (offer?.validUntil?.isNotBlank() == true) Text(L("Válida hasta: ${formatDocumentDate(offer.validUntil, dateFormat)}", "Valid until: ${formatDocumentDate(offer.validUntil, dateFormat)}"))
                    Text(L("Conceptos", "Items"), style = MaterialTheme.typography.titleMedium)
                    details.lines.forEach { line ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(line.description, style = MaterialTheme.typography.bodyMedium)
                            Text("${line.productCode} · ${line.quantity} ${line.unit} × ${line.unitPrice}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(L("Recargo: ${line.surchargePercent}% (${line.surchargeAmount}) · Total línea: ${(line.lineTotal.toBigDecimalOrNull() ?: BigDecimal.ZERO).add(line.surchargeAmount.toBigDecimalOrNull() ?: BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)}", "Surcharge: ${line.surchargePercent}% (${line.surchargeAmount}) · Line total: ${(line.lineTotal.toBigDecimalOrNull() ?: BigDecimal.ZERO).add(line.surchargeAmount.toBigDecimalOrNull() ?: BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)}"))
                            if (line.warehouse.isNotBlank()) Text(L("Bodega: ${line.warehouse}", "Warehouse: ${line.warehouse}"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Text(L("TOTAL: $total", "TOTAL: $total"), style = MaterialTheme.typography.titleLarge)
                    val notes = invoice?.notes ?: offer?.notes.orEmpty()
                    val terms = invoice?.paymentTerms ?: offer?.paymentTerms.orEmpty()
                    if (terms.isNotBlank()) Text(L("Condiciones: $terms", "Payment terms: $terms"))
                    if (notes.isNotBlank()) Text(L("Observaciones: $notes", "Notes: $notes"))
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { onPdfAction("preview") }, modifier = Modifier.weight(1f)) { Text(L("Vista previa", "Preview"), maxLines = 1) }
                    TextButton(onClick = { onPdfAction("share") }, modifier = Modifier.weight(1f)) { Text(L("Compartir", "Share"), maxLines = 1) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { onPdfAction("print") }, modifier = Modifier.weight(1f)) { Text(L("Imprimir", "Print"), maxLines = 1) }
                    TextButton(onClick = onDuplicate, modifier = Modifier.weight(1f)) { Text(L("Duplicar", "Duplicate"), maxLines = 1) }
                }
                if (canConvert || canEdit) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (canConvert) TextButton(onClick = onConvert, modifier = Modifier.weight(1f)) { Text(L("Convertir", "Convert"), maxLines = 1) }
                        if (canEdit) TextButton(onClick = onEdit, modifier = Modifier.weight(1f)) { Text(L("Editar", "Edit"), maxLines = 1) }
                    }
                }
                if (canEdit) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = onDelete) { Text(L("Eliminar", "Delete"), color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClientCatalogScreen(modifier: Modifier, clients: List<ClientEntity>, onSave: (ClientEntity) -> Unit, onDelete: (ClientEntity) -> Unit) {
    var editing by remember { mutableStateOf<ClientEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column { Text(L("Clientes", "Customers"), style = MaterialTheme.typography.titleLarge); Text(L("${clients.size} registrados", "${clients.size} registered")) }
            Button(onClick = { editing = null; creating = true }) { Icon(Icons.Default.Add, null); Text(L("Nuevo", "New")) }
        }
        if (clients.isEmpty()) Text(L("Aún no hay clientes. Añade el primero para agilizar la facturación.", "There are no customers yet. Add one to speed up invoicing."))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(clients, key = { it.id }) { client ->
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                    Column(Modifier.padding(14.dp)) {
                        Text(client.name, style = MaterialTheme.typography.titleMedium)
                        if (client.taxCode.isNotBlank()) Text(L("Identificación: ${client.taxCode}", "Tax ID: ${client.taxCode}"))
                        if (client.address.isNotBlank()) Text(client.address)
                        Row {
                            TextButton(onClick = { editing = client; creating = true }) { Text(L("Editar", "Edit")) }
                            TextButton(onClick = { onDelete(client) }) { Text(L("Eliminar", "Delete")) }
                        }
                    }
                }
            }
        }
    }
    if (creating) ClientEditorDialog(editing, onDismiss = { creating = false }, onSave = { onSave(it); creating = false })
}

@Composable
private fun ClientEditorDialog(initial: ClientEntity?, onDismiss: () -> Unit, onSave: (ClientEntity) -> Unit) {
    val english = LocalAppLanguage.current == "en"
    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var taxCode by remember(initial) { mutableStateOf(initial?.taxCode ?: "") }
    var address by remember(initial) { mutableStateOf(initial?.address ?: "") }
    var phone by remember(initial) { mutableStateOf(initial?.phone ?: "") }
    var email by remember(initial) { mutableStateOf(initial?.email ?: "") }
    var registrationNumber by remember(initial) { mutableStateOf(initial?.registrationNumber ?: "") }
    var bankAccount by remember(initial) { mutableStateOf(initial?.bankAccount ?: "") }
    var paymentMethod by remember(initial) { mutableStateOf(initial?.paymentMethod ?: "TRANSFERENCIA") }
    var operation by remember(initial) { mutableStateOf(initial?.operation ?: "MAYORISTA") }
    var contract by remember(initial) { mutableStateOf(initial?.contract ?: "") }
    var category by remember(initial) { mutableStateOf(initial?.category ?: "") }
    var validation by remember { mutableStateOf<String?>(null) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(if (initial == null) L("Nuevo cliente", "New customer") else L("Editar cliente", "Edit customer")) },
        text = { Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(name, { name = it; validation = null }, label = { Text(L("Nombre o razón social *", "Name or business name *")) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(taxCode, { taxCode = it }, label = { Text(L("NIF / identificación", "Tax ID")) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(address, { address = it }, label = { Text(L("Dirección", "Address")) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(phone, { phone = it }, label = { Text(L("Teléfono", "Phone")) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(email, { email = it }, label = { Text(L("Correo electrónico", "Email")) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(registrationNumber, { registrationNumber = it }, label = { Text(L("Número de inscripción RCC", "RCC registration number")) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(bankAccount, { bankAccount = it }, label = { Text(L("Cuenta bancaria", "Bank account")) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(paymentMethod, { paymentMethod = it }, label = { Text(L("Forma de pago predeterminada", "Default payment method")) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(operation, { operation = it }, label = { Text(L("Operación predeterminada", "Default operation")) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(contract, { contract = it }, label = { Text(L("Contrato", "Contract")) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(category, { category = it }, label = { Text(L("Categoría comercial / DONACION / PMA", "Business category / DONATION / WFP")) }, modifier = Modifier.fillMaxWidth())
            validation?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        } },
        confirmButton = { Button(onClick = {
            if (name.isBlank()) validation = if (english) "Customer name is required." else "El nombre del cliente es obligatorio."
            else onSave(ClientEntity(
                id = initial?.id ?: UUID.randomUUID().toString(), name = name.trim(), taxCode = taxCode.trim(),
                address = address.trim(), phone = phone.trim(), email = email.trim(),
                registrationNumber = registrationNumber.trim(), bankAccount = bankAccount.trim(),
                paymentMethod = paymentMethod.trim(), operation = operation.trim(),
                contract = contract.trim(), category = category.trim()
            ))
        }) { Text(L("Guardar", "Save")) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(L("Cancelar", "Cancel")) } })
}

@Composable
private fun ProductCatalogScreen(modifier: Modifier, products: List<ProductEntity>, onSave: (ProductEntity) -> Unit, onDelete: (ProductEntity) -> Unit) {
    var editing by remember { mutableStateOf<ProductEntity?>(null) }
    var creating by remember { mutableStateOf(false) }
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column { Text(L("Productos", "Products"), style = MaterialTheme.typography.titleLarge); Text(L("${products.size} registrados", "${products.size} registered")) }
            Button(onClick = { editing = null; creating = true }) { Icon(Icons.Default.Add, null); Text(L("Nuevo", "New")) }
        }
        if (products.isEmpty()) Text(L("Aún no hay productos. Añade los artículos y sus precios habituales.", "There are no products yet. Add items and their usual prices."))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(products, key = { it.id }) { product ->
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                    Column(Modifier.padding(14.dp)) {
                        Text(product.name, style = MaterialTheme.typography.titleMedium)
                        Text(L("Código: ${product.code.ifBlank { "—" }} · Unidad: ${product.unit.ifBlank { "—" }}", "Code: ${product.code.ifBlank { "—" }} · Unit: ${product.unit.ifBlank { "—" }}"))
                        Text(L("Precio: ${product.unitPrice}", "Price: ${product.unitPrice}"))
                        Row {
                            TextButton(onClick = { editing = product; creating = true }) { Text(L("Editar", "Edit")) }
                            TextButton(onClick = { onDelete(product) }) { Text(L("Eliminar", "Delete")) }
                        }
                    }
                }
            }
        }
    }
    if (creating) ProductEditorDialog(editing, onDismiss = { creating = false }, onSave = { onSave(it); creating = false })
}

@Composable
private fun ProductEditorDialog(initial: ProductEntity?, onDismiss: () -> Unit, onSave: (ProductEntity) -> Unit) {
    val english = LocalAppLanguage.current == "en"
    var code by remember(initial) { mutableStateOf(initial?.code ?: "") }
    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var unit by remember(initial) { mutableStateOf(initial?.unit ?: "") }
    var price by remember(initial) { mutableStateOf(initial?.unitPrice ?: "0") }
    var validation by remember { mutableStateOf<String?>(null) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(if (initial == null) L("Nuevo producto", "New product") else L("Editar producto", "Edit product")) },
        text = { Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(code, { code = it }, label = { Text(L("Código", "Code")) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(name, { name = it; validation = null }, label = { Text(L("Descripción / producto *", "Description / product *")) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(unit, { unit = it }, label = { Text(L("Unidad de medida", "Unit of measure")) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(price, { price = it; validation = null }, label = { Text(L("Precio unitario *", "Unit price *")) }, modifier = Modifier.fillMaxWidth())
            validation?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        } },
        confirmButton = { Button(onClick = {
            val parsed = price.trim().replace(',', '.').toBigDecimalOrNull()
            if (name.isBlank()) validation = if (english) "Product description is required." else "La descripción del producto es obligatoria."
            else if (parsed == null || parsed.signum() < 0) validation = if (english) "Enter a valid price greater than or equal to zero." else "Introduce un precio válido, igual o mayor que cero."
            else onSave(ProductEntity(initial?.id ?: UUID.randomUUID().toString(), code.trim(), name.trim(), unit.trim(), parsed.toPlainString(), "-1"))
        }) { Text(L("Guardar", "Save")) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(L("Cancelar", "Cancel")) } })
}

@Composable
private fun ProfileImagePreview(label: String, encoded: String?, modifier: Modifier = Modifier) {
    if (encoded.isNullOrBlank()) return
    val bitmap = remember(encoded) {
        runCatching {
            val bytes = if (encoded.startsWith("data:image/")) {
                android.util.Base64.decode(encoded.substringAfter("base64,"), android.util.Base64.DEFAULT)
            } else {
                null
            }
            bytes?.let { android.graphics.BitmapFactory.decodeByteArray(it, 0, it.size) }
        }.getOrNull()
    }
    if (bitmap != null) {
        var expanded by remember(encoded) { mutableStateOf(false) }
        Card(modifier.clickable { expanded = true }, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
            Column(Modifier.fillMaxWidth().padding(6.dp), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Image(bitmap.asImageBitmap(), contentDescription = label, modifier = Modifier.fillMaxWidth().height(76.dp), contentScale = ContentScale.Fit)
                Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
        }
        if (expanded) Dialog(onDismissRequest = { expanded = false }) {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(label, style = MaterialTheme.typography.titleLarge)
                    Image(bitmap.asImageBitmap(), contentDescription = label, modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp), contentScale = ContentScale.Fit)
                    TextButton(onClick = { expanded = false }, modifier = Modifier.align(androidx.compose.ui.Alignment.End)) { Text(L("Cerrar", "Close")) }
                }
            }
        }
    }
}

@Composable
private fun CompanyProfileScreen(modifier: Modifier, profile: com.empa.facturasrapidas.data.local.CompanyProfileEntity, onSave: (com.empa.facturasrapidas.data.local.CompanyProfileEntity) -> Unit) {
    val context = LocalContext.current
    val english = LocalAppLanguage.current == "en"
    var imageError by remember { mutableStateOf<String?>(null) }
    var legalName by remember(profile) { mutableStateOf(profile.legalName) }
    var address by remember(profile) { mutableStateOf(profile.address) }
    var ministry by remember(profile) { mutableStateOf(profile.ministry) }
    var companyCode by remember(profile) { mutableStateOf(profile.companyCode) }
    var unitName by remember(profile) { mutableStateOf(profile.unitName) }
    var nit by remember(profile) { mutableStateOf(profile.nit) }
    var bankPayee by remember(profile) { mutableStateOf(profile.bankPayee) }
    var bankAccount by remember(profile) { mutableStateOf(profile.bankAccount) }
    var bankBranch by remember(profile) { mutableStateOf(profile.bankBranch) }
    var phone by remember(profile) { mutableStateOf(profile.phone) }
    var email by remember(profile) { mutableStateOf(profile.email) }
    var footer by remember(profile) { mutableStateOf(profile.footer) }
    var preparedBy by remember(profile) { mutableStateOf(profile.preparedBy) }
    var preparedByRole by remember(profile) { mutableStateOf(profile.preparedByRole) }
    var logoUri by remember(profile) { mutableStateOf(profile.logoUri) }
    var logoBytes by remember(profile) { mutableStateOf(profile.logoBytes) }
    var signatureUri by remember(profile) { mutableStateOf(profile.signatureUri) }
    var stampUri by remember(profile) { mutableStateOf(profile.stampUri) }
    fun persistImage(uri: android.net.Uri?): String? {
        if (uri == null) return null
        runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        return DatabaseBackup.persistProfileImage(context, uri)
    }
    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            val encoded = persistImage(uri)
            val bytes = android.util.Base64.decode(encoded!!.substringAfter("base64,"), android.util.Base64.DEFAULT)
            encoded to bytes
        }.onSuccess { (encoded, bytes) ->
            logoUri = encoded
            logoBytes = bytes
        }.onFailure { imageError = it.message ?: if (english) "Could not save the logo." else "No se pudo guardar el logotipo." }
    }
    val signaturePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching { persistImage(uri) }
            .onSuccess { signatureUri = it }
            .onFailure { imageError = it.message ?: if (english) "Could not save the signature." else "No se pudo guardar la firma." }
    }
    val stampPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching { persistImage(uri) }
            .onSuccess { stampUri = it }
            .onFailure { imageError = it.message ?: if (english) "Could not save the stamp." else "No se pudo guardar el cuño." }
    }
    Column(modifier.fillMaxSize().padding(18.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(L("Perfil de empresa", "Company profile"), style = MaterialTheme.typography.titleLarge)
        Text(L("Estos datos se utilizarán como encabezado y pie de los documentos PDF.", "These details will be used in PDF document headers and footers."))
        imageError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        OutlinedTextField(ministry, { ministry = it }, label = { Text(L("Organismo (MINCIN)", "Organization (MINCIN)")) }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(legalName, { legalName = it }, label = { Text(L("Empresa", "Company")) }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(companyCode, { companyCode = it }, label = { Text(L("Código de empresa", "Company code")) }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(unitName, { unitName = it }, label = { Text(L("UEB / Unidad", "Business unit")) }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(address, { address = it }, label = { Text(L("Dirección", "Address")) }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(nit, { nit = it }, label = { Text("NIT") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(bankPayee, { bankPayee = it }, label = { Text(L("Beneficiario bancario", "Bank beneficiary")) }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(bankAccount, { bankAccount = it }, label = { Text(L("Cuenta bancaria", "Bank account")) }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(bankBranch, { bankBranch = it }, label = { Text(L("Sucursal bancaria", "Bank branch")) }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(phone, { phone = it }, label = { Text(L("Teléfono", "Phone")) }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(email, { email = it }, label = { Text(L("Correo electrónico", "Email")) }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(footer, { footer = it }, label = { Text(L("Pie de documento / información adicional", "Document footer / additional information")) }, modifier = Modifier.fillMaxWidth(), minLines = 2)
        OutlinedTextField(preparedBy, { preparedBy = it }, label = { Text(L("Realizada por", "Prepared by")) }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(preparedByRole, { preparedByRole = it }, label = { Text(L("Cargo del responsable", "Responsible person role")) }, modifier = Modifier.fillMaxWidth())
        OutlinedButton(onClick = { logoPicker.launch(arrayOf("image/*")) }, modifier = Modifier.fillMaxWidth()) { Text(if (logoUri == null) L("Seleccionar logotipo", "Select logo") else L("Cambiar logotipo", "Change logo")) }
        OutlinedButton(onClick = { signaturePicker.launch(arrayOf("image/*")) }, modifier = Modifier.fillMaxWidth()) { Text(if (signatureUri == null) L("Seleccionar firma", "Select signature") else L("Cambiar firma", "Change signature")) }
        if (signatureUri != null) TextButton(onClick = { signatureUri = null }) { Text(L("Quitar firma", "Remove signature")) }
        OutlinedButton(onClick = { stampPicker.launch(arrayOf("image/*")) }, modifier = Modifier.fillMaxWidth()) { Text(if (stampUri == null) L("Seleccionar cuño", "Select stamp") else L("Cambiar cuño", "Change stamp")) }
        if (stampUri != null) TextButton(onClick = { stampUri = null }) { Text(L("Quitar cuño", "Remove stamp")) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ProfileImagePreview(L("Logotipo", "Logo"), logoUri, Modifier.weight(1f))
            ProfileImagePreview(L("Firma", "Signature"), signatureUri, Modifier.weight(1f))
            ProfileImagePreview(L("Cuño", "Stamp"), stampUri, Modifier.weight(1f))
        }
        if (logoUri != null) TextButton(onClick = { logoUri = null; logoBytes = null }) { Text(L("Quitar logotipo", "Remove logo")) }
        Button(onClick = { onSave(profile.copy(
            legalName = legalName.trim(), address = address.trim(), ministry = ministry.trim(), logoBytes = logoBytes,
            companyCode = companyCode.trim(), unitName = unitName.trim(), nit = nit.trim(),
            bankPayee = bankPayee.trim(), bankAccount = bankAccount.trim(), bankBranch = bankBranch.trim(),
            phone = phone.trim(), email = email.trim(), footer = footer.trim(), logoUri = logoUri,
            preparedBy = preparedBy.trim(), preparedByRole = preparedByRole.trim(),
            signatureUri = signatureUri, stampUri = stampUri
        )) }, modifier = Modifier.fillMaxWidth()) { Text(L("Guardar perfil", "Save profile")) }
    }
}

