package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context
import ru.alexeystarchikov.moneywallet.StringUtils
import java.util.*

data class ReceiptInfo(
        val qr: String? = null,
        var fn: String? = null,
        var fd: String? = null,
        var fpd: String? = null,
        var type: Int = 0,
        var date: Date? = null,
        var amount: Double = 0.0) {

    constructor(errorId: Int, parameter: String? = null) : this() {
        errorStringId = errorId
        errorParameter = parameter
    }

    private var errorStringId = 0
    private var errorParameter: String? = null

    fun hasError(): Boolean {
        return errorStringId != 0
    }

    fun getError(context: Context): String {
        return context.getString(errorStringId, errorParameter)
    }
}