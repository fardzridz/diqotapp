package id.far.diqot.feature.onboarding

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.far.diqot.core.designsystem.DiqotIcons
import id.far.diqot.core.designsystem.DiqotShapes
import id.far.diqot.core.designsystem.DiqotTheme
import id.far.diqot.core.designsystem.components.DiqotPlainIconButton
import id.far.diqot.core.designsystem.components.DiqotTextButton

/** Pelat ilustrasi selalu terang (kertas jade lembut) agar ilustrasi terbaca di tema terang maupun gelap. */
internal val IllustrationPlate = Color(0xFFDCEFE8)

@Composable
internal fun OnboardingTopBar(
    showBack: Boolean,
    onBack: () -> Unit,
    onSkip: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showBack) {
            DiqotPlainIconButton(
                icon = DiqotIcons.ArrowLeft,
                contentDescription = "Kembali",
                onClick = onBack,
                tint = colors.textPrimary,
            )
        } else {
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = "Diqot",
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.W800,
                fontSize = 18.sp,
                letterSpacing = (-0.2).sp,
            ),
            color = colors.primary,
            modifier = Modifier.padding(start = if (showBack) 2.dp else 4.dp),
        )
        Spacer(Modifier.weight(1f))
        if (onSkip != null) {
            DiqotTextButton(
                text = "Lewati",
                onClick = onSkip,
                color = colors.textSecondary,
            )
        } else {
            Spacer(Modifier.width(8.dp))
        }
    }
}

@Composable
internal fun OnboardingDots(
    current: Int,
    total: Int,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(total) { index ->
            val active = index == current
            val width by animateDpAsState(
                targetValue = if (active) 22.dp else 6.dp,
                animationSpec = tween(durationMillis = 260),
                label = "onboardingDotWidth",
            )
            Box(
                modifier = Modifier
                    .size(width = width, height = 6.dp)
                    .clip(DiqotShapes.Circle)
                    .background(if (active) colors.primary else colors.surfaceInset),
            )
        }
    }
}

@Composable
internal fun OnboardingIllustration(
    @DrawableRes imageRes: Int,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 320.dp)
            .aspectRatio(1.15f)
            .clip(DiqotShapes.rounded(30.dp))
            .background(IllustrationPlate)
            .padding(6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(imageRes),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
        )
    }
}

@Composable
internal fun OnboardingPermissionArt(
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 320.dp)
            .aspectRatio(1.15f),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(190.dp)
                .clip(DiqotShapes.Circle)
                .background(colors.primaryContainer.copy(alpha = 0.55f)),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(136.dp)
                    .clip(DiqotShapes.Circle)
                    .background(colors.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(64.dp),
                )
            }
        }
    }
}

@Composable
internal fun OnboardingStepText(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
) {
    val colors = DiqotTheme.colors
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 25.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.W800,
                letterSpacing = (-0.4).sp,
            ),
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 15.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.W500,
            ),
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 360.dp),
        )
    }
}
