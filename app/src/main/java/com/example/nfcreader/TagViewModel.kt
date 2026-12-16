package com.example.nfcreader

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.nfcreader.data.AppDatabase
import com.example.nfcreader.data.TagRecord
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale

class TagViewModel(app: Application) : AndroidViewModel(app) {

    private val dao = AppDatabase.get(app).tagDao()

    val tags: StateFlow<List<TagRecord>> = dao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun save(parsed: NfcParser.ParsedTag, name: String) {
        viewModelScope.launch {
            dao.insert(
                TagRecord(
                    name = name.trim(),
                    uid = parsed.uid,
                    techList = parsed.techList,
                    type = parsed.type,
                    content = parsed.content,
                    rawHex = parsed.rawHex,
                    timestamp = System.currentTimeMillis()
                )
            )
        }
    }

    fun rename(record: TagRecord, newName: String) =
        viewModelScope.launch { dao.rename(record.id, newName.trim()) }

    fun delete(record: TagRecord) = viewModelScope.launch { dao.delete(record) }

    fun clear() = viewModelScope.launch { dao.clear() }

    /** Gera um JSON com todas as leituras salvas, para exportar/compartilhar. */
    fun exportJson(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.getDefault())
        val arr = JSONArray()
        tags.value.forEach { r ->
            arr.put(
                JSONObject()
                    .put("nome", r.name)
                    .put("uid", r.uid)
                    .put("tecnologias", r.techList)
                    .put("tipo", r.type)
                    .put("conteudo", r.content)
                    .put("ndefHex", r.rawHex)
                    .put("dataHora", fmt.format(java.util.Date(r.timestamp)))
            )
        }
        return JSONObject()
            .put("app", "NFC Reader")
            .put("totalLeituras", arr.length())
            .put("leituras", arr)
            .toString(2)
    }
}
