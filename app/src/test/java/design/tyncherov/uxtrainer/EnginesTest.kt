package design.tyncherov.uxtrainer

import design.tyncherov.uxtrainer.core.engine.*
import design.tyncherov.uxtrainer.core.model.*
import org.junit.Assert.*
import org.junit.Test

class EnginesTest {
    @Test
    fun streakIncrementsAndUsesFreeze() {
        val day1 = StreakEngine.recordActivity(StreakState(), "2026-12-18")
        assertEquals(1, day1.current)
        val day2 = StreakEngine.recordActivity(day1, "2026-12-19")
        assertEquals(2, day2.current)
        // Skip 2026-12-20, resume 2026-12-21 using 1 freeze
        val day4 = StreakEngine.recordActivity(day2, "2026-12-21")
        assertEquals(3, day4.current)
        assertEquals(0, day4.freezesAvailable)
    }

    @Test
    fun spacedRepetitionResetsBoxOnWrong() {
        val right = SpacedRepetitionEngine.nextState(null, correct = true, today = "2026-12-21")
        assertEquals(1, right.box)
        assertEquals("2026-12-22", right.dueDate)
        val wrong = SpacedRepetitionEngine.nextState(right, correct = false, today = "2026-12-22")
        assertEquals(0, wrong.box)
        assertEquals("2026-12-23", wrong.dueDate)
    }

    @Test
    fun achievementsUnlockFromStreak() {
        val progress = UserProgress(streak = StreakState(current = 14, best = 14))
        val awards = AchievementEngine.evaluate(progress, null, "ru")
        assertEquals(12, awards.size)
        assertTrue(awards.first { it.id == "streak-3" }.unlocked)
        assertTrue(awards.first { it.id == "streak-7" }.unlocked)
        assertTrue(awards.first { it.id == "streak-14" }.unlocked)
        assertFalse(awards.first { it.id == "streak-30" }.unlocked)
    }

    @Test
    fun quizGradeBoundaries() {
        assertEquals(QuizGrade.EXCELLENT, QuizGrade.from(92))
        assertEquals(QuizGrade.GOOD, QuizGrade.from(75))
        assertEquals(QuizGrade.FAIR, QuizGrade.from(55))
        assertEquals(QuizGrade.POOR, QuizGrade.from(40))
    }
}
