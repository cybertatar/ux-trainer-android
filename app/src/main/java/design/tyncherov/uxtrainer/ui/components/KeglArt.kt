package design.tyncherov.uxtrainer.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import design.tyncherov.uxtrainer.R
import design.tyncherov.uxtrainer.ui.theme.BrandColors
import java.io.File

enum class KeglMood { HAPPY, CELEBRATE, SAD }

val AVATAR_PRESETS: List<Pair<String, Color>> = listOf(
    "kegl-mint" to BrandColors.KeglMint,
    "kegl-sky" to Color(0xFFBFDBFE),
    "kegl-lemon" to Color(0xFFFEF08A),
    "kegl-night" to Color(0xFF1F2438),
)

private fun drawableForPreset(presetId: String): Int = when (presetId) {
    "kegl-sky", "kegl-blue" -> R.drawable.kegl_blue
    "kegl-lemon", "kegl-yellow", "kegl-peach" -> R.drawable.kegl_yellow
    "kegl-night", "kegl-lavender", "kegl-rose" -> R.drawable.kegl_night
    else -> R.drawable.kegl_mint
}

fun copyAvatarToInternalStorage(context: Context, uri: Uri): String? = runCatching {
    val target = File(context.filesDir, "custom_avatar.jpg")
    context.contentResolver.openInputStream(uri)?.use { input ->
        target.outputStream().use { output -> input.copyTo(output) }
    }
    target.absolutePath
}.getOrNull()

/**
 * Renders the canonical pixel-art Kegle mascot from the original iOS/Mini App PNG assets
 * using nearest-neighbor (`FilterQuality.None`) so every pixel stays razor-sharp.
 */
@Composable
fun KeglPixelSprite(
    mood: KeglMood = KeglMood.HAPPY,
    size: Dp = 64.dp,
    presetId: String = "kegl-mint",
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val resId = remember(presetId, mood) {
        when {
            mood == KeglMood.SAD -> R.drawable.kegl_night
            else -> drawableForPreset(presetId)
        }
    }
    val bitmap = remember(resId) {
        BitmapFactory.decodeResource(context.resources, resId)?.asImageBitmap()
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = "Kegle",
            contentScale = ContentScale.Crop,
            filterQuality = FilterQuality.None,
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(size * 0.24f)),
        )
    }
}

@Composable
fun KeglAvatarBadge(
    presetId: String,
    size: Dp = 44.dp,
    customAvatarUri: String? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val customBitmap = remember(customAvatarUri) {
        if (customAvatarUri.isNullOrBlank()) null
        else runCatching {
            val file = File(customAvatarUri)
            if (file.exists()) BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() else null
        }.getOrNull()
    }
    val resId = drawableForPreset(presetId)
    val presetBitmap = remember(resId) {
        BitmapFactory.decodeResource(context.resources, resId)?.asImageBitmap()
    }
    val bg = AVATAR_PRESETS.firstOrNull { it.first == presetId }?.second ?: BrandColors.KeglMint

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        when {
            customBitmap != null -> Image(
                bitmap = customBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            presetBitmap != null -> Image(
                bitmap = presetBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.None,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * Animated Kegle result scene:
 * - Positive (>=70%): Original Kegle joyfully bouncing with a bouncing yarn ball & sparkles.
 * - Negative (<70%): Original Kegle sitting beside an empty food bowl.
 */
@Composable
fun KeglResultScene(
    positive: Boolean,
    lang: String,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "kegl-scene")
    val bounce by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (positive) 560 else 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "bounce",
    )

    val primary = MaterialTheme.colorScheme.primary
    val bowlColor = MaterialTheme.colorScheme.outline

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(144.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val baseY = size.height * 0.84f

            if (positive) {
                val yarnX = cx + 68.dp.toPx()
                val yarnY = baseY - 12.dp.toPx() - (bounce * 20.dp.toPx())
                drawCircle(color = BrandColors.Flame, radius = 12.dp.toPx(), center = Offset(yarnX, yarnY))
                drawCircle(color = Color.White.copy(alpha = 0.45f), radius = 4.dp.toPx(), center = Offset(yarnX - 3.dp.toPx(), yarnY - 3.dp.toPx()))

                val starAlpha = 0.45f + bounce * 0.55f
                drawCircle(color = primary.copy(alpha = starAlpha), radius = 4.dp.toPx(), center = Offset(cx - 72.dp.toPx(), 26.dp.toPx()))
                drawCircle(color = BrandColors.Success.copy(alpha = starAlpha), radius = 3.5.dp.toPx(), center = Offset(cx + 62.dp.toPx(), 20.dp.toPx()))
                drawCircle(color = BrandColors.Flame.copy(alpha = starAlpha), radius = 3.dp.toPx(), center = Offset(cx - 56.dp.toPx(), 54.dp.toPx()))
            } else {
                val bowlLeft = cx + 48.dp.toPx()
                val bowlTop = baseY - 16.dp.toPx()
                drawRoundRect(
                    color = bowlColor,
                    topLeft = Offset(bowlLeft, bowlTop),
                    size = Size(38.dp.toPx(), 16.dp.toPx()),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                )
                drawRoundRect(
                    color = Color(0xFF1F2430),
                    topLeft = Offset(bowlLeft + 4.dp.toPx(), bowlTop + 3.dp.toPx()),
                    size = Size(30.dp.toPx(), 6.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                )
            }
        }

        val yOffset = if (positive) (-bounce * 12).dp else 2.dp
        KeglPixelSprite(
            mood = if (positive) KeglMood.CELEBRATE else KeglMood.SAD,
            size = 96.dp,
            modifier = Modifier.offset(y = yOffset),
        )
    }
}
