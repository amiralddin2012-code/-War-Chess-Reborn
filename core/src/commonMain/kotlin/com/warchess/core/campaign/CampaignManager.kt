package com.warchess.core.campaign

import com.warchess.reborn.campaign.Campaign
import com.warchess.reborn.campaign.Mission

class CampaignManager(
    private val tracker: ProgressTracker = ProgressTracker(Campaign.missions.size)
) {
    fun missions(): List<Mission> = Campaign.missions
    fun mission(id: Int): Mission? = Campaign.byId(id)
    fun isUnlocked(id: Int): Boolean = tracker.isUnlocked(id)
    fun complete(id: Int, stars: Int, moves: Int): MissionProgress {
        require(mission(id) != null)
        require(isUnlocked(id)) { "Mission $id is locked" }
        return tracker.recordWin(id, stars, moves)
    }
    fun progress(): List<MissionProgress> = tracker.snapshot()
}
