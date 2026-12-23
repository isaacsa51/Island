package com.sameerasw.island

import android.animation.ObjectAnimator
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.animation.PathInterpolator
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.core.animation.doOnEnd
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.splashscreen.SplashScreenViewProvider
import com.sameerasw.island.ui.components.SplashLogoHandoff
import com.sameerasw.island.ui.navigation.IslandLink
import com.sameerasw.island.ui.navigation.IslandLinks
import com.sameerasw.island.ui.navigation.IslandNavigationViewModel
import com.sameerasw.island.ui.screens.IslandMainScreen
import com.sameerasw.island.ui.theme.IslandTheme
import com.sameerasw.island.viewmodels.IslandViewModel
import kotlinx.coroutines.delay

private const val SPLASH_LOGO_MIN_MS = 1_550L
private const val SPLASH_EXIT_MS = 850L

class MainActivity : ComponentActivity() {
    private val viewModel: IslandViewModel by viewModels()
    private val navigation: IslandNavigationViewModel by viewModels()
    private val splashLogo = SplashLogoHandoff()
    private var isReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashStart = SystemClock.uptimeMillis()
        val splashScreen = installSplashScreen()
        val splashMinMs = if (savedInstanceState == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) SPLASH_LOGO_MIN_MS else 0L
        super.onCreate(savedInstanceState)
        applyEdgeToEdge()
        splashScreen.setKeepOnScreenCondition { !isReady || SystemClock.uptimeMillis() - splashStart < splashMinMs }
        splashScreen.setOnExitAnimationListener(::exitSplash)
        if (savedInstanceState == null) openLink(intent)
        setContent {
            IslandTheme {
                CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                    IslandMainScreen(viewModel, navigation, splashLogo)
                }
                LaunchedEffect(Unit) {
                    delay(100)
                    isReady = true
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openLink(intent)
    }

    private fun openLink(intent: Intent) {
        // Recents delivers the old link again
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        val link = intent.data ?: return
        when (val target = IslandLinks.parse(link.scheme, link.host, link.pathSegments)) {
            is IslandLink.Config -> navigation.galleryConfigId = target.id
            is IslandLink.Setting -> navigation.pendingLink = target.path
            IslandLink.App -> Unit
            null -> Toast.makeText(this, R.string.link_unsupported, Toast.LENGTH_LONG).show()
        }
    }

    private fun applyEdgeToEdge() {
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
    }

    private fun exitSplash(provider: SplashScreenViewProvider) {
        val finish = {
            provider.remove()
            navigation.isSplashDone = true
            // Removing the splash can reset it
            applyEdgeToEdge()
        }
        // Some phones, like Samsung and Xiaomi ones, provide no icon view
        val icon = runCatching { provider.iconView }.getOrNull()
        val handedOff = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && icon != null &&
            splashLogo.animate(provider, icon, SPLASH_EXIT_MS, finish)
        if (handedOff) return
        ObjectAnimator.ofFloat(provider.view, "alpha", 1f, 0f).apply {
            interpolator = PathInterpolator(0.4f, 0f, 0.2f, 1f)
            duration = SPLASH_EXIT_MS
            doOnEnd { finish() }
            start()
        }
    }
}
