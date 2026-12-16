package com.empa.facturasrapidas

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.empa.facturasrapidas.data.local.C3BatchEntity
import com.empa.facturasrapidas.data.local.ClientEntity
import com.empa.facturasrapidas.data.local.InvoiceEntity
import com.empa.facturasrapidas.data.local.OfferEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun C3ListScreen(
    modifier: Modifier,
    batches: List<C3BatchEntity>,
    clients: List<ClientEntity>,
    onCreate: suspend (String, String, String) -> Unit,
    onOpen: (C3BatchEntity) -> Unit,
    onRename: (C3BatchEntity, String) -> Unit,
    onDelete: (C3BatchEntity) -> Unit
) {
    var showCreate by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<C3BatchEntity?>(null) }
    var deleting by remember { mutableStateOf<C3BatchEntity?>(null) }
    var searchText by remember { mutableStateOf("") }
    var selectedClientId by remember { mutableStateOf<String?>(null) }
    var dateFilter by remember { mutableStateOf("") }
    var clientFilterExpanded by remember { mutableStateOf(false) }
    var sortExpanded by remember { mutableStateOf(false) }
    var sortMode by remember { mutableStateOf("recent") }
    val createScope = rememberCoroutineScope()

    val recentBatches = remember(batches) { batches.sortedWith(compareByDescending<C3BatchEntity> { it.issueDate }.thenByDescending { it.number }).take(3) }
    val filteredBatches = remember(batches, clients, searchText, selectedClientId, dateFilter, sortMode) {
        val clientNames = clients.associate { it.id to it.name }
        val query = searchText.trim().lowercase()
        val filtered = batches.filter { batch ->
            val clientName = clientNames[batch.clientId].orEmpty()
            val matchesSearch = query.isBlank() || batch.name.lowercase().contains(query) ||
                batch.number.lowercase().contains(query) || clientName.lowercase().contains(query)
            val matchesClient = selectedClientId == null || batch.clientId == selectedClientId
            val matchesDate = dateFilter.isBlank() || batch.issueDate == dateFilter.trim()
            matchesSearch && matchesClient && matchesDate
        }
        when (sortMode) {
            "oldest" -> filtered.sortedWith(compareBy<C3BatchEntity> { it.issueDate }.thenBy { it.number })
            "name" -> filtered.sortedWith(compareBy<C3BatchEntity>(String.CASE_INSENSITIVE_ORDER) { it.name.ifBlank { it.number } }.thenBy { it.number })
            "number" -> filtered.sortedByDescending { it.number }
            else -> filtered.sortedWith(compareByDescending<C3BatchEntity> { it.issueDate }.thenByDescending { it.number })
        }
    }

    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(16.dp).padding(bottom = 76.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Comprobantes C3", style = MaterialTheme.typography.titleLarge)
                Text("Gestiona todos los listados de facturación desde un solo lugar.")
                Text("${batches.size} grupo(s) registrado(s)", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                label = { Text("Buscar por C3, nombre o cliente") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f)) {
                    OutlinedButton(onClick = { clientFilterExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(clients.firstOrNull { it.id == selectedClientId }?.name ?: "Todos los clientes", maxLines = 1)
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
                        Text(when (sortMode) {
                            "oldest" -> "Más antiguos"
                            "name" -> "Nombre A-Z"
                            "number" -> "Número"
                            else -> "Más recientes"
                        })
                    }
                    DropdownMenu(expanded = sortExpanded, onDismissRequest = { sortExpanded = false }) {
                        listOf("recent" to "Más recientes", "oldest" to "Más antiguos", "name" to "Nombre A-Z", "number" to "Número").forEach { (value, label) ->
                            DropdownMenuItem(text = { Text(label) }, onClick = { sortMode = value; sortExpanded = false })
                        }
                    }
                }
            }
            OutlinedTextField(
                value = dateFilter,
                onValueChange = { dateFilter = it },
                label = { Text("Filtrar por fecha (AAAA-MM-DD)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                trailingIcon = {
                    if (dateFilter.isNotBlank()) TextButton(onClick = { dateFilter = "" }) { Text("Limpiar") }
                }
            )
            if (dateFilter.isNotBlank() && !dateFilter.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
                Text("Escribe la fecha completa en formato AAAA-MM-DD.", color = MaterialTheme.colorScheme.error)
            }
            if (searchText.isNotBlank() || selectedClientId != null || dateFilter.isNotBlank()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${filteredBatches.size} resultado(s)", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = { searchText = ""; selectedClientId = null; dateFilter = ""; sortMode = "recent" }) { Text("Limpiar filtros") }
                }
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (searchText.isBlank() && selectedClientId == null && dateFilter.isBlank() && recentBatches.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Acceso rápido · Recientes", style = MaterialTheme.typography.titleMedium)
                            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(recentBatches, key = { "recent-${it.id}" }) { batch ->
                                    Card(Modifier.clickable { onOpen(batch) }) {
                                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(batch.name.ifBlank { batch.number }, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                            Text(clients.firstOrNull { it.id == batch.clientId }?.name.orEmpty(), maxLines = 1)
                                            Text(batch.issueDate, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("Abrir", color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (batches.isEmpty()) {
                    item { Text("Todavía no hay C3 creados. Pulsa + para crear el primero.") }
                } else if (filteredBatches.isEmpty()) {
                    item { Text("No se encontraron C3 con esos criterios. Prueba a cambiar la búsqueda o los filtros.") }
                } else {
                    item { Text("Todos los C3 · ${filteredBatches.size}", style = MaterialTheme.typography.titleMedium) }
                    items(filteredBatches, key = { it.id }) { batch ->
                        Card(Modifier.fillMaxWidth().clickable { onOpen(batch) }) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(batch.name.ifBlank { batch.number }, style = MaterialTheme.typography.titleMedium)
                                if (batch.name.isNotBlank()) Text(batch.number, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(clients.firstOrNull { it.id == batch.clientId }?.name ?: "Cliente no disponible")
                                Text("Fecha: ${batch.issueDate}")
                                Row {
                                    TextButton(onClick = { onOpen(batch) }) { Text("Abrir") }
                                    TextButton(onClick = { editing = batch }) { Text("Cambiar nombre") }
                                    TextButton(onClick = { deleting = batch }) { Text("Eliminar C3") }
                                }
                            }
                        }
                    }
                }
            }
        }
        FloatingActionButton(onClick = { showCreate = true }, modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)) {
            Icon(Icons.Default.Add, contentDescription = "Crear nuevo C3")
        }
    }
    if (showCreate) {
        var clientId by remember { mutableStateOf(clients.firstOrNull()?.id.orEmpty()) }
        var date by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())) }
        var name by remember { mutableStateOf("") }
        var clientMenu by remember { mutableStateOf(false) }
        var validation by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Nuevo comprobante C3") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.foundation.layout.Box {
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
                    OutlinedTextField(date, { date = it }, label = { Text("Fecha (AAAA-MM-DD)") }, modifier = Modifier.fillMaxWidth())
                    validation?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (clientId.isBlank() || clients.none { it.id == clientId }) validation = "Selecciona un cliente válido."
                    else if (!date.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) validation = "Introduce la fecha como AAAA-MM-DD."
                    else createScope.launch {
                        validation = "Guardando C3…"
                        runCatching { onCreate(clientId, date, name.trim()) }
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
    LazyColumn(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(batch.name.ifBlank { batch.number }, style = MaterialTheme.typography.titleLarge)
                if (batch.name.isNotBlank()) Text(batch.number, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Cliente: $clientName")
                Text("Fecha de emisión: ${batch.issueDate}")
                Row {
                    TextButton(onClick = onEditC3) { Text("Cambiar nombre") }
                    TextButton(onClick = { confirmDeleteGroup = true }) { Text("Eliminar grupo") }
                }
                Button(onClick = onNewInvoice, modifier = Modifier.fillMaxWidth()) { Text("Añadir factura a este C3") }
                OutlinedButton(onClick = onNewOffer, modifier = Modifier.fillMaxWidth()) { Text("Añadir oferta a este C3") }
                OutlinedButton(onClick = onPrint, enabled = invoices.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text("Imprimir facturas del C3 · PDF conjunto") }
                Text("Facturas incluidas: ${invoices.size}", style = MaterialTheme.typography.titleMedium)
                if (invoices.isEmpty()) Text("Este C3 todavía no contiene facturas.")
            }
        }
        items(invoices, key = { "invoice-${it.id}" }) { invoice ->
            Card(Modifier.fillMaxWidth().clickable { onOpenInvoice(invoice.id) }) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(invoice.number, style = MaterialTheme.typography.titleMedium)
                    Text("Factura · ${invoice.status} · Total: ${invoice.total}")
                    Row {
                        TextButton(onClick = { onOpenInvoice(invoice.id) }) { Text("Abrir") }
                        if (invoice.status == "BORRADOR") {
                            TextButton(onClick = { onEditInvoice(invoice.id) }) { Text("Editar") }
                            TextButton(onClick = { onDuplicateInvoice(invoice.id) }) { Text("Duplicar") }
                            TextButton(onClick = { onDeleteInvoice(invoice.id) }) { Text("Eliminar borrador") }
                        } else TextButton(onClick = { onDuplicateInvoice(invoice.id) }) { Text("Duplicar") }
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Ofertas incluidas: ${offers.size}", style = MaterialTheme.typography.titleMedium)
                if (offers.isEmpty()) Text("Este C3 todavía no contiene ofertas.")
            }
        }
        items(offers, key = { "offer-${it.id}" }) { offer ->
            Card(Modifier.fillMaxWidth().clickable { onOpenOffer(offer.id) }) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(offer.number, style = MaterialTheme.typography.titleMedium)
                    Text("Oferta · ${offer.status} · Total: ${offer.total}")
                    Row {
                        TextButton(onClick = { onOpenOffer(offer.id) }) { Text("Abrir") }
                        if (offer.status == "BORRADOR" && offer.convertedInvoiceId == null) {
                            TextButton(onClick = { onEditOffer(offer.id) }) { Text("Editar") }
                            TextButton(onClick = { onDuplicateOffer(offer.id) }) { Text("Duplicar") }
                            TextButton(onClick = { onDeleteOffer(offer.id) }) { Text("Eliminar borrador") }
                        } else TextButton(onClick = { onDuplicateOffer(offer.id) }) { Text("Duplicar") }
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
