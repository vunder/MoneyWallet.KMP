package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import java.util.*

@Entity(tableName = "VersionChange")
@TypeConverters(DateTypeConverter::class, VersionChangeTypeEnumTypeConverter::class)
data class VersionChange(
        @PrimaryKey(autoGenerate = true)
        @ColumnInfo(name = "Id")
        var id: Int = 0,

        @ColumnInfo(name = "Language")
        var language: String? = null,

        @ColumnInfo(name = "VersionMajor")
        var versionMajor: Int = 0,

        @ColumnInfo(name = "VersionMinor")
        var versionMinor: Int = 0,

        @ColumnInfo(name = "VersionBuild")
        var versionBuild: Int = 0,

        @ColumnInfo(name = "VersionRelease")
        var versionRelease: Int = 0,

        @ColumnInfo(name = "Date")
        var date: Date? = null,

        @ColumnInfo(name = "ChangeType")
        var versionChangeType: VersionChangeTypeEnum? = null,

        @ColumnInfo(name = "Text")
        var text: String? = null
)