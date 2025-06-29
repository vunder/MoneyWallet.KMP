package ru.alexeystarchikov.moneywallet

import java.util.logging.Level
import java.util.logging.Logger

actual object Log {
    private val logger: Logger = Logger.getLogger(Log::class.java.name)

    init {
        logger.level = Level.FINE
    }

    actual fun e(
        tag: String,
        message: String,
        throwable: Throwable?
    ) {
        if (throwable != null) {
            logger.log(Level.SEVERE, "[$tag] $message", throwable)
        } else {
            logger.severe("[$tag] $message")
        }
    }

    actual fun d(tag: String, message: String) {
        logger.info("DEBUG: [$tag] $message")
    }

    actual fun i(tag: String, message: String) {
        logger.info("[$tag] $message")
    }

    actual fun w(tag: String, message: String) {
        logger.warning("[$tag] $message")
    }
}