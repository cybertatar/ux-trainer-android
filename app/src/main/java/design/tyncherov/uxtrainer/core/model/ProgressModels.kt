package design.tyncherov.uxtrainer.core.model

import kotlinx.serialization.Serializable
import java.util.Locale

@Serializable
enum class AppLanguage {
    SYSTEM, RU, EN;

    fun resolvedCode(): String = when (this) {
        RU -> "ru"
        EN -> "en"
        SYSTEM -> if (Locale.getDefault().language.lowercase().startsWith("ru")) "ru" else "en"
    }

    fun title(lang: String): String = when (this) {
        SYSTEM -> if (lang == "en") "System" else "Система"
        RU -> "Русский"
        EN -> "English"
    }
}

@Serializable
enum class AppAppearance {
    SYSTEM, LIGHT, DARK;

    fun title(lang: String): String = when (this) {
        SYSTEM -> if (lang == "en") "System" else "Система"
        LIGHT -> if (lang == "en") "Light" else "Светлая"
        DARK -> if (lang == "en") "Dark" else "Тёмная"
    }
}

@Serializable
data class DayActivity(
    val date: String,
    val answers: Int = 0,
    val correct: Int = 0,
    val active: Boolean = false,
    val frozen: Boolean = false,
)

@Serializable
data class AnswerState(
    val attempts: Int = 0,
    val correctTotal: Int = 0,
    val lastCorrect: Boolean = false,
    val box: Int = 0,
    val dueDate: String? = null,
)

@Serializable
data class StreakState(
    val current: Int = 0,
    val best: Int = 0,
    val lastActiveDate: String? = null,
    val freezesAvailable: Int = 1,
    val dailyGoal: Int = 5,
    val dailyAnsweredCount: Int = 0,
    val dailyAnsweredDate: String? = null,
)

@Serializable
data class UserProgress(
    val answers: Map<String, AnswerState> = emptyMap(),
    val readLessons: Set<String> = emptySet(),
    val dailyHistory: Map<String, DayActivity> = emptyMap(),
    val streak: StreakState = StreakState(),
    val appearance: AppAppearance = AppAppearance.SYSTEM,
    val dynamicColor: Boolean = false,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val soundsEnabled: Boolean = true,
    val displayName: String = "",
    val avatarPreset: String = "kegl-mint",
    val customAvatarUri: String? = null,
    val hasCompletedOnboarding: Boolean = false,
    val perfectQuizStreak: Int = 0,
    val bestPerfectQuizStreak: Int = 0,
    val completedQuizzesCount: Int = 0,
    val perfectQuizzesCount: Int = 0,
    val completedExamCount: Int = 0,
    val telegramFirstName: String? = null,
    val telegramUsername: String? = null,
    val lastSyncedAtMs: Long? = null,
)

enum class QuizGrade(val minPct: Int) {
    EXCELLENT(90),
    GOOD(70),
    FAIR(50),
    POOR(0);

    fun title(lang: String): String = when (this) {
        EXCELLENT -> if (lang == "en") "Excellent!" else "Отлично!"
        GOOD -> if (lang == "en") "Good job!" else "Хорошо!"
        FAIR -> if (lang == "en") "Fair" else "Удовлетворительно"
        POOR -> if (lang == "en") "Needs practice" else "Нужно подтянуть"
    }

    fun subtitle(lang: String): String = when (this) {
        EXCELLENT -> if (lang == "en") "Clean pass! Kegle is thrilled." else "Чистое прохождение! Кегль в восторге."
        GOOD -> if (lang == "en") "Solid foundation. A couple of details to polish." else "Уверенный результат. Осталось отполировать пару деталей."
        FAIR -> if (lang == "en") "Core ideas are there. Mistakes are queued for review." else "Основа есть, ошибки уже в очереди повторения."
        POOR -> if (lang == "en") "Kegle's bowl is empty. Let's review the lessons and try again." else "Миска Кегля пуста. Загляни в уроки и попробуй ещё раз."
    }

    val isPositive: Boolean get() = this == EXCELLENT || this == GOOD

    companion object {
        fun from(pct: Int): QuizGrade = when {
            pct >= 90 -> EXCELLENT
            pct >= 70 -> GOOD
            pct >= 50 -> FAIR
            else -> POOR
        }
    }
}
