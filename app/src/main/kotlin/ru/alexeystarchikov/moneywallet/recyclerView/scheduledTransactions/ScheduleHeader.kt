package ru.alexeystarchikov.moneywallet.recyclerView.scheduledTransactions

import com.brandongogetap.stickyheaders.exposed.StickyHeader
import java.math.BigDecimal

class ScheduleHeader(var GroupTitle: String, var Amount: BigDecimal) : ScheduleItem(true), StickyHeader
