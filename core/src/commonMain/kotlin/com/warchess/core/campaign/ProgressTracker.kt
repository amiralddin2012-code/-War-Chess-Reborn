package com.warchess.core.campaign

data class MissionProgress(
    val missionId: Int,
    val completed: Boolean = false,
    val bestStars: Int = 0,
    val bestMoves: Int? = null
)

class ProgressTracker(private val totalMissions: Int) {
    private val progress = mutableMapOf<Int, MissionProgress>()

    init { require(totalMissions > 0) }

    fun recordWin(missionId: Int, stars: Int, moves: Int): MissionProgress {
        require(missionId in 1..totalMissions)
        require(stars in 1..3)
        require(moves > 0)
        val old = progress[missionId] ?: MissionProgress(missionId)
        return old.copy(
            completed = true,
            bestStars = maxOf(old.bestStars, stars),
            bestMoves = minOf(old.bestMoves ?: Int.MAX_VALUE, moves)
        ).also { progress[missionId] = it }
    }

    fun isUnlocked(missionId: Int): Boolean {
        if (missionId !in 1..totalMissions) return false
        return missionId == 1 || progress[missionId - 1]?.completed == true
    }

    fun get(missionId: Int): MissionProgress? = progress[missionId]
    fun completedCount(): Int = progress.values.count { it.completed }
    fun snapshot(): List<MissionProgress> = progress.values.sortedBy { it.missionId }
}
