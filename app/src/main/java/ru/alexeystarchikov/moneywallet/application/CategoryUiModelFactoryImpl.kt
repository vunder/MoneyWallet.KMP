package ru.alexeystarchikov.moneywallet.application

import ru.alexeystarchikov.moneywallet.domain.CategoryUiModel
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModelFactory
import ru.alexeystarchikov.moneywallet.models.Category

class CategoryUiModelFactoryImpl : CategoryUiModelFactory {
    override fun from(entity: Category?): CategoryUiModel {
        if (entity == null)
            return CategoryUiModel.Empty
        else if (entity.isIncome)
            return CategoryUiModel.IncomeCategoryUiModel(
                entity.id,
                entity.name,
                entity.name,
                entity.fullName ?: entity.name
            )
        else
            return CategoryUiModel.ExpenseCategoryUiModel(
                entity.id,
                entity.name,
                entity.name,
                entity.fullName ?: entity.name
            )
    }
}