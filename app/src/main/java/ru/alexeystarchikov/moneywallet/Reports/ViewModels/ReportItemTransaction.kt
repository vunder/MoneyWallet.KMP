package ru.alexeystarchikov.moneywallet.Reports.ViewModels

import androidx.paging.DataSource
import androidx.paging.Pager
import androidx.paging.PagingData
import androidx.sqlite.db.SupportSQLiteQuery
import kotlinx.coroutines.flow.Flow
import ru.alexeystarchikov.moneywallet.Reports.models.ChartItem
import ru.alexeystarchikov.moneywallet.models.Transaction

interface ReportItemTransaction
