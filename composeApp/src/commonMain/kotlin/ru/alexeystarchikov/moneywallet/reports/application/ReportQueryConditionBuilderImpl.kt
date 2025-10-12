package ru.alexeystarchikov.moneywallet.reports.application

import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.reports.domain.ReportQueryConditionBuilder
import ru.alexeystarchikov.moneywallet.reports.models.ConfirmStatus
import kotlin.uuid.Uuid

class ReportQueryConditionBuilderImpl(
    private val configuration: ReportConfiguration
) : ReportQueryConditionBuilder {
    private val query = StringBuilder()

    override fun applyAccountsFilter(table: String): ReportQueryConditionBuilder {
        val accounts = configuration.accounts
        if (!accounts.isNullOrEmpty()) {
            query
                .append(" AND (`$table`.AccountAccountID IN (")
                .append(accounts.joinToString(",") { "'${it.asString()}'" })
                .append("))")
        }
        return this
    }

    override fun applyReceiversFilter(table: String): ReportQueryConditionBuilder =
        applyListCondition(
            query,
            configuration.receivers,
            configuration.considerEmptyReceiver(),
            "`$table`.ReceiverReceiverID"
        )

    override fun hasCategories(): Boolean =
        !configuration.considerEmptyCategory() || configuration.categories?.isNotEmpty() == true

    override fun applyCategoriesFilter(table: String): ReportQueryConditionBuilder =
        applyListCondition(
            query,
            configuration.categories,
            configuration.considerEmptyCategory(),
            "`$table`.CategoryCategoryID"
        )

    override fun hasProjects(): Boolean =
        !configuration.considerEmptyProject() || configuration.projects?.isNotEmpty() == true

    override fun applyProjectsFilter(table: String): ReportQueryConditionBuilder =
        applyListCondition(
            query,
            configuration.projects,
            configuration.considerEmptyProject(),
            "`$table`.ProjectProjectID"
        )

    override fun applyConfirmationFilter(table: String): ReportQueryConditionBuilder {
        val status = configuration.confirmation()
        if (status != ConfirmStatus.AnyTransaction) {
            query.append(" AND (`$table`.IsConfirmed=")
            if (status == ConfirmStatus.ConfirmedTransactions) {
                query.append("1")
            } else {
                query.append("0")
            }
            query.append(")")
        }
        return this
    }

    override fun applyTagsFilter(table: String): ReportQueryConditionBuilder {
        val without = configuration.withoutTags()
        val ids = configuration.tags
        if (without && ids == null)
            return this

        when {
            without && ids != null && ids.isEmpty() -> {
                // Transaction without any tag
                query
                    .append(" AND (")
                    .append("(SELECT COUNT(Id) FROM TagTransaction WHERE (TagTransaction.TransactionId=`$table`.TransactionID)")
                    .append(") = 0)")
            }

            !without && ids == null -> {
                // Transactions only with any tag
                query
                    .append(" AND (")
                    .append("(SELECT COUNT(Id) FROM TagTransaction WHERE (TagTransaction.TransactionId=`$table`.TransactionID)")
                    .append(") > 0)")
            }

            !without && ids!!.isNotEmpty() -> {
                // Transaction with some tags only
                query
                    .append(" AND (")
                    .append("(SELECT COUNT(Id) FROM TagTransaction WHERE (TagTransaction.TransactionId=`$table`.TransactionID)")
                    .append(" AND (TagTransaction.TagId IN (")
                    .append(ids.joinToString(",") { "'${it.asString()}'" })
                    .append("))")
                    .append(") > 0)")
            }

            without && ids!!.isNotEmpty() -> {
                // Transaction with some tags or without tags
                query
                    .append(" AND (")
                    .append("((SELECT COUNT(Id) FROM TagTransaction WHERE (TagTransaction.TransactionId=`$table`.TransactionID)")
                    .append(" AND (TagTransaction.TagId IN (")
                    .append(ids.joinToString(",") { "'${it.asString()}'" })
                    .append("))")
                    .append(") > 0)")
                    .append(" OR (")
                    .append("(SELECT COUNT(Id) FROM TagTransaction WHERE (TagTransaction.TransactionId=`$table`.TransactionID)")
                    .append(") = 0))")
            }
        }
        return this
    }

    override fun append(query: String): ReportQueryConditionBuilder {
        this.query.append(query)
        return this
    }

    override fun build(): String = query.toString()

    private fun applyListCondition(
        query: StringBuilder,
        ids: List<Uuid>?,
        includeEmpty: Boolean,
        field: String
    ): ReportQueryConditionBuilder {
        if (includeEmpty && ids == null) {
            return this
        }
        if (ids != null && ids.isNotEmpty()) {
            query.append(" AND (")
            query
                .append(field)
                .append(" IN (")
                .append(ids.joinToString(",") { "'${it.asString()}'" })
                .append(")")
            if (includeEmpty) {
                query.append(" OR ").append(field).append(" IS NULL")
            }
            query.append(")")
        } else {
            if (includeEmpty)
                query.append(" AND (").append(field).append(" IS NULL)")
            else
                query.append(" AND (").append(field).append(" IS NOT NULL)")
        }
        return this
    }
}
