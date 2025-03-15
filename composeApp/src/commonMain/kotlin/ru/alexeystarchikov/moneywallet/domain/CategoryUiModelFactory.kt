package ru.alexeystarchikov.moneywallet.domain

import ru.alexeystarchikov.moneywallet.models.Category

interface CategoryUiModelFactory {
    fun from(entity: Category?, sourceName: String? = null): CategoryUiModel
}