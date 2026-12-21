package com.redirecto.app

import android.Manifest
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.format.DateFormat
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.GravityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private enum class ScreenPhase {
        CHECKING_PERMISSION,
        NEEDS_PERMISSION,
        PERMISSION_DENIED,
        PERMISSION_PERMANENTLY_DENIED,
        LOADING_CALLS,
        LOADED,
        ERROR,
    }

    private enum class PermissionState {
        GRANTED,
        NOT_REQUESTED,
        DENIED,
        PERMANENTLY_DENIED,
    }

    private val callLogPermissionRequestCode = 1001
    private val prefsName = "redirecto_prefs"
    private val keyRequestedCallLog = "requested_call_log"

    private val mainHandler = Handler(Looper.getMainLooper())
    private val ioExecutor = Executors.newSingleThreadExecutor()

    private lateinit var drawerLayout: DrawerLayout
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: CallHistoryAdapter
    private lateinit var stateScrollContainer: ScrollView
    private lateinit var stateIcon: ImageView
    private lateinit var statePulseDot: View
    private lateinit var stateTitle: TextView
    private lateinit var stateDescription: TextView
    private lateinit var statePrimaryButton: TextView
    private lateinit var stateSecondaryButton: TextView
    private lateinit var statusBanner: LinearLayout
    private lateinit var statusBannerText: TextView

    private var pulseAnimator: ObjectAnimator? = null
    private var dismissBannerRunnable: Runnable? = null
    private var activePopup: PopupWindow? = null

    private var phase: ScreenPhase = ScreenPhase.CHECKING_PERMISSION
    private var items: List<CallListItem> = emptyList()
    private var isFetching: Boolean = false
    private var isInitialCheck: Boolean = true
    private var baseTopBannerMarginPx: Int = 0
    private var baseRecyclerBottomPaddingPx: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        // Strictly light mode regardless of device theme.
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        drawerLayout = findViewById(R.id.drawerLayout)
        val topBar = findViewById<LinearLayout>(R.id.topBar)
        val drawerContent = findViewById<LinearLayout>(R.id.drawerContent)
        recyclerView = findViewById(R.id.callsRecyclerView)
        stateScrollContainer = findViewById(R.id.stateScrollContainer)
        stateIcon = findViewById(R.id.stateIcon)
        statePulseDot = findViewById(R.id.statePulseDot)
        stateTitle = findViewById(R.id.stateTitle)
        stateDescription = findViewById(R.id.stateDescription)
        statePrimaryButton = findViewById(R.id.statePrimaryButton)
        stateSecondaryButton = findViewById(R.id.stateSecondaryButton)
        statusBanner = findViewById(R.id.statusBanner)
        statusBannerText = findViewById(R.id.statusBannerText)

        val density = resources.displayMetrics.density
        val baseTopPad = (14f * density).toInt()
        val baseSidePad = (16f * density).toInt()
        val baseBottomPad = (14f * density).toInt()
        baseTopBannerMarginPx = (12f * density).toInt()
        baseRecyclerBottomPaddingPx = (24f * density).toInt()

        ViewCompat.setOnApplyWindowInsetsListener(drawerLayout) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            topBar.setPadding(
                baseSidePad + systemBars.left,
                baseTopPad + systemBars.top,
                baseSidePad + systemBars.right,
                baseBottomPad,
            )
            drawerContent.setPadding(
                systemBars.left,
                systemBars.top,
                0,
                systemBars.bottom,
            )
            recyclerView.setPadding(
                systemBars.left,
                0,
                systemBars.right,
                baseRecyclerBottomPaddingPx + systemBars.bottom,
            )
            val bannerLp = statusBanner.layoutParams as FrameLayout.LayoutParams
            bannerLp.topMargin = systemBars.top + baseTopBannerMarginPx
            bannerLp.leftMargin = baseSidePad + systemBars.left
            bannerLp.rightMargin = baseSidePad + systemBars.right
            statusBanner.layoutParams = bannerLp
            insets
        }

        // Top-left arrow button opens the sidebar drawer.
        findViewById<View>(R.id.menuButton).setOnClickListener {
            drawerLayout.openDrawer(GravityCompat.START)
        }

        findViewById<View>(R.id.drawerSettingsItem).setOnClickListener {
            drawerLayout.closeDrawer(GravityCompat.START)
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        findViewById<View>(R.id.drawerAboutItem).setOnClickListener {
            drawerLayout.closeDrawer(GravityCompat.START)
            startActivity(Intent(this, AboutActivity::class.java))
        }

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                        drawerLayout.closeDrawer(GravityCompat.START)
                    } else {
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                    }
                }
            },
        )

        adapter = CallHistoryAdapter(
            use24HourFormat = DateFormat.is24HourFormat(this),
            onCallClick = ::handleCallTap,
        )
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter
        recyclerView.itemAnimator = null

        renderPhase(ScreenPhase.CHECKING_PERMISSION)
    }

    override fun onResume() {
        super.onResume()
        syncPermissionAndLoad(initialCheck = isInitialCheck)
        isInitialCheck = false
    }

    override fun onPause() {
        activePopup?.dismiss()
        activePopup = null
        super.onPause()
    }

    override fun onDestroy() {
        activePopup?.dismiss()
        pulseAnimator?.cancel()
        dismissBannerRunnable?.let { mainHandler.removeCallbacks(it) }
        ioExecutor.shutdown()
        super.onDestroy()
    }

    private fun syncPermissionAndLoad(initialCheck: Boolean) {
        if (isFetching) return

        when (currentPermissionState()) {
            PermissionState.GRANTED -> loadCallLog(showFullLoader = items.isEmpty())
            PermissionState.PERMANENTLY_DENIED -> {
                items = emptyList()
                adapter.submitList(emptyList())
                renderPhase(ScreenPhase.PERMISSION_PERMANENTLY_DENIED)
            }

            PermissionState.DENIED -> {
                items = emptyList()
                adapter.submitList(emptyList())
                renderPhase(ScreenPhase.PERMISSION_DENIED)
            }

            PermissionState.NOT_REQUESTED -> {
                if (initialCheck || phase == ScreenPhase.CHECKING_PERMISSION) {
                    items = emptyList()
                    adapter.submitList(emptyList())
                    renderPhase(ScreenPhase.NEEDS_PERMISSION)
                }
            }
        }
    }

    private fun requestCallLogPermission() {
        if (hasCallLogPermission()) {
            loadCallLog(showFullLoader = true)
            return
        }

        markCallLogRequested()
        ActivityCompat.requestPermissions(
            this,
            arrayOf(Manifest.permission.READ_CALL_LOG),
            callLogPermissionRequestCode,
        )
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        if (requestCode == callLogPermissionRequestCode) {
            when {
                grantResults.isEmpty() -> {
                    items = emptyList()
                    adapter.submitList(emptyList())
                    renderPhase(ScreenPhase.PERMISSION_DENIED)
                }

                grantResults[0] == PackageManager.PERMISSION_GRANTED -> {
                    loadCallLog(showFullLoader = true)
                }

                currentPermissionState() == PermissionState.PERMANENTLY_DENIED -> {
                    items = emptyList()
                    adapter.submitList(emptyList())
                    renderPhase(ScreenPhase.PERMISSION_PERMANENTLY_DENIED)
                }

                else -> {
                    items = emptyList()
                    adapter.submitList(emptyList())
                    renderPhase(ScreenPhase.PERMISSION_DENIED)
                }
            }
            return
        }
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
    }

    private fun openAppSettings() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", packageName, null),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            showStatus("Could not open app settings.")
        }
    }

    private fun loadCallLog(showFullLoader: Boolean) {
        if (isFetching) return
        isFetching = true

        if (showFullLoader) {
            renderPhase(ScreenPhase.LOADING_CALLS)
        }

        val appContext = applicationContext
        ioExecutor.execute {
            try {
                val loadedItems = CallLogRepository.loadFlatItems(appContext)
                mainHandler.post {
                    if (isFinishing || isDestroyed) return@post
                    isFetching = false
                    items = loadedItems
                    adapter.submitList(loadedItems)
                    renderPhase(ScreenPhase.LOADED)
                }
            } catch (_: Exception) {
                mainHandler.post {
                    if (isFinishing || isDestroyed) return@post
                    isFetching = false
                    if (items.isEmpty()) {
                        renderPhase(ScreenPhase.ERROR)
                    } else {
                        renderPhase(ScreenPhase.LOADED)
                        showStatus("Could not refresh call history.")
                    }
                }
            }
        }
    }

    private fun handleCallTap(item: CallRowItem, anchor: View) {
        val phone = item.whatsAppPhone
        if (phone == null) {
            showStatus("Private or unknown numbers cannot be messaged on WhatsApp.")
            return
        }

        val installedApps = WhatsAppLauncher.getInstalledApps(this)
        val enabledApps = installedApps.filter { WhatsAppPreferences.isEnabled(this, it) }

        when (enabledApps.size) {
            0 -> showStatus(getString(R.string.toast_whatsapp_unavailable))
            1 -> launchWhatsApp(enabledApps.first(), phone)
            else -> showWhatsAppPopupMenu(anchor, phone)
        }
    }

    private fun launchWhatsApp(app: WhatsAppApp, internationalDigits: String) {
        val opened = WhatsAppLauncher.openChat(this, app, internationalDigits)
        if (!opened) {
            showStatus("Could not open ${app.label}.")
        }
    }

    /**
     * Shows a compact floating 2-button submenu right next to the tapped row,
     * flipping above the anchor if there isn't enough room near the bottom of the screen.
     */
    private fun showWhatsAppPopupMenu(anchor: View, internationalDigits: String) {
        activePopup?.dismiss()

        val contentView = LayoutInflater.from(this).inflate(R.layout.popup_whatsapp_menu, null)
        val popup = PopupWindow(
            contentView,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            true,
        ).apply {
            isOutsideTouchable = true
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            elevation = 8f * resources.displayMetrics.density
            setOnDismissListener { activePopup = null }
        }

        contentView.findViewById<View>(R.id.popupOptionWhatsApp).setOnClickListener {
            popup.dismiss()
            launchWhatsApp(WhatsAppApp.PERSONAL, internationalDigits)
        }

        contentView.findViewById<View>(R.id.popupOptionWhatsAppBusiness).setOnClickListener {
            popup.dismiss()
            launchWhatsApp(WhatsAppApp.BUSINESS, internationalDigits)
        }

        contentView.measure(
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
        )
        val popupWidth = contentView.measuredWidth
        val popupHeight = contentView.measuredHeight
        val density = resources.displayMetrics.density
        val gapPx = (6f * density).toInt()
        val screenHeight = resources.displayMetrics.heightPixels

        val anchorLocation = IntArray(2)
        anchor.getLocationOnScreen(anchorLocation)
        val spaceBelow = screenHeight - (anchorLocation[1] + anchor.height)

        val xOffset = anchor.width - popupWidth
        val yOffset = if (spaceBelow < popupHeight + (24f * density).toInt()) {
            -(anchor.height + popupHeight + gapPx)
        } else {
            gapPx
        }

        activePopup = popup
        popup.showAsDropDown(anchor, xOffset, yOffset)
    }

    private fun renderPhase(newPhase: ScreenPhase) {
        phase = newPhase

        if (newPhase == ScreenPhase.LOADED && items.isNotEmpty()) {
            stopPulse()
            stateScrollContainer.visibility = View.GONE
            recyclerView.visibility = View.VISIBLE
            return
        }

        recyclerView.visibility = View.GONE
        stateScrollContainer.visibility = View.VISIBLE

        when (newPhase) {
            ScreenPhase.CHECKING_PERMISSION,
            ScreenPhase.LOADING_CALLS,
            -> {
                stateIcon.visibility = View.GONE
                statePulseDot.visibility = View.VISIBLE
                startPulse()
                stateTitle.setText(R.string.loading_calls)
                stateDescription.visibility = View.GONE
                statePrimaryButton.visibility = View.GONE
                stateSecondaryButton.visibility = View.GONE
            }

            ScreenPhase.NEEDS_PERMISSION -> {
                showCardState(
                    iconRes = R.drawable.ic_phone,
                    titleRes = R.string.permission_title,
                    descriptionRes = R.string.permission_description,
                    primaryLabelRes = R.string.action_allow_access,
                    onPrimary = ::requestCallLogPermission,
                )
            }

            ScreenPhase.PERMISSION_DENIED -> {
                showCardState(
                    iconRes = R.drawable.ic_phone_off,
                    titleRes = R.string.permission_denied_title,
                    descriptionRes = R.string.permission_denied_description,
                    primaryLabelRes = R.string.action_try_again,
                    onPrimary = ::requestCallLogPermission,
                    secondaryLabelRes = R.string.action_open_settings,
                    onSecondary = ::openAppSettings,
                )
            }

            ScreenPhase.PERMISSION_PERMANENTLY_DENIED -> {
                showCardState(
                    iconRes = R.drawable.ic_settings,
                    titleRes = R.string.permission_permanent_title,
                    descriptionRes = R.string.permission_permanent_description,
                    primaryLabelRes = R.string.action_open_settings,
                    onPrimary = ::openAppSettings,
                    secondaryLabelRes = R.string.action_try_again,
                    onSecondary = ::requestCallLogPermission,
                )
            }

            ScreenPhase.ERROR -> {
                showCardState(
                    iconRes = R.drawable.ic_refresh,
                    titleRes = R.string.error_title,
                    descriptionRes = R.string.error_description,
                    primaryLabelRes = R.string.action_try_again,
                    onPrimary = { syncPermissionAndLoad(initialCheck = true) },
                )
            }

            ScreenPhase.LOADED -> {
                showCardState(
                    iconRes = R.drawable.ic_phone,
                    titleRes = R.string.empty_title,
                    descriptionRes = R.string.empty_description,
                )
            }
        }
    }

    private fun showCardState(
        iconRes: Int,
        titleRes: Int,
        descriptionRes: Int,
        primaryLabelRes: Int? = null,
        onPrimary: (() -> Unit)? = null,
        secondaryLabelRes: Int? = null,
        onSecondary: (() -> Unit)? = null,
    ) {
        stopPulse()
        statePulseDot.visibility = View.GONE
        stateIcon.visibility = View.VISIBLE
        stateIcon.setImageResource(iconRes)
        stateTitle.setText(titleRes)
        stateDescription.visibility = View.VISIBLE
        stateDescription.setText(descriptionRes)

        if (primaryLabelRes != null && onPrimary != null) {
            statePrimaryButton.visibility = View.VISIBLE
            statePrimaryButton.setText(primaryLabelRes)
            statePrimaryButton.setOnClickListener { onPrimary() }
        } else {
            statePrimaryButton.visibility = View.GONE
        }

        if (secondaryLabelRes != null && onSecondary != null) {
            stateSecondaryButton.visibility = View.VISIBLE
            stateSecondaryButton.setText(secondaryLabelRes)
            stateSecondaryButton.setOnClickListener { onSecondary() }
        } else {
            stateSecondaryButton.visibility = View.GONE
        }
    }

    private fun startPulse() {
        if (pulseAnimator?.isRunning == true) return
        pulseAnimator = ObjectAnimator.ofFloat(statePulseDot, View.ALPHA, 0.35f, 1.0f).apply {
            duration = 900L
            repeatMode = ValueAnimator.REVERSE
            repeatCount = ValueAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator()
            start()
        }
    }

    private fun stopPulse() {
        pulseAnimator?.cancel()
        pulseAnimator = null
        statePulseDot.alpha = 1.0f
    }

    private fun showStatus(message: String) {
        dismissBannerRunnable?.let { mainHandler.removeCallbacks(it) }
        statusBannerText.text = message
        statusBanner.visibility = View.VISIBLE

        val runnable = Runnable {
            statusBanner.visibility = View.GONE
        }
        dismissBannerRunnable = runnable
        mainHandler.postDelayed(runnable, 3000L)
    }

    private fun hasCallLogPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.READ_CALL_LOG,
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun wasCallLogRequestedBefore(): Boolean {
        return getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            .getBoolean(keyRequestedCallLog, false)
    }

    private fun markCallLogRequested() {
        getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(keyRequestedCallLog, true)
            .apply()
    }

    private fun currentPermissionState(): PermissionState {
        if (hasCallLogPermission()) return PermissionState.GRANTED
        if (!wasCallLogRequestedBefore()) return PermissionState.NOT_REQUESTED

        val canShowRationale = ActivityCompat.shouldShowRequestPermissionRationale(
            this,
            Manifest.permission.READ_CALL_LOG,
        )
        return if (canShowRationale) PermissionState.DENIED else PermissionState.PERMANENTLY_DENIED
    }
}
