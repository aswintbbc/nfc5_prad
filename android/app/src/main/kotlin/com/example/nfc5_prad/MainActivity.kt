package com.example.nfc5_prad

import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.NfcV
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel

class MainActivity : FlutterActivity(), NfcAdapter.ReaderCallback {

    private val CHANNEL = "nfc_v_channel"

    private var nfcAdapter: NfcAdapter? = null
    private lateinit var channel: MethodChannel

    @Volatile
    private var nfcBusy = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        nfcAdapter = NfcAdapter.getDefaultAdapter(this)
    }

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)
        channel = MethodChannel(
            flutterEngine.dartExecutor.binaryMessenger,
            CHANNEL
        )
    }

    // --------------------------------------------------
    // NFC READER MODE
    // --------------------------------------------------
    override fun onResume() {
        super.onResume()
        nfcAdapter?.enableReaderMode(
            this,
            this,
            NfcAdapter.FLAG_READER_NFC_V or
                    NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK,
            null
        )
    }

    override fun onPause() {
        super.onPause()
        nfcAdapter?.disableReaderMode(this)
    }

    // --------------------------------------------------
    // TAG DETECTED
    // --------------------------------------------------
    override fun onTagDiscovered(tag: Tag) {
        if (nfcBusy) return
        nfcBusy = true

        try {
            val result = mailboxSession(tag)

            Handler(Looper.getMainLooper()).post {
                channel.invokeMethod("onMailboxResult", result)
            }

        } catch (e: Exception) {
            Handler(Looper.getMainLooper()).post {
                channel.invokeMethod(
                    "onNfcError",
                    e.message ?: "Unknown NFC error"
                )
            }
        } finally {
            nfcBusy = false
        }
    }

    // --------------------------------------------------
    // FAST TRANSFER MODE – MAILBOX SESSION
    // --------------------------------------------------
    private fun mailboxSession(tag: Tag): Map<String, Any> {

    val nfcV = NfcV.get(tag) ?: throw Exception("NfcV not supported")
    val uid = tag.id // LSB first (Android already correct)

    try {
        nfcV.connect()

        // --------------------------------------------------
        // 1️⃣ ENABLE FAST TRANSFER MODE (STATIC REGISTER)
        // Write Configuration @0x0D → MB_MODE = 1
        // --------------------------------------------------
        val enableFtmCmd = byteArrayOf(
            0x22.toByte(),     // Addressed + High data rate
            0xA1.toByte(),     // Write Configuration
            *uid,
            0x0D,              // FTM register
            0x01               // MB_MODE = 1
        )

        checkOk(nfcV.transceive(enableFtmCmd), "FTM enable failed")

        // --------------------------------------------------
        // 2️⃣ ENABLE MAILBOX (DYNAMIC REGISTER)
        // Write Dynamic Configuration @0x0D → MB_EN = 1
        // --------------------------------------------------
        val enableMailboxCmd = byteArrayOf(
            0x22.toByte(),
            0xAE.toByte(),     // Write Dynamic Configuration
            *uid,
            0x0D,              // MB_CTRL_Dyn
            0x01               // MB_EN = 1
        )

        checkOk(nfcV.transceive(enableMailboxCmd), "Mailbox enable failed")

        // --------------------------------------------------
        // 3️⃣ WRITE MESSAGE TO MAILBOX
        // --------------------------------------------------
        val message = byteArrayOf(
            0xDE.toByte(),
            0xAD.toByte(),
            0xBE.toByte(),
            0xEF.toByte()
        )

        val writeMsgCmd = ByteArray(2 + uid.size + message.size)
        writeMsgCmd[0] = 0x22.toByte()
        writeMsgCmd[1] = 0xAA.toByte() // Write Message
        System.arraycopy(uid, 0, writeMsgCmd, 2, uid.size)
        System.arraycopy(message, 0, writeMsgCmd, 2 + uid.size, message.size)

        checkOk(nfcV.transceive(writeMsgCmd), "Mailbox write failed")

        // --------------------------------------------------
        // 4️⃣ READ MESSAGE LENGTH
        // --------------------------------------------------
        val readLenCmd = byteArrayOf(
            0x22.toByte(),
            0xAB.toByte(), // Read Message Length
            *uid
        )

        val lenResp = nfcV.transceive(readLenCmd)
        val msgLen = (lenResp[1].toInt() and 0xFF) + 1

        // --------------------------------------------------
        // 5️⃣ READ MESSAGE
        // --------------------------------------------------
        val readMsgCmd = byteArrayOf(
            0x22.toByte(),
            0xAC.toByte(), // Read Message
            *uid,
            0x00           // Offset
        )

        val readResp = nfcV.transceive(readMsgCmd)
        checkOk(readResp, "Mailbox read failed")

        val received = readResp
            .copyOfRange(1, 1 + msgLen)
            .map { it.toInt() and 0xFF }

        return mapOf(
            "sent" to message.map { it.toInt() and 0xFF },
            "received" to received,
            "length" to msgLen
        )

    } finally {
        try { nfcV.close() } catch (_: Exception) {}
    }
}

private fun checkOk(resp: ByteArray, error: String) {
    if (resp.isEmpty() || resp[0].toInt() != 0x00) {
        throw Exception("$error (status=${resp.firstOrNull()})")
    }
}

}
