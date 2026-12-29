package com.inhabit.app.core.alarm

import com.inhabit.app.data.local.HabitEntity

/**
 * Pure graph validator ensuring habit chains cannot form self-links or circular loops.
 */
object HabitLinkValidator {

    const val MIN_DELAY_MINUTES = 1
    const val MAX_DELAY_MINUTES = 240

    fun normalizeDelayMinutes(delayMinutes: Int): Int =
        delayMinutes.coerceIn(MIN_DELAY_MINUTES, MAX_DELAY_MINUTES)

    fun wouldCreateCycle(
        habitId: Long,
        candidateParentId: Long?,
        allHabits: List<HabitEntity>,
    ): Boolean {
        if (candidateParentId == null || candidateParentId <= 0L) return false
        if (habitId > 0L && candidateParentId == habitId) return true

        val byId = allHabits.associateBy { it.id }
        val visited = mutableSetOf<Long>()
        var cursor: Long? = candidateParentId
        while (cursor != null && cursor > 0L) {
            if (habitId > 0L && cursor == habitId) return true
            if (!visited.add(cursor)) return true
            cursor = byId[cursor]?.linkedParentHabitId
        }
        return false
    }

    fun isValidParentLink(
        habitId: Long,
        candidateParentId: Long?,
        allHabits: List<HabitEntity>,
    ): Boolean {
        if (candidateParentId == null) return true
        if (candidateParentId <= 0L) return false
        if (allHabits.none { it.id == candidateParentId }) return false
        return !wouldCreateCycle(habitId, candidateParentId, allHabits)
    }

    fun validParentCandidates(
        habitId: Long,
        allHabits: List<HabitEntity>,
    ): List<HabitEntity> = allHabits.filter { candidate ->
        candidate.id > 0L &&
            candidate.id != habitId &&
            !wouldCreateCycle(habitId, candidate.id, allHabits)
    }
}
