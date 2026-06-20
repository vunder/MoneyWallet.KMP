package ru.alexeystarchikov.moneywallet.models

import androidx.room3.ColumnInfo
import androidx.room3.ColumnTypeConverters
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import kotlinx.datetime.LocalDateTime

@Entity(tableName = "Version")
@ColumnTypeConverters(DateTypeConverter::class)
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
