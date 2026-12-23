package id.far.diqot.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.far.diqot.core.common.PrayerWeekSummary
import id.far.diqot.core.common.summarizeTrackerWeek
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotSpacing
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotCard
import id.far.diqot.core.designsystem.components.DiqotGlassCircleButton
import id.far.diqot.core.designsystem.components.DiqotIconCircle
import id.far.diqot.core.designsystem.components.DiqotLazyScaffold
import id.far.diqot.core.designsystem.components.DiqotOverline
import id.far.diqot.core.designsystem.components.DiqotStatNumber
import id.far.diqot.core.sholawat.SholawatUserState
import java.time.LocalDate

private val DayInitials = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Ahad")

/**
 * Tab "Saya": ringkasan pribadi yang tersimpan lokal —
 * catatan sholat 7 hari terakhir, koleksi Buku Sholawat (4 statistik),
 * satu pintu ke Pengaturan, dan footer versi aplikasi.
 */
@Composable
fun ProfileScreen(
    sholawatUserState: SholawatUserState,
    trackerEntries: Map<String, Set<String>>,
    today: LocalDate,
    onOpenSettings: () -> Unit,
    onOpenSholawat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
    val context = LocalContext.current
    val versionName = remember(context) {
        runCatching {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty().ifBlank { "—" }
    }
    val weekSummary = remember(trackerEntries, today) { summarizeTrackerWeek(trackerEntries, today) }

    DiqotLazyScaffold(
        modifier = modifier,
        bottomInset = DiqotSpacing.BottomNavSpace,
        topPadding = DiqotSpacing.Md,
        verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Lg),
        applyNavigationBarInset = false,
        jadeTopGradient = true,
    ) {
        item(key = "actions") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DiqotGlassCircleButton(
                    icon = DiqotIcons.Settings,
                    contentDescription = "Pengaturan",
                    onClick = onOpenSettings,
                )
            }
        }

        item(key = "header") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DiqotIconCircle(
                    icon = DiqotIcons.PersonOutline,
                    size = 64.dp,
                    containerColor = colors.surfaceMuted,
                    tint = colors.textSecondary,
                    iconSize = 30.dp,
                )
                Spacer(Modifier.width(DiqotSpacing.Lg))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Saya",
                        style = MaterialTheme.typography.displayLarge,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "Tersimpan lokal di perangkat ini.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                }
            }
        }

        item(key = "tracker") {
            PrayerTrackerCard(summary = weekSummary)
        }

        item(key = "collection") {
            SholawatCollectionCard(
                favorites = sholawatUserState.favorites.size,
                bookmarks = sholawatUserState.bookmarks.size,
                history = sholawatUserState.history.size,
                kumpulan = sholawatUserState.majelisLists.size,
                onClick = onOpenSholawat,
            )
        }

        item(key = "footer") {
            Text(
                text = "Diqot $versionName · offline · data lokal",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = DiqotSpacing.Xs),
            )
        }
    }
}

@Composable
private fun PrayerTrackerCard(summary: PrayerWeekSummary) {
    val colors = DiqotTheme.colors
    DiqotCard(
        contentPadding = PaddingValues(DiqotSpacing.CardPadding),
        verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Md),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            DiqotOverline(text = "Catatan sholat")
            Text(
                text = if (summary.totalCompleted == 0) {
                    "Belum ada catatan sholat"
                } else {
                    "${summary.totalCompleted}/${summary.targetTotal} waktu tercatat"
                },
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
            Text(
                text = "7 hari terakhir · Hari ini ${summary.todayCount}/5",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            summary.days.forEachIndexed { index, day ->
                val isToday = index == summary.days.lastIndex
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        // 5 segmen dari atas ke bawah; terisi dari bawah sesuai jumlah waktu wajib.
                        repeat(5) { level ->
                            val filled = (5 - level) <= day.completedCount
                            Box(
                                modifier = Modifier
                                    .width(14.dp)
                                    .height(6.dp)
                                    .clip(DiqotShapes.Pill)
                                    .background(
                                        when {
                                            !filled -> colors.surfaceInset
                                            isToday -> colors.primary
                                            else -> colors.primary.copy(alpha = 0.55f)
                                        },
                                    ),
                            )
                        }
                    }
                    Text(
                        text = DayInitials.getOrElse(day.date.dayOfWeek.value - 1) { "" },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isToday) colors.textPrimary else colors.textTertiary,
                        fontWeight = if (isToday) FontWeight.W700 else FontWeight.W500,
                        maxLines = 1,
                    )
                }
            }
        }
        if (summary.totalCompleted == 0) {
            Text(
                text = "Catat sholat harian lewat kartu di Beranda.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
    }
}

@Composable
private fun SholawatCollectionCard(
    favorites: Int,
    bookmarks: Int,
    history: Int,
    kumpulan: Int,
    onClick: () -> Unit,
) {
    val colors = DiqotTheme.colors
    val isEmpty = favorites == 0 && bookmarks == 0 && history == 0 && kumpulan == 0
    DiqotCard(
        onClick = onClick,
        contentPadding = PaddingValues(DiqotSpacing.CardPadding),
        verticalArrangement = Arrangement.spacedBy(DiqotSpacing.Md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                DiqotOverline(text = "Koleksi sholawat")
                Text(
                    text = if (isEmpty) "Belum ada bacaan tersimpan" else "Bacaan tersimpan di perangkat",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
            }
            Spacer(Modifier.width(DiqotSpacing.Sm))
            Icon(
                imageVector = DiqotIcons.ChevronRight,
                contentDescription = null,
                tint = colors.textTertiary,
                modifier = Modifier.size(20.dp),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DiqotSpacing.Sm),
        ) {
            ProfileStat(value = favorites, label = "Favorit", modifier = Modifier.weight(1f))
            ProfileStat(value = bookmarks, label = "Bookmark", modifier = Modifier.weight(1f))
            ProfileStat(value = history, label = "Riwayat", modifier = Modifier.weight(1f))
            ProfileStat(value = kumpulan, label = "Kumpulan", modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun ProfileStat(value: Int, label: String, modifier: Modifier = Modifier) {
    val colors = DiqotTheme.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        DiqotStatNumber(text = value.toString())
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
        )
    }
}
