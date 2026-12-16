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
    val createScope = rememberCoroutineScope()
    Box(modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize().padding(16.dp).padding(bottom = 76.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("Comprobantes C3", style = MaterialTheme.typography.titleLarge)
                Text("Agrupa facturas y ofertas del mismo cliente y fecha.")
                Text("${batches.size} grupo(s) registrado(s)", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (batches.isEmpty()) Text("Todavía no hay C3 creados.")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(batches, key = { it.id }) { batch ->
                Card(Modifier.fillMaxWidth().clickable { onOpen(batch) }) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(batch.name.ifBlank { batch.number }, style = MaterialTheme.typography.titleMedium)
                        if (batch.name.isNotBlank()) Text(batch.number, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(clients.firstOrNull { it.id == batch.clientId }?.name.orEmpty())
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
