package ru.alexeystarchikov.moneywallet.dao

import androidx.sqlite.SQLiteStatement

/**
 * Class to easily bind list of parameters to SQLiteStatement
 */
class SqlParameters {
    internal sealed class Parameter {
        data object NullParameter : Parameter()
        data class StringParameter(val value: String) : Parameter()
        data class BooleanParameter(val value: Boolean) : Parameter()
        data class DoubleParameter(val value: Double) : Parameter()
        data class BlobParameter(val value: ByteArray) : Parameter()
    }

    private val list = mutableListOf<Parameter>()

    fun add(value: String?) {
        if (value == null)
            list.add(Parameter.NullParameter)
        else
            list.add(Parameter.StringParameter(value))
    }

    fun add(value: Boolean) {
        list.add(Parameter.BooleanParameter(value))
    }

    fun add(value: Double) {
        list.add(Parameter.DoubleParameter(value))
    }

    fun add(value: ByteArray) {
        list.add(Parameter.BlobParameter(value))
    }

    fun bind(statement: SQLiteStatement) {
        list.forEachIndexed { index, parameter ->
            when (parameter) {
                is Parameter.NullParameter -> statement.bindNull(index + 1)
                is Parameter.StringParameter -> statement.bindText(index + 1, parameter.value)
                is Parameter.BooleanParameter -> statement.bindBoolean(index + 1, parameter.value)
                is Parameter.DoubleParameter -> statement.bindDouble(index + 1, parameter.value)
                is Parameter.BlobParameter -> statement.bindBlob(index + 1, parameter.value)
            }
        }
    }
}
