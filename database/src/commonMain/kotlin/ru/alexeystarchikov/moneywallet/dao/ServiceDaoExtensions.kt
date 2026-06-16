package ru.alexeystarchikov.moneywallet.dao

import androidx.room3.RoomRawQuery

suspend fun ServiceDao.integrityCheck() = execString(RoomRawQuery("PRAGMA integrity_check;"))
suspend fun ServiceDao.quickCheck() = execString(RoomRawQuery("PRAGMA quick_check;"))
suspend fun ServiceDao.reindex() = exec(RoomRawQuery("REINDEX"))
