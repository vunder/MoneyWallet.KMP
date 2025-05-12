package ru.alexeystarchikov.moneywallet.dao

import androidx.room.RoomRawQuery

//suspend fun ServiceDao.vacuum() = exec(RoomRawQuery("VACUUM;"))
suspend fun ServiceDao.getUserVersion() = exec(RoomRawQuery("PRAGMA user_version;"))
suspend fun ServiceDao.integrityCheck() = execString(RoomRawQuery("PRAGMA integrity_check;"))
suspend fun ServiceDao.quickCheck() = execString(RoomRawQuery("PRAGMA quick_check;"))
suspend fun ServiceDao.reindex() = exec(RoomRawQuery("REINDEX"))
