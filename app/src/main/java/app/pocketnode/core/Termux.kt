package app.pocketnode.core

import android.content.Context
import android.content.Intent

/**
 * Мост к Termux через официальный интент RUN_COMMAND.
 * Нужно: Termux из F-Droid/GitHub, allow-external-apps=true (ставит `pn setup`),
 * и разрешение «Запуск команд Termux» для этого приложения.
 */
object Termux {
    const val PKG = "com.termux"
    const val PERMISSION = "com.termux.permission.RUN_COMMAND"

    private const val HOME = "/data/data/com.termux/files/home"
    private const val BASH = "/data/data/com.termux/files/usr/bin/bash"
    private const val PN = "$HOME/pocketnode/pn"

    fun installed(c: Context): Boolean = try {
        c.packageManager.getPackageInfo(PKG, 0)
        true
    } catch (_: Exception) {
        false
    }

    fun launch(c: Context) {
        c.packageManager.getLaunchIntentForPackage(PKG)?.let { c.startActivity(it) }
    }

    /** Выполняет `pn <args>` в фоне, без открытия окна Termux. */
    fun run(c: Context, vararg args: String): Boolean {
        val i = Intent().apply {
            setClassName(PKG, "com.termux.app.RunCommandService")
            action = "com.termux.RUN_COMMAND"
            putExtra("com.termux.RUN_COMMAND_PATH", BASH)
            putExtra("com.termux.RUN_COMMAND_ARGUMENTS", arrayOf(PN, *args))
            putExtra("com.termux.RUN_COMMAND_WORKDIR", HOME)
            putExtra("com.termux.RUN_COMMAND_BACKGROUND", true)
        }
        return try {
            c.startForegroundService(i)
            true
        } catch (_: Exception) {
            false
        }
    }
}
