package design.tyncherov.uxtrainer.ui.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import design.tyncherov.uxtrainer.core.audio.SoundCue
import design.tyncherov.uxtrainer.core.audio.SoundPlayer
import design.tyncherov.uxtrainer.core.data.ContentRepository
import design.tyncherov.uxtrainer.core.data.ProgressStore
import design.tyncherov.uxtrainer.core.data.TelegramSyncService
import design.tyncherov.uxtrainer.core.engine.*
import design.tyncherov.uxtrainer.core.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.roundToInt

enum class MainTab { PROGRESS, TOPICS, HANDBOOK, SEARCH }

sealed interface QuizMode {
    data object DailyMix : QuizMode
    data object Review : QuizMode
    data class TrackPractice(val track: Track) : QuizMode
    data class LessonPractice(val lesson: Lesson) : QuizMode
    data object Exam : QuizMode

    fun title(lang: String): String = when (this) {
        DailyMix -> if (lang == "en") "Quick Warm-up" else "Быстрая разминка"
        Review -> if (lang == "en") "Mistake Review" else "Повторение ошибок"
        is TrackPractice -> track.title
        is LessonPractice -> lesson.title
        Exam -> if (lang == "en") "UX Theory Exam" else "Экзамен по теории UX"
    }
}

data class QuizSession(
    val mode: QuizMode,
    val questions: List<Question>,
)

sealed interface OverlayScreen {
    data object None : OverlayScreen
    data object Profile : OverlayScreen
    data object Settings : OverlayScreen
    data object Calendar : OverlayScreen
    data class LearnTrack(val trackId: String) : OverlayScreen
    data class LessonDetail(val lessonId: String, val backToTrack: String? = null) : OverlayScreen
    data class Quiz(val session: QuizSession) : OverlayScreen
}

data class AppUiState(
    val isLoading: Boolean = true,
    val content: ContentBundle? = null,
    val illustrations: Map<String, IllustrationAsset> = emptyMap(),
    val progress: UserProgress = UserProgress(),
    val selectedTab: MainTab = MainTab.PROGRESS,
    val overlay: OverlayScreen = OverlayScreen.None,
    val showExamIntro: Boolean = false,
    val searchQuery: String = "",
    val isTelegramLinked: Boolean = false,
    val isSyncing: Boolean = false,
    val syncError: String? = null,
) {
    val lang: String get() = progress.language.resolvedCode()
    val isEn: Boolean get() = lang == "en"
    fun tr(ru: String, en: String): String = if (isEn) en else ru

    val resolvedDisplayName: String
        get() {
            val trimmed = progress.displayName.trim()
            if (trimmed.isNotEmpty()) return trimmed
            progress.telegramFirstName?.takeIf { it.isNotBlank() }?.let { return it }
            return tr("Дизайнер", "Designer")
        }

    val totalAttempts: Int get() = progress.answers.values.sumOf { it.attempts }
    val totalCorrect: Int get() = progress.answers.values.sumOf { it.correctTotal }
    val accuracyPct: Int
        get() = if (totalAttempts > 0) (totalCorrect.toDouble() / totalAttempts * 100.0).roundToInt() else 0

    val dueQuestions: List<Question>
        get() = content?.let { SpacedRepetitionEngine.dueQuestions(it.questions, progress.answers, DateKey.today()) }.orEmpty()

    val awards: List<Award>
        get() = AchievementEngine.evaluate(progress, content, lang)

    val axisScores: List<AxisScore>
        get() = content?.let { DiagnosticEngine.computeAxisScores(it, progress.answers) }.orEmpty()

    val weekSlots: List<WeekDaySlot>
        get() = CalendarEngine.currentWeek(DateKey.today(), progress.dailyHistory, lang)
}

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = ContentRepository(app)
    private val store = ProgressStore(app)

    private val _state = MutableStateFlow(AppUiState())
    val state: StateFlow<AppUiState> = _state.asStateFlow()

    init {
        bootstrap()
    }

    private fun bootstrap() {
        viewModelScope.launch {
            val saved = store.load()
            val normalized = saved.copy(streak = StreakEngine.normalized(saved.streak, DateKey.today()))
            SoundPlayer.isEnabled = normalized.soundsEnabled
            val langCode = normalized.language.resolvedCode()
            val content = repo.loadContent(langCode)
            val illustrations = repo.loadIllustrations(langCode)
            val linked = store.loadToken() != null

            _state.value = AppUiState(
                isLoading = false,
                content = content,
                illustrations = illustrations,
                progress = normalized,
                isTelegramLinked = linked,
            )

            if (linked) {
                syncWithTelegram(silent = true)
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _state.update { it.copy(selectedTab = tab) }
    }

    fun setSearchQuery(query: String) {
        _state.update { it.copy(searchQuery = query) }
    }

    fun openOverlay(screen: OverlayScreen) {
        _state.update { it.copy(overlay = screen) }
    }

    fun closeOverlay() {
        _state.update { it.copy(overlay = OverlayScreen.None) }
    }

    fun setShowExamIntro(show: Boolean) {
        _state.update { it.copy(showExamIntro = show) }
    }

    fun startDailyMix(count: Int = 5) {
        val bundle = _state.value.content ?: return
        val progress = _state.value.progress
        val due = SpacedRepetitionEngine.dueQuestions(bundle.questions, progress.answers, DateKey.today()).shuffled()
        val unanswered = bundle.questions.filter { progress.answers[it.id] == null }.shuffled()
        val fallback = bundle.questions.shuffled()
        val picked = LinkedHashSet<Question>()
        for (pool in listOf(due, unanswered, fallback)) {
            for (q in pool) {
                if (picked.size < count) picked.add(q)
            }
        }
        if (picked.isNotEmpty()) {
            openOverlay(OverlayScreen.Quiz(QuizSession(QuizMode.DailyMix, picked.toList())))
        }
    }

    fun startReview(limit: Int = 10) {
        val due = _state.value.dueQuestions.shuffled().take(limit)
        if (due.isNotEmpty()) {
            openOverlay(OverlayScreen.Quiz(QuizSession(QuizMode.Review, due)))
        }
    }

    fun startTrackPractice(track: Track, count: Int = 8) {
        val bundle = _state.value.content ?: return
        val progress = _state.value.progress
        val all = bundle.questions.filter { it.track == track.id }
        val unanswered = all.filter { progress.answers[it.id] == null }.shuffled()
        val rest = all.filter { progress.answers[it.id] != null }.shuffled()
        val picked = (unanswered + rest).take(count)
        if (picked.isNotEmpty()) {
            openOverlay(OverlayScreen.Quiz(QuizSession(QuizMode.TrackPractice(track), picked)))
        }
    }

    fun startLessonPractice(lesson: Lesson) {
        val bundle = _state.value.content ?: return
        val map = bundle.questions.associateBy { it.id }
        val picked = lesson.practice.mapNotNull { map[it] }
        if (picked.isNotEmpty()) {
            openOverlay(OverlayScreen.Quiz(QuizSession(QuizMode.LessonPractice(lesson), picked)))
        }
    }

    fun startExam() {
        val bundle = _state.value.content ?: return
        val picked = DiagnosticEngine.selectExamQuestions(bundle)
        if (picked.isNotEmpty()) {
            _state.update { it.copy(showExamIntro = false, overlay = OverlayScreen.Quiz(QuizSession(QuizMode.Exam, picked))) }
        }
    }

    fun recordAnswer(questionId: String, correct: Boolean) {
        val today = DateKey.today()
        SoundPlayer.play(if (correct) SoundCue.CORRECT else SoundCue.WRONG)
        updateProgress { p ->
            val nextAns = SpacedRepetitionEngine.nextState(p.answers[questionId], correct, today)
            val nextAnswers = p.answers + (questionId to nextAns)
            val prevDay = p.dailyHistory[today] ?: DayActivity(date = today)
            val nextDay = prevDay.copy(
                answers = prevDay.answers + 1,
                correct = prevDay.correct + if (correct) 1 else 0,
                active = true,
            )
            val nextStreak = StreakEngine.recordActivity(p.streak, today, answeredDelta = 1)
            if (p.streak.dailyAnsweredCount < p.streak.dailyGoal && nextStreak.dailyAnsweredCount >= nextStreak.dailyGoal) {
                SoundPlayer.play(SoundCue.STREAK_GOAL)
            }
            p.copy(
                answers = nextAnswers,
                dailyHistory = p.dailyHistory + (today to nextDay),
                streak = nextStreak,
            )
        }
        if (_state.value.isTelegramLinked) {
            viewModelScope.launch { syncWithTelegram(silent = true) }
        }
    }

    fun recordQuizCompletion(perfect: Boolean, isExam: Boolean, passed: Boolean) {
        SoundPlayer.play(if (passed) SoundCue.QUIZ_PASS else SoundCue.QUIZ_FAIL)
        updateProgress { p ->
            val nextPerfectStreak = if (perfect) p.perfectQuizStreak + 1 else 0
            p.copy(
                completedQuizzesCount = p.completedQuizzesCount + 1,
                perfectQuizzesCount = p.perfectQuizzesCount + if (perfect) 1 else 0,
                perfectQuizStreak = nextPerfectStreak,
                bestPerfectQuizStreak = max(p.bestPerfectQuizStreak, nextPerfectStreak),
                completedExamCount = p.completedExamCount + if (isExam) 1 else 0,
            )
        }
    }

    fun toggleLessonRead(lessonId: String) {
        val today = DateKey.today()
        val wasRead = _state.value.progress.readLessons.contains(lessonId)
        if (!wasRead) SoundPlayer.play(SoundCue.LESSON_READ)
        updateProgress { p ->
            if (wasRead) {
                p.copy(readLessons = p.readLessons - lessonId)
            } else {
                val prevDay = p.dailyHistory[today] ?: DayActivity(date = today)
                val nextDay = prevDay.copy(active = true)
                p.copy(
                    readLessons = p.readLessons + lessonId,
                    dailyHistory = p.dailyHistory + (today to nextDay),
                    streak = StreakEngine.recordActivity(p.streak, today, answeredDelta = 0),
                )
            }
        }
        if (_state.value.isTelegramLinked) {
            viewModelScope.launch { syncWithTelegram(silent = true) }
        }
    }

    fun markLessonRead(lessonId: String) {
        val today = DateKey.today()
        val wasRead = _state.value.progress.readLessons.contains(lessonId)
        if (!wasRead) SoundPlayer.play(SoundCue.LESSON_READ)
        updateProgress { p ->
            val prevDay = p.dailyHistory[today] ?: DayActivity(date = today)
            val nextDay = prevDay.copy(active = true)
            p.copy(
                readLessons = p.readLessons + lessonId,
                dailyHistory = p.dailyHistory + (today to nextDay),
                streak = StreakEngine.recordActivity(p.streak, today, answeredDelta = 0),
            )
        }
        if (_state.value.isTelegramLinked) {
            viewModelScope.launch { syncWithTelegram(silent = true) }
        }
    }

    fun completeOnboarding(name: String, avatarPreset: String, customAvatarUri: String?, dailyGoal: Int) {
        updateProgress { p ->
            p.copy(
                displayName = name.trim(),
                avatarPreset = avatarPreset,
                customAvatarUri = customAvatarUri,
                streak = p.streak.copy(dailyGoal = dailyGoal),
                hasCompletedOnboarding = true,
            )
        }
    }

    fun updateDisplayName(name: String) {
        updateProgress { it.copy(displayName = name.trim()) }
    }

    fun updateAvatar(preset: String, customUri: String?) {
        updateProgress { it.copy(avatarPreset = preset, customAvatarUri = customUri) }
    }

    fun setAppearance(appearance: AppAppearance) {
        updateProgress { it.copy(appearance = appearance) }
    }

    fun setDynamicColor(enabled: Boolean) {
        updateProgress { it.copy(dynamicColor = enabled) }
    }

    fun setSoundsEnabled(enabled: Boolean) {
        SoundPlayer.isEnabled = enabled
        updateProgress { it.copy(soundsEnabled = enabled) }
    }

    fun setDailyGoal(goal: Int) {
        updateProgress { it.copy(streak = it.streak.copy(dailyGoal = goal.coerceIn(3, 20))) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            val updated = _state.value.progress.copy(language = language)
            store.save(updated)
            val code = language.resolvedCode()
            val content = repo.loadContent(code)
            val illustrations = repo.loadIllustrations(code)
            _state.update {
                it.copy(
                    progress = updated,
                    content = content,
                    illustrations = illustrations,
                )
            }
            design.tyncherov.uxtrainer.widget.WidgetUpdater.updateAll(getApplication())
        }
    }

    fun handleDeepLinkCode(code: String) {
        val digits = code.filter { it.isDigit() }
        if (digits.length == 6) {
            openOverlay(OverlayScreen.Settings)
            linkWithTelegram(digits)
        }
    }

    fun linkWithTelegram(code: String) {
        val digits = code.filter { it.isDigit() }
        if (digits.length != 6) {
            _state.update { it.copy(syncError = it.tr("Введи 6-значный код из бота.", "Enter the 6-digit code from the bot.")) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isSyncing = true, syncError = null) }
            try {
                val res = TelegramSyncService.exchange(digits)
                store.saveToken(res.token)
                _state.update { it.copy(isTelegramLinked = true) }
                syncWithTelegram(silent = false)
            } catch (e: Exception) {
                _state.update { it.copy(isSyncing = false, syncError = e.message ?: "Sync failed") }
            }
        }
    }

    fun syncWithTelegram(silent: Boolean = false) {
        val token = store.loadToken() ?: return
        viewModelScope.launch {
            if (!silent) _state.update { it.copy(isSyncing = true, syncError = null) }
            try {
                val remote = TelegramSyncService.sync(_state.value.progress, token)
                updateProgress { p ->
                    val mergedAnswers = p.answers.toMutableMap()
                    for ((qid, r) in remote.answers) {
                        val l = mergedAnswers[qid]
                        mergedAnswers[qid] = if (l == null) {
                            r
                        } else {
                            val useRemote = r.attempts >= l.attempts
                            AnswerState(
                                attempts = max(l.attempts, r.attempts),
                                correctTotal = max(l.correctTotal, r.correctTotal),
                                lastCorrect = if (useRemote) r.lastCorrect else l.lastCorrect,
                                box = if (useRemote) r.box else l.box,
                                dueDate = if (useRemote) r.dueDate else l.dueDate,
                            )
                        }
                    }
                    val mergedHistory = p.dailyHistory.toMutableMap()
                    for ((date, rd) in remote.dailyHistory) {
                        val ld = mergedHistory[date]
                        mergedHistory[date] = if (ld == null) {
                            rd
                        } else {
                            ld.copy(
                                answers = max(ld.answers, rd.answers),
                                correct = max(ld.correct, rd.correct),
                                active = ld.active || rd.active,
                                frozen = ld.frozen || rd.frozen,
                            )
                        }
                    }
                    val mergedLastDate = listOfNotNull(p.streak.lastActiveDate, remote.streak.lastActiveDate).maxOrNull()
                    p.copy(
                        answers = mergedAnswers,
                        readLessons = p.readLessons + remote.readLessons,
                        dailyHistory = mergedHistory,
                        streak = p.streak.copy(
                            current = max(p.streak.current, remote.streak.current),
                            best = max(p.streak.best, remote.streak.best),
                            freezesAvailable = max(p.streak.freezesAvailable, remote.streak.freezesAvailable),
                            lastActiveDate = mergedLastDate,
                        ),
                        telegramFirstName = remote.firstName,
                        telegramUsername = remote.username,
                        lastSyncedAtMs = System.currentTimeMillis(),
                    )
                }
                if (!silent) _state.update { it.copy(isSyncing = false, syncError = null) }
            } catch (e: Exception) {
                if (!silent) _state.update { it.copy(isSyncing = false, syncError = e.message ?: "Sync error") }
            }
        }
    }

    fun unlinkTelegram() {
        viewModelScope.launch {
            store.loadToken()?.let { TelegramSyncService.logout(it) }
            store.clearToken()
            updateProgress { it.copy(telegramFirstName = null, telegramUsername = null, lastSyncedAtMs = null) }
            _state.update { it.copy(isTelegramLinked = false, syncError = null) }
        }
    }

    fun resetProgress() {
        viewModelScope.launch {
            val fresh = UserProgress(hasCompletedOnboarding = true, language = _state.value.progress.language)
            store.save(fresh)
            _state.update { it.copy(progress = fresh) }
        }
    }

    private fun updateProgress(transform: (UserProgress) -> UserProgress) {
        val next = transform(_state.value.progress)
        _state.update { it.copy(progress = next) }
        viewModelScope.launch {
            store.save(next)
            design.tyncherov.uxtrainer.widget.WidgetUpdater.updateAll(getApplication())
        }
    }
}
