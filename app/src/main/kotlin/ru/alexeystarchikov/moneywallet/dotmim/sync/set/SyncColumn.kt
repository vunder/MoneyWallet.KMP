package ru.alexeystarchikov.moneywallet.dotmim.sync.set

import com.google.gson.annotations.SerializedName

data class SyncColumn(
        @SerializedName("n")
        var columnName: String,

        @SerializedName("dt")
        var dataType: String,

        @SerializedName("an")
        var allowDBNull: String,

        @SerializedName("iu")
        var isUnique: Boolean,

        @SerializedName("ir")
        var isReadOnly: Boolean,

        @SerializedName("ia")
        var isAutoIncrement: Boolean,

        @SerializedName("seed")
        var autoIncrementSeed: Boolean,

        @SerializedName("step")
        var autoIncrementStep: Int,

        @SerializedName("ius")
        var isUnsigned: Boolean,

        @SerializedName("iuc")
        var isUnicode: Boolean,

        @SerializedName("ico")
        var isCompute: Boolean,

        @SerializedName("ml")
        var maxLength: Int,

        @SerializedName("o")
        var ordinal: Int,

        @SerializedName("ps")
        var precisionSpecified: Boolean,

        @SerializedName("p1")
        var precision: Boolean,

        @SerializedName("ss")
        var scaleSpecified: Boolean,

        @SerializedName("sc")
        var scale: Byte,

        @SerializedName("odb")
        var originalDbType: String,

        @SerializedName("oty")
        var originalTypeName: String,

        @SerializedName("db")
        var dbType: Int,

        @SerializedName("dv")
        var defaultValue: String
)
