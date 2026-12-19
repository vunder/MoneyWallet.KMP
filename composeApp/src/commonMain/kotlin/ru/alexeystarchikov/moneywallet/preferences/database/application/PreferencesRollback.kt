package ru.alexeystarchikov.moneywallet.preferences.database.application

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import ru.alexeystarchikov.moneywallet.domain.CustomReportStorageProvider
import ru.alexeystarchikov.moneywallet.domain.PreferenceBackupRestore
import ru.alexeystarchikov.moneywallet.domain.PreferenceRollback
import ru.alexeystarchikov.moneywallet.domain.prepareRollback

/**
 * Remembers the preferences which a database restore overwrites, so that a failed one can put
 * them back with [rollback].
 *
 * Which report storages are written depends on the backup, so each one is remembered right before
 * its first change. For this the restore must access them through [reportStorageProvider].
 */
internal class PreferencesRollback private constructor(
    reportStorageProvider: CustomReportStorageProvider,
    private val preferenceRollbacks: List<PreferenceRollback>
) {
    private val reportRollbacks = mutableListOf<PreferenceRollback>()

    val reportStorageProvider: CustomReportStorageProvider =
        object : CustomReportStorageProvider by reportStorageProvider {
            private val storages = mutableMapOf<DataStore<Preferences>, DataStore<Preferences>>()

            override fun get() = remembering(reportStorageProvider.get())

            override fun get(name: String) = remembering(reportStorageProvider.get(name))

            private fun remembering(storage: DataStore<Preferences>) =
                storages.getOrPut(storage) { RememberingStorage(storage) }
        }

    /** Puts everything back. A storage which fails does not prevent the others from being put back. */
    suspend fun rollback(onError: (Throwable) -> Unit) =
        (reportRollbacks + preferenceRollbacks).forEach {
            try {
                it.rollback()
            } catch (err: Throwable) {
                onError(err)
            }
        }

    private inner class RememberingStorage(
        private val storage: DataStore<Preferences>
    ) : DataStore<Preferences> by storage {
        private var isRemembered = false

        override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
            if (!isRemembered) {
                reportRollbacks += storage.prepareRollback()
                isRemembered = true
            }
            return storage.updateData(transform)
        }
    }

    companion object {
        suspend fun prepare(
            reportStorageProvider: CustomReportStorageProvider,
            preferences: List<PreferenceBackupRestore>
        ) = PreferencesRollback(reportStorageProvider, preferences.flatMap { it.prepareRollback() })
    }
}
