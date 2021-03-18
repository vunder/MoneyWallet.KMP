package ru.alexeystarchikov.moneywallet.dotmim.sync.set

import com.google.gson.annotations.SerializedName

data class SyncColumn(
        @SerializedName("n")
        var columnName: String,

        @SerializedName("dt")
        var dataType: String,

        @SerializedName("an")
        var allowDBNull: Boolean = false,

        @SerializedName("iu")
        var isUnique: Boolean = false,

        @SerializedName("ir")
        var isReadOnly: Boolean = false,

        @SerializedName("ia")
        var isAutoIncrement: Boolean = false,

        @SerializedName("seed")
        var autoIncrementSeed: Boolean = false,

        @SerializedName("step")
        var autoIncrementStep: Int = 0,

        @SerializedName("ius")
        var isUnsigned: Boolean = false,

        @SerializedName("iuc")
        var isUnicode: Boolean = false,

        @SerializedName("ico")
        var isCompute: Boolean = false,

        @SerializedName("ml")
        var maxLength: Int = 0,

        @SerializedName("o")
        var ordinal: Int = 0,

        @SerializedName("ps")
        var precisionSpecified: Boolean = false,

        @SerializedName("p1")
        var precision: Byte = 0,

        @SerializedName("ss")
        var scaleSpecified: Boolean = false,

        @SerializedName("sc")
        var scale: Byte = 0,

        @SerializedName("odb")
        var originalDbType: String = "",

        @SerializedName("oty")
        var originalTypeName: String = "",

        @SerializedName("db")
        var dbType: Int,

        @SerializedName("dv")
        var defaultValue: String? = null
)
