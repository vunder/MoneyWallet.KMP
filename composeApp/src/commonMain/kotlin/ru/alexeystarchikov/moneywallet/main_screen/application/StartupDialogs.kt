package ru.alexeystarchikov.moneywallet.main_screen.application

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import kotlin.time.Duration

enum class StartupDialog {
    WrongStore, DatabaseUpdate, SyncConflict, AnalyticsConsent, AppRate, ListDetailFeedback, VersionUpdate,

    /** Shown by the store's SDK over the app, so it can't wait for What's new to close */
    StoreUpdate
}

/**
 * @property checking dialogs not yet known to be needed or not
 * @property open dialogs that are needed, whether on screen or waiting for What's new to close
 */
data class StartupDialogsState(
    private val checking: Set<StartupDialog> = emptySet(),
    private val open: Set<StartupDialog> = emptySet(),
    private val whatsNewReady: Boolean = false,
    val whatsNewOpen: Boolean = false
) {
    fun isVisible(dialog: StartupDialog): Boolean = dialog in open && !whatsNewOpen

    private fun with(
        checking: Set<StartupDialog> = this.checking,
        open: Set<StartupDialog> = this.open,
        whatsNewReady: Boolean = this.whatsNewReady
    ) = StartupDialogsState(
        checking = checking,
        open = open,
        whatsNewReady = whatsNewReady,
        // Once on screen, What's new stays until it is no longer ready; other dialogs queue behind it,
        // except the store's one, which opens over the app regardless
        whatsNewOpen = whatsNewReady && StartupDialog.StoreUpdate !in open &&
            (whatsNewOpen || (checking.isEmpty() && open.isEmpty()))
    )

    internal fun withChecking(dialog: StartupDialog) = with(checking = checking + dialog)

    internal fun withChecked(dialog: StartupDialog) = with(checking = checking - dialog)

    internal fun withOpen(dialog: StartupDialog, isOpen: Boolean) =
        with(open = if (isOpen) open + dialog else open - dialog)

    internal fun withWhatsNewReady(ready: Boolean) = with(whatsNewReady = ready)
}

/**
 * Decides which startup dialogs may be on screen: What's new waits for all the others,
 * and the ones needed after it has opened wait for it to close, except [StartupDialog.StoreUpdate].
 */
class StartupDialogs : ViewModel() {
    private val started = mutableSetOf<StartupDialog>()
    private val _state = MutableStateFlow(StartupDialogsState())
    val state: StateFlow<StartupDialogsState> = _state.asStateFlow()

    /**
     * Opens [dialog] whenever [needed] emits true; What's new waits for the first value.
     * Call from the main thread, before What's new may be ready. Repeated calls are ignored.
     *
     * @param timeout how long What's new waits; a later result still opens the dialog
     */
    fun check(dialog: StartupDialog, needed: Flow<Boolean>, timeout: Duration = Duration.INFINITE) {
        if (!started.add(dialog))
            return

        _state.update { it.withChecking(dialog) }
        val timeLimit = viewModelScope.launch {
            delay(timeout)
            _state.update { it.withChecked(dialog) }
        }
        viewModelScope.launch {
            needed
                .catch { Log.e("StartupDialogs", "$dialog check failed", it) }
                .collect { isNeeded ->
                    timeLimit.cancel()
                    _state.update {
                        (if (isNeeded) it.withOpen(dialog, true) else it).withChecked(dialog)
                    }
                }
            timeLimit.cancel()
            _state.update { it.withChecked(dialog) }
        }
    }

    /** Opening the database runs the pending migrations, so What's new waits for the first query. */
    fun checkDatabaseUpdate(database: IMoneyWalletDatabase) = check(
        StartupDialog.DatabaseUpdate,
        flow {
            database.transactionDao.noTransactions()
            emit(false) // the dialog itself is opened while DatabaseMigrations.running isn't empty
        }.flowOn(Dispatchers.IO)
    )

    fun setOpen(dialog: StartupDialog, open: Boolean) = _state.update { it.withOpen(dialog, open) }

    /** @param ready whether there are notes to show and nothing but startup dialogs stands in the way */
    fun setWhatsNewReady(ready: Boolean) = _state.update { it.withWhatsNewReady(ready) }
}
