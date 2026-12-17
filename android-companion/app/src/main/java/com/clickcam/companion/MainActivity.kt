package com.clickcam.companion

import android.Manifest
import android.annotation.SuppressLint
import android.content.ContentUris
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.SensorManager
import android.media.MediaActionSound
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.Settings
import android.util.Size
import android.view.Gravity
import android.view.MotionEvent
import android.view.OrientationEventListener
import android.view.ScaleGestureDetector
import android.view.Surface
import android.view.View
import android.view.ViewOutlineProvider
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import com.google.android.material.button.MaterialButton
import com.google.android.material.slider.Slider
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.roundToInt

class MainActivity : AppCompatActivity() {

    private val amberColor = Color.parseColor("#F5B841")
    private val greenColor = Color.parseColor("#30D158")
    private val orangeColor = Color.parseColor("#FF9F0A")
    private val redColor = Color.parseColor("#FF3B30")
    private val pillDarkBg = Color.parseColor("#77000000")

    private lateinit var rootLayout: LinearLayout
    private lateinit var topBar: LinearLayout
    private lateinit var topDrawer: LinearLayout
    private lateinit var flashIconBtn: ImageButton
    private lateinit var timerBtn: FrameLayout
    private lateinit var timerIcon: ImageView
    private lateinit var timerBadge: TextView
    private lateinit var ratioBtn: TextView
    private lateinit var creditsPill: TextView
    private lateinit var drawerChevronBtn: ImageButton
    private lateinit var watchStatusBtn: ImageButton
    private lateinit var drawerGridBtn: MaterialButton
    private lateinit var drawerSoundBtn: MaterialButton
    private lateinit var drawerProBtn: MaterialButton
    private lateinit var drawerPrivacyBtn: MaterialButton
    private lateinit var drawerRewardBtn: MaterialButton
    private lateinit var drawerAdConsentBtn: MaterialButton
    private lateinit var drawerStatusText: TextView
    private lateinit var adBannerContainer: FrameLayout

    private lateinit var viewfinderContainer: FrameLayout
    private lateinit var viewfinderFrame: FrameLayout
    private lateinit var previewView: PreviewView
    private lateinit var gridOverlay: GridOverlayView
    private lateinit var focusRing: FocusRingView
    private lateinit var flashOverlay: View
    private lateinit var countdownOverlayText: TextView
    private lateinit var recordingTimerPill: TextView
    private lateinit var evBar: LinearLayout
    private lateinit var evValueText: TextView
    private lateinit var evSlider: Slider
    private lateinit var exposureBtn: ImageButton
    private lateinit var zoomCapsule: LinearLayout
    private lateinit var quickGridBtn: ImageButton

    private lateinit var bottomDeck: LinearLayout
    private lateinit var videoModeTab: LinearLayout
    private lateinit var videoModeIndicator: View
    private lateinit var videoModeText: TextView
    private lateinit var photoModeTab: LinearLayout
    private lateinit var photoModeIndicator: View
    private lateinit var photoModeText: TextView

    private lateinit var thumbnailView: ImageView
    private lateinit var shutterOuter: FrameLayout
    private lateinit var shutterInner: View
    private lateinit var shutterCountdownLabel: TextView
    private lateinit var flipBtn: ImageButton

    private lateinit var permissionOverlay: LinearLayout
    private lateinit var permissionMessage: TextView
    private lateinit var permissionActionBtn: MaterialButton

    private val mainHandler = Handler(Looper.getMainLooper())
    private val ioExecutor = Executors.newSingleThreadExecutor()

    private var cameraProvider: ProcessCameraProvider? = null
    private var imageCapture: ImageCapture? = null
    private var videoCapture: VideoCapture<Recorder>? = null
    private var activeRecording: Recording? = null
    private var camera: Camera? = null
    private var httpServer: LocalHttpServer? = null
    private var shutterSound: MediaActionSound? = null
    private var billingManager: BillingManager? = null
    private var consentManager: ConsentManager? = null
    private var rewardedAdManager: RewardedAdManager? = null
    private var mobileAdsInitialized = false
    private var adView: AdView? = null
    private var proPriceLabel: String? = null

    private var drawerExpanded = false
    private var evExpanded = false
    private var currentZoomRatio = 1.0f
    private var minZoomRatio = 1.0f
    private var maxZoomRatio = 4.0f
    private var zoomPresets = listOf(1.0f)

    private var phoneTimerRemaining = 0
    private var phoneTimerRunnable: Runnable? = null
    private var recordingStartMs = 0L
    private var recordingTickRunnable: Runnable? = null
    private var currentRotationSteps = 0
    private var currentTargetRotation = Surface.ROTATION_0
    private var orientationListener: OrientationEventListener? = null

    @Volatile
    private var cameraBound = false

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionOverlay.visibility = View.GONE
            startCamera()
        } else {
            showPermissionOverlay(permanentlyDenied = !shouldShowRequestPermissionRationale(Manifest.permission.CAMERA))
        }
        refreshAllUi()
    }

    private val audioPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        // Proceed with video recording whether audio was granted or denied (silent fallback)
        toggleVideoRecordingAsync {}
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        shutterSound = try {
            MediaActionSound().apply { load(MediaActionSound.SHUTTER_CLICK) }
        } catch (_: Exception) {
            null
        }

        setContentView(buildUi())
        setupOrientationListener()
        setupMonetization()
        refreshAllUi()
        loadLatestMediaThumbnail()

        if (hasCameraPermission()) {
            permissionOverlay.visibility = View.GONE
            startCamera()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    override fun onStart() {
        super.onStart()
        orientationListener?.enable()
        startLocalServer()
    }

    override fun onResume() {
        super.onResume()
        if (hasCameraPermission() && !cameraBound) {
            permissionOverlay.visibility = View.GONE
            startCamera()
        }
        adView?.resume()
        refreshAllUi()
        loadLatestMediaThumbnail()
    }

    override fun onPause() {
        adView?.pause()
        super.onPause()
    }

    override fun onStop() {
        orientationListener?.disable()
        if (activeRecording != null) {
            stopVideoRecording()
        }
        cancelPhoneTimer()
        stopLocalServer()
        super.onStop()
    }

    override fun onDestroy() {
        stopLocalServer()
        billingManager?.destroy()
        billingManager = null
        rewardedAdManager?.destroy()
        rewardedAdManager = null
        adView?.destroy()
        adView = null
        ioExecutor.shutdownNow()
        try {
            shutterSound?.release()
        } catch (_: Exception) {}
        shutterSound = null
        mainHandler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun buildUi(): FrameLayout {
        val outerFrame = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
        }

        rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        // 1. TOP BAR
        topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.BLACK)
            setPadding(dp(8), dp(8), dp(8), dp(6))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        flashIconBtn = createTopIconButton(R.drawable.ic_flash_off) {
            val next = ClickCamPrefs.getFlash(this).next()
            ClickCamPrefs.setFlash(this, next)
            applyFlashSetting(next)
            refreshTopBar()
        }

        timerBtn = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, dp(44), 1f)
            setOnClickListener {
                val next = ClickCamPrefs.getPhoneTimer(this@MainActivity).next()
                ClickCamPrefs.setPhoneTimer(this@MainActivity, next)
                refreshTopBar()
            }
        }
        timerIcon = ImageView(this).apply {
            setImageResource(R.drawable.ic_timer)
            layoutParams = FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER)
        }
        timerBadge = TextView(this).apply {
            textSize = 10f
            setTypeface(null, Typeface.BOLD)
            setTextColor(amberColor)
            gravity = Gravity.CENTER
            visibility = View.GONE
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.END
            ).apply {
                topMargin = dp(4)
                marginEnd = dp(10)
            }
        }
        timerBtn.addView(timerIcon)
        timerBtn.addView(timerBadge)

        ratioBtn = TextView(this).apply {
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, dp(44), 1f)
            setOnClickListener {
                val next = ClickCamPrefs.getAspectRatio(this@MainActivity).next()
                ClickCamPrefs.setAspectRatio(this@MainActivity, next)
                refreshTopBar()
                updateViewfinderBounds()
            }
        }

        creditsPill = TextView(this).apply {
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(4), dp(8), dp(4))
            background = pillDrawable(Color.parseColor("#22262E"), 12)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                dp(28)
            ).apply {
                marginStart = dp(4)
                marginEnd = dp(4)
            }
            setOnClickListener { showCreditsDialog(outOfCredits = false) }
        }

        drawerChevronBtn = createTopIconButton(R.drawable.ic_chevron_down) {
            toggleTopDrawer()
        }

        watchStatusBtn = createTopIconButton(R.drawable.ic_watch) {
            toggleTopDrawer()
        }

        topBar.addView(flashIconBtn)
        topBar.addView(timerBtn)
        topBar.addView(ratioBtn)
        topBar.addView(creditsPill)
        topBar.addView(drawerChevronBtn)
        topBar.addView(watchStatusBtn)
        rootLayout.addView(topBar)

        // Collapsible Top Drawer (Grid, Shutter Sound, Bip 6 Status)
        topDrawer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#141414"))
            setPadding(dp(16), dp(10), dp(16), dp(12))
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val drawerButtonsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        drawerGridBtn = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            textSize = 12f
            layoutParams = LinearLayout.LayoutParams(0, dp(42), 1f).apply { marginEnd = dp(8) }
            setOnClickListener {
                val next = !ClickCamPrefs.isGridEnabled(this@MainActivity)
                ClickCamPrefs.setGridEnabled(this@MainActivity, next)
                refreshGridUi()
                refreshDrawerUi()
            }
        }

        drawerSoundBtn = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            textSize = 12f
            layoutParams = LinearLayout.LayoutParams(0, dp(42), 1f)
            setOnClickListener {
                val next = !ClickCamPrefs.isShutterSoundEnabled(this@MainActivity)
                ClickCamPrefs.setShutterSoundEnabled(this@MainActivity, next)
                refreshDrawerUi()
            }
        }

        drawerButtonsRow.addView(drawerGridBtn)
        drawerButtonsRow.addView(drawerSoundBtn)

        val drawerStoreRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) }
        }

        drawerProBtn = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            textSize = 12f
            layoutParams = LinearLayout.LayoutParams(0, dp(42), 1.3f).apply { marginEnd = dp(8) }
            setOnClickListener { onRemoveAdsClicked() }
        }

        drawerPrivacyBtn = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = getString(R.string.drawer_privacy)
            textSize = 12f
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, dp(42), 1f)
            setOnClickListener { openPrivacyPolicy() }
        }

        drawerStoreRow.addView(drawerProBtn)
        drawerStoreRow.addView(drawerPrivacyBtn)

        drawerRewardBtn = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = getString(R.string.drawer_reward_btn, MonetizationConfig.REWARDED_AD_CREDITS)
            textSize = 12f
            setTextColor(amberColor)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(40)
            ).apply { topMargin = dp(8) }
            setOnClickListener { watchRewardedAdForCredits() }
        }

        drawerAdConsentBtn = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = getString(R.string.drawer_ad_options)
            textSize = 12f
            setTextColor(Color.WHITE)
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(40)
            ).apply { topMargin = dp(8) }
            setOnClickListener {
                consentManager?.showPrivacyOptionsForm(this@MainActivity) {
                    mainHandler.post {
                        if (!isDestroyed && !isFinishing) {
                            refreshDrawerUi()
                            refreshAdBannerVisibility()
                        }
                    }
                }
            }
        }

        drawerStatusText = TextView(this).apply {
            textSize = 12f
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, 0)
        }

        topDrawer.addView(drawerButtonsRow)
        topDrawer.addView(drawerStoreRow)
        topDrawer.addView(drawerRewardBtn)
        topDrawer.addView(drawerAdConsentBtn)
        topDrawer.addView(drawerStatusText)
        rootLayout.addView(topDrawer)

        // 2. VIEWFINDER CONTAINER
        viewfinderContainer = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
            addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
                post { updateViewfinderBounds() }
            }
        }

        viewfinderFrame = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
                Gravity.CENTER
            )
        }

        val scaleDetector = ScaleGestureDetector(
            this,
            object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
                override fun onScale(detector: ScaleGestureDetector): Boolean {
                    val cam = camera ?: return false
                    val nextZoom = (currentZoomRatio * detector.scaleFactor)
                        .coerceIn(minZoomRatio, maxZoomRatio)
                    cam.cameraControl.setZoomRatio(nextZoom)
                    currentZoomRatio = nextZoom
                    refreshZoomCapsule()
                    return true
                }
            }
        )

        previewView = PreviewView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
            var pinchActive = false
            setOnTouchListener { _, event ->
                scaleDetector.onTouchEvent(event)
                if (event.pointerCount > 1) {
                    pinchActive = true
                    return@setOnTouchListener true
                }
                if (event.action == MotionEvent.ACTION_UP) {
                    if (pinchActive) {
                        pinchActive = false
                        return@setOnTouchListener true
                    }
                    val cam = camera ?: return@setOnTouchListener false
                    focusRing.showAt(event.x, event.y)
                    val point = meteringPointFactory.createPoint(event.x, event.y)
                    val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF)
                        .setAutoCancelDuration(3, TimeUnit.SECONDS)
                        .build()
                    cam.cameraControl.startFocusAndMetering(action)
                }
                true
            }
        }
        viewfinderFrame.addView(previewView)

        gridOverlay = GridOverlayView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            visibility = View.GONE
        }
        viewfinderFrame.addView(gridOverlay)

        focusRing = FocusRingView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        viewfinderFrame.addView(focusRing)

        flashOverlay = View(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(Color.WHITE)
            alpha = 0f
            visibility = View.GONE
        }
        viewfinderFrame.addView(flashOverlay)

        countdownOverlayText = TextView(this).apply {
            textSize = 84f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            visibility = View.GONE
            setShadowLayer(12f, 0f, 4f, Color.BLACK)
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        }
        viewfinderFrame.addView(countdownOverlayText)

        recordingTimerPill = TextView(this).apply {
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            background = pillDrawable(Color.parseColor("#CCFF3B30"), 16)
            setPadding(dp(12), dp(5), dp(12), dp(5))
            visibility = View.GONE
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.CENTER_HORIZONTAL
            ).apply { topMargin = dp(14) }
        }
        viewfinderFrame.addView(recordingTimerPill)

        // Floating bottom overlay inside viewfinder (EV slider + [EV] [0.6 1x 2] [Grid])
        val viewfinderBottomOverlay = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(14), 0, dp(14), dp(14))
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM
            )
        }

        evBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = pillDrawable(Color.parseColor("#AA000000"), 20)
            setPadding(dp(14), dp(4), dp(14), dp(4))
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(10) }
        }
        evValueText = TextView(this).apply {
            text = "EV 0"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(amberColor)
            layoutParams = LinearLayout.LayoutParams(dp(56), LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        evSlider = Slider(this).apply {
            valueFrom = -4f
            valueTo = 4f
            stepSize = 1f
            value = 0f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            addOnChangeListener { _, value, fromUser ->
                val idx = value.roundToInt()
                evValueText.text = if (idx > 0) "EV +$idx" else "EV $idx"
                if (fromUser) {
                    camera?.cameraControl?.setExposureCompensationIndex(idx)
                    refreshFloatingButtons()
                }
            }
        }
        evBar.addView(evValueText)
        evBar.addView(evSlider)
        viewfinderBottomOverlay.addView(evBar)

        val floatingControlsRow = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(42)
            )
        }

        exposureBtn = ImageButton(this).apply {
            setImageResource(R.drawable.ic_exposure)
            background = circleDrawable(pillDarkBg)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setPadding(dp(9), dp(9), dp(9), dp(9))
            layoutParams = FrameLayout.LayoutParams(dp(40), dp(40), Gravity.START or Gravity.CENTER_VERTICAL)
            setOnClickListener {
                evExpanded = !evExpanded
                evBar.visibility = if (evExpanded) View.VISIBLE else View.GONE
                refreshFloatingButtons()
            }
        }

        zoomCapsule = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = pillDrawable(pillDarkBg, 20)
            setPadding(dp(4), dp(3), dp(4), dp(3))
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                dp(38),
                Gravity.CENTER
            )
        }

        quickGridBtn = ImageButton(this).apply {
            setImageResource(R.drawable.ic_grid)
            background = circleDrawable(pillDarkBg)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setPadding(dp(9), dp(9), dp(9), dp(9))
            layoutParams = FrameLayout.LayoutParams(dp(40), dp(40), Gravity.END or Gravity.CENTER_VERTICAL)
            setOnClickListener {
                val next = !ClickCamPrefs.isGridEnabled(this@MainActivity)
                ClickCamPrefs.setGridEnabled(this@MainActivity, next)
                refreshGridUi()
                refreshDrawerUi()
            }
        }

        floatingControlsRow.addView(exposureBtn)
        floatingControlsRow.addView(zoomCapsule)
        floatingControlsRow.addView(quickGridBtn)
        viewfinderBottomOverlay.addView(floatingControlsRow)
        viewfinderFrame.addView(viewfinderBottomOverlay)

        viewfinderContainer.addView(viewfinderFrame)
        rootLayout.addView(viewfinderContainer)

        // 3. BOTTOM DECK (Mode strip + Shutter row)
        bottomDeck = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundColor(Color.BLACK)
            setPadding(dp(20), dp(10), dp(20), dp(18))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val modeStrip = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(18) }
        }

        val (vTab, vInd, vTxt) = createModeTab(getString(R.string.mode_video)) { switchCaptureMode(CaptureMode.VIDEO) }
        videoModeTab = vTab
        videoModeIndicator = vInd
        videoModeText = vTxt

        val (pTab, pInd, pTxt) = createModeTab(getString(R.string.mode_photo)) { switchCaptureMode(CaptureMode.PHOTO) }
        photoModeTab = pTab
        photoModeIndicator = pInd
        photoModeText = pTxt

        modeStrip.addView(videoModeTab)
        modeStrip.addView(photoModeTab)
        bottomDeck.addView(modeStrip)

        val shutterRow = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(80)
            )
        }

        thumbnailView = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setBackgroundColor(Color.parseColor("#1C1C1E"))
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setRoundRect(0, 0, view.width, view.height, dp(12).toFloat())
                }
            }
            clipToOutline = true
            layoutParams = FrameLayout.LayoutParams(dp(50), dp(50), Gravity.START or Gravity.CENTER_VERTICAL).apply {
                marginStart = dp(10)
            }
            setOnClickListener { openLastMedia() }
        }

        val shutterRingBg = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.TRANSPARENT)
            setStroke(dp(3), Color.WHITE)
        }
        shutterOuter = FrameLayout(this).apply {
            background = shutterRingBg
            layoutParams = FrameLayout.LayoutParams(dp(76), dp(76), Gravity.CENTER)
            setOnClickListener { onPhoneShutterClicked() }
        }
        shutterInner = View(this).apply {
            layoutParams = FrameLayout.LayoutParams(dp(62), dp(62), Gravity.CENTER)
        }
        shutterCountdownLabel = TextView(this).apply {
            textSize = 22f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.BLACK)
            gravity = Gravity.CENTER
            visibility = View.GONE
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        }
        shutterOuter.addView(shutterInner)
        shutterOuter.addView(shutterCountdownLabel)

        flipBtn = ImageButton(this).apply {
            setImageResource(R.drawable.ic_flip_camera)
            background = circleDrawable(Color.parseColor("#262628"))
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setPadding(dp(12), dp(12), dp(12), dp(12))
            layoutParams = FrameLayout.LayoutParams(dp(50), dp(50), Gravity.END or Gravity.CENTER_VERTICAL).apply {
                marginEnd = dp(10)
            }
            setOnClickListener {
                animate().cancel()
                animate().rotationBy(180f).setDuration(250L).start()
                toggleLens()
            }
        }

        shutterRow.addView(thumbnailView)
        shutterRow.addView(shutterOuter)
        shutterRow.addView(flipBtn)
        bottomDeck.addView(shutterRow)

        adBannerContainer = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) }
        }
        bottomDeck.addView(adBannerContainer)
        rootLayout.addView(bottomDeck)

        outerFrame.addView(rootLayout)

        // Camera permission overlay
        permissionOverlay = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#F0000000"))
            setPadding(dp(28), dp(28), dp(28), dp(28))
            visibility = View.GONE
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        val permTitle = TextView(this).apply {
            text = getString(R.string.perm_camera_title)
            textSize = 22f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(10))
        }
        permissionMessage = TextView(this).apply {
            text = getString(R.string.perm_camera_rationale)
            textSize = 15f
            setTextColor(Color.parseColor("#CCCCCC"))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(20))
        }
        permissionActionBtn = MaterialButton(this).apply {
            text = getString(R.string.perm_camera_allow)
            setOnClickListener {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
        permissionOverlay.addView(permTitle)
        permissionOverlay.addView(permissionMessage)
        permissionOverlay.addView(permissionActionBtn)
        outerFrame.addView(permissionOverlay)

        ViewCompat.setOnApplyWindowInsetsListener(outerFrame) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            topBar.setPadding(dp(8), dp(6) + bars.top, dp(8), dp(6))
            bottomDeck.setPadding(dp(20), dp(10), dp(20), dp(14) + bars.bottom)
            insets
        }

        return outerFrame
    }

    private fun createTopIconButton(drawableRes: Int, onClick: () -> Unit): ImageButton =
        ImageButton(this).apply {
            setImageResource(drawableRes)
            setBackgroundColor(Color.TRANSPARENT)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setPadding(dp(10), dp(10), dp(10), dp(10))
            layoutParams = LinearLayout.LayoutParams(0, dp(44), 1f)
            setOnClickListener { onClick() }
        }

    private fun createModeTab(label: String, onClick: () -> Unit): Triple<LinearLayout, View, TextView> {
        val tab = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            minimumWidth = dp(76)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            setPadding(dp(18), dp(4), dp(18), dp(4))
            setOnClickListener { onClick() }
        }
        val indicator = View(this).apply {
            setBackgroundColor(amberColor)
            layoutParams = LinearLayout.LayoutParams(dp(18), dp(3)).apply {
                bottomMargin = dp(5)
            }
        }
        val text = TextView(this).apply {
            this.text = label
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            isSingleLine = true
            maxLines = 1
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        tab.addView(indicator)
        tab.addView(text)
        return Triple(tab, indicator, text)
    }

    private fun updateViewfinderBounds() {
        val cw = viewfinderContainer.width
        val ch = viewfinderContainer.height
        if (cw <= 0 || ch <= 0) return

        val ratio = ClickCamPrefs.getAspectRatio(this)
        val targetHeight = when (ratio) {
            AspectRatioMode.RATIO_4_3 -> (cw * 4f / 3f).roundToInt().coerceAtMost(ch)
            AspectRatioMode.RATIO_16_9 -> (cw * 16f / 9f).roundToInt().coerceAtMost(ch)
            AspectRatioMode.FULL -> ch
        }

        val lp = viewfinderFrame.layoutParams as FrameLayout.LayoutParams
        if (lp.width != cw || lp.height != targetHeight) {
            lp.width = cw
            lp.height = targetHeight
            lp.gravity = Gravity.CENTER
            viewfinderFrame.layoutParams = lp
        }
    }

    private fun toggleTopDrawer() {
        drawerExpanded = !drawerExpanded
        topDrawer.visibility = if (drawerExpanded) View.VISIBLE else View.GONE
        drawerChevronBtn.setImageResource(
            if (drawerExpanded) R.drawable.ic_chevron_up else R.drawable.ic_chevron_down
        )
        refreshDrawerUi()
    }

    private fun showPermissionOverlay(permanentlyDenied: Boolean) {
        permissionOverlay.visibility = View.VISIBLE
        if (permanentlyDenied) {
            permissionMessage.text = getString(R.string.perm_camera_denied)
            permissionActionBtn.text = getString(R.string.perm_open_settings)
            permissionActionBtn.setOnClickListener {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", packageName, null)
                }
                startActivity(intent)
            }
        } else {
            permissionMessage.text = getString(R.string.perm_camera_rationale)
            permissionActionBtn.text = getString(R.string.perm_camera_allow)
            permissionActionBtn.setOnClickListener {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }

    private fun hasCameraPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED

    private fun hasAudioPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    private fun startCamera() {
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener({
            try {
                cameraProvider = future.get()
                bindCameraUseCases()
            } catch (e: Exception) {
                cameraBound = false
                refreshAllUi()
                Toast.makeText(
                    this,
                    getString(R.string.toast_camera_open_error, e.message ?: ""),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun bindCameraUseCases() {
        val provider = cameraProvider ?: return
        val lens = ClickCamPrefs.getLens(this)
        val mode = ClickCamPrefs.getCaptureMode(this)
        val selector = if (lens == CameraLens.FRONT) {
            CameraSelector.DEFAULT_FRONT_CAMERA
        } else {
            CameraSelector.DEFAULT_BACK_CAMERA
        }

        val preview = Preview.Builder().build().also {
            it.surfaceProvider = previewView.surfaceProvider
        }

        provider.unbindAll()
        if (mode == CaptureMode.VIDEO) {
            val recorder = Recorder.Builder()
                .setQualitySelector(QualitySelector.from(Quality.HD))
                .build()
            val vc = VideoCapture.withOutput(recorder).apply {
                targetRotation = currentTargetRotation
            }
            videoCapture = vc
            imageCapture = null
            camera = provider.bindToLifecycle(this, selector, preview, vc)
        } else {
            val ic = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .setTargetRotation(currentTargetRotation)
                .setFlashMode(toCameraXFlash(ClickCamPrefs.getFlash(this)))
                .build()
            imageCapture = ic
            videoCapture = null
            camera = provider.bindToLifecycle(this, selector, preview, ic)
        }

        cameraBound = true
        syncCameraCapabilities()
        applyFlashSetting(ClickCamPrefs.getFlash(this))
        refreshAllUi()
    }

    private fun syncCameraCapabilities() {
        val cam = camera ?: return
        val zoomState = cam.cameraInfo.zoomState.value
        if (zoomState != null) {
            minZoomRatio = zoomState.minZoomRatio
            maxZoomRatio = zoomState.maxZoomRatio
            currentZoomRatio = zoomState.zoomRatio
            zoomPresets = ZoomPresetHelper.availablePresets(minZoomRatio, maxZoomRatio)
        } else {
            minZoomRatio = 1.0f
            maxZoomRatio = 4.0f
            currentZoomRatio = 1.0f
            zoomPresets = listOf(1.0f)
        }

        val expState = cam.cameraInfo.exposureState
        if (expState.isExposureCompensationSupported) {
            val range = expState.exposureCompensationRange
            evSlider.valueFrom = range.lower.toFloat()
            evSlider.valueTo = range.upper.toFloat()
            evSlider.value = expState.exposureCompensationIndex.toFloat()
                .coerceIn(range.lower.toFloat(), range.upper.toFloat())
            exposureBtn.visibility = View.VISIBLE
        } else {
            exposureBtn.visibility = View.INVISIBLE
            evBar.visibility = View.GONE
            evExpanded = false
        }
    }

    private fun toCameraXFlash(flash: FlashSetting): Int = when (flash) {
        FlashSetting.OFF -> ImageCapture.FLASH_MODE_OFF
        FlashSetting.AUTO -> ImageCapture.FLASH_MODE_AUTO
        FlashSetting.ON -> ImageCapture.FLASH_MODE_ON
        FlashSetting.TORCH -> ImageCapture.FLASH_MODE_OFF
    }

    private fun applyFlashSetting(flash: FlashSetting) {
        imageCapture?.flashMode = toCameraXFlash(flash)
        val cam = camera ?: return
        if (cam.cameraInfo.hasFlashUnit()) {
            cam.cameraControl.enableTorch(flash == FlashSetting.TORCH)
        }
    }

    private fun switchCaptureMode(targetMode: CaptureMode) {
        if (ClickCamPrefs.getCaptureMode(this) == targetMode) return
        if (activeRecording != null) {
            stopVideoRecording()
        }
        cancelPhoneTimer()
        ClickCamPrefs.setCaptureMode(this, targetMode)
        if (hasCameraPermission() && cameraProvider != null) {
            bindCameraUseCases()
        } else {
            refreshAllUi()
        }
    }

    private fun toggleLens(): String {
        if (activeRecording != null) {
            stopVideoRecording()
        }
        cancelPhoneTimer()
        val next = ClickCamPrefs.getLens(this).toggle()
        ClickCamPrefs.setLens(this, next)
        if (hasCameraPermission() && cameraProvider != null) {
            mainHandler.post {
                try {
                    bindCameraUseCases()
                } catch (e: Exception) {
                    Toast.makeText(
                        this,
                        getString(R.string.toast_lens_unavailable, e.message ?: ""),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
        refreshAllUi()
        return next.wireValue
    }

    private fun onPhoneShutterClicked() {
        if (phoneTimerRemaining > 0) {
            cancelPhoneTimer()
            return
        }

        val mode = ClickCamPrefs.getCaptureMode(this)
        val isStoppingVideo = mode == CaptureMode.VIDEO && activeRecording != null
        if (!CreditPolicy.canCapture(
                credits = ClickCamPrefs.getCredits(this),
                isPro = ClickCamPrefs.isAdsRemoved(this),
                isStoppingVideo = isStoppingVideo
            )
        ) {
            showCreditsDialog(outOfCredits = true)
            return
        }

        if (mode == CaptureMode.VIDEO) {
            if (activeRecording == null && !hasAudioPermission()) {
                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                return
            }
            toggleVideoRecordingAsync { res ->
                if (!res.ok) {
                    Toast.makeText(this, res.detail, Toast.LENGTH_SHORT).show()
                }
            }
            return
        }

        val timer = ClickCamPrefs.getPhoneTimer(this)
        if (timer == PhoneTimer.OFF) {
            capturePhotoAsync { res ->
                if (!res.ok) {
                    Toast.makeText(this, res.detail, Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            startPhoneCountdown(timer.seconds)
        }
    }

    private fun startPhoneCountdown(seconds: Int) {
        phoneTimerRemaining = seconds
        countdownOverlayText.text = seconds.toString()
        countdownOverlayText.visibility = View.VISIBLE
        shutterCountdownLabel.text = "✕"
        shutterCountdownLabel.visibility = View.VISIBLE

        val tick = object : Runnable {
            override fun run() {
                phoneTimerRemaining -= 1
                if (phoneTimerRemaining <= 0) {
                    countdownOverlayText.visibility = View.GONE
                    shutterCountdownLabel.visibility = View.GONE
                    phoneTimerRunnable = null
                    capturePhotoAsync { res ->
                        if (!res.ok) {
                            Toast.makeText(this@MainActivity, res.detail, Toast.LENGTH_SHORT).show()
                        }
                    }
                } else {
                    countdownOverlayText.text = phoneTimerRemaining.toString()
                    mainHandler.postDelayed(this, 1000L)
                }
            }
        }
        phoneTimerRunnable = tick
        mainHandler.postDelayed(tick, 1000L)
    }

    private fun cancelPhoneTimer() {
        phoneTimerRunnable?.let { mainHandler.removeCallbacks(it) }
        phoneTimerRunnable = null
        phoneTimerRemaining = 0
        countdownOverlayText.visibility = View.GONE
        shutterCountdownLabel.visibility = View.GONE
    }

    private fun startLocalServer() {
        if (httpServer?.isRunning() == true) return
        val port = ClickCamPrefs.getPort(this)
        val server = LocalHttpServer(
            port = port,
            isCameraReady = {
                hasCameraPermission() && cameraBound && (imageCapture != null || videoCapture != null)
            },
            getLens = { ClickCamPrefs.getLens(this).wireValue },
            getFlash = { ClickCamPrefs.getFlash(this).wireValue },
            getMode = { ClickCamPrefs.getCaptureMode(this).wireValue },
            isRecording = { activeRecording != null },
            getCredits = { ClickCamPrefs.getCredits(this) },
            isPro = { ClickCamPrefs.isAdsRemoved(this) },
            onShutterRequest = { triggerRemoteShutterSync() },
            onSwitchLensRequest = { toggleLens() }
        )
        try {
            server.start()
            httpServer = server
            refreshTopBar()
            refreshDrawerUi()
        } catch (e: Exception) {
            Toast.makeText(
                this,
                getString(R.string.toast_port_error, port, e.message ?: ""),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun stopLocalServer() {
        httpServer?.stop()
        httpServer = null
    }

    private fun triggerRemoteShutterSync(): CaptureResult {
        val latch = CountDownLatch(1)
        var outcome = CaptureResult(false, "timeout", getString(R.string.detail_capture_timeout))
        mainHandler.post {
            if (ClickCamPrefs.getCaptureMode(this) == CaptureMode.VIDEO) {
                toggleVideoRecordingAsync(fromRemote = true) { result ->
                    outcome = result
                    latch.countDown()
                }
            } else {
                capturePhotoAsync(fromRemote = true) { result ->
                    outcome = result
                    latch.countDown()
                }
            }
        }
        latch.await(8, TimeUnit.SECONDS)
        return outcome
    }

    private fun capturePhotoAsync(
        fromRemote: Boolean = false,
        onResult: (CaptureResult) -> Unit
    ) {
        if (!CreditPolicy.canCapture(
                credits = ClickCamPrefs.getCredits(this),
                isPro = ClickCamPrefs.isAdsRemoved(this)
            )
        ) {
            if (fromRemote) {
                Toast.makeText(
                    this,
                    getString(R.string.toast_no_credits_remote),
                    Toast.LENGTH_LONG
                ).show()
            } else {
                showCreditsDialog(outOfCredits = true)
            }
            onResult(CaptureResult(false, "no_credits", getString(R.string.detail_no_credits)))
            return
        }

        val capture = imageCapture
        if (!hasCameraPermission() || !cameraBound || capture == null) {
            onResult(CaptureResult(false, "camera_not_ready", getString(R.string.detail_camera_not_ready)))
            return
        }

        val displayName = CameraConfig.buildPhotoDisplayName()
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, CameraConfig.MEDIA_RELATIVE_PATH)
            }
        }

        val outputOptions = ImageCapture.OutputFileOptions.Builder(
            contentResolver,
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            contentValues
        ).build()

        playShutterEffect()

        capture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    ClickCamPrefs.consumeCreditIfNeeded(this@MainActivity)
                    val savedUri = outputFileResults.savedUri?.toString()
                    ClickCamPrefs.setLastSavedMedia(this@MainActivity, savedUri, "image/jpeg")
                    loadLatestMediaThumbnail()
                    refreshAllUi()
                    ClickCamPrefs.appendEvent("Foto salva ($displayName)")
                    onResult(
                        CaptureResult(
                            ok = true,
                            method = "camerax",
                            detail = getString(R.string.detail_photo_saved),
                            savedUri = savedUri
                        )
                    )
                }

                override fun onError(exception: ImageCaptureException) {
                    val msg = exception.message ?: "Erro desconhecido"
                    ClickCamPrefs.appendEvent("Erro CameraX: $msg")
                    onResult(
                        CaptureResult(
                            ok = false,
                            method = "camerax_error",
                            detail = msg
                        )
                    )
                }
            }
        )
    }

    @SuppressLint("MissingPermission")
    private fun toggleVideoRecordingAsync(
        fromRemote: Boolean = false,
        onResult: (CaptureResult) -> Unit
    ) {
        val current = activeRecording
        if (current != null) {
            stopVideoRecording()
            onResult(
                CaptureResult(
                    ok = true,
                    method = "camerax_video_stop",
                    detail = getString(R.string.detail_video_stopped),
                    savedUri = ClickCamPrefs.getLastSavedUri(this),
                    recording = false
                )
            )
            return
        }

        if (!CreditPolicy.canCapture(
                credits = ClickCamPrefs.getCredits(this),
                isPro = ClickCamPrefs.isAdsRemoved(this),
                isStoppingVideo = false
            )
        ) {
            if (fromRemote) {
                Toast.makeText(
                    this,
                    getString(R.string.toast_no_credits_remote),
                    Toast.LENGTH_LONG
                ).show()
            } else {
                showCreditsDialog(outOfCredits = true)
            }
            onResult(CaptureResult(false, "no_credits", getString(R.string.detail_no_credits)))
            return
        }

        val vc = videoCapture
        if (!hasCameraPermission() || !cameraBound || vc == null) {
            onResult(CaptureResult(false, "camera_not_ready", getString(R.string.detail_video_not_ready)))
            return
        }

        val displayName = CameraConfig.buildVideoDisplayName()
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, CameraConfig.MEDIA_RELATIVE_PATH)
            }
        }
        val outputOptions = MediaStoreOutputOptions.Builder(
            contentResolver,
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        ).setContentValues(contentValues).build()

        var pending = vc.output.prepareRecording(this, outputOptions)
        if (hasAudioPermission()) {
            pending = pending.withAudioEnabled()
        }

        activeRecording = pending.start(ContextCompat.getMainExecutor(this)) { event ->
            when (event) {
                is VideoRecordEvent.Start -> {
                    ClickCamPrefs.consumeCreditIfNeeded(this)
                    startRecordingTimer()
                    refreshAllUi()
                    refreshAdBannerVisibility()
                }
                is VideoRecordEvent.Finalize -> {
                    stopRecordingTimer()
                    activeRecording = null
                    refreshShutterButton()
                    refreshAdBannerVisibility()
                    if (!event.hasError()) {
                        val uriStr = event.outputResults.outputUri.toString()
                        ClickCamPrefs.setLastSavedMedia(this, uriStr, "video/mp4")
                        loadLatestMediaThumbnail()
                        Toast.makeText(this, getString(R.string.toast_video_saved), Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(
                            this,
                            getString(R.string.toast_video_error, event.error),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }

        onResult(
            CaptureResult(
                ok = true,
                method = "camerax_video_start",
                detail = getString(R.string.detail_video_started),
                recording = true
            )
        )
    }

    private fun stopVideoRecording() {
        try {
            activeRecording?.stop()
        } catch (_: Exception) {}
        activeRecording = null
        stopRecordingTimer()
        refreshShutterButton()
        refreshAdBannerVisibility()
    }

    private fun startRecordingTimer() {
        recordingStartMs = System.currentTimeMillis()
        recordingTimerPill.text = "● 00:00"
        recordingTimerPill.visibility = View.VISIBLE
        val tick = object : Runnable {
            override fun run() {
                val elapsedSec = ((System.currentTimeMillis() - recordingStartMs) / 1000L).toInt()
                val min = elapsedSec / 60
                val sec = elapsedSec % 60
                recordingTimerPill.text = String.format(Locale.US, "● %02d:%02d", min, sec)
                mainHandler.postDelayed(this, 500L)
            }
        }
        recordingTickRunnable = tick
        mainHandler.postDelayed(tick, 500L)
    }

    private fun stopRecordingTimer() {
        recordingTickRunnable?.let { mainHandler.removeCallbacks(it) }
        recordingTickRunnable = null
        recordingTimerPill.visibility = View.GONE
    }

    private fun playShutterEffect() {
        if (ClickCamPrefs.isShutterSoundEnabled(this)) {
            try {
                shutterSound?.play(MediaActionSound.SHUTTER_CLICK)
            } catch (_: Exception) {}
        }

        flashOverlay.visibility = View.VISIBLE
        flashOverlay.alpha = 0.85f
        flashOverlay.animate()
            .alpha(0f)
            .setDuration(180L)
            .withEndAction { flashOverlay.visibility = View.GONE }
            .start()
    }

    private fun loadLatestMediaThumbnail() {
        ioExecutor.execute {
            val savedUriStr = ClickCamPrefs.getLastSavedUri(this)
            var targetUri: Uri? = savedUriStr?.let { Uri.parse(it) }
            var mime = ClickCamPrefs.getLastSavedMime(this)

            if (targetUri == null) {
                val found = queryLatestClickCamImage()
                if (found != null) {
                    targetUri = found.first
                    mime = found.second
                    ClickCamPrefs.setLastSavedMedia(this, targetUri.toString(), mime)
                }
            }

            val bmp: Bitmap? = targetUri?.let { uri ->
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        contentResolver.loadThumbnail(uri, Size(160, 160), null)
                    } else {
                        contentResolver.openInputStream(uri)?.use { stream ->
                            BitmapFactory.decodeStream(stream)
                        }
                    }
                } catch (_: Exception) {
                    null
                }
            }

            mainHandler.post {
                if (bmp != null) {
                    thumbnailView.setImageBitmap(bmp)
                } else {
                    thumbnailView.setImageDrawable(null)
                }
            }
        }
    }

    private fun queryLatestClickCamImage(): Pair<Uri, String>? {
        return try {
            val projection = arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.MIME_TYPE
            )
            val sort = "${MediaStore.Images.Media.DATE_ADDED} DESC"
            contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                sort
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val id = cursor.getLong(0)
                    val mime = cursor.getString(1) ?: "image/jpeg"
                    val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
                    Pair(uri, mime)
                } else {
                    null
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun openLastMedia() {
        val lastUri = ClickCamPrefs.getLastSavedUri(this)
        val mime = ClickCamPrefs.getLastSavedMime(this)
        val intent = if (!lastUri.isNullOrBlank()) {
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(Uri.parse(lastUri), mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_VIEW, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        }
        try {
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(this, getString(R.string.toast_no_gallery), Toast.LENGTH_SHORT).show()
        }
    }

    private fun refreshAllUi() {
        mainHandler.post {
            refreshTopBar()
            refreshDrawerUi()
            refreshGridUi()
            refreshFloatingButtons()
            refreshZoomCapsule()
            refreshModeStrip()
            refreshShutterButton()
        }
    }

    private fun refreshTopBar() {
        val flash = ClickCamPrefs.getFlash(this)
        val flashIconRes = when (flash) {
            FlashSetting.OFF -> R.drawable.ic_flash_off
            FlashSetting.AUTO -> R.drawable.ic_flash_auto
            FlashSetting.ON -> R.drawable.ic_flash_on
            FlashSetting.TORCH -> R.drawable.ic_flash_torch
        }
        flashIconBtn.setImageResource(flashIconRes)
        flashIconBtn.setColorFilter(if (flash == FlashSetting.OFF) Color.WHITE else amberColor)

        val timer = ClickCamPrefs.getPhoneTimer(this)
        if (timer == PhoneTimer.OFF) {
            timerIcon.setColorFilter(Color.WHITE)
            timerBadge.visibility = View.GONE
        } else {
            timerIcon.setColorFilter(amberColor)
            timerBadge.text = "${timer.seconds}s"
            timerBadge.visibility = View.VISIBLE
        }

        val ratio = ClickCamPrefs.getAspectRatio(this)
        ratioBtn.text = ratio.label
        ratioBtn.setTextColor(if (ratio == AspectRatioMode.RATIO_4_3) Color.WHITE else amberColor)

        val isPro = ClickCamPrefs.isAdsRemoved(this)
        val credits = ClickCamPrefs.getCredits(this)
        creditsPill.text = CreditPolicy.formatBadgeLabel(credits, isPro)
        when {
            isPro -> creditsPill.setTextColor(greenColor)
            credits <= 0 -> creditsPill.setTextColor(redColor)
            else -> creditsPill.setTextColor(amberColor)
        }

        val ready = hasCameraPermission() && cameraBound && httpServer?.isRunning() == true
        watchStatusBtn.setColorFilter(if (ready) greenColor else orangeColor)
    }

    private fun refreshDrawerUi() {
        val gridOn = ClickCamPrefs.isGridEnabled(this)
        drawerGridBtn.text = getString(if (gridOn) R.string.drawer_grid_on else R.string.drawer_grid_off)
        drawerGridBtn.setTextColor(if (gridOn) amberColor else Color.WHITE)

        val soundOn = ClickCamPrefs.isShutterSoundEnabled(this)
        drawerSoundBtn.text = getString(if (soundOn) R.string.drawer_sound_on else R.string.drawer_sound_off)
        drawerSoundBtn.setTextColor(if (soundOn) amberColor else Color.WHITE)

        val ready = hasCameraPermission() && cameraBound && httpServer?.isRunning() == true
        val port = ClickCamPrefs.getPort(this)
        drawerStatusText.text = if (ready) {
            getString(R.string.status_watch_ready, port)
        } else {
            getString(R.string.status_waiting_camera)
        }
        drawerStatusText.setTextColor(if (ready) greenColor else orangeColor)

        val adsRemoved = ClickCamPrefs.isAdsRemoved(this)
        if (adsRemoved) {
            drawerProBtn.text = getString(R.string.drawer_pro_active)
            drawerProBtn.setTextColor(greenColor)
            drawerRewardBtn.visibility = View.GONE
        } else {
            drawerProBtn.text = proPriceLabel?.let {
                getString(R.string.drawer_pro_unlimited_price, it)
            } ?: getString(R.string.drawer_pro_unlimited)
            drawerProBtn.setTextColor(amberColor)
            drawerRewardBtn.visibility = View.VISIBLE
        }

        drawerAdConsentBtn.visibility =
            if (!adsRemoved && consentManager?.isPrivacyOptionsRequired == true) View.VISIBLE else View.GONE
    }

    private fun refreshGridUi() {
        val gridOn = ClickCamPrefs.isGridEnabled(this)
        gridOverlay.visibility = if (gridOn) View.VISIBLE else View.GONE
        quickGridBtn.setColorFilter(if (gridOn) amberColor else Color.WHITE)
    }

    private fun refreshFloatingButtons() {
        val evNonZero = evSlider.value.roundToInt() != 0
        exposureBtn.setColorFilter(if (evExpanded || evNonZero) amberColor else Color.WHITE)
    }

    private fun refreshZoomCapsule() {
        zoomCapsule.removeAllViews()
        val presets = zoomPresets
        val closestPreset = presets.minByOrNull { abs(it - currentZoomRatio) } ?: 1.0f

        presets.forEach { preset ->
            val isSelected = abs(preset - closestPreset) < 0.01f
            val displayZoom = if (isSelected && abs(currentZoomRatio - preset) >= 0.15f) {
                currentZoomRatio
            } else {
                preset
            }

            val chip = TextView(this).apply {
                text = ZoomPresetHelper.formatZoomLabel(displayZoom, isSelected)
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                gravity = Gravity.CENTER
                setTextColor(if (isSelected) amberColor else Color.WHITE)
                background = if (isSelected) circleDrawable(Color.parseColor("#55000000")) else null
                layoutParams = LinearLayout.LayoutParams(dp(34), dp(32)).apply {
                    marginStart = dp(2)
                    marginEnd = dp(2)
                }
                setOnClickListener {
                    camera?.cameraControl?.setZoomRatio(preset.coerceIn(minZoomRatio, maxZoomRatio))
                    currentZoomRatio = preset.coerceIn(minZoomRatio, maxZoomRatio)
                    refreshZoomCapsule()
                }
            }
            zoomCapsule.addView(chip)
        }
    }

    private fun refreshModeStrip() {
        val mode = ClickCamPrefs.getCaptureMode(this)
        val isPhoto = mode == CaptureMode.PHOTO

        photoModeIndicator.visibility = if (isPhoto) View.VISIBLE else View.INVISIBLE
        photoModeText.setTextColor(if (isPhoto) amberColor else Color.parseColor("#D1D1D6"))

        videoModeIndicator.visibility = if (!isPhoto) View.VISIBLE else View.INVISIBLE
        videoModeText.setTextColor(if (!isPhoto) amberColor else Color.parseColor("#D1D1D6"))
    }

    private fun refreshShutterButton() {
        val mode = ClickCamPrefs.getCaptureMode(this)
        val lp = shutterInner.layoutParams as FrameLayout.LayoutParams

        if (mode == CaptureMode.VIDEO) {
            if (activeRecording != null) {
                lp.width = dp(28)
                lp.height = dp(28)
                shutterInner.layoutParams = lp
                shutterInner.background = pillDrawable(redColor, 7)
            } else {
                lp.width = dp(60)
                lp.height = dp(60)
                shutterInner.layoutParams = lp
                shutterInner.background = circleDrawable(redColor)
            }
        } else {
            lp.width = dp(62)
            lp.height = dp(62)
            shutterInner.layoutParams = lp
            shutterInner.background = circleDrawable(Color.WHITE)
        }
    }

    private fun setupMonetization() {
        billingManager = BillingManager(this) { isPro, formattedPrice ->
            mainHandler.post {
                proPriceLabel = formattedPrice
                refreshAllUi()
                refreshAdBannerVisibility()
                if (isPro) {
                    Toast.makeText(this, getString(R.string.toast_pro_activated), Toast.LENGTH_SHORT).show()
                }
            }
        }.also { it.startConnection() }

        consentManager = ConsentManager(this)

        if (!ClickCamPrefs.isAdsRemoved(this)) {
            if (consentManager?.canRequestAds == true) {
                initializeMobileAdsAndLoadBanner()
            }
            consentManager?.gatherConsent(this) {
                mainHandler.post {
                    if (!isDestroyed && !isFinishing) {
                        refreshDrawerUi()
                        if (consentManager?.canRequestAds == true) {
                            initializeMobileAdsAndLoadBanner()
                        }
                        refreshAdBannerVisibility()
                    }
                }
            }
        }
        refreshAdBannerVisibility()
    }

    private fun initializeMobileAdsAndLoadBanner() {
        if (mobileAdsInitialized || ClickCamPrefs.isAdsRemoved(this)) return
        mobileAdsInitialized = true
        try {
            MobileAds.initialize(this) {}
            rewardedAdManager = RewardedAdManager().also { it.preload(this) }
            val banner = AdView(this).apply {
                adUnitId = BuildConfig.ADMOB_BANNER_ID
                setAdSize(AdSize.BANNER)
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.CENTER
                )
            }
            adBannerContainer.removeAllViews()
            adBannerContainer.addView(banner)
            adView = banner
            banner.loadAd(AdRequest.Builder().build())
        } catch (_: Exception) {
            adBannerContainer.visibility = View.GONE
        }
    }

    private fun refreshAdBannerVisibility() {
        val show = AdVisibilityPolicy.shouldShowAds(
            isAdsRemoved = ClickCamPrefs.isAdsRemoved(this),
            isRecordingVideo = activeRecording != null,
            canRequestAds = consentManager?.canRequestAds ?: true
        )
        if (show && adView != null) {
            adBannerContainer.visibility = View.VISIBLE
        } else {
            adBannerContainer.visibility = View.GONE
            if (ClickCamPrefs.isAdsRemoved(this)) {
                adView?.destroy()
                adView = null
                adBannerContainer.removeAllViews()
            }
        }
    }

    private fun showCreditsDialog(outOfCredits: Boolean) {
        if (ClickCamPrefs.isAdsRemoved(this)) {
            Toast.makeText(this, getString(R.string.toast_pro_already_unlimited), Toast.LENGTH_SHORT).show()
            return
        }
        val credits = ClickCamPrefs.getCredits(this)
        val title = if (outOfCredits) {
            getString(R.string.dialog_credits_empty_title)
        } else {
            getString(R.string.dialog_credits_title, credits)
        }
        val message = if (outOfCredits) {
            getString(R.string.dialog_credits_empty_msg, MonetizationConfig.REWARDED_AD_CREDITS)
        } else {
            getString(R.string.dialog_credits_msg, credits, MonetizationConfig.REWARDED_AD_CREDITS)
        }
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton(getString(R.string.dialog_credits_watch_btn, MonetizationConfig.REWARDED_AD_CREDITS)) { _, _ ->
                watchRewardedAdForCredits()
            }
            .setNeutralButton(getString(R.string.dialog_credits_pro_btn)) { _, _ ->
                onRemoveAdsClicked()
            }
            .setNegativeButton(getString(R.string.dialog_credits_later_btn), null)
            .show()
    }

    private fun watchRewardedAdForCredits() {
        if (ClickCamPrefs.isAdsRemoved(this)) {
            Toast.makeText(this, getString(R.string.toast_pro_already_unlimited), Toast.LENGTH_SHORT).show()
            return
        }
        if (consentManager?.canRequestAds == false) {
            Toast.makeText(
                this,
                getString(R.string.toast_accept_ad_options),
                Toast.LENGTH_LONG
            ).show()
            return
        }
        val mgr = rewardedAdManager ?: RewardedAdManager().also {
            rewardedAdManager = it
            it.preload(this)
        }
        mgr.show(
            activity = this,
            onRewardEarned = {
                val next = ClickCamPrefs.addRewardCredits(this)
                refreshAllUi()
                Toast.makeText(
                    this,
                    getString(R.string.toast_credits_added, MonetizationConfig.REWARDED_AD_CREDITS, next),
                    Toast.LENGTH_LONG
                ).show()
            },
            onUnavailable = {
                Toast.makeText(
                    this,
                    getString(R.string.toast_ad_loading),
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }

    private fun onRemoveAdsClicked() {
        if (ClickCamPrefs.isAdsRemoved(this)) {
            Toast.makeText(this, getString(R.string.toast_ads_already_removed), Toast.LENGTH_SHORT).show()
            return
        }
        val launched = billingManager?.launchPurchase(this) == true
        if (!launched) {
            Toast.makeText(
                this,
                getString(R.string.toast_billing_after_publish),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun openPrivacyPolicy() {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(MonetizationConfig.PRIVACY_POLICY_URL)))
        } catch (_: Exception) {
            Toast.makeText(this, getString(R.string.toast_no_browser), Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupOrientationListener() {
        orientationListener = object : OrientationEventListener(this, SensorManager.SENSOR_DELAY_NORMAL) {
            override fun onOrientationChanged(orientation: Int) {
                val steps = OrientationHelper.toRotationSteps(orientation) ?: return
                if (steps == currentRotationSteps) return
                currentRotationSteps = steps

                val surfaceRot = when (steps) {
                    90 -> Surface.ROTATION_90
                    180 -> Surface.ROTATION_180
                    270 -> Surface.ROTATION_270
                    else -> Surface.ROTATION_0
                }
                currentTargetRotation = surfaceRot
                imageCapture?.targetRotation = surfaceRot
                videoCapture?.targetRotation = surfaceRot

                val iconAngle = OrientationHelper.toIconRotationDegrees(steps)
                listOf(
                    flashIconBtn,
                    timerBtn,
                    ratioBtn,
                    watchStatusBtn,
                    exposureBtn,
                    quickGridBtn,
                    thumbnailView,
                    flipBtn
                ).forEach { view ->
                    view.animate().rotation(iconAngle).setDuration(200L).start()
                }
            }
        }
    }

    private fun circleDrawable(color: Int): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(color)
        }

    private fun pillDrawable(color: Int, radiusDp: Int): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(radiusDp).toFloat()
            setColor(color)
        }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
