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

class TagViewModel(app: Application) : AndroidViewModel(app) {

    private val dao = AppDatabase.get(app).tagDao()

    val tags: StateFlow<List<TagRecord>> = dao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun save(parsed: NfcParser.ParsedTag) {
        viewModelScope.launch {
            dao.insert(
                TagRecord(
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

    fun delete(record: TagRecord) = viewModelScope.launch { dao.delete(record) }

    fun clear() = viewModelScope.launch { dao.clear() }
}
