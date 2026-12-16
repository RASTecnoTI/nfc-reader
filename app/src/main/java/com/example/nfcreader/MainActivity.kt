package com.example.nfcreader

import android.content.Intent
import android.nfc.NfcAdapter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.nfcreader.data.TagRecord
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val viewModel: TagViewModel by viewModels()
    private var nfcAdapter: NfcAdapter? = null

    private var lastScan by mutableStateOf<NfcParser.ParsedTag?>(null)
    private var statusMessage by mutableStateOf("Aproxime uma tag NFC da parte de trás do celular")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        nfcAdapter = NfcAdapter.getDefaultAdapter(this)

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val tags by viewModel.tags.collectAsState()
                    MainScreen(
                        status = statusMessage,
                        lastScan = lastScan,
                        nfcAvailable = nfcAdapter != null,
                        saved = tags,
                        onSave = { name ->
                            lastScan?.let {
                                viewModel.save(it, name)
                                lastScan = null
                                statusMessage = "Leitura salva. Aproxime outra tag."
                            }
                        },
                        onRename = viewModel::rename,
                        onClear = viewModel::clear,
                        onDelete = viewModel::delete,
                        onExport = { shareText(viewModel.exportJson()) }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        nfcAdapter?.enableReaderMode(
            this,
            { tag ->
                val parsed = NfcParser.parse(tag)
                runOnUiThread {
                    lastScan = parsed
                    statusMessage = "Tag lida! UID ${parsed.uid}"
                }
            },
            NfcAdapter.FLAG_READER_NFC_A or
                NfcAdapter.FLAG_READER_NFC_B or
                NfcAdapter.FLAG_READER_NFC_F or
                NfcAdapter.FLAG_READER_NFC_V or
                NfcAdapter.FLAG_READER_NO_PLATFORM_SOUNDS,
            null
        )
    }

    override fun onPause() {
        super.onPause()
        nfcAdapter?.disableReaderMode(this)
    }

    private fun shareText(text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Leituras NFC")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        startActivity(Intent.createChooser(intent, "Exportar leituras"))
    }
}

@Composable
fun MainScreen(
    status: String,
    lastScan: NfcParser.ParsedTag?,
    nfcAvailable: Boolean,
    saved: List<TagRecord>,
    onSave: (String) -> Unit,
    onRename: (TagRecord, String) -> Unit,
    onClear: () -> Unit,
    onDelete: (TagRecord) -> Unit,
    onExport: () -> Unit
) {
    var nameInput by remember { mutableStateOf("") }

    Column(
        Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text("NFC Reader", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))

        if (!nfcAvailable) {
            Text(
                "Este dispositivo não possui NFC (ou está desligado nas configurações).",
                color = MaterialTheme.colorScheme.error
            )
        }

        ElevatedCard(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(status, style = MaterialTheme.typography.bodyMedium)
                if (lastScan != null) {
                    Spacer(Modifier.height(8.dp))
                    TagDetails(lastScan)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Nome do cartão (opcional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = {
                        onSave(nameInput)
                        nameInput = ""
                    }) { Text("Salvar esta leitura") }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Leituras salvas (${saved.size})",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            if (saved.isNotEmpty()) {
                OutlinedButton(onClick = onExport) { Text("Exportar") }
                TextButton(onClick = onClear) { Text("Limpar tudo") }
            }
        }

        LazyColumn(Modifier.fillMaxSize()) {
            items(saved) { record -> SavedItem(record, onRename, onDelete) }
        }
    }
}

@Composable
private fun TagDetails(tag: NfcParser.ParsedTag) {
    Column {
        Field("UID", tag.uid)
        Field("Tecnologias", tag.techList)
        Field("Tipo", tag.type)
        Field("Conteúdo", tag.content)
        if (tag.rawHex.isNotEmpty()) Field("NDEF (hex)", tag.rawHex)
    }
}

@Composable
private fun SavedItem(
    record: TagRecord,
    onRename: (TagRecord, String) -> Unit,
    onDelete: (TagRecord) -> Unit
) {
    val fmt = remember { SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()) }
    var showRename by remember { mutableStateOf(false) }

    OutlinedCard(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Column(Modifier.padding(12.dp)) {
            if (record.name.isNotBlank()) {
                Text(
                    record.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    record.uid,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { showRename = true }) { Text("Renomear") }
                TextButton(onClick = { onDelete(record) }) { Text("Excluir") }
            }
            Text(fmt.format(Date(record.timestamp)), style = MaterialTheme.typography.labelSmall)
            Spacer(Modifier.height(4.dp))
            Text("${record.type} • ${record.techList}", style = MaterialTheme.typography.bodySmall)
            if (record.content.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(record.content, style = MaterialTheme.typography.bodySmall)
            }
        }
    }

    if (showRename) {
        var text by remember { mutableStateOf(record.name) }
        AlertDialog(
            onDismissRequest = { showRename = false },
            title = { Text("Nome do cartão") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Nome") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRename(record, text)
                    showRename = false
                }) { Text("Salvar") }
            },
            dismissButton = {
                TextButton(onClick = { showRename = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun Field(label: String, value: String) {
    Column(Modifier.padding(vertical = 2.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        Text(value, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
    }
}
