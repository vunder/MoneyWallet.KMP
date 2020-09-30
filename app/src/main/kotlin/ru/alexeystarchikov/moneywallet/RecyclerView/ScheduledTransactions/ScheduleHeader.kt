package ru.alexeystarchikov.moneywallet.RecyclerView.ScheduledTransactions;

import com.brandongogetap.stickyheaders.exposed.StickyHeader;

import java.math.BigDecimal;

public class ScheduleHeader extends ScheduleItem implements StickyHeader {
    String GroupTitle;
    public BigDecimal Amount;

    ScheduleHeader(String title, BigDecimal amount) {
        GroupTitle = title;
        Amount = amount;
        IsHeader = true;
    }
}
