package com.gorman.ourmemoryapp.ui.game.route.models

enum class QuestCheckMode(val points: Int) {
    QR(QUEST_QR_POINTS),
    REMOTE(QUEST_REMOTE_POINTS);

    companion object {
        const val QR_POINTS = QUEST_QR_POINTS
        const val REMOTE_POINTS = QUEST_REMOTE_POINTS
    }
}

private const val QUEST_QR_POINTS = 40
private const val QUEST_REMOTE_POINTS = 20
