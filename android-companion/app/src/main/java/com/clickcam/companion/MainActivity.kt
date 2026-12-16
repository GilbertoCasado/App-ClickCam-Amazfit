package com.clickcam.companion

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.MediaStore
import android.provider.Settings
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.slider.Slider

class MainActivity : AppCompatActivity() {

    private lateinit var serverStatusText: TextView
    private lateinit var accessibilityStatusText: TextView
    private lateinit var batteryStatusText: TextView
    private lateinit var toggleServerBtn: MaterialButton
    private lateinit var radioAuto: RadioButton
    private lateinit var radioFixed: RadioButton
    private lateinit var xLabel: TextView
    private lateinit var yLabel: TextView
    private lateinit var xSlider: Slider
    private lateinit var ySlider: Slider
    private lateinit var logText: TextView

    private val mainHandler = Handler(Looper.getMainLooper())

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        ClickCamForegroundService.start(this)
        refreshStatuses()
    }

    private val serviceStateListener: (Boolean) -> Unit = {
        mainHandler.post { refreshStatuses() }
    }

    private val eventListener: () -> Unit = {
        mainHandler.post { refreshLogs() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(buildUi())

        ClickCamForegroundService.addStateListener(serviceStateListener)
        ClickCamPrefs.addEventListener(eventListener)

        loadSettingsIntoUi()
        refreshStatuses()
        refreshLogs()
    }

    override fun onResume() {
        super.onResume()
        refreshStatuses()
        refreshLogs()
    }

    override fun onDestroy() {
        ClickCamForegroundService.removeStateListener(serviceStateListener)
        ClickCamPrefs.removeEventListener(eventListener)
        mainHandler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun buildUi(): ScrollView {
        val scroll = ScrollView(this).apply {
            isFillViewport = true
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(24), dp(16), dp(24))
        }

        val header = TextView(this).apply {
            text = "ClickCam Companion"
            textSize = 24f
            setTypeface(null, Typeface.BOLD)
        }
        val subtitle = TextView(this).apply {
            text = "Ponte local para disparar a câmera pelo Amazfit Bip 6 (127.0.0.1:${ClickCamPrefs.getPort(this@MainActivity)})"
            textSize = 14f
            setPadding(0, dp(4), 0, dp(16))
        }
        root.addView(header)
        root.addView(subtitle)

        // Card 1: Status e Controle
        val statusCard = createCard()
        val statusBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        statusBox.addView(sectionTitle("1. Status e Permissões"))

        serverStatusText = TextView(this).apply {
            textSize = 15f
            setPadding(0, dp(8), 0, dp(4))
        }
        accessibilityStatusText = TextView(this).apply {
            textSize = 15f
            setPadding(0, dp(2), 0, dp(4))
        }
        batteryStatusText = TextView(this).apply {
            textSize = 14f
            setPadding(0, dp(2), 0, dp(12))
        }

        toggleServerBtn = MaterialButton(this).apply {
            text = "Ligar Serviço"
            setOnClickListener {
                if (ClickCamForegroundService.isRunning) {
                    ClickCamForegroundService.stop(this@MainActivity)
                } else {
                    ensureNotificationPermissionAndStart()
                }
            }
        }
        val openAccBtn = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = "Abrir Acessibilidade"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }
        val batteryBtn = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = "Desativar Otimização de Bateria (HyperOS)"
            setOnClickListener { requestIgnoreBatteryOptimizations() }
        }

        statusBox.addView(serverStatusText)
        statusBox.addView(accessibilityStatusText)
        statusBox.addView(batteryStatusText)
        statusBox.addView(toggleServerBtn)
        statusBox.addView(openAccBtn)
        statusBox.addView(batteryBtn)
        statusCard.addView(statusBox)
        root.addView(statusCard)

        // Card 2: Modo de Disparo & Calibração
        val calibrationCard = createCard()
        val calBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        calBox.addView(sectionTitle("2. Disparo e Calibração"))

        radioAuto = RadioButton(this).apply {
            text = "Automático + Toque Fallback (Recomendado)"
        }
        radioFixed = RadioButton(this).apply {
            text = "Sempre tocar na posição calibrada"
        }
        val radioGroup = RadioGroup(this).apply {
            addView(radioAuto)
            addView(radioFixed)
            setPadding(0, dp(8), 0, dp(8))
            setOnCheckedChangeListener { _, checkedId ->
                val mode = if (checkedId == radioFixed.id) {
                    TriggerMode.FIXED_TAP
                } else {
                    TriggerMode.AUTO_THEN_TAP
                }
                ClickCamPrefs.setTriggerMode(this@MainActivity, mode)
            }
        }
        calBox.addView(radioGroup)

        xLabel = TextView(this).apply { textSize = 14f }
        xSlider = Slider(this).apply {
            valueFrom = 10f
            valueTo = 90f
            stepSize = 1f
            addOnChangeListener { _, value, fromUser ->
                if (fromUser) {
                    ClickCamPrefs.setTapCoordinates(this@MainActivity, value / 100f, ySlider.value / 100f)
                }
                xLabel.text = "Posição horizontal (X): ${value.toInt()}%"
            }
        }

        yLabel = TextView(this).apply { textSize = 14f }
        ySlider = Slider(this).apply {
            valueFrom = 10f
            valueTo = 95f
            stepSize = 1f
            addOnChangeListener { _, value, fromUser ->
                if (fromUser) {
                    ClickCamPrefs.setTapCoordinates(this@MainActivity, xSlider.value / 100f, value / 100f)
                }
                yLabel.text = "Posição vertical (Y): ${value.toInt()}%"
            }
        }

        val resetBtn = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = "Restaurar Padrão (50% / 86%)"
            setOnClickListener {
                ClickCamPrefs.resetTapCoordinates(this@MainActivity)
                loadSettingsIntoUi()
            }
        }

        val testBtn = MaterialButton(this).apply {
            text = "Testar Disparo (abre câmera e clica em 4s)"
            setOnClickListener { runSelfTest() }
        }

        calBox.addView(xLabel)
        calBox.addView(xSlider)
        calBox.addView(yLabel)
        calBox.addView(ySlider)
        calBox.addView(resetBtn)
        calBox.addView(testBtn)
        calibrationCard.addView(calBox)
        root.addView(calibrationCard)

        // Card 3: Log Recente
        val logCard = createCard()
        val logBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        logBox.addView(sectionTitle("3. Eventos Recentes"))
        logText = TextView(this).apply {
            textSize = 13f
            typeface = Typeface.MONOSPACE
            setPadding(0, dp(8), 0, 0)
        }
        logBox.addView(logText)
        logCard.addView(logBox)
        root.addView(logCard)

        scroll.addView(root)
        return scroll
    }

    private fun createCard(): MaterialCardView =
        MaterialCardView(this).apply {
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(16)
            }
            layoutParams = lp
            radius = dp(16).toFloat()
            cardElevation = dp(2).toFloat()
        }

    private fun sectionTitle(title: String): TextView =
        TextView(this).apply {
            text = title
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.START
        }

    private fun loadSettingsIntoUi() {
        val mode = ClickCamPrefs.getTriggerMode(this)
        if (mode == TriggerMode.FIXED_TAP) {
            radioFixed.isChecked = true
        } else {
            radioAuto.isChecked = true
        }

        val xPct = (ClickCamPrefs.getTapXPercent(this) * 100f).toInt().toFloat().coerceIn(10f, 90f)
        val yPct = (ClickCamPrefs.getTapYPercent(this) * 100f).toInt().toFloat().coerceIn(10f, 95f)
        xSlider.value = xPct
        ySlider.value = yPct
        xLabel.text = "Posição horizontal (X): ${xPct.toInt()}%"
        yLabel.text = "Posição vertical (Y): ${yPct.toInt()}%"
    }

    private fun refreshStatuses() {
        val running = ClickCamForegroundService.isRunning
        val port = ClickCamPrefs.getPort(this)
        serverStatusText.text = if (running) {
            "Servidor local: ATIVO em 127.0.0.1:$port"
        } else {
            "Servidor local: PARADO"
        }
        toggleServerBtn.text = if (running) "Desligar Serviço" else "Ligar Serviço"

        val accOn = ShutterAccessibilityService.isConnected()
        accessibilityStatusText.text = if (accOn) {
            "Acessibilidade: ATIVADA"
        } else {
            "Acessibilidade: DESATIVADA (toque abaixo para ativar)"
        }

        val pm = getSystemService(PowerManager::class.java)
        val ignoringBattery = pm?.isIgnoringBatteryOptimizations(packageName) == true
        batteryStatusText.text = if (ignoringBattery) {
            "Bateria em segundo plano: Sem restrições"
        } else {
            "Bateria: Restrição ativa (recomendado liberar no HyperOS)"
        }
    }

    private fun refreshLogs() {
        val events = ClickCamPrefs.getRecentEvents()
        logText.text = if (events.isEmpty()) {
            "Nenhum evento registrado ainda."
        } else {
            events.joinToString("\n")
        }
    }

    private fun ensureNotificationPermissionAndStart() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        ClickCamForegroundService.start(this)
        refreshStatuses()
    }

    private fun requestIgnoreBatteryOptimizations() {
        try {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
        } catch (_: Exception) {
            startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }

    private fun runSelfTest() {
        val service = ShutterAccessibilityService.instance
        if (service == null) {
            Toast.makeText(this, "Ative a Acessibilidade primeiro!", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            return
        }

        val cameraIntent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
        try {
            startActivity(cameraIntent)
        } catch (_: Exception) {
            Toast.makeText(this, "Abra o app de câmera manualmente em 4s", Toast.LENGTH_LONG).show()
        }

        ClickCamPrefs.appendEvent("Teste agendado para 4s...")
        mainHandler.postDelayed({
            val mode = ClickCamPrefs.getTriggerMode(this)
            val x = ClickCamPrefs.getTapXPercent(this)
            val y = ClickCamPrefs.getTapYPercent(this)
            val result = ShutterAccessibilityService.instance?.triggerShutter(mode, x, y)
            ClickCamPrefs.appendEvent(
                if (result?.ok == true) "Teste OK (${result.method})" else "Teste falhou"
            )
        }, 4000L)
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
