package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import kotlinx.datetime.LocalDateTime

@Entity(tableName = "VersionChange")
@TypeConverters(DateTypeConverter::class, VersionChangeTypeEnumTypeConverter::class)
data class VersionChange(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "Id")
    val id: Int,

    @ColumnInfo(name = "Language")
    val language: String,

    @ColumnInfo(name = "VersionMajor")
    val versionMajor: Int,

    @ColumnInfo(name = "VersionMinor")
    val versionMinor: Int,

    @ColumnInfo(name = "VersionBuild")
    val versionBuild: Int,

    @ColumnInfo(name = "VersionRelease")
    val versionRelease: Int,

    @ColumnInfo(name = "Date")
    val date: LocalDateTime,

    @ColumnInfo(name = "ChangeType")
    val versionChangeType: VersionChangeTypeEnum,

    @ColumnInfo(name = "Text")
    val text: String
)