package com.appplayer.music.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.appplayer.music.ui.theme.*

/**
 * Translucent Dawn FM Liquid Glass container for floating UI elements:
 * resume card, mini player, floating pill navigation, and player controls.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    ambientArtworkUri: String? = null,
    elevation: Dp = 14.dp,
    borderWidth: Dp = 1.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val glassFillBrush = Brush.verticalGradient(
        colors = listOf(
            GlassFillTop,
            GlassFillMid,
            GlassFillBottom
        )
    )
    val rimBrush = Brush.linearGradient(
        colors = listOf(
            GlassRimBright,
            GlassRimSoft,
            GlassRimDeep
        )
    )
    val topSheenBrush = Brush.verticalGradient(
        colors = listOf(
            GlassTopHighlight,
            Color.Transparent
        )
    )

    Box(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = DeepAbyss,
                spotColor = SteelBlue.copy(alpha = 0.45f)
            )
            .clip(shape)
            .background(AbyssNight.copy(alpha = 0.72f))
    ) {
        // Optional blurred artwork bleed behind the glass layer
        if (!ambientArtworkUri.isNullOrBlank()) {
            AsyncImage(
                model = ambientArtworkUri,
                contentDescription = null,
                modifier = Modifier
                    .matchParentSize()
                    .blur(34.dp)
                    .alpha(0.32f),
                contentScale = ContentScale.Crop
            )
        }

        // Translucent Dawn FM glass body
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(glassFillBrush)
        )

        // Inner convex specular highlight along the top edge
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .background(topSheenBrush)
        )

        // Outer diagonal liquid specular rim
        Box(
            modifier = Modifier
                .matchParentSize()
                .border(borderWidth, rimBrush, shape)
        )

        Box(modifier = Modifier.fillMaxSize()) {
            content()
        }
    }
}

/**
 * Compact circular or pill Liquid Glass icon action button.
 */
@Composable
fun LiquidGlassIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    tint: Color = MistInkPrimary,
    isActive: Boolean = false
) {
    val bgBrush = if (isActive) {
        Brush.verticalGradient(listOf(SilverGray.copy(alpha = 0.24f), DeepAbyss.copy(alpha = 0.65f)))
    } else {
        Brush.verticalGradient(listOf(DeepAbyss.copy(alpha = 0.55f), AbyssNight.copy(alpha = 0.78f)))
    }
    val rimColor = if (isActive) SilverGray.copy(alpha = 0.65f) else PaleMist.copy(alpha = 0.35f)

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bgBrush)
            .border(1.dp, rimColor, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isActive) SilverGray else tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

/**
 * Dawn FM Material 3 tonal pill filter chip.
 * Silver-mist fill when selected; Deep Abyss tonal container when unselected.
 */
@Composable
fun DawnFmFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor by animateColorAsState(
        targetValue = if (selected) SilverGray else AbyssSurfaceContainer,
        animationSpec = tween(200),
        label = "pillContainer"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) AbyssOnSilver else PaleMist,
        animationSpec = tween(200),
        label = "pillContent"
    )
    val borderColor = if (selected) SilverGray else SteelBlue.copy(alpha = 0.28f)

    Surface(
        onClick = onClick,
        modifier = modifier.height(36.dp),
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

/**
 * Dawn FM radio frequency tuning ruler.
 * Replaces generic app headers with an authentic radio dial & station readout.
 */
@Composable
fun DawnFmRadioDial(
    isPlaying: Boolean,
    progressFraction: Float,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "radioGlow")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    // Needle sits near 103.5 FM (~0.74 across the 88..108 range) and subtly tracks playback
    val needleFraction = (0.70f + progressFraction.coerceIn(0f, 1f) * 0.08f).coerceIn(0.15f, 0.90f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(AbyssSurface.copy(alpha = 0.72f))
            .border(1.dp, SteelBlue.copy(alpha = 0.22f), RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(
                            if (isPlaying) SilverGray.copy(alpha = pulseAlpha)
                            else MutedCyan.copy(alpha = 0.55f)
                        )
                )
                Text(
                    text = if (isPlaying) "103.5 DAWN FM · ON AIR" else "103.5 DAWN FM · STANDBY",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isPlaying) SilverGray else PaleMist,
                    letterSpacing = 1.1.sp
                )
            }
            Text(
                text = "STEREO",
                style = MaterialTheme.typography.labelSmall,
                color = MutedCyan,
                fontSize = 10.sp
            )
        }

        Spacer(Modifier.height(8.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
        ) {
            val tickCount = 40
            val spacing = size.width / tickCount
            for (i in 0..tickCount) {
                val x = i * spacing
                val isMajor = i % 5 == 0
                val tickHeight = if (isMajor) size.height * 0.72f else size.height * 0.38f
                val topY = size.height - tickHeight
                drawLine(
                    color = if (isMajor) PaleMist.copy(alpha = 0.52f) else SteelBlue.copy(alpha = 0.28f),
                    start = Offset(x, topY),
                    end = Offset(x, size.height),
                    strokeWidth = if (isMajor) 2f else 1.2f,
                    cap = StrokeCap.Round
                )
            }

            // Tuning needle
            val needleX = size.width * needleFraction
            drawLine(
                color = DeepAbyss.copy(alpha = 0.8f),
                start = Offset(needleX, 0f),
                end = Offset(needleX, size.height),
                strokeWidth = 8f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = SilverGray,
                start = Offset(needleX, 0f),
                end = Offset(needleX, size.height),
                strokeWidth = 3f,
                cap = StrokeCap.Round
            )
        }

        Spacer(Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf("88", "92", "96", "100", "103.5", "108").forEach { freq ->
                Text(
                    text = freq,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    fontWeight = if (freq == "103.5") FontWeight.Bold else FontWeight.Normal,
                    color = if (freq == "103.5") SilverGray else MutedCyan.copy(alpha = 0.75f)
                )
            }
        }
    }
}

/**
 * Overflow menu button (`⋮`) that replaces inline red trash icons.
 * Keeps destructive actions tucked cleanly behind an intentional menu tap.
 */
@Composable
fun DawnFmOverflowMenu(
    items: List<Pair<String, () -> Unit>>,
    modifier: Modifier = Modifier,
    destructiveIndex: Int = -1
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "More options",
                tint = PaleMist
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .background(AbyssSurfaceHigh)
                .border(1.dp, SteelBlue.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
        ) {
            items.forEachIndexed { index, (label, action) ->
                val isDestructive = index == destructiveIndex
                DropdownMenuItem(
                    text = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isDestructive) StatusMutedCoral else MistInkPrimary
                        )
                    },
                    onClick = {
                        expanded = false
                        action()
                    }
                )
            }
        }
    }
}

/**
 * Clean Dawn FM offline / connection error card that never leaks server hostnames
 * and offers a direct action to jump to the Library Offline tab.
 */
@Composable
fun OfflineErrorCard(
    message: String?,
    isNetworkError: Boolean,
    onGoToOffline: () -> Unit,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val displayMessage = if (isNetworkError || message.isNullOrBlank()) {
        "You appear to be offline. Listen to your saved tracks and playlists."
    } else {
        message
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = AbyssSurfaceContainer,
        border = BorderStroke(1.dp, SteelBlue.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (isNetworkError) "You're offline" else "Couldn't load right now",
                style = MaterialTheme.typography.titleMedium,
                color = MistInkPrimary
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = displayMessage,
                style = MaterialTheme.typography.bodySmall,
                color = PaleMist
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onGoToOffline,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SilverGray,
                        contentColor = AbyssOnSilver
                    ),
                    shape = CircleShape
                ) {
                    Text("Go to Offline", color = AbyssOnSilver)
                }
                if (onRetry != null) {
                    OutlinedButton(
                        onClick = onRetry,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, SteelBlue.copy(alpha = 0.45f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PaleMist)
                    ) {
                        Text("Retry", color = PaleMist)
                    }
                }
            }
        }
    }
}
