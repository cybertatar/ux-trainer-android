package design.tyncherov.uxtrainer.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.caverock.androidsvg.SVG
import design.tyncherov.uxtrainer.core.model.IllustrationAsset
import design.tyncherov.uxtrainer.ui.theme.LocalIsDarkTheme

private fun Color.toHex(): String = String.format("#%06X", 0xFFFFFF and toArgb())

private fun mixHex(a: Color, b: Color, fractionA: Float): String =
    lerp(b, a, fractionA.coerceIn(0f, 1f)).toHex()

/**
 * Renders any of the 613 vector wireframe SVGs natively on Jetpack Compose Canvas using AndroidSVG.
 * Zero WebView overhead, instant 60fps rendering in LazyColumn, and full Material 3 Light/Dark theming.
 */
@Composable
fun WireframeSvgView(
    asset: IllustrationAsset?,
    modifier: Modifier = Modifier,
) {
    if (asset == null || asset.body.isBlank()) return

    val isDark = LocalIsDarkTheme.current
    val scheme = MaterialTheme.colorScheme

    val bgCol = if (isDark) Color(0xFF141720) else Color(0xFFEEF2F8)
    val surfaceCol = if (isDark) Color(0xFF1E2330) else Color(0xFFFFFFFF)
    val inkCol = if (isDark) Color(0xFFF1F4F9) else Color(0xFF141824)
    val accentCol = scheme.primary
    val onAccentCol = scheme.onPrimary
    val dangerCol = if (isDark) Color(0xFFF87171) else Color(0xFFDC2626)
    val successCol = if (isDark) Color(0xFF4ADE80) else Color(0xFF16A34A)
    val warningCol = Color(0xFFF59E0B)

    val svgObj = remember(asset, isDark, accentCol, onAccentCol) {
        val screenHex = bgCol.toHex()
        val cardHex = surfaceCol.toHex()
        val blockHex = mixHex(inkCol, surfaceCol, 0.11f)
        val lineHex = mixHex(inkCol, surfaceCol, 0.24f)
        val textHex = mixHex(inkCol, surfaceCol, 0.68f)
        val mutedHex = mixHex(inkCol, surfaceCol, 0.45f)
        val inkHex = inkCol.toHex()
        val accentHex = accentCol.toHex()
        val onAccentHex = onAccentCol.toHex()
        val accentSoftHex = mixHex(accentCol, surfaceCol, 0.70f)
        val dangerHex = dangerCol.toHex()
        val dangerSoftHex = mixHex(dangerCol, surfaceCol, 0.16f)
        val successHex = successCol.toHex()
        val warningHex = warningCol.toHex()
        val surfaceContainerHex = mixHex(accentCol, surfaceCol, 0.06f)
        val tonalHex = mixHex(accentCol, surfaceCol, 0.22f)
        val onTonalHex = mixHex(accentCol, inkCol, 0.70f)
        val faintHex = mixHex(inkCol, bgCol, 0.14f)
        val accentInverseHex = mixHex(accentCol, surfaceCol, 0.60f)
        val glassHex = mixHex(surfaceCol, bgCol, 0.70f)

        val css = """
            .wf-screen { fill: $screenHex; stroke: $lineHex; stroke-width: 1; }
            .wf-card { fill: $cardHex; stroke: $lineHex; stroke-width: 1; }
            .wf-tile { fill: $screenHex; }
            .wf-block { fill: $blockHex; }
            .wf-ink { fill: $inkHex; }
            .wf-ink-shape { fill: $textHex; }
            .wf-field { fill: $cardHex; stroke: $lineHex; stroke-width: 1; }
            .wf-field-focus { fill: $cardHex; stroke: $accentHex; stroke-width: 1.6; }
            .wf-field-error { fill: $cardHex; stroke: $dangerHex; stroke-width: 1.6; }
            .wf-field-success { fill: $cardHex; stroke: $successHex; stroke-width: 1.6; }
            .wf-accent { fill: $accentHex; }
            .wf-accent-soft { fill: $accentSoftHex; }
            .wf-on-accent { fill: $onAccentHex; }
            .wf-on-accent-soft { fill: $onAccentHex; fill-opacity: 0.28; }
            .wf-danger { fill: $dangerHex; }
            .wf-danger-soft { fill: $dangerSoftHex; }
            .wf-success { fill: $successHex; }
            .wf-warning { fill: $warningHex; }
            .wf-warning-shape { fill: $warningHex; }
            .wf-toast { fill: $inkHex; }
            .wf-scrim { fill: #000000; fill-opacity: 0.45; }
            .wf-ripple { fill: none; stroke: $accentHex; stroke-width: 1.5; stroke-opacity: 0.35; }
            .wf-lens { fill: $accentHex; fill-opacity: 0.10; stroke: $inkHex; stroke-width: 2.5; }
            .wf-outline-shape { fill: none; stroke: $inkHex; stroke-width: 2.5; }
            .wf-finger { fill: $cardHex; stroke: $inkHex; stroke-width: 1.4; stroke-linejoin: round; }
            .wf-cursor { fill: $inkHex; stroke: $cardHex; stroke-width: 1.2; stroke-linejoin: round; }
            .wf-divider { stroke: $lineHex; stroke-width: 1; }
            .wf-swatch { stroke: $lineHex; stroke-width: 1; }
            .wf-stroke { fill: none; stroke: $inkHex; stroke-width: 1.6; stroke-linecap: round; stroke-linejoin: round; }
            .wf-stroke-bold { fill: none; stroke: $inkHex; stroke-width: 3; stroke-linecap: round; stroke-linejoin: round; }
            .wf-stroke-muted { fill: none; stroke: $lineHex; stroke-width: 2; stroke-linecap: round; stroke-linejoin: round; }
            .wf-stroke-accent { fill: none; stroke: $accentHex; stroke-width: 1.6; stroke-linecap: round; stroke-linejoin: round; }
            .wf-stroke-accent-bold { fill: none; stroke: $accentHex; stroke-width: 3; stroke-linecap: round; stroke-linejoin: round; }
            .wf-stroke-on-accent { fill: none; stroke: $onAccentHex; stroke-width: 2; stroke-linecap: round; stroke-linejoin: round; }
            .wf-stroke-on-accent-thin { fill: none; stroke: $onAccentHex; stroke-width: 1; stroke-opacity: 0.7; stroke-linecap: round; stroke-linejoin: round; }
            .wf-stroke-success { fill: none; stroke: $successHex; stroke-width: 2.2; stroke-linecap: round; stroke-linejoin: round; }
            .wf-stroke-danger { fill: none; stroke: $dangerHex; stroke-width: 2.2; stroke-linecap: round; stroke-linejoin: round; }
            .wf-stroke-warning { fill: $warningHex; stroke: $warningHex; stroke-width: 1.6; stroke-linecap: round; stroke-linejoin: round; }
            .wf-stroke-danger-bold { fill: none; stroke: $dangerHex; stroke-width: 3; stroke-linecap: round; stroke-linejoin: round; }
            .wf-stroke-danger-dash { fill: none; stroke: $dangerHex; stroke-width: 3; stroke-dasharray: 6 4; stroke-linecap: round; stroke-linejoin: round; }
            .wf-dash-accent { fill: none; stroke: $accentHex; stroke-width: 1.6; stroke-dasharray: 4 4; }
            .wf-dash-muted { fill: none; stroke: $mutedHex; stroke-width: 1.6; stroke-dasharray: 4 4; }
            text { font-family: sans-serif; }
            .wf-t-ink { fill: $inkHex; }
            .wf-t-text { fill: $textHex; }
            .wf-t-muted { fill: $mutedHex; }
            .wf-t-accent { fill: $accentHex; }
            .wf-t-on-accent { fill: $onAccentHex; }
            .wf-t-danger { fill: $dangerHex; }
            .wf-t-inverse { fill: $cardHex; }
            .wf-t-accent-inverse { fill: $accentInverseHex; }
            .wf-thumb-zone { fill: $successHex; fill-opacity: 0.18; }
            .wf-t-success { fill: $successHex; }
            .wf-surface-container { fill: $surfaceContainerHex; }
            .wf-tonal { fill: $tonalHex; }
            .wf-stroke-on-tonal { fill: none; stroke: $onTonalHex; stroke-width: 1.8; stroke-linecap: round; stroke-linejoin: round; }
            .wf-t-on-tonal { fill: $onTonalHex; }
            .wf-glass { fill: $glassHex; stroke: $lineHex; stroke-width: 1; }
            .wf-line-shape { fill: $lineHex; }
            .wf-t-faint { fill: $faintHex; }
            .wf-focus-ring { fill: none; stroke: $accentHex; stroke-width: 2.5; }
            .wf-sym-ink { fill: $inkHex; }
            .wf-sym-ink-stroke { fill: none; stroke: $inkHex; stroke-width: 3; stroke-linecap: round; }
            .wf-sym-accent { fill: $accentHex; }
            .wf-sym-accent-60 { fill: $accentHex; fill-opacity: 0.6; }
            .wf-sym-accent-stroke-35 { fill: none; stroke: $accentHex; stroke-opacity: 0.35; stroke-width: 2; }
            .wf-sym-blue-stroke { fill: none; stroke: #3B82F6; stroke-width: 2; }
            .wf-sym-white { fill: #FFFFFF; }
            .wf-sym-yellow { fill: #F59E0B; }
        """.trimIndent()

        val fullSvg = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${asset.w} ${asset.h}" width="${asset.w}" height="${asset.h}">
              <style>$css</style>
              ${asset.body}
            </svg>
        """.trimIndent()

        runCatching { SVG.getFromString(fullSvg) }.getOrNull()
    }

    val aspect = (asset.w.toFloat() / asset.h.coerceAtLeast(1)).coerceIn(0.65f, 2.8f)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspect)
            .clip(RoundedCornerShape(16.dp)),
    ) {
        val svg = svgObj ?: return@Canvas
        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            native.save()
            val scaleX = size.width / asset.w.coerceAtLeast(1)
            val scaleY = size.height / asset.h.coerceAtLeast(1)
            native.scale(scaleX, scaleY)
            svg.renderToCanvas(native)
            native.restore()
        }
    }
}
