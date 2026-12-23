package id.far.diqot.feature.onboarding

import androidx.annotation.DrawableRes

internal data class OnboardingFeatureSlide(
    @param:DrawableRes val illustration: Int,
    val title: String,
    val message: String,
)

internal val OnboardingFeatureSlides = listOf(
    OnboardingFeatureSlide(
        illustration = R.drawable.onboarding_pray,
        title = "Assalamu'alaikum, ini Diqot",
        message = "Diqot — Digital Miqot. Teman waktu ibadahmu: jadwal sholat, kalender Hijriah, arah kiblat, tasbih, dan Buku Sholawat Nusantara.",
    ),
    OnboardingFeatureSlide(
        illustration = R.drawable.onboarding_audio,
        title = "Sholawat & Alhan",
        message = "Baca Buku Sholawat Nusantara dengan teks Arab, latin, dan arti. Di Alhan, dengarkan sholawat, Qur'an, dan lantunan islami pilihanmu — bisa diunduh untuk didengar offline.",
    ),
    OnboardingFeatureSlide(
        illustration = R.drawable.onboarding_daily,
        title = "Ibadah harian, lebih terjaga",
        message = "Catat sholat harian, gunakan Tasbih Digital, dan pasang widget jadwal sholat di layar utama agar waktu ibadah selalu diingat.",
    ),
)

internal const val OnboardingFeatureCount = 3
internal const val StepLocation = 3
internal const val StepNotification = 4
internal const val StepExactAlarm = 5
internal const val OnboardingStepCount = 6
