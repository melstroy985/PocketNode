package app.pocketnode.core

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

/** Результат команды, выполненной в Termux. */
data class TermuxResult(
    val ok: Boolean,
    val out: String = "",
    val err: String = "",
    val code: Int? = null,
    val note: String? = null,
) {
    fun display(): String {
        val s = buildString {
            if (note != null) appendLine(note)
            if (out.isNotBlank()) append(out.trimEnd())
            if (err.isNotBlank()) {
                if (isNotEmpty()) appendLine()
                append(err.trimEnd())
            }
        }
        return s.ifBlank { if (ok) "(нет вывода)" else "(ошибка без текста)" }
    }
}

/**
 * Мост к Termux через официальный интент RUN_COMMAND.
 * Нужно: Termux с GitHub/F-Droid, allow-external-apps=true (ставит `pn setup`)
 * и разрешение «Запуск команд Termux» для этого приложения.
 */
object Termux {
    const val PKG = "com.termux"
    const val PERMISSION = "com.termux.permission.RUN_COMMAND"

    private const val HOME = "/data/data/com.termux/files/home"
    private const val BASH = "/data/data/com.termux/files/usr/bin/bash"
    const val PN = "$HOME/pocketnode/pn"

    private val ids = AtomicInteger(1)
    private val waiting = ConcurrentHashMap<Int, (TermuxResult) -> Unit>()

    fun installed(c: Context): Boolean = try {
        c.packageManager.getPackageInfo(PKG, 0)
        true
    } catch (_: Exception) {
        false
    }

    fun permissionGranted(c: Context): Boolean =
        c.checkSelfPermission(PERMISSION) == PackageManager.PERMISSION_GRANTED

    fun launch(c: Context) {
        c.packageManager.getLaunchIntentForPackage(PKG)?.let {
            it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            c.startActivity(it)
        }
    }

    /** Вызывается из ResultReceiver, когда Termux вернул результат. */
    internal fun deliver(id: Int, r: TermuxResult) {
        waiting.remove(id)?.invoke(r)
    }

    /** Запустить `pn <args>` и не ждать ответа. */
    fun run(c: Context, vararg args: String): Boolean =
        send(c, BASH, arrayOf(PN, *args), -1) == null

    /** Запустить `pn <args>` и дождаться вывода. */
    suspend fun exec(c: Context, vararg args: String, timeoutMs: Long = 60_000): TermuxResult =
        call(c, BASH, arrayOf(PN, *args), timeoutMs)

    /** Выполнить произвольную команду оболочки в Termux (ручной терминал). */
    suspend fun shell(c: Context, cmd: String, timeoutMs: Long = 60_000): TermuxResult =
        call(c, BASH, arrayOf("-c", cmd), timeoutMs)

    private suspend fun call(c: Context, path: String, argv: Array<String>, timeoutMs: Long): TermuxResult {
        val id = ids.getAndIncrement()
        val r = withTimeoutOrNull(timeoutMs) {
            suspendCancellableCoroutine<TermuxResult> { cont ->
                waiting[id] = { res -> if (cont.isActive) cont.resumeWith(Result.success(res)) }
                cont.invokeOnCancellation { waiting.remove(id) }
                val error = send(c, path, argv, id)
                if (error != null) {
                    waiting.remove(id)
                    cont.resumeWith(Result.success(TermuxResult(ok = false, note = error)))
                }
            }
        }
        if (r != null) return r
        waiting.remove(id)
        return TermuxResult(
            ok = false,
            note = "Termux не ответил за ${timeoutMs / 1000} с. Проверь: 1) в Termux выполнена установка («Установка» → команда); " +
                "2) приложению разрешён «Запуск команд Termux»; 3) для Termux отключена экономия батареи."
        )
    }

    /** Возвращает null при успехе или текст ошибки. */
    private fun send(c: Context, path: String, argv: Array<String>, id: Int): String? {
        if (!installed(c)) return "Termux не установлен"
        val i = Intent().apply {
            setClassName(PKG, "com.termux.app.RunCommandService")
            action = "com.termux.RUN_COMMAND"
            putExtra("com.termux.RUN_COMMAND_PATH", path)
            putExtra("com.termux.RUN_COMMAND_ARGUMENTS", argv)
            putExtra("com.termux.RUN_COMMAND_WORKDIR", HOME)
            putExtra("com.termux.RUN_COMMAND_BACKGROUND", true)
            if (id >= 0) {
                val back = Intent(c, ResultReceiver::class.java).putExtra(ResultReceiver.EXTRA_ID, id)
                val pi = PendingIntent.getBroadcast(
                    c, id, back,
                    PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                putExtra("com.termux.RUN_COMMAND_PENDING_INTENT", pi)
            }
        }
        return try {
            c.startForegroundService(i)
            null
        } catch (e: SecurityException) {
            "Нет разрешения «Запуск команд Termux». Открой настройки приложения PocketNode → Разрешения и включи его."
        } catch (e: Exception) {
            "Не удалось отправить команду в Termux: ${e.javaClass.simpleName}. Открой Termux один раз и повтори."
        }
    }
}
