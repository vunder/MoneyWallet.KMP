package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.onEach
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.domain.ShowSnackbarMessageEvent

private const val SEARCH_ERROR_MESSAGE = "Something went wrong while searching. Please try again."

/**
 * Prevents a search-derived [Flow] from crashing the app when its underlying query fails.
 *
 * Each new search attempt (e.g. a new keystroke driving a `flatMapLatest`-switched query) is a
 * separate [Flow] instance, so the "only one snackbar per run of failures" state must live on
 * this handler rather than inside a single [catchSearchErrors] call — create one [SearchErrorHandler]
 * per search surface and reuse it across every attempt.
 */
class SearchErrorHandler(
    private val crashLogger: CrashLogger,
    private val source: String,
    private val postSnackbar: (String) -> Unit = { GlobalBus.post(ShowSnackbarMessageEvent(it)) }
) {
    private var lastAttemptFailed = false

    /**
     * On success, resets the failure streak. On failure, logs the throwable, posts a snackbar
     * only on the transition into a failure streak, and emits [fallback] instead of propagating
     * the exception.
     */
    fun <T> Flow<T>.catchSearchErrors(fallback: T): Flow<T> =
        // onEach must stay upstream of catch: it must only see genuine emissions, never the
        // synthetic fallback catch emits below — swapping the order would reset the failure
        // streak on every error and break the once-per-episode behavior.
        onEach { lastAttemptFailed = false }
            .catch { throwable ->
                crashLogger.logError(throwable, source)
                if (!lastAttemptFailed) {
                    postSnackbar(SEARCH_ERROR_MESSAGE)
                }
                lastAttemptFailed = true
                emit(fallback)
            }
}
