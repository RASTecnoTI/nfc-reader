package com.example.nfcreader

import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.Tag
import android.nfc.tech.Ndef

/**
 * Lê uma [Tag] NFC e extrai as informações em formato legível.
 *
 * Observação: o UID retornado é o que o chip apresenta. O Android NÃO permite
 * "regravar" um UID em outro dispositivo via emulação (HCE) — isso é uma
 * limitação de projeto da plataforma, não deste app.
 */
object NfcParser {

    data class ParsedTag(
        val uid: String,
        val techList: String,
        val type: String,
        val content: String,
        val rawHex: String
    )

    fun bytesToHex(bytes: ByteArray): String =
        bytes.joinToString(":") { "%02X".format(it) }

    fun parse(tag: Tag): ParsedTag {
        val uid = bytesToHex(tag.id)
        val techList = tag.techList.joinToString(", ") { it.substringAfterLast('.') }

        var type = "Desconhecido"
        var content = "(sem dados NDEF)"
        var rawHex = ""

        val ndef = Ndef.get(tag)
        if (ndef != null) {
            type = ndef.type ?: "NDEF"
            try {
                ndef.connect()
                val msg: NdefMessage? = ndef.ndefMessage ?: ndef.cachedNdefMessage
                if (msg != null) {
                    content = msg.records.joinToString("\n") { describeRecord(it) }
                    rawHex = bytesToHex(msg.toByteArray())
                }
            } catch (e: Exception) {
                content = "Erro ao ler NDEF: ${e.message}"
            } finally {
                runCatching { ndef.close() }
            }
        }

        return ParsedTag(uid, techList, type, content, rawHex)
    }

    private fun describeRecord(record: NdefRecord): String = when {
        record.tnf == NdefRecord.TNF_WELL_KNOWN &&
            record.type.contentEquals(NdefRecord.RTD_TEXT) ->
            "Texto: " + decodeText(record)

        record.tnf == NdefRecord.TNF_WELL_KNOWN &&
            record.type.contentEquals(NdefRecord.RTD_URI) ->
            "URI: " + decodeUri(record)

        else -> "Payload: " + bytesToHex(record.payload)
    }

    private fun decodeText(record: NdefRecord): String {
        val payload = record.payload
        if (payload.isEmpty()) return ""
        val isUtf16 = (payload[0].toInt() and 0x80) != 0
        val langLen = payload[0].toInt() and 0x3F
        val charset = if (isUtf16) Charsets.UTF_16 else Charsets.UTF_8
        return String(payload, 1 + langLen, payload.size - 1 - langLen, charset)
    }

    private fun decodeUri(record: NdefRecord): String {
        val payload = record.payload
        if (payload.isEmpty()) return ""
        val prefixes = arrayOf(
            "", "http://www.", "https://www.", "http://", "https://",
            "tel:", "mailto:", "ftp://anonymous:anonymous@", "ftp://ftp.",
            "ftps://", "sftp://", "smb://", "nfs://", "ftp://", "dav://",
            "news:", "telnet://", "imap:", "rtsp://", "urn:", "pop:",
            "sip:", "sips:", "tftp:", "btspp://", "btl2cap://", "btgoep://",
            "tcpobex://", "irdaobex://", "file://", "urn:epc:id:",
            "urn:epc:tag:", "urn:epc:pat:", "urn:epc:raw:", "urn:epc:", "urn:nfc:"
        )
        val index = payload[0].toInt()
        val prefix = if (index in prefixes.indices) prefixes[index] else ""
        return prefix + String(payload, 1, payload.size - 1, Charsets.UTF_8)
    }
}
