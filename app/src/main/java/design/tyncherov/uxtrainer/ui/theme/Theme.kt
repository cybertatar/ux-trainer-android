package design.tyncherov.uxtrainer.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import design.tyncherov.uxtrainer.core.model.AppAppearance

val LocalIsDarkTheme = staticCompositionLocalOf { false }

private val ExpressiveDarkScheme = darkColorScheme(
    primary = Color(0xFF93C5FD),
    onPrimary = Color(0xFF04224E),
    primaryContainer = Color(0xFF1A3666),
    onPrimaryContainer = Color(0xFFDCEBFF),
    secondary = Color(0xFFC7C5E8),
    onSecondary = Color(0xFF282644),
    secondaryContainer = Color(0xFF282B3E),
    onSecondaryContainer = Color(0xFFE6E4FF),
    tertiary = Color(0xFFFFB77C),
    onTertiary = Color(0xFF472300),
    tertiaryContainer = Color(0xFF563008),
    onTertiaryContainer = Color(0xFFFFE0C7),
    background = Color(0xFF0D0F14),
    onBackground = Color(0xFFF0F2F8),
    surface = Color(0xFF0D0F14),
    onSurface = Color(0xFFF0F2F8),
    surfaceVariant = Color(0xFF232736),
    onSurfaceVariant = Color(0xFFB5BCD1),
    surfaceContainerLowest = Color(0xFF080A0E),
    surfaceContainerLow = Color(0xFF141720),
    surfaceContainer = Color(0xFF1A1E2A),
    surfaceContainerHigh = Color(0xFF232938),
    surfaceContainerHighest = Color(0xFF2E3548),
    outline = Color(0xFF4C556E),
    outlineVariant = Color(0xFF2E3447),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF5C1919),
    onErrorContainer = Color(0xFFFFDAD6),
)

private val ExpressiveLightScheme = lightColorScheme(
    primary = Color(0xFF2563EB),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE7FF),
    onPrimaryContainer = Color(0xFF08245E),
    secondary = Color(0xFF4B5574),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE2E7F7),
    onSecondaryContainer = Color(0xFF131B33),
    tertiary = Color(0xFFB45309),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFE7CE),
    onTertiaryContainer = Color(0xFF3A1A00),
    background = Color(0xFFF1F4F9),
    onBackground = Color(0xFF111521),
    surface = Color(0xFFF1F4F9),
    onSurface = Color(0xFF111521),
    surfaceVariant = Color(0xFFE0E5F0),
    onSurfaceVariant = Color(0xFF454D63),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8FAFE),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFEAF0FA),
    surfaceContainerHighest = Color(0xFFDFE6F2),
    outline = Color(0xFF6E768E),
    outlineVariant = Color(0xFFCFD6E4),
    error = Color(0xFFC62828),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFE0E0),
    onErrorContainer = Color(0xFF410002),
)

val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

val ExpressiveTypography = Typography(
    displaySmall = TextStyle(fontSize = 36.sp, lineHeight = 42.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
    headlineSmall = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp),
    titleLarge = TextStyle(fontSize = 19.sp, lineHeight = 25.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 21.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium),
)

object BrandColors {
    val Success = Color(0xFF16A34A)
    val SuccessDark = Color(0xFF4ADE80)
    val Flame = Color(0xFFEA580C)
    val FlameDark = Color(0xFFFB923C)
    val KeglMint = Color(0xFFC7E3CE)
    val TelegramBlue = Color(0xFF229ED9)
    val ExamIndigo = Color(0xFF4F46E5)
    val ExamIndigoDark = Color(0xFF818CF8)

    @Composable
    fun adaptiveSuccess(): Color = if (LocalIsDarkTheme.current) SuccessDark else Success

    @Composable
    fun adaptiveFlame(): Color = if (LocalIsDarkTheme.current) FlameDark else Flame

    @Composable
    fun adaptiveExam(): Color = if (LocalIsDarkTheme.current) ExamIndigoDark else ExamIndigo
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun UXTrainerTheme(
    appearance: AppAppearance = AppAppearance.SYSTEM,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (appearance) {
        AppAppearance.DARK -> true
        AppAppearance.LIGHT -> false
        AppAppearance.SYSTEM -> isSystemInDarkTheme()
    }
    val context = LocalContext.current
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> ExpressiveDarkScheme
        else -> ExpressiveLightScheme
    }

    CompositionLocalProvider(LocalIsDarkTheme provides darkTheme) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            shapes = ExpressiveShapes,
            typography = ExpressiveTypography,
            content = content,
        )
    }
}
