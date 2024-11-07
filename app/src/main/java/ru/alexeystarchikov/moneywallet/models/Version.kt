package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import kotlinx.datetime.LocalDateTime

@Entity(tableName = "Version")
@TypeConverters(DateTypeConverter::class)
data class Version(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "VersionID")
    val id: Int = 0,

    @ColumnInfo(name = "Date")
    val date: LocalDateTime,

    @ColumnInfo(name = "VersionMajor")
    val versionMajor: Int = 0,

    @ColumnInfo(name = "VersionMinor")
    val versionMinor: Int = 0,

    @ColumnInfo(name = "AndroidVersion")
    val androidVersion: Int = 0
)