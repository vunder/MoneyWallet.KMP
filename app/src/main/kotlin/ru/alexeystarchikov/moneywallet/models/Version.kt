package ru.alexeystarchikov.moneywallet.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import java.util.*

@Entity(tableName = "Version")
@TypeConverters(DateTypeConverter::class)
data class Version(
        @PrimaryKey(autoGenerate = true)
        @ColumnInfo(name = "VersionID")
        var id: Int = 0,

        @ColumnInfo(name = "Date")
        var date: Date,

        @ColumnInfo(name = "VersionMajor")
        var versionMajor: Int = 0,

        @ColumnInfo(name = "VersionMinor")
        var versionMinor: Int = 0,

        @ColumnInfo(name = "AndroidVersion")
        var androidVersion: Int = 0
)