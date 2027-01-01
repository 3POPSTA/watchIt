package com.popsta.watchit

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.core.view.ViewCompat
import androidx.lifecycle.lifecycleScope
import com.popsta.watchit.data.settings.AppLocale
import com.popsta.watchit.data.settings.AppSettingsStore
import com.popsta.watchit.data.settings.ThemeMode
import com.popsta.watchit.presentation.components.LocalIgnoreSafeAreas
import com.popsta.watchit.presentation.components.applyAppWindowChrome
import com.popsta.watchit.presentation.components.reassertHiddenBars
import com.popsta.watchit.presentation.components.withoutCutout
import com.popsta.watchit.presentation.navigation.AppNavigation
import com.popsta.watchit.presentation.navigation.DeepLinkRequest
import com.popsta.watchit.presentation.navigation.DeepLinks
import com.popsta.watchit.presentation.player.session.PlaybackSession
import com.popsta.watchit.presentation.shortcuts.AppShortcut
import com.popsta.watchit.presentation.shortcuts.ShortcutRequest
import com.popsta.watchit.presentation.tv.TvNavigation
import com.popsta.watchit.presentation.tv.rememberTvMode
import com.popsta.watchit.presentation.widget.ResumeRequest
import com.popsta.watchit.ui.theme.WatchItTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var appSettings: AppSettingsStore

    @Inject
    lateinit var playbackSession: PlaybackSession

    private var shortcutRequest by mutableStateOf<ShortcutRequest?>(null)
    private var deepLinkRequest by mutableStateOf<DeepLinkRequest?>(null)
    private var resumeRequest by mutableStateOf<ResumeRequest?>(null)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase, AppLocale.savedTag(newBase)))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Mirror the saved theme into AppCompat's night mode so the cold-start window
        // (DayNight theme) matches the Compose theme even with forced light/dark.
        // Runtime switches stay recompose-only; this is re-applied on every creation.
        androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(
            when (appSettings.current.themeMode) {
                ThemeMode.LIGHT -> androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO
                ThemeMode.DARK -> androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES
                ThemeMode.SYSTEM -> androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            }
        )

        // The window opens dark, the default theme. A light theme needs a light one, and AMOLED a
        // true black one; otherwise the dark page shows through during the first frame and in
        // transient gaps such as rotation.
        val startsDark = when (appSettings.current.themeMode) {
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
            ThemeMode.SYSTEM -> {
                val nightMode = resources.configuration.uiMode and
                    android.content.res.Configuration.UI_MODE_NIGHT_MASK
                nightMode == android.content.res.Configuration.UI_MODE_NIGHT_YES
            }
        }
        if (!startsDark) {
            window.setBackgroundDrawableResource(R.color.window_light)
        } else if (appSettings.current.amoledBlack) {
            window.setBackgroundDrawable(
                android.graphics.drawable.ColorDrawable(android.graphics.Color.BLACK)
            )
        }

        // First launch only; re-asking on every rotation while the user decides is a bug.
        if (savedInstanceState == null &&
            android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU
        ) {
            androidx.core.app.ActivityCompat.requestPermissions(
                this,
                arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                0
            )
        }

        // Cast loads its own module on the main thread; the first screen goes ahead of it.
        lifecycleScope.launch {
            delay(CAST_START_DELAY_MS)
            playbackSession.initCast()
        }
        AppShortcut.publish(this)
        // Only a fresh launch; a recreated activity already acted on its shortcut.
        if (savedInstanceState == null) handleLaunchIntent(intent)

        enableEdgeToEdge()

        // "Ignore safe areas": the camera cutout is reported as no inset to every Compose inset
        // reader below, so content can use the area beside a notch. Installed once; it reads the
        // live setting, so a toggle only needs a fresh dispatch. The bars are handled by hiding
        // them (applyAppWindowChrome), not here.
        ViewCompat.setOnApplyWindowInsetsListener(findViewById<View>(android.R.id.content)) { _, insets ->
            if (appSettings.current.ignoreSafeAreas) insets.withoutCutout() else insets
        }
        // Before the first frame, so the app does not open with bars that vanish a moment later.
        if (appSettings.current.ignoreSafeAreas) applyAppWindowChrome(window, ignoreSafeAreas = true)

        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            val settings by appSettings.settings.collectAsState()
            val ignoreSafeAreas = settings.ignoreSafeAreas
            // Only on a change: the initial state was applied above.
            var appliedSafeAreas by remember { mutableStateOf(ignoreSafeAreas) }
            LaunchedEffect(ignoreSafeAreas) {
                if (appliedSafeAreas == ignoreSafeAreas) return@LaunchedEffect
                appliedSafeAreas = ignoreSafeAreas
                applyAppWindowChrome(window, ignoreSafeAreas)
                ViewCompat.requestApplyInsets(window.decorView)
            }
            val tvMode = rememberTvMode()
            val amoled = settings.amoledBlack
            val darkTheme = if (tvMode) true else when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            CompositionLocalProvider(LocalIgnoreSafeAreas provides ignoreSafeAreas) {
            WatchItTheme(
                darkTheme = darkTheme,
                dynamicColor = if (tvMode) false else settings.dynamicColor,
                amoled = amoled,
                television = tvMode
            ) {
                // Most screens draw their own background without a Scaffold, so this root
                // Surface is what gives un-styled Text the theme's onBackground color.
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    if (tvMode) {
                        TvNavigation()
                    } else {
                        // Haptics off: every screen's ticks and taps go to a feedback that does nothing.
                        val haptics = if (settings.hapticsEnabled) LocalHapticFeedback.current else NoHapticFeedback
                        CompositionLocalProvider(LocalHapticFeedback provides haptics) {
                            AppNavigation(
                                windowSizeClass = windowSizeClass.widthSizeClass,
                                shortcutRequest = shortcutRequest,
                                onShortcutHandled = { shortcutRequest = null },
                                deepLinkRequest = deepLinkRequest,
                                onDeepLinkHandled = { deepLinkRequest = null },
                                resumeRequest = resumeRequest,
                                onResumeHandled = { resumeRequest = null }
                            )
                        }
                    }
                }
            }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        // A dialog, sheet, the keyboard or recents brought the bars back; put them away again.
        if (hasFocus && appSettings.current.ignoreSafeAreas) reassertHiddenBars(window)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        AppShortcut.from(intent)?.let { shortcutRequest = ShortcutRequest(it) }
        DeepLinks.from(intent)?.let { deepLinkRequest = it }
        ResumeRequest.from(intent)?.let { resumeRequest = it }
        if (DeepLinks.isUnrecognisedShare(intent)) {
            Toast.makeText(this, getString(R.string.er_tmdb_links), Toast.LENGTH_LONG).show()
        }
    }

    /** While casting, the volume keys change the TV's volume rather than the phone's. */
    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        val up = when (event.keyCode) {
            android.view.KeyEvent.KEYCODE_VOLUME_UP -> true
            android.view.KeyEvent.KEYCODE_VOLUME_DOWN -> false
            else -> return super.dispatchKeyEvent(event)
        }
        if (!playbackSession.castStatus.value.isCasting) return super.dispatchKeyEvent(event)
        if (event.action == android.view.KeyEvent.ACTION_DOWN) playbackSession.adjustCastVolume(up)
        return true
    }
}

private const val CAST_START_DELAY_MS = 1_200L

/** Haptics turned off in Settings: feedback that does nothing. */
private object NoHapticFeedback : HapticFeedback {
    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) = Unit
}
