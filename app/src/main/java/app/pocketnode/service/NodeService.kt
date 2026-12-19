package app.pocketnode.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import app.pocketnode.MainActivity
import app.pocketnode.core.Termux

/**
 * Foreground-сервис: пока он жив, Android не убивает приложение, а сеть («up») поднята.
 * Сами серверы крутятся в Termux, сервис только держит «узел» включённым и показывает уведомление.
 */
class NodeService : Service() {

    companion object {
        const val ACTION_STOP = "app.pocketnode.STOP"
        private const val CHANNEL = "node"

        @Volatile
        var active = false
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            Termux.run(this, "down")
            active = false
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "PocketNode", NotificationManager.IMPORTANCE_LOW)
        )
        val stop = PendingIntent.getService(
            this, 0,
            Intent(this, NodeService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val open = PendingIntent.getActivity(
            this, 1, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val notification = Notification.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_power_off)
            .setContentTitle("PocketNode включён")
            .setContentText("Узел в сети")
            .setContentIntent(open)
            .setOngoing(true)
            .addAction(Notification.Action.Builder(null, "Выключить", stop).build())
            .build()

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1, notification)
        }

        // Сеть поднимает главный экран (он показывает ссылку входа и ошибки), сервис только держит процесс живым.
        active = true
        return START_NOT_STICKY
    }
}
