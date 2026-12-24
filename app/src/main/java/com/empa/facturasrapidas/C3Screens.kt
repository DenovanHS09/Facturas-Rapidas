package com.empa.facturasrapidas

import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Event
import androidx.compose.material3.IconButton
import androidx.compose.ui.platform.LocalContext
import java.util.Calendar
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.empa.facturasrapidas.data.local.C3BatchEntity
import com.empa.facturasrapidas.data.local.ClientEntity
import com.empa.facturasrapidas.data.local.InvoiceEntity
import com.empa.facturasrapidas.data.local.OfferEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch


private fun currentC3MonthKey(): String = SimpleDateFormat("yyyy-MM", Locale.ROOT).format(Calendar.getInstance().time)

@Composable
private fun C3DateInput(value: String, dateFormat: String, label: String, onChange: (String) -> Unit) {
    val context = LocalContext.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(value, onChange, label = { Text("$label ($dateFormat)") }, modifier = Modifier.weight(1f), singleLine = true)
        IconButton(onClick = {
            val initial = parseDocumentDate(value, dateFormat)?.let {
                runCatching { SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).parse(it) }.getOrNull()
            } ?: Date()
            val calendar = Calendar.getInstance().apply { time = initial }
            android.app.DatePickerDialog(context, { _, year, month, day ->
                val chosen = Calendar.getInstance().apply { set(year, month, day) }.time
                onChange(SimpleDateFormat(dateFormat, Locale("es")).format(chosen))
            }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
        }) { Icon(Icons.Default.Event, contentDescription = "Elegir fecha") }
    }
}

@Composable
internal fun C3ListScreen(
    modifier: Modifier,
    batches: List<C3BatchEntity>,
    clients: List<ClientEntity>,
    dateFormat: String,
    onCreate: suspend (String, String, String) -> Unit,
    onOpen: (C3BatchEntity) -> Unit,
    onEdit: (C3BatchEntity) -> Unit,
    onRename: (C3BatchEntity, String) -> Unit,
    onDelete: (C3BatchEntity) -> Unit
) {
    var showCreate by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<C3BatchEntity?>(null) }
    var deleting by remember { mutableStateOf<C3BatchEntity?>(null) }
    var searchText by remember { mutableStateOf("") }
    var selectedClientId by remember { mutableStateOf<String?>(null) }
    var dateFilter by remember { mutableStateOf("") }
    var showDateFilter by remember { mutableStateOf(false) }
    var monthFilterExpanded by remember { mutableStateOf(false) }
    var selectedMonth by remember(batches) {
        mutableStateOf<String?>(batches.maxOfOrNull { it.issueDate.take(7) } ?: currentC3MonthKey())
    }
    val availableMonths = remember(batches) { batches.map { it.issueDate.take(7) }.distinct().sortedDescending() }
    val context = LocalContext.current
    var clientFilterExpanded by remember { mutableStateOf(false) }
    var sortExpanded by remember { mutableStateOf(false) }
    var sortMode by remember { mutableStateOf("recent") }
    val createScope = rememberCoroutineScope()

    val recentBatches = remember(batches) {
        batches.sortedWith(compareByDescending<C3BatchEntity> { it.issueDate }.thenByDescending { it.number }).take(3)
    }
    val filteredBatches = remember(batches, clients, searchText, selectedClientId, dateFilter, selectedMonth, sortMode) {
        val clientNames = clients.associate { it.id to it.name }
        val query = searchText.trim().lowercase()
        val filtered = batches.filter { batch ->
            val clientName = clientNames[batch.clientId].orEmpty()
            val matchesSearch = query.isBlank() || batch.name.lowercase().contains(query) ||
                batch.number.lowercase().contains(query) || clientName.lowercase().contains(query)
            val matchesClient = selectedClientId == null || batch.clientId == selectedClientId
            val matchesDate = dateFilter.isBlank() || parseDocumentDate(dateFilter.trim(), dateFormat) == batch.issueDate
            val matchesMonth = selectedMonth == null || batch.issueDate.startsWith(selectedMonth!!)
            matchesSearch && matchesClient && matchesDate && matchesMonth
        }
        when (sortMode) {
            "oldest" -> filtered.sortedWith(compareBy<C3BatchEntity> { it.issueDate }.thenBy { it.number })
            "name" -> filtered.sortedWith(compareBy<C3BatchEntity> { it.name.ifBlank { it.number }.lowercase() }.thenBy { it.number })
            "number" -> filtered.sortedByDescending { it.number }
            else -> filtered.sortedWith(compareByDescending<C3BatchEntity> { it.issueDate }.thenByDescending { it.number })
        }
    }
    val hasFilters = searchText.isNotBlank() || selectedClientId != null || dateFilter.isNotBlank() || selectedMonth != null
    val sortLabel = when (sortMode) {
        "oldest" -> "Antiguos"
        "name" -> "Nombre A-Z"
        "number" -> "Número"
        else -> "Recientes"
    }

    Box(modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Comprobantes C3", style = MaterialTheme.typography.titleLarge)
                Text("${batches.size} listados", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                label = { Text("Buscar C3, nombre o cliente") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.weight(1f)) {
                    OutlinedButton(onClick = { clientFilterExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(clients.firstOrNull { it.id == selectedClientId }?.name ?: "Cliente", maxLines = 1)
                    }
                    DropdownMenu(expanded = clientFilterExpanded, onDismissRequest = { clientFilterExpanded = false }) {
                        DropdownMenuItem(text = { Text("Todos los clientes") }, onClick = { selectedClientId = null; clientFilterExpanded = false })
                        clients.forEach { client ->
                            DropdownMenuItem(text = { Text(client.name) }, onClick = { selectedClientId = client.id; clientFilterExpanded = false })
                        }
                    }
                }
                Box(Modifier.weight(1f)) {
                    OutlinedButton(onClick = { sortExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(sortLabel, maxLines = 1)
                    }
                    DropdownMenu(expanded = sortExpanded, onDismissRequest = { sortExpanded = false }) {
                        listOf("recent" to "Más recientes", "oldest" to "Más antiguos", "name" to "Nombre A-Z", "number" to "Número").forEach { (value, label) ->
                            DropdownMenuItem(text = { Text(label) }, onClick = { sortMode = value; sortExpanded = false })
                        }
                    }
                }
                Box(Modifier.weight(1f)) {
                    OutlinedButton(onClick = { monthFilterExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(selectedMonth?.let { c3MonthLabel(it) } ?: "Mes", maxLines = 1)
                    }
                    DropdownMenu(expanded = monthFilterExpanded, onDismissRequest = { monthFilterExpanded = false }) {
                        DropdownMenuItem(text = { Text("Cambiar mes…") }, onClick = {
                            monthFilterExpanded = false
                            val initial = Calendar.getInstance().apply {
                                val key = selectedMonth ?: currentC3MonthKey()
                                val parsed = runCatching { SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).parse("$key-01") }.getOrNull()
                                if (parsed != null) time = parsed
                            }
                            android.app.DatePickerDialog(
                                context,
                                { _, year, month, _ ->
                                    val chosen = Calendar.getInstance().apply { clear(); set(year, month, 1) }
                                    selectedMonth = SimpleDateFormat("yyyy-MM", Locale.ROOT).format(chosen.time)
                                },
                                initial.get(Calendar.YEAR), initial.get(Calendar.MONTH), 1
                            ).show()
                        })
                        DropdownMenuItem(text = { Text("Todos los meses") }, onClick = { selectedMonth = null; monthFilterExpanded = false })
                        availableMonths.forEach { month ->
                            DropdownMenuItem(text = { Text(c3MonthLabel(month)) }, onClick = { selectedMonth = month; monthFilterExpanded = false })
                        }
                    }
                }
            }
            TextButton(onClick = { showDateFilter = !showDateFilter }) { Text(if (showDateFilter) "Ocultar fecha exacta" else "Filtrar por fecha exacta") }
            if (showDateFilter) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.weight(1f)) {
                        OutlinedTextField(
                            value = dateFilter,
                            onValueChange = { dateFilter = it },
                            label = { Text("Fecha exacta · $dateFormat") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            trailingIcon = {
                                if (dateFilter.isNotBlank()) TextButton(onClick = { dateFilter = "" }) { Text("Borrar") }
                            }
                        )
                    }
                    val context = LocalContext.current
                    IconButton(onClick = {
                        val initial = parseDocumentDate(dateFilter, dateFormat)?.let {
                            runCatching { SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).parse(it) }.getOrNull()
                        } ?: Date()
                        val calendar = Calendar.getInstance().apply { time = initial }
                        android.app.DatePickerDialog(context, { _, year, month, day ->
                            val chosen = Calendar.getInstance().apply { set(year, month, day) }.time
                            dateFilter = SimpleDateFormat(dateFormat, Locale("es")).format(chosen)
                        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
                    }) { Icon(Icons.Default.Event, contentDescription = "Elegir fecha del filtro") }
                }
                if (dateFilter.isNotBlank() && parseDocumentDate(dateFilter.trim(), dateFormat) == null) {
                    Text("Usa el formato $dateFormat.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                }
            }
            if (hasFilters) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${filteredBatches.size} resultado(s)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = {
                        searchText = ""
                        selectedClientId = null
                        dateFilter = ""
                        selectedMonth = null
                        showDateFilter = false
                        sortMode = "recent"
                    }) { Text("Limpiar filtros") }
                }
            }

            LazyColumn(contentPadding = PaddingValues(bottom = 88.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!hasFilters && recentBatches.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("Recientes", style = MaterialTheme.typography.titleSmall)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(recentBatches, key = { "recent-${it.id}" }) { batch ->
                                    Card(Modifier.clickable { onOpen(batch) }, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                                        Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(batch.name.ifBlank { batch.number }, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                            Text(clients.firstOrNull { it.id == batch.clientId }?.name.orEmpty(), style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                            Text(formatDocumentDate(batch.issueDate, dateFormat), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (batches.isEmpty()) {
                    item { Text("Todavía no hay C3. Pulsa + para crear el primero.", style = MaterialTheme.typography.bodyMedium) }
                } else if (filteredBatches.isEmpty()) {
                    item { Text("No se encontraron C3 con esos criterios.", style = MaterialTheme.typography.bodyMedium) }
                } else {
                    item {
                        Text(
                            if (hasFilters) "Resultados · ${filteredBatches.size}" else "Todos los listados · ${filteredBatches.size}",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    itemsIndexed(filteredBatches, key = { _, batch -> batch.id }) { index, batch ->
                        Card(Modifier.fillMaxWidth().clickable { onOpen(batch) }, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                            Column(Modifier.padding(horizontal = 11.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                val month = batch.issueDate.take(7)
                                val previousMonth = filteredBatches.getOrNull(index - 1)?.issueDate?.take(7)
                                if (index == 0 || previousMonth != month) Text(c3MonthLabel(month), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(batch.name.ifBlank { batch.number }, style = MaterialTheme.typography.titleSmall, maxLines = 1, modifier = Modifier.weight(1f))
                                    Text(formatDocumentDate(batch.issueDate, dateFormat), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (batch.name.isNotBlank()) {
                                    Text(batch.number, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    clients.firstOrNull { it.id == batch.clientId }?.name ?: "Cliente no disponible",
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(onClick = { onOpen(batch) }) { Text("Abrir") }
                                    TextButton(onClick = { onEdit(batch) }) { Text("Editar") }
                                    TextButton(onClick = { editing = batch }) { Text("Renombrar") }
                                    TextButton(onClick = { deleting = batch }) { Text("Eliminar") }
                                }
                            }
                        }
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = { showCreate = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(14.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "Crear nuevo C3")
        }
    }

    if (showCreate) {
        var clientId by remember { mutableStateOf(clients.firstOrNull()?.id.orEmpty()) }
        var date by remember(dateFormat) { mutableStateOf(formatDocumentDate(SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date()), dateFormat)) }
        var name by remember { mutableStateOf("") }
        var clientMenu by remember { mutableStateOf(false) }
        var validation by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Nuevo comprobante C3") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box {
                        OutlinedButton(onClick = { clientMenu = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(clients.firstOrNull { it.id == clientId }?.name ?: "Seleccionar cliente obligatorio")
                        }
                        DropdownMenu(expanded = clientMenu, onDismissRequest = { clientMenu = false }) {
                            clients.forEach { client ->
                                DropdownMenuItem(text = { Text(client.name) }, onClick = { clientId = client.id; clientMenu = false })
                            }
                        }
                    }
                    OutlinedTextField(name, { name = it }, label = { Text("Nombre del C3 (opcional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    C3DateInput(date, dateFormat, "Fecha") { date = it }
                    validation?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (clientId.isBlank() || clients.none { it.id == clientId }) validation = "Selecciona un cliente válido."
                    else if (parseDocumentDate(date, dateFormat) == null) validation = "Introduce una fecha válida con el formato $dateFormat."
                    else createScope.launch {
                        validation = "Guardando C3…"
                        runCatching { onCreate(clientId, parseDocumentDate(date, dateFormat) ?: date, name.trim()) }
                            .onSuccess { showCreate = false }
                            .onFailure { validation = it.message ?: "No se pudo crear el C3. Inténtalo nuevamente." }
                    }
                }) { Text("Crear C3") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancelar") } }
        )
    }
    editing?.let { batch ->
        var name by remember(batch) { mutableStateOf(batch.name) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("Cambiar nombre del C3") },
            text = { OutlinedTextField(name, { name = it }, label = { Text("Nombre del grupo") }, modifier = Modifier.fillMaxWidth(), singleLine = true) },
            confirmButton = { Button(onClick = { onRename(batch, name); editing = null }, enabled = name.isNotBlank()) { Text("Guardar") } },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancelar") } }
        )
    }
    deleting?.let { batch ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Eliminar grupo C3") },
            text = { Text("Se eliminará el grupo, pero solo si ya no contiene facturas ni ofertas. Los documentos no se borran automáticamente.") },
            confirmButton = { Button(onClick = { onDelete(batch); deleting = null }) { Text("Eliminar C3") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
internal fun C3DetailScreen(
    modifier: Modifier,
    batch: C3BatchEntity,
    clientName: String,
    dateFormat: String,
    invoices: List<InvoiceEntity>,
    offers: List<OfferEntity>,
    onOpenInvoice: (String) -> Unit,
    onOpenOffer: (String) -> Unit,
    onNewInvoice: () -> Unit,
    onNewOffer: () -> Unit,
    onPrint: () -> Unit,
    onEditC3: () -> Unit,
    onDeleteC3: () -> Unit,
    onEditInvoice: (String) -> Unit,
    onDuplicateInvoice: (String) -> Unit,
    onDeleteInvoice: (String) -> Unit,
    onEditOffer: (String) -> Unit,
    onDuplicateOffer: (String) -> Unit,
    onDeleteOffer: (String) -> Unit
) {
    var confirmDeleteGroup by remember(batch) { mutableStateOf(false) }
    LazyColumn(modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(batch.name.ifBlank { batch.number }, style = MaterialTheme.typography.titleLarge)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(clientName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    Text(formatDocumentDate(batch.issueDate, dateFormat), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (batch.name.isNotBlank()) Text(batch.number, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row {
                    TextButton(onClick = onEditC3) { Text("Renombrar") }
                    TextButton(onClick = { confirmDeleteGroup = true }) { Text("Eliminar grupo") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    C3DocumentActionCard(
                        title = "Añadir factura",
                        description = "Nueva factura en este C3",
                        modifier = Modifier.weight(1f),
                        onClick = onNewInvoice
                    )
                    C3DocumentActionCard(
                        title = "Añadir oferta",
                        description = "Nueva oferta en este C3",
                        modifier = Modifier.weight(1f),
                        onClick = onNewOffer
                    )
                }
                OutlinedButton(onClick = onPrint, enabled = invoices.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
                    Text("PDF conjunto · ${invoices.size} factura(s)")
                }
                Text("Facturas · ${invoices.size}", style = MaterialTheme.typography.titleSmall)
                if (invoices.isEmpty()) Text("Este C3 todavía no contiene facturas.", style = MaterialTheme.typography.bodySmall)
            }
        }
        items(invoices, key = { "invoice-${it.id}" }) { invoice ->
            Card(Modifier.fillMaxWidth().clickable { onOpenInvoice(invoice.id) }, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(Modifier.padding(horizontal = 11.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(invoice.number, style = MaterialTheme.typography.titleSmall)
                    }
                    Text("Factura · Total: ${invoice.total}", style = MaterialTheme.typography.bodySmall)
                    Row {
                        TextButton(onClick = { onOpenInvoice(invoice.id) }) { Text("Abrir") }
                        TextButton(onClick = { onEditInvoice(invoice.id) }) { Text("Editar") }
                        TextButton(onClick = { onDuplicateInvoice(invoice.id) }) { Text("Duplicar") }
                        TextButton(onClick = { onDeleteInvoice(invoice.id) }) { Text("Eliminar") }
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Ofertas · ${offers.size}", style = MaterialTheme.typography.titleSmall)
                if (offers.isEmpty()) Text("Este C3 todavía no contiene ofertas.", style = MaterialTheme.typography.bodySmall)
            }
        }
        items(offers, key = { "offer-${it.id}" }) { offer ->
            Card(Modifier.fillMaxWidth().clickable { onOpenOffer(offer.id) }, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(Modifier.padding(horizontal = 11.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(offer.number, style = MaterialTheme.typography.titleSmall)
                    }
                    Text("Oferta · Total: ${offer.total}", style = MaterialTheme.typography.bodySmall)
                    Row {
                        TextButton(onClick = { onOpenOffer(offer.id) }) { Text("Abrir") }
                        TextButton(onClick = { onEditOffer(offer.id) }) { Text("Editar") }
                        TextButton(onClick = { onDuplicateOffer(offer.id) }) { Text("Duplicar") }
                        if (offer.convertedInvoiceId == null) TextButton(onClick = { onDeleteOffer(offer.id) }) { Text("Eliminar") }
                    }
                }
            }
        }
    }
    if (confirmDeleteGroup) AlertDialog(
        onDismissRequest = { confirmDeleteGroup = false },
        title = { Text("Eliminar grupo C3") },
        text = { Text("El grupo solo se eliminará si ya no contiene facturas ni ofertas. Los documentos no se borrarán automáticamente.") },
        confirmButton = { Button(onClick = { confirmDeleteGroup = false; onDeleteC3() }) { Text("Eliminar grupo") } },
        dismissButton = { TextButton(onClick = { confirmDeleteGroup = false }) { Text("Cancelar") } }
    )
}


private fun c3MonthLabel(key: String): String = runCatching { val parsed = SimpleDateFormat("yyyy-MM", Locale.ROOT).parse(key) ?: return key; SimpleDateFormat("MMMM yyyy", Locale("es")).format(parsed).replaceFirstChar { it.uppercase() } }.getOrDefault(key)

 
@Composable
private fun C3DocumentActionCard(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
        }
    }
}
