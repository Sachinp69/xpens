package com.xpens

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

data class Parsed(val amount: Double, val payee: String, val ref: String?)

object SmsParser {
    private val debit = Regex("(?i)\\b(debited|sent|paid|spent)\\b")
    private val skip = Regex("(?i)otp|declined|failed|request|received|credited to your|credited with")
    private val amt = Regex("(?i)(?:\\brs\\.?|\\binr|₹)\\s*([\\d,]+(?:\\.\\d{1,2})?)|debited\\s+by\\s+([\\d,]+(?:\\.\\d+)?)")
    private val ref = Regex("(?i)(?:ref(?:erence)?(?:\\s*no)?\\.?|upi)[\\s:.-]*(\\d{9,14})")
    private val vpa = Regex("(?i)[\\w.\\-]+@[a-z]{2,}")
    private val to = Regex("(?i)\\bto\\s+([A-Za-z0-9 &._\\-]{2,30}?)(?=\\s+(?:on\\b|ref|upi|via\\b|using\\b)|\\s*[(.]|$)")
    private val cr = Regex("(?i)[;,]\\s*([A-Za-z0-9 &._\\-]{2,30}?)\\s+credited")

    fun parse(s: String): Parsed? {
        if (!debit.containsMatchIn(s) || skip.containsMatchIn(s)) return null
        val m = amt.find(s) ?: return null
        val a = (m.groups[1]?.value ?: m.groups[2]?.value)?.replace(",", "")?.toDoubleOrNull() ?: return null
        val payee = vpa.find(s)?.value ?: to.find(s)?.groupValues?.get(1)?.trim() ?: cr.find(s)?.groupValues?.get(1)?.trim() ?: "Unknown"
        return Parsed(a, payee, ref.find(s)?.groupValues?.get(1))
    }
}

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val msgs = Telephony.Sms.Intents.getMessagesFromIntent(i)
        if (msgs.isEmpty()) return
        val p = SmsParser.parse(msgs.joinToString("") { it.messageBody ?: "" }) ?: return
        val ts = msgs[0].timestampMillis
        val pr = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val d = Db.get(c).dao()
                val cat = Categorizer.pick(d, p.payee)
                val id = d.insert(Txn(amount = p.amount, payee = p.payee, category = cat, ts = ts, ref = p.ref))
                if (id > 0 && cat == Categorizer.NONE) Notifier.ask(c, id, p, d.topCats(3))
            } finally {
                pr.finish()
            }
        }
    }
}

object Notifier {
    private const val CH = "tag"
    const val KEY = "new_cat"

    // Android shows at most 3 action buttons: 2 most-used categories + "+" (inline typing) on the far right.
    fun ask(c: Context, id: Long, p: Parsed, top: List<String>) {
        val nm = c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CH, "Tag payments", NotificationManager.IMPORTANCE_HIGH))
        val cats = (top + listOf("Food", "Utility", "Groceries", "Transport")).distinct().take(2)
        val b = NotificationCompat.Builder(c, CH)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("${p.amount.fmt()} to ${p.payee}")
            .setContentText("Pick a category, or + to type a new one")
            .setAutoCancel(true)
        cats.forEachIndexed { k, cat -> b.addAction(0, cat, pi(c, id, k, cat, false)) }
        val ri = RemoteInput.Builder(KEY).setLabel("New category").build()
        b.addAction(NotificationCompat.Action.Builder(0, "+", pi(c, id, 9, null, true)).addRemoteInput(ri).build())
        nm.notify(id.toInt(), b.build())
    }

    private fun pi(c: Context, id: Long, k: Int, cat: String?, mutable: Boolean): PendingIntent {
        val i = Intent(c, TagReceiver::class.java).putExtra("id", id)
        if (cat != null) i.putExtra("cat", cat)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            (if (mutable) PendingIntent.FLAG_MUTABLE else PendingIntent.FLAG_IMMUTABLE)
        return PendingIntent.getBroadcast(c, (id * 10 + k).toInt(), i, flags)
    }
}

class TagReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val id = i.getLongExtra("id", -1)
        val typed = RemoteInput.getResultsFromIntent(i)?.getCharSequence(Notifier.KEY)?.toString()
        val cat = (typed?.takeIf { it.isNotBlank() } ?: i.getStringExtra("cat"))
            ?.trim()?.replaceFirstChar { it.uppercase() }?.take(24)
        if (id < 0 || cat.isNullOrEmpty()) return
        val pr = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                Db.get(c).dao().setCat(id, cat)
                c.getSystemService(NotificationManager::class.java).cancel(id.toInt())
            } finally {
                pr.finish()
            }
        }
    }
}

object SmsImport {
    // Backfills from the inbox; duplicates are ignored by the DB's unique indexes.
    suspend fun run(c: Context, days: Int = 30): Int {
        val d = Db.get(c).dao()
        var n = 0
        val since = System.currentTimeMillis() - days * 86_400_000L
        c.contentResolver.query(
            Telephony.Sms.Inbox.CONTENT_URI, arrayOf("body", "date"), "date>?", arrayOf("$since"), "date ASC"
        )?.use { q ->
            while (q.moveToNext()) {
                val p = SmsParser.parse(q.getString(0) ?: continue) ?: continue
                val t = Txn(amount = p.amount, payee = p.payee, category = Categorizer.pick(d, p.payee), ts = q.getLong(1), ref = p.ref)
                if (d.insert(t) > 0) n++
            }
        }
        return n
    }
}
