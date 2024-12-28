package ru.alexeystarchikov.moneywallet.application

import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModelFactory
import ru.alexeystarchikov.moneywallet.models.Category
import kotlin.uuid.ExperimentalUuidApi

@OptIn(ExperimentalUuidApi::class)
class CategoryUiModelFactoryImpl : CategoryUiModelFactory {
    override fun from(entity: Category?, sourceName: String?): CategoryUiModel {
        if (entity == null)
            return CategoryUiModel.Empty
        else if (entity.isIncome)
            return CategoryUiModel.IncomeCategoryUiModel(
                id = entity.id,
                name = entity.name,
                sourceName = sourceName ?: entity.name,
                fullName = entity.fullName ?: entity.name
            )
        else
            return CategoryUiModel.ExpenseCategoryUiModel(
                id = entity.id,
                name = entity.name,
                sourceName = sourceName ?: entity.name,
                fullName = entity.fullName ?: entity.name
            )
    }
}