package id.far.diqot.app

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.preferences.SettingsRepository
import id.far.diqot.core.preferences.ThemeMode
import id.far.diqot.feature.onboarding.DiqotOnboarding
import kotlinx.coroutines.launch

private const val StageSplash = 0
private const val StageOnboarding = 1
private const val StageApp = 2

/**
 * Akar aplikasi: Splash (selalu) → Onboarding + izin wajib (hanya instalasi baru) → konten aplikasi.
 * Alur masuk/keluar memakai fade halus; splash tidak diulang saat kembali dari onboarding.
 */
@Composable
fun DiqotRoot() {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val settingsRepository = remember { SettingsRepository(context) }
    val loadedSettings by settingsRepository.settingsFlow.collectAsState(initial = null)
    val onboardingDone by settingsRepository.onboardingDoneFlow.collectAsState(initial = null)
    var stage by rememberSaveable { mutableIntStateOf(StageSplash) }

    val darkTheme = when (loadedSettings?.appearance?.themeMode ?: ThemeMode.System) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }

    // Splash selalu berlatar jade → ikon status bar terang; layar lain mengikuti tema aplikasi.
    LaunchedEffect(stage, darkTheme) {
        val activity = context.findActivity() ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(activity.window, view)
        val lightIcons = if (stage == StageSplash) false else !darkTheme
        controller.isAppearanceLightStatusBars = lightIcons
        controller.isAppearanceLightNavigationBars = lightIcons
    }

    DiqotTheme(darkTheme = darkTheme) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DiqotTheme.colors.canvas),
        ) {
            AnimatedContent(
                targetState = stage,
                transitionSpec = {
                    fadeIn(tween(durationMillis = 420, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(tween(durationMillis = 320, easing = FastOutSlowInEasing))
                },
                label = "appStage",
                modifier = Modifier.fillMaxSize(),
            ) { currentStage ->
                when (currentStage) {
                    StageSplash -> DiqotSplashScreen(
                        dataReady = loadedSettings != null && onboardingDone != null,
                        onFinished = {
                            val done = onboardingDone
                            if (done != null) {
                                stage = if (done) StageApp else StageOnboarding
                            }
                        },
                    )

                    StageOnboarding -> DiqotOnboarding(
                        onFinished = {
                            scope.launch {
                                settingsRepository.setOnboardingDone(true)
                                stage = StageApp
                            }
                        },
                    )

                    else -> DiqotApp(
                        onReplayOnboarding = { stage = StageOnboarding },
                    )
                }
            }
            if (stage == StageApp) UpdatePrompt()
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
