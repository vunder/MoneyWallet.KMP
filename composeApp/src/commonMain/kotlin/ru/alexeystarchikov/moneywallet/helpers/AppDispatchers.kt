package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

/** Injected instead of using [Dispatchers] directly, so that tests can control background work. */
class AppDispatchers(val io: CoroutineDispatcher = Dispatchers.IO)
