package com.example.nfcreader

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
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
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
                        onSave = {
                            lastScan?.let {
                                viewModel.save(it)
                                lastScan = null
                                statusMessage = "Leitura salva. Aproxime outra tag."
                            }
                        },
                        onClear = viewModel::clear,
                        onDelete = viewModel::delete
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
}

@Composable
fun MainScreen(
    status: String,
    lastScan: NfcParser.ParsedTag?,
    nfcAvailable: Boolean,
    saved: List<TagRecord>,
    onSave: () -> Unit,
    onClear: () -> Unit,
    onDelete: (TagRecord) -> Unit
) {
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
                    Button(onClick = onSave) { Text("Salvar esta leitura") }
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
                TextButton(onClick = onClear) { Text("Limpar tudo") }
            }
        }

        LazyColumn(Modifier.fillMaxSize()) {
            items(saved) { record -> SavedItem(record, onDelete) }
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
private fun SavedItem(record: TagRecord, onDelete: (TagRecord) -> Unit) {
    val fmt = remember { SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()) }
    OutlinedCard(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    record.uid,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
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
}

@Composable
private fun Field(label: String, value: String) {
    Column(Modifier.padding(vertical = 2.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        Text(value, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
    }
}
