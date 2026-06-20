package ru.alexeystarchikov.moneywallet.synchronization.data.service

lateinit var scheduleBackupTokenRefreshFunction: () -> Unit
lateinit var cancelBackupTokenRefreshFunction: () -> Unit
