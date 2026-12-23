package id.far.diqot.feature.onboarding

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotPrimaryButton
import kotlinx.coroutines.delay

/**
 * Intro first-install: 3 halaman fitur (boleh dilewati) lalu 3 langkah izin wajib yang tidak
 * bisa dilewati — Lokasi, Notifikasi, dan Alarm tepat waktu. Setelah semua diberikan,
 * [onFinished] dipanggil agar flag onboarding tersimpan dan aplikasi terbuka.
 */
@Composable
fun DiqotOnboarding(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = DiqotTheme.colors

    var step by rememberSaveable { mutableIntStateOf(0) }
    var hasAskedLocation by rememberSaveable { mutableStateOf(false) }
    var hasAskedNotification by rememberSaveable { mutableStateOf(false) }
    var locationGranted by remember { mutableStateOf(context.hasLocationAccess()) }
    var notificationGranted by remember { mutableStateOf(context.hasNotificationAccess()) }
    var exactAlarmGranted by remember { mutableStateOf(context.hasExactAlarmAccess()) }

    // Sinkronkan status izin setiap kali kembali dari dialog sistem / Pengaturan.
    LifecycleResumeEffect(Unit) {
        locationGranted = context.hasLocationAccess()
        notificationGranted = context.hasNotificationAccess()
        exactAlarmGranted = context.hasExactAlarmAccess()
        onPauseOrDispose { }
    }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        hasAskedLocation = true
        locationGranted = context.hasLocationAccess() ||
            result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    }
    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasAskedNotification = true
        notificationGranted = granted || context.hasNotificationAccess()
    }

    // Langkah lokasi & notifikasi lanjut otomatis begitu izin diberikan (termasuk saat sudah aktif).
    LaunchedEffect(step, locationGranted, notificationGranted) {
        if (step == StepLocation && locationGranted) {
            delay(320)
            step = StepNotification
        } else if (step == StepNotification && notificationGranted) {
            delay(320)
            step = StepExactAlarm
        }
    }

    BackHandler(enabled = step > 0) {
        step -= 1
    }

    val locationRationale = context.shouldShowPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION) ||
        context.shouldShowPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION)
    val notificationRationale = context.shouldShowPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)

    val action = resolveOnboardingAction(
        step = step,
        locationGranted = locationGranted,
        hasAskedLocation = hasAskedLocation,
        locationRationale = locationRationale,
        notificationGranted = notificationGranted,
        hasAskedNotification = hasAskedNotification,
        notificationRationale = notificationRationale,
        exactAlarmGranted = exactAlarmGranted,
        requestLocation = {
            locationLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        },
        requestNotification = { notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
        openAppSettings = { context.openAppSettings() },
        openExactAlarmSettings = { context.openExactAlarmSettings() },
        nextStep = { step += 1 },
        goToStep = { target -> step = target },
        finish = onFinished,
    )

    val permissionNote: String? = when (step) {
        StepLocation -> if (!locationGranted && hasAskedLocation) "Izin Lokasi belum diberikan. Aktifkan untuk melanjutkan." else null
        StepNotification -> if (!notificationGranted && hasAskedNotification) "Izin Notifikasi belum diberikan. Aktifkan untuk melanjutkan." else null
        StepExactAlarm -> if (!exactAlarmGranted) "Alarm tepat waktu belum diizinkan. Aktifkan untuk melanjutkan." else null
        else -> null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = DiqotSpacing.Xxl),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            OnboardingTopBar(
                showBack = step > 0,
                onBack = { if (step > 0) step -= 1 },
                onSkip = if (step < OnboardingFeatureCount) ({ step = StepLocation }) else null,
            )

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    val direction = if (targetState > initialState) 1 else -1
                    (
                        slideInHorizontally(tween(durationMillis = 360, easing = FastOutSlowInEasing)) { width ->
                            direction * width / 5
                        } + fadeIn(tween(durationMillis = 280, easing = FastOutSlowInEasing))
                        ) togetherWith (
                        slideOutHorizontally(tween(durationMillis = 300, easing = FastOutSlowInEasing)) { width ->
                            -direction * width / 5
                        } + fadeOut(tween(durationMillis = 200))
                        )
                },
                label = "onboardingStep",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { currentStep ->
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        currentStep < OnboardingFeatureCount -> {
                            val slide = OnboardingFeatureSlides[currentStep]
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                OnboardingIllustration(imageRes = slide.illustration)
                                Spacer(Modifier.height(28.dp))
                                OnboardingStepText(title = slide.title, message = slide.message)
                            }
                        }

                        currentStep == StepLocation -> OnboardingPermissionBody(
                            icon = DiqotIcons.Location,
                            title = "Izinkan akses lokasi",
                            message = "Lokasi dipakai untuk menghitung jadwal sholat dan arah kiblat yang akurat di tempatmu. Data lokasi tetap di perangkat dan tidak dikirim ke mana pun.",
                        )

                        currentStep == StepNotification -> OnboardingPermissionBody(
                            icon = DiqotIcons.Bell,
                            title = "Aktifkan notifikasi",
                            message = "Izinkan notifikasi supaya pengingat adzan dan jadwal sholat sampai tepat waktu.",
                        )

                        else -> OnboardingPermissionBody(
                            icon = DiqotIcons.Clock,
                            title = "Alarm adzan tepat waktu",
                            message = "Izinkan Alarm & pengingat agar adzan berbunyi tepat waktu, tanpa tertunda oleh sistem.",
                        )
                    }
                }
            }

            if (permissionNote != null) {
                Text(
                    text = permissionNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textTertiary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 10.dp),
                )
            }
            OnboardingDots(current = step, total = OnboardingStepCount)
            Spacer(Modifier.height(16.dp))
            DiqotPrimaryButton(
                text = action.label,
                onClick = action.onClick,
                modifier = Modifier.fillMaxWidth(),
                icon = action.icon,
            )
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun OnboardingPermissionBody(
    icon: ImageVector,
    title: String,
    message: String,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize(),
    ) {
        OnboardingPermissionArt(icon = icon)
        Spacer(Modifier.height(28.dp))
        OnboardingStepText(title = title, message = message)
    }
}

private data class OnboardingAction(
    val label: String,
    val icon: ImageVector?,
    val onClick: () -> Unit,
)

private fun resolveOnboardingAction(
    step: Int,
    locationGranted: Boolean,
    hasAskedLocation: Boolean,
    locationRationale: Boolean,
    notificationGranted: Boolean,
    hasAskedNotification: Boolean,
    notificationRationale: Boolean,
    exactAlarmGranted: Boolean,
    requestLocation: () -> Unit,
    requestNotification: () -> Unit,
    openAppSettings: () -> Unit,
    openExactAlarmSettings: () -> Unit,
    nextStep: () -> Unit,
    goToStep: (Int) -> Unit,
    finish: () -> Unit,
): OnboardingAction = when (step) {
    in 0 until OnboardingFeatureCount -> OnboardingAction(
        label = "Lanjut",
        icon = null,
        onClick = nextStep,
    )

    StepLocation -> when {
        locationGranted -> OnboardingAction("Lanjut", null) { goToStep(StepNotification) }
        hasAskedLocation && !locationRationale -> OnboardingAction("Buka Pengaturan", null, openAppSettings)
        hasAskedLocation -> OnboardingAction("Coba Lagi", null, requestLocation)
        else -> OnboardingAction("Izinkan Lokasi", null, requestLocation)
    }

    StepNotification -> when {
        notificationGranted -> OnboardingAction("Lanjut", null) { goToStep(StepExactAlarm) }
        hasAskedNotification && !notificationRationale -> OnboardingAction("Buka Pengaturan", null, openAppSettings)
        hasAskedNotification -> OnboardingAction("Coba Lagi", null, requestNotification)
        else -> OnboardingAction("Izinkan Notifikasi", null, requestNotification)
    }

    else -> if (exactAlarmGranted) {
        OnboardingAction("Mulai", DiqotIcons.Check, finish)
    } else {
        OnboardingAction("Buka Pengaturan Alarm", null, openExactAlarmSettings)
    }
}
