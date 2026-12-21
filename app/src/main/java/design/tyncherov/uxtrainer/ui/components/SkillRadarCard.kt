package design.tyncherov.uxtrainer.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import design.tyncherov.uxtrainer.core.engine.AxisScore
import design.tyncherov.uxtrainer.ui.theme.BrandColors
import design.tyncherov.uxtrainer.ui.theme.LocalIsDarkTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Interactive 6-axis circular Skill Radar matching the canonical iOS & Mini App design:
 * soft concentric rings, radial glow polygon, and 6 tappable vertex labels positioned cleanly around the chart.
 */
@Composable
fun SkillRadarCard(
    axes: List<AxisScore>,
    tr: (String, String) -> String,
    modifier: Modifier = Modifier,
) {
    if (axes.isEmpty()) return
    var selectedIdx by remember { mutableIntStateOf(0) }
    val selected = axes.getOrElse(selectedIdx) { axes.first() }
    val isDark = LocalIsDarkTheme.current
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val surface = MaterialTheme.colorScheme.surfaceContainer
    val successCol = BrandColors.adaptiveSuccess()
    val flameCol = BrandColors.adaptiveFlame()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = surface,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = tr("Радар навыков", "Skill Radar"),
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = tr("Нажми на направление, чтобы увидеть детали", "Tap a direction to inspect details"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Centered circular radar with interactive labels around all 6 vertices
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(276.dp),
                contentAlignment = Alignment.Center,
            ) {
                val density = LocalDensity.current
                val boxW = with(density) { maxWidth.toPx() }
                val boxH = with(density) { maxHeight.toPx() }
                val cx = boxW / 2f
                val cy = boxH / 2f
                val maxR = minOf(boxW, boxH) * 0.31f
                val labelR = maxR * 1.44f
                val n = axes.size

                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Ambient radial halo
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(primary.copy(alpha = if (isDark) 0.16f else 0.09f), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = maxR * 1.18f,
                        ),
                        radius = maxR * 1.18f,
                        center = Offset(cx, cy),
                    )

                    // 3 concentric rings (33%, 66%, 100%)
                    listOf(0.33f, 0.66f, 1f).forEachIndexed { idx, ratio ->
                        drawCircle(
                            color = onSurface.copy(alpha = if (idx == 2) 0.15f else 0.09f),
                            radius = maxR * ratio,
                            center = Offset(cx, cy),
                            style = Stroke(
                                width = 1.5f,
                                pathEffect = if (idx < 2) PathEffect.dashPathEffect(floatArrayOf(6f, 6f)) else null,
                            ),
                        )
                    }

                    // 6 radial spokes
                    for (i in 0 until n) {
                        val angle = -PI / 2.0 + (2.0 * PI * i) / n
                        val ex = cx + (maxR * cos(angle)).toFloat()
                        val ey = cy + (maxR * sin(angle)).toFloat()
                        val active = i == selectedIdx
                        drawLine(
                            color = if (active) primary.copy(alpha = 0.72f) else onSurface.copy(alpha = 0.10f),
                            start = Offset(cx, cy),
                            end = Offset(ex, ey),
                            strokeWidth = if (active) 3f else 1.5f,
                        )
                    }

                    // Skill polygon
                    val poly = Path()
                    val pts = axes.mapIndexed { i, axis ->
                        val ratio = if (axis.total > 0) (axis.pct / 100f).coerceIn(0.14f, 1f) else 0.10f
                        val angle = -PI / 2.0 + (2.0 * PI * i) / n
                        Offset(
                            cx + (maxR * ratio * cos(angle)).toFloat(),
                            cy + (maxR * ratio * sin(angle)).toFloat(),
                        )
                    }
                    pts.forEachIndexed { i, pt ->
                        if (i == 0) poly.moveTo(pt.x, pt.y) else poly.lineTo(pt.x, pt.y)
                    }
                    poly.close()

                    drawPath(
                        poly,
                        brush = Brush.radialGradient(
                            colors = listOf(
                                primary.copy(alpha = if (isDark) 0.10f else 0.07f),
                                primary.copy(alpha = if (isDark) 0.38f else 0.28f),
                            ),
                            center = Offset(cx, cy),
                            radius = maxR,
                        ),
                    )
                    drawPath(
                        poly,
                        color = primary,
                        style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )

                    // Vertex markers
                    pts.forEachIndexed { i, pt ->
                        val active = i == selectedIdx
                        if (active) {
                            drawCircle(color = primary.copy(alpha = 0.24f), radius = 15f, center = pt)
                        }
                        if (axes[i].total > 0) {
                            drawCircle(color = primary, radius = if (active) 7.5f else 5.5f, center = pt)
                            drawCircle(color = surface, radius = if (active) 3.5f else 2.2f, center = pt)
                        } else {
                            drawCircle(color = surface, radius = 5.5f, center = pt)
                            drawCircle(color = primary.copy(alpha = 0.55f), radius = 5.5f, center = pt, style = Stroke(width = 2.5f))
                        }
                    }
                }

                // 6 interactive vertex labels positioned cleanly around the circle
                val labelW = with(density) { 88.dp.toPx() }
                val labelH = with(density) { 38.dp.toPx() }
                axes.forEachIndexed { i, axis ->
                    val angle = -PI / 2.0 + (2.0 * PI * i) / n
                    val lx = cx + (labelR * cos(angle)).toFloat() - labelW / 2f
                    val ly = cy + (labelR * sin(angle)).toFloat() - labelH / 2f
                    val active = i == selectedIdx

                    Column(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset { IntOffset(lx.roundToInt(), ly.roundToInt()) }
                            .width(88.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                            .clickable { selectedIdx = i }
                            .padding(horizontal = 4.dp, vertical = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = axis.shortLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = if (axis.total > 0) "${axis.pct}%" else "0%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (active) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            // Selected axis detail block
            val levelText = when {
                selected.total == 0 -> tr("Не начато", "Not started")
                selected.pct >= 80 -> tr("Сильно", "Strong")
                selected.pct >= 55 -> tr("Уверенно", "Solid")
                else -> tr("Зона роста", "Growth area")
            }
            val levelColor = when {
                selected.total == 0 -> MaterialTheme.colorScheme.onSurfaceVariant
                selected.pct >= 80 -> successCol
                selected.pct >= 55 -> primary
                else -> flameCol
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = selected.label,
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Surface(
                        shape = CircleShape,
                        color = levelColor.copy(alpha = 0.16f),
                    ) {
                        Text(
                            text = levelText,
                            style = MaterialTheme.typography.labelSmall,
                            color = levelColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { if (selected.total > 0) (selected.pct / 100f).coerceIn(0f, 1f) else 0f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(CircleShape),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (selected.total > 0) {
                            tr("Точность ${selected.pct}%", "Accuracy ${selected.pct}%")
                        } else {
                            tr("Пройди вопросы по этому направлению", "Answer questions in this direction")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (selected.total > 0) {
                        Text(
                            text = "${selected.correct}/${selected.total}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
