package ru.alexeystarchikov.moneywallet.domain

import kotlinx.datetime.LocalDateTime

interface MemoProcessor {
    fun processTemplates(input: String?, date: LocalDateTime): String?
}
