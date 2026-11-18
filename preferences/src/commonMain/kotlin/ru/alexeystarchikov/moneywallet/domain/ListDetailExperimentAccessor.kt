package ru.alexeystarchikov.moneywallet.domain

import kotlinx.coroutines.flow.Flow

/** A/B experiment: list-detail panes on wide windows. */
interface ListDetailExperimentAccessor {
    /** Whether list-detail panes are on; a random group is assigned on first read. */
    val enabledFlow: Flow<Boolean>
    suspend fun setEnabled(value: Boolean)

    /** Counts an app session; true when the enabled group should be asked for feedback. */
    suspend fun registerSessionAndCheckFeedback(): Boolean
    suspend fun setFeedbackAsked()
}
