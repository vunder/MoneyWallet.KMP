package ru.alexeystarchikov.moneywallet.application

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import ru.alexeystarchikov.moneywallet.domain.DataStoreFactory
import ru.alexeystarchikov.moneywallet.domain.ListDetailExperimentAccessor
import kotlin.random.Random

// shortcut: the group is assigned on the device, so the split can't change without a release; move to remote config if needed
class ListDetailExperimentAccessorImpl(dataStoreFactory: DataStoreFactory) :
    ListDetailExperimentAccessor {
    private val preferences = dataStoreFactory.create(EXPERIMENTS_LIST_DETAILS_PREFS_NAME)

    override val enabledFlow: Flow<Boolean> = preferences.data
        .map { it[LIST_DETAIL_ENABLED] }
        .onEach { if (it == null) assignGroup() }
        .filterNotNull()

    private suspend fun assignGroup() {
        preferences.edit {
            if (it[LIST_DETAIL_ENABLED] == null)
                it[LIST_DETAIL_ENABLED] = true
        }
    }

    override suspend fun setEnabled(value: Boolean) {
        preferences.edit { it[LIST_DETAIL_ENABLED] = value }
    }

    companion object {
        private const val EXPERIMENTS_LIST_DETAILS_PREFS_NAME = "experiments-list-details"
        private val LIST_DETAIL_ENABLED = booleanPreferencesKey("exp_list_detail")
    }
}
