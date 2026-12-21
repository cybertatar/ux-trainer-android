package design.tyncherov.uxtrainer.core.engine

import design.tyncherov.uxtrainer.core.model.*
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object DateKey {
    private val fmt = DateTimeFormatter.ISO_LOCAL_DATE

    fun today(): String = LocalDate.now().format(fmt)

    fun parse(key: String): LocalDate? = runCatching { LocalDate.parse(key, fmt) }.getOrNull()

    fun addDays(key: String, days: Long): String {
        val base = parse(key) ?: LocalDate.now()
        return base.plusDays(days).format(fmt)
    }

    fun daysBetween(from: String, to: String): Long {
        val a = parse(from) ?: return 0
        val b = parse(to) ?: return 0
        return ChronoUnit.DAYS.between(a, b)
    }
}

object SpacedRepetitionEngine {
    private val boxIntervals = listOf(1L, 3L, 7L, 14L, 30L)

    fun nextState(prev: AnswerState?, correct: Boolean, today: String): AnswerState {
        val attempts = (prev?.attempts ?: 0) + 1
        val correctTotal = (prev?.correctTotal ?: 0) + if (correct) 1 else 0
        val nextBox = if (correct) min((prev?.box ?: 0) + 1, boxIntervals.size) else 0
        val dueDate = if (correct) {
            if (nextBox >= boxIntervals.size) null
            else DateKey.addDays(today, boxIntervals[max(0, nextBox - 1)])
        } else {
            DateKey.addDays(today, 1)
        }
        return AnswerState(
            attempts = attempts,
            correctTotal = correctTotal,
            lastCorrect = correct,
            box = nextBox,
            dueDate = dueDate,
        )
    }

    fun dueQuestions(questions: List<Question>, answers: Map<String, AnswerState>, today: String): List<Question> =
        questions.filter { q ->
            val state = answers[q.id] ?: return@filter false
            val due = state.dueDate ?: return@filter false
            due <= today
        }
}

object StreakEngine {
    fun normalized(state: StreakState, today: String): StreakState {
        val dailyCount = if (state.dailyAnsweredDate == today) state.dailyAnsweredCount else 0
        val last = state.lastActiveDate ?: return state.copy(
            current = 0,
            dailyAnsweredCount = dailyCount,
            dailyAnsweredDate = today,
        )
        val gap = DateKey.daysBetween(last, today)
        val nextCurrent = when {
            gap <= 1 -> state.current
            gap == 2L && state.freezesAvailable > 0 -> state.current
            else -> 0
        }
        return state.copy(
            current = nextCurrent,
            dailyAnsweredCount = dailyCount,
            dailyAnsweredDate = today,
        )
    }

    fun recordActivity(state: StreakState, today: String, answeredDelta: Int = 1): StreakState {
        val norm = normalized(state, today)
        val newDaily = norm.dailyAnsweredCount + answeredDelta
        val alreadyToday = norm.lastActiveDate == today
        if (alreadyToday) {
            return norm.copy(dailyAnsweredCount = newDaily, dailyAnsweredDate = today)
        }
        val gap = norm.lastActiveDate?.let { DateKey.daysBetween(it, today) } ?: 999L
        val usedFreeze = gap == 2L && norm.freezesAvailable > 0
        val newCurrent = if (gap <= 1L || usedFreeze) norm.current + 1 else 1
        val earnedFreeze = newCurrent > 0 && newCurrent % 7 == 0 && norm.freezesAvailable < 3
        val nextFreezes = min(3, max(0, norm.freezesAvailable - (if (usedFreeze) 1 else 0) + (if (earnedFreeze) 1 else 0)))
        return norm.copy(
            current = newCurrent,
            best = max(norm.best, newCurrent),
            lastActiveDate = today,
            freezesAvailable = nextFreezes,
            dailyAnsweredCount = newDaily,
            dailyAnsweredDate = today,
        )
    }
}

data class WeekDaySlot(
    val date: String,
    val label: String,
    val active: Boolean,
    val frozen: Boolean,
    val isToday: Boolean,
)

object CalendarEngine {
    private val ruDays = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
    private val enDays = listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su")

    fun weekdayLabels(lang: String): List<String> = if (lang == "en") enDays else ruDays

    fun currentWeek(today: String, history: Map<String, DayActivity>, lang: String): List<WeekDaySlot> {
        val date = DateKey.parse(today) ?: LocalDate.now()
        val monday = date.with(DayOfWeek.MONDAY)
        val labels = weekdayLabels(lang)
        return (0..6).map { i ->
            val d = monday.plusDays(i.toLong()).format(DateTimeFormatter.ISO_LOCAL_DATE)
            val act = history[d]
            WeekDaySlot(
                date = d,
                label = labels[i],
                active = act?.active == true,
                frozen = act?.frozen == true,
                isToday = d == today,
            )
        }
    }
}

data class AxisScore(
    val id: String,
    val label: String,
    val shortLabel: String,
    val correct: Int,
    val total: Int,
    val pct: Int,
)

object DiagnosticEngine {
    /** 50-question UX Theory Exam: 2 questions from each of all 25 tracks. */
    fun selectExamQuestions(bundle: ContentBundle): List<Question> {
        val picked = mutableListOf<Question>()
        for (track in bundle.tracks) {
            val pool = bundle.questions.filter { it.track == track.id }.shuffled()
            picked.addAll(pool.take(2))
        }
        return picked.shuffled()
    }

    /** Honest theoretical-level label (never claims job title seniority). */
    fun theoryLevelLabel(pct: Int, lang: String): String = when {
        pct >= 88 -> if (lang == "en") "Theory: Senior level" else "Теория: уровень Senior"
        pct >= 72 -> if (lang == "en") "Theory: Middle level" else "Теория: уровень Middle"
        pct >= 52 -> if (lang == "en") "Theory: Junior+ level" else "Теория: уровень Junior+"
        else -> if (lang == "en") "Theory: Foundation level" else "Теория: базовый уровень"
    }

    fun computeAxisScores(bundle: ContentBundle, answers: Map<String, AnswerState>): List<AxisScore> {
        val qByTrack = bundle.questions.groupBy { it.track }
        return bundle.diagnosticAxes.map { axis ->
            var attempts = 0
            var correct = 0
            for (tid in axis.tracks) {
                for (q in qByTrack[tid].orEmpty()) {
                    val a = answers[q.id] ?: continue
                    attempts += a.attempts
                    correct += a.correctTotal
                }
            }
            val pct = if (attempts > 0) (correct.toDouble() / attempts * 100.0).roundToInt() else 0
            AxisScore(
                id = axis.id,
                label = axis.label,
                shortLabel = axis.shortLabel,
                correct = correct,
                total = attempts,
                pct = pct,
            )
        }
    }
}

enum class AwardShape { HEXAGON, SHIELD, CIRCLE }

data class Award(
    val id: String,
    val title: String,
    val description: String,
    val shape: AwardShape,
    val accentHex: Long,
    val current: Int,
    val target: Int,
) {
    val unlocked: Boolean get() = current >= target
}

object AchievementEngine {
    fun evaluate(progress: UserProgress, bundle: ContentBundle?, lang: String): List<Award> {
        val isEn = lang == "en"
        val bestStreak = max(progress.streak.current, progress.streak.best)
        val bestPerfect = max(progress.perfectQuizStreak, progress.bestPerfectQuizStreak)
        val totalCorrect = progress.answers.values.sumOf { it.correctTotal }
        val readCount = progress.readLessons.size

        var completedTracks = 0
        if (bundle != null) {
            val lessonsByTrack = bundle.lessons.groupBy { it.track }
            for ((_, list) in lessonsByTrack) {
                if (list.isNotEmpty() && list.all { progress.readLessons.contains(it.id) }) {
                    completedTracks += 1
                }
            }
        }

        val list = listOf(
            Award("streak-3", if (isEn) "First Spark" else "Первая искра", if (isEn) "3-day practice streak" else "3 дня занятий подряд", AwardShape.HEXAGON, 0xFFFBBF24, min(bestStreak, 3), 3),
            Award("streak-7", if (isEn) "Week in Rhythm" else "Неделя в ритме", if (isEn) "7-day streak without skips" else "7 дней подряд без пропусков", AwardShape.HEXAGON, 0xFFFB923C, min(bestStreak, 7), 7),
            Award("streak-14", if (isEn) "Iron Habit" else "Железная привычка", if (isEn) "14 days of practice in a row" else "14 дней практики подряд", AwardShape.HEXAGON, 0xFFF87171, min(bestStreak, 14), 14),
            Award("streak-30", if (isEn) "Month on Fire" else "Месяц в деле", if (isEn) "30-day streak milestone" else "30 дней подряд в тренажёре", AwardShape.HEXAGON, 0xFFFACC15, min(bestStreak, 30), 30),
            Award("perfect-1", if (isEn) "Clean Run" else "Чистый проход", if (isEn) "Finish a quiz with 100%" else "Пройди тест на 100%", AwardShape.SHIELD, 0xFF34D399, min(progress.perfectQuizzesCount, 1), 1),
            Award("perfect-3", if (isEn) "Sniper Streak" else "Серия снайпера", if (isEn) "3 flawless quizzes in a row" else "3 теста подряд без ошибок", AwardShape.SHIELD, 0xFF2DD4BF, min(bestPerfect, 3), 3),
            Award("perfect-5", if (isEn) "Flawless Five" else "Идеальная пятёрка", if (isEn) "5 flawless quizzes in a row" else "5 тестов подряд без ошибок", AwardShape.SHIELD, 0xFF818CF8, min(bestPerfect, 5), 5),
            Award("track-1", if (isEn) "Topic Master" else "Знаток темы", if (isEn) "Read all lessons of 1 topic" else "Прочитай все уроки 1 темы", AwardShape.CIRCLE, 0xFF60A5FA, min(completedTracks, 1), 1),
            Award("track-5", if (isEn) "Broad Horizons" else "Широкий кругозор", if (isEn) "Complete 5 full topics" else "Закрой полностью 5 тем", AwardShape.CIRCLE, 0xFFC084FC, min(completedTracks, 5), 5),
            Award("lessons-25", if (isEn) "Bookworm" else "Книжный червь", if (isEn) "Read 25 handbook lessons" else "Прочитай 25 уроков учебника", AwardShape.CIRCLE, 0xFF38BDF8, min(readCount, 25), 25),
            Award("correct-100", if (isEn) "Century Club" else "Сотня верных", if (isEn) "Give 100 correct answers" else "Дай 100 правильных ответов", AwardShape.HEXAGON, 0xFFE29E63, min(totalCorrect, 100), 100),
            Award("exam-1", if (isEn) "Exam Passed" else "Экзамен сдан", if (isEn) "Complete the 50-question UX Exam" else "Пройди экзамен на 50 вопросов", AwardShape.SHIELD, 0xFFA78BFA, min(progress.completedExamCount, 1), 1),
        )

        return list.sortedWith(
            compareByDescending<Award> { it.unlocked }
                .thenByDescending { it.current.toDouble() / max(1, it.target) },
        )
    }
}

object SearchEngine {
    private val SYNONYM_GROUPS: List<List<String>> = listOf(
        listOf("figma", "фигм"),
        listOf("auto layout", "autolayout", "автолейаут", "автолайаут"),
        listOf("component", "компонент"),
        listOf("variable", "переменн", "вариабл"),
        listOf("token", "токен"),
        listOf("prototyp", "прототип"),
        listOf("responsive", "адаптив", "респонсив"),
        listOf("handoff", "хэндофф", "хендофф"),
        listOf("wireframe", "вайрфрейм", "варфрейм"),
        listOf("flow", "флоу", "юзерфлоу"),
        listOf("motion", "моушн", "анимац"),
        listOf("wcag", "a11y", "доступност", "вцаг", "всаг"),
        listOf("hig", "apple", "ios", "айос", "эппл", "хиг"),
        listOf("material", "android", "материал", "андроид"),
        listOf("contrast", "контраст"),
        listOf("typography", "типографик", "шрифт"),
        listOf("heuristic", "nielsen", "эвристик", "нильсен"),
        listOf("fitts", "фиттс"),
        listOf("hick", "хик"),
        listOf("jakob", "якоб"),
        listOf("miller", "миллер"),
        listOf("gestalt", "гештальт"),
        listOf("retention", "ретеншн", "удержан"),
        listOf("conversion", "конверс"),
        listOf("funnel", "воронка", "воронк"),
        listOf("onboarding", "онбординг"),
        listOf("skeleton", "скелетон"),
        listOf("modal", "модал"),
        listOf("sheet", "шторк", "боттомшит"),
        listOf("research", "ресёрч", "ресерч", "исследован"),
        listOf("usability", "юзабилити"),
        listOf("persona", "персон"),
        listOf("jtbd", "джтбд"),
        listOf("cjm", "сиджейэм", "сжм"),
        listOf("whiteboard", "вайтборд"),
        listOf("portfolio", "портфолио", "кейс"),
        listOf("critique", "review", "критик", "ревью"),
        listOf("dark", "темн", "дарк"),
        listOf("ai", "ии", "нейросет"),
        listOf("prompt", "промпт"),
        listOf("brief", "бриф"),
        listOf("story", "stories", "стори"),
        listOf("diamond", "даймонд", "ромб"),
        listOf("design system", "дизайн-систем", "дизайн систем"),
        listOf("architecture", "инфоархитектур", "архитектур"),
        listOf("writing", "райтинг", "копирайт"),
    )

    private const val EN_LAYOUT = "qwertyuiop[]asdfghjkl;'zxcvbnm,."
    private const val RU_LAYOUT = "йцукенгшщзхъфывапролджэячсмитьбю"

    private fun normalize(s: String): String = s.lowercase().replace('ё', 'е')

    private fun flipLayout(token: String): String? {
        val isLat = token.all { it in 'a'..'z' || it in "[];',." }
        val isCyr = token.all { it in 'а'..'я' }
        if (!isLat && !isCyr) return null
        val from = if (isLat) EN_LAYOUT else RU_LAYOUT
        val to = if (isLat) RU_LAYOUT else EN_LAYOUT
        val sb = StringBuilder(token.length)
        for (ch in token) {
            val idx = from.indexOf(ch)
            sb.append(if (idx >= 0) to[idx] else ch)
        }
        val out = sb.toString()
        return if (out == token) null else out
    }

    fun expandToken(token: String): List<String> {
        val variants = LinkedHashSet<String>()
        variants.add(token)
        flipLayout(token)?.let { variants.add(it) }
        val seeds = variants.toList()
        for (seed in seeds) {
            if (seed.length < 2) continue
            for (group in SYNONYM_GROUPS) {
                val matched = group.any { g ->
                    if (g.length <= 2) seed == g else seed.startsWith(g) || g.startsWith(seed)
                }
                if (matched) variants.addAll(group)
            }
        }
        return variants.toList()
    }

    private fun hasAny(haystack: String, needles: List<String>): Boolean =
        needles.any { haystack.contains(it) }

    fun searchLessons(query: String, bundle: ContentBundle, limit: Int = 40): List<Lesson> {
        val normQuery = normalize(query.trim())
        val tokens = normQuery.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return emptyList()

        val tokenGroups = tokens.map { expandToken(it) }
        val tracks = bundle.tracks.associateBy { it.id }

        val scored = ArrayList<Pair<Lesson, Int>>()
        for (lesson in bundle.lessons) {
            val title = normalize(lesson.title)
            val desc = normalize(lesson.description)
            val topics = normalize(lesson.topics.joinToString(" "))
            val trackTitle = normalize(tracks[lesson.track]?.title.orEmpty())

            val headingsSb = StringBuilder()
            val bodySb = StringBuilder()
            for (b in lesson.blocks) {
                when (b.type) {
                    "h" -> b.text?.let { headingsSb.append(' ').append(it) }
                    "term" -> {
                        b.term?.let { headingsSb.append(' ').append(it) }
                        b.text?.let { bodySb.append(' ').append(it) }
                    }
                    "list" -> b.items?.forEach { bodySb.append(' ').append(it) }
                    "image", "compare" -> b.caption?.let { bodySb.append(' ').append(it) }
                    else -> b.text?.let { bodySb.append(' ').append(it) }
                }
            }
            for (t in lesson.takeaways) bodySb.append(' ').append(t)

            val headingsNorm = normalize(headingsSb.toString())
            val bodyNorm = normalize(bodySb.toString())
            val allNorm = "$title $desc $topics $trackTitle $headingsNorm $bodyNorm"

            if (!tokenGroups.all { group -> hasAny(allNorm, group) }) continue

            var score = 0
            if (title.contains(normQuery)) score += 16
            if (title.startsWith(normQuery)) score += 8
            for (group in tokenGroups) {
                if (hasAny(title, group)) score += 10
                if (hasAny(topics, group)) score += 6
                if (hasAny(desc, group)) score += 5
                if (hasAny(headingsNorm, group)) score += 4
                if (hasAny(trackTitle, group)) score += 3
                if (hasAny(bodyNorm, group)) score += 1
            }
            if (score > 0) scored.add(lesson to score)
        }

        return scored.sortedByDescending { it.second }.take(limit).map { it.first }
    }
}
