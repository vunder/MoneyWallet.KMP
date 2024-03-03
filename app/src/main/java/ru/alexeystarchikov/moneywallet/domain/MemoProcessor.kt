package ru.alexeystarchikov.moneywallet.domain

import java.util.Date

interface MemoProcessor {
    fun processTemplates(input: String?, date: Date): String?
}
