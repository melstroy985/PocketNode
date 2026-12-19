package app.pocketnode.core

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Bundle

/** Принимает результат команды от Termux (PendingIntent). */
class ResultReceiver : BroadcastReceiver() {
    companion object {
        const val EXTRA_ID = "pn_id"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(EXTRA_ID, -1)
        if (id < 0) return
        val extras = intent.extras
        // Termux кладёт результат во вложенный Bundle "result". Если имя изменится, берём первый Bundle.
        val bundle: Bundle? = intent.getBundleExtra("result")
            ?: extras?.keySet()?.firstNotNullOfOrNull { k -> extras?.get(k) as? Bundle }

        if (bundle == null) {
            Termux.deliver(id, TermuxResult(ok = true, note = "Команда выполнена (Termux не вернул текст результата)"))
            return
        }
        val code = if (bundle.containsKey("exitCode")) bundle.getInt("exitCode") else null
        val errmsg = bundle.getString("errmsg").orEmpty()
        Termux.deliver(
            id,
            TermuxResult(
                ok = (code == null || code == 0) && errmsg.isBlank(),
                out = bundle.getString("stdout").orEmpty(),
                err = bundle.getString("stderr").orEmpty(),
                code = code,
                note = errmsg.ifBlank { null },
            )
        )
    }
}
