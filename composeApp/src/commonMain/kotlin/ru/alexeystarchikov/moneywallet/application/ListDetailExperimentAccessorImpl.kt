package ru.alexeystarchikov.moneywallet.application

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import ru.alexeystarchikov.moneywallet.domain.DataStoreFactory
import ru.alexeystarchikov.moneywallet.domain.ListDetailExperimentAccessor
import kotlin.random.Random

// shortcut: the group is assigned on the device, so the split can't change without a release; move to remote config if needed
class ListDetailExperimentAccessorImpl(
    dataStoreFactory: DataStoreFactory,
    private val coinFlip: () -> Boolean = { Random.nextBoolean() }
) : ListDetailExperimentAccessor {
    private val preferences = dataStoreFactory.create(EXPERIMENTS_PREFERENCES_LIST_DETAILS_PREFS_NAME)

    override val enabledFlow: Flow<Boolean> = preferences.data
        .map { it[LIST_DETAIL_ENABLED] }
        .onEach { if (it == null) assignGroup() }
        .filterNotNull()

    private suspend fun assignGroup() {
        preferences.edit {
            if (it[LIST_DETAIL_ENABLED] == null)
                it[LIST_DETAIL_ENABLED] = coinFlip()
        }
    }

    override suspend fun setEnabled(value: Boolean) {
        preferences.edit { it[LIST_DETAIL_ENABLED] = value }
    }

    override suspend fun registerSessionAndCheckFeedback(): Boolean {
        assignGroup()
        val prefs = preferences.edit {
            it[LIST_DETAIL_SESSIONS] = (it[LIST_DETAIL_SESSIONS] ?: 0) + 1
        }
        return prefs[LIST_DETAIL_ENABLED] == true &&
            prefs[LIST_DETAIL_FEEDBACK_ASKED] != true &&
            (prefs[LIST_DETAIL_SESSIONS] ?: 0) >= FEEDBACK_AFTER_SESSIONS
    }

    override suspend fun setFeedbackAsked() {
        preferences.edit { it[LIST_DETAIL_FEEDBACK_ASKED] = true }
    }

    companion object {
        private const val EXPERIMENTS_PREFERENCES_LIST_DETAILS_PREFS_NAME = "experiments-preferences-list-details"
        private const val FEEDBACK_AFTER_SESSIONS = 3
        private val LIST_DETAIL_ENABLED = booleanPreferencesKey("exp_list_detail")
        private val LIST_DETAIL_SESSIONS = intPreferencesKey("exp_list_detail_sessions")
        private val LIST_DETAIL_FEEDBACK_ASKED = booleanPreferencesKey("exp_list_detail_feedback_asked")
    }
}
