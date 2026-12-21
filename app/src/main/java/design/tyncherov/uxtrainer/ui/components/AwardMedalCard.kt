package design.tyncherov.uxtrainer.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import design.tyncherov.uxtrainer.core.engine.Award
import design.tyncherov.uxtrainer.core.engine.AwardShape
import design.tyncherov.uxtrainer.ui.theme.BrandColors
import design.tyncherov.uxtrainer.ui.theme.LocalIsDarkTheme
import kotlin.math.cos
import kotlin.math.sin

private fun awardIcon(id: String): ImageVector = when {
    id.startsWith("streak-30") -> Icons.Rounded.WorkspacePremium
    id.startsWith("streak-14") -> Icons.Rounded.Shield
    id.startsWith("streak-7") -> Icons.Rounded.Bolt
    id.startsWith("streak") -> Icons.Rounded.LocalFireDepartment
    id.startsWith("perfect-5") -> Icons.Rounded.AutoAwesome
    id.startsWith("perfect-3") -> Icons.Rounded.TrackChanges
    id.startsWith("perfect") -> Icons.Rounded.Verified
    id.startsWith("track-5") -> Icons.Rounded.Layers
    id.startsWith("track") -> Icons.Rounded.Star
    id.startsWith("lessons") -> Icons.AutoMirrored.Rounded.MenuBook
    id.startsWith("exam") -> Icons.Rounded.School
    else -> Icons.Rounded.EmojiEvents
}

@Composable
fun AwardMedalVisual(
    award: Award,
    size: Dp = 64.dp,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val accent = Color(award.accentHex)
    val locked = !award.unlocked

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val r = minOf(w, h) * 0.45f

            fun buildPath(radius: Float): Path = Path().apply {
                when (award.shape) {
                    AwardShape.CIRCLE -> addOval(
                        androidx.compose.ui.geometry.Rect(cx - radius, cy - radius, cx + radius, cy + radius)
                    )
                    AwardShape.HEXAGON -> {
                        for (i in 0 until 6) {
                            val angle = Math.toRadians((-90 + i * 60).toDouble())
                            val x = cx + (radius * cos(angle)).toFloat()
                            val y = cy + (radius * sin(angle)).toFloat()
                            if (i == 0) moveTo(x, y) else lineTo(x, y)
                        }
                        close()
                    }
                    AwardShape.SHIELD -> {
                        moveTo(cx, cy - radius)
                        lineTo(cx + radius * 0.86f, cy - radius * 0.65f)
                        lineTo(cx + radius * 0.86f, cy + radius * 0.05f)
                        quadraticTo(cx + radius * 0.82f, cy + radius * 0.72f, cx, cy + radius)
                        quadraticTo(cx - radius * 0.82f, cy + radius * 0.72f, cx - radius * 0.86f, cy + radius * 0.05f)
                        lineTo(cx - radius * 0.86f, cy - radius * 0.65f)
                        close()
                    }
                }
            }

            // Ambient halo for unlocked medals
            if (!locked) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = if (isDark) 0.34f else 0.24f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = r * 1.18f,
                    ),
                    radius = r * 1.18f,
                    center = Offset(cx, cy),
                )
            }

            val outer = buildPath(r)
            val inner = buildPath(r * 0.84f)

            val fillBrush = when {
                locked && !isDark -> Brush.linearGradient(
                    colors = listOf(Color(0xFFF3F5FA), Color(0xFFE1E6F0)),
                    start = Offset(0f, 0f),
                    end = Offset(w, h),
                )
                locked && isDark -> Brush.linearGradient(
                    colors = listOf(Color(0xFF282D3B), Color(0xFF1A1E2A)),
                    start = Offset(0f, 0f),
                    end = Offset(w, h),
                )
                else -> Brush.linearGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.92f),
                        accent.copy(alpha = 0.68f),
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(w, h),
                )
            }

            drawPath(outer, brush = fillBrush)

            // Outer metallic rim
            val rimColor = when {
                locked && !isDark -> Color(0xFFC4CCDC)
                locked && isDark -> Color(0xFF3C4459)
                else -> Color.White.copy(alpha = 0.65f)
            }
            drawPath(
                outer,
                color = rimColor,
                style = Stroke(width = w * 0.038f),
            )

            // Inner engraved bevel ring
            val innerRim = when {
                locked && !isDark -> Color.White.copy(alpha = 0.75f)
                locked && isDark -> Color.White.copy(alpha = 0.12f)
                else -> Color.White.copy(alpha = 0.38f)
            }
            drawPath(
                inner,
                color = innerRim,
                style = Stroke(width = w * 0.018f),
            )
        }

        val iconTint = when {
            locked && !isDark -> Color(0xFF7B859C)
            locked && isDark -> Color(0xFF7B859C)
            else -> Color.White
        }

        Icon(
            imageVector = awardIcon(award.id),
            contentDescription = award.title,
            tint = iconTint,
            modifier = Modifier.size(size * 0.42f),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AwardDetailSheet(
    award: Award,
    tr: (String, String) -> String,
    onDismiss: () -> Unit,
) {
    var rotX by remember { mutableFloatStateOf(0f) }
    var rotY by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current.density
    val successCol = BrandColors.adaptiveSuccess()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(152.dp)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragEnd = { rotX = 0f; rotY = 0f },
                            onDragCancel = { rotX = 0f; rotY = 0f },
                        ) { change, dragAmount ->
                            change.consume()
                            rotY = (rotY + dragAmount.x * 0.25f).coerceIn(-24f, 24f)
                            rotX = (rotX - dragAmount.y * 0.25f).coerceIn(-24f, 24f)
                        }
                    }
                    .graphicsLayer {
                        rotationX = rotX
                        rotationY = rotY
                        cameraDistance = 14f * density
                    },
                contentAlignment = Alignment.Center,
            ) {
                AwardMedalVisual(award = award, size = 136.dp)
            }

            Surface(
                shape = CircleShape,
                color = if (award.unlocked) successCol.copy(alpha = 0.16f)
                else MaterialTheme.colorScheme.surfaceContainerHighest,
            ) {
                Text(
                    text = if (award.unlocked) tr("Получена", "Unlocked") else "${award.current} / ${award.target}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (award.unlocked) successCol else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }

            Text(
                text = award.title,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            Text(
                text = award.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            if (!award.unlocked) {
                LinearProgressIndicator(
                    progress = { (award.current.toFloat() / award.target.coerceAtLeast(1)).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape),
                )
            }

            Spacer(Modifier.height(4.dp))
            FilledTonalButton(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                Text(tr("Готово", "Done"))
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
