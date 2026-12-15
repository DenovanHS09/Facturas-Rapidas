package com.empa.facturasrapidas

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.empa.facturasrapidas.data.local.C3BatchEntity
import com.empa.facturasrapidas.data.local.ClientEntity
import com.empa.facturasrapidas.data.local.InvoiceEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun C3ListScreen(
    modifier: Modifier,
    batches: List<C3BatchEntity>,
    clients: List<ClientEntity>,
    onCreate: (String, String) -> Unit,
    onOpen: (C3BatchEntity) -> Unit
) {
    var showCreate by remember { mutableStateOf(false) }
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("Comprobantes C3", style = MaterialTheme.typography.titleLarge)
                Text("Agrupa varias facturas del mismo cliente y fecha.")
            }
            Button(onClick = { showCreate = true }) { Text("Nuevo C3") }
        }
        if (batches.isEmpty()) Text("Todavía no hay C3 creados.")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(batches, key = { it.id }) { batch ->
                Card(Modifier.fillMaxWidth().clickable { onOpen(batch) }) {
                    Column(Modifier.padding(14.dp)) {
                        Text(batch.number, style = MaterialTheme.typography.titleMedium)
                        Text(clients.firstOrNull { it.id == batch.clientId }?.name.orEmpty())
                        Text("Fecha: ${batch.issueDate}")
                        Text("Abrir comprobante y gestionar sus facturas", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
    if (showCreate) {
        var clientId by remember { mutableStateOf(clients.firstOrNull()?.id.orEmpty()) }
        var date by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())) }
        var menu by remember { mutableStateOf(false) }
        var validation by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Nuevo comprobante C3") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { menu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(clients.firstOrNull { it.id == clientId }?.name ?: "Seleccionar cliente obligatorio")
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        clients.forEach { client ->
                            DropdownMenuItem(text = { Text(client.name) }, onClick = { clientId = client.id; menu = false })
                        }
                    }
                    OutlinedTextField(date, { date = it }, label = { Text("Fecha (AAAA-MM-DD)") }, modifier = Modifier.fillMaxWidth())
                    validation?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (clientId.isBlank()) validation = "Selecciona un cliente."
                    else if (!date.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) validation = "Introduce la fecha como AAAA-MM-DD."
                    else { showCreate = false; onCreate(clientId, date) }
                }) { Text("Crear C3") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
internal fun C3DetailScreen(
    modifier: Modifier,
    batch: C3BatchEntity,
    clientName: String,
    invoices: List<InvoiceEntity>,
    onOpen: (String) -> Unit,
    onNewInvoice: () -> Unit,
    onPrint: () -> Unit
) {
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(batch.number, style = MaterialTheme.typography.titleLarge)
        Text("Cliente: $clientName")
        Text("Fecha de emisión: ${batch.issueDate}")
        Button(onClick = onNewInvoice, modifier = Modifier.fillMaxWidth()) { Text("Añadir factura a este C3") }
        OutlinedButton(onClick = onPrint, enabled = invoices.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text("Imprimir C3 · PDF conjunto") }
        Text("Facturas incluidas: ${invoices.size}", style = MaterialTheme.typography.titleMedium)
        if (invoices.isEmpty()) Text("Este C3 todavía no contiene facturas.")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(invoices, key = { it.id }) { invoice ->
                Card(Modifier.fillMaxWidth().clickable { onOpen(invoice.id) }) {
                    Column(Modifier.padding(14.dp)) {
                        Text(invoice.number, style = MaterialTheme.typography.titleMedium)
                        Text("Estado: ${invoice.status} · Total: ${invoice.total}")
                        Text("Toca para consultar o editar el borrador.")
                    }
                }
            }
        }
    }
}
