package ru.alexeystarchikov.moneywallet.application

import kotlinx.io.files.Path
import ru.alexeystarchikov.moneywallet.database.BuildKonfig

fun getBaseDir(): Path =
    if (BuildKonfig.IS_DEBUG_GRADLE_TASK)
    // Using current directory in debug mode
        Path(System.getProperty("user.dir"))
    else
        Path(System.getProperty("user.home"), ".moneywallet")
