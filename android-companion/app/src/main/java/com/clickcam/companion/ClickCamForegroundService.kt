package com.clickcam.companion

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

class ClickCamForegroundService : Service() {

    private var httpServer: LocalHttpServer? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        startServerIfNeeded()
        return START_STICKY
    }

    private fun startServerIfNeeded() {
        if (httpServer?.isRunning() == true) {
            notifyStateChanged(true)
            return
        }

        val port = ClickCamPrefs.getPort(this)
        val server = LocalHttpServer(
            port = port,
            isAccessibilityEnabled = { ShutterAccessibilityService.isConnected() },
            getCurrentMode = { ClickCamPrefs.getTriggerMode(this).wireValue },
            onShutterRequest = {
                val service = ShutterAccessibilityService.instance
                if (service == null) {
                    ClickCamPrefs.appendEvent("Disparo recusado: acessibilidade off")
                    ShutterResult(false, "accessibility_off", "Acessibilidade desativada")
                } else {
                    val mode = ClickCamPrefs.getTriggerMode(this)
                    val x = ClickCamPrefs.getTapXPercent(this)
                    val y = ClickCamPrefs.getTapYPercent(this)
                    val result = service.triggerShutter(mode, x, y)
                    ClickCamPrefs.appendEvent(
                        if (result.ok) "Foto (${result.method})" else "Falha: ${result.detail}"
                    )
                    result
                }
            }
        )

        try {
            server.start()
            httpServer = server
            notifyStateChanged(true)
            ClickCamPrefs.appendEvent("Servidor ativo em 127.0.0.1:$port")
        } catch (e: Exception) {
            ClickCamPrefs.appendEvent("Erro ao abrir porta $port: ${e.message}")
            notifyStateChanged(false)
            stopSelf()
        }
    }

    override fun onDestroy() {
        httpServer?.stop()
        httpServer = null
        notifyStateChanged(false)
        ClickCamPrefs.appendEvent("Servidor parado")
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "ClickCam Serviço Local",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Mantém a ponte local ativa para o Amazfit Bip 6"
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        val openPending = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = Intent(this, ClickCamForegroundService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_camera_tile)
            .setContentTitle("ClickCam ativo")
            .setContentText("Aguardando comandos do Amazfit Bip 6")
            .setOngoing(true)
            .setContentIntent(openPending)
            .addAction(0, "Parar", stopPending)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "clickcam_service_channel"
        private const val NOTIFICATION_ID = 1001
        const val ACTION_STOP = "com.clickcam.companion.STOP"

        @Volatile
        var isRunning: Boolean = false
            private set

        private val stateListeners = mutableSetOf<(Boolean) -> Unit>()

        private fun notifyStateChanged(running: Boolean) {
            isRunning = running
            val snapshot = synchronized(stateListeners) { stateListeners.toList() }
            snapshot.forEach { it.invoke(running) }
        }

        fun addStateListener(listener: (Boolean) -> Unit) {
            synchronized(stateListeners) { stateListeners.add(listener) }
        }

        fun removeStateListener(listener: (Boolean) -> Unit) {
            synchronized(stateListeners) { stateListeners.remove(listener) }
        }

        fun start(context: Context) {
            val intent = Intent(context, ClickCamForegroundService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, ClickCamForegroundService::class.java)
            context.stopService(intent)
        }
    }
}
