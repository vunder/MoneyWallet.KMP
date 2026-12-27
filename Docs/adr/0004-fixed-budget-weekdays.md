# Weekly budget days are fixed weekdays, 0 is Sunday

`StartDate`/`EndDate` of a weekly budget are fixed weekdays: 0 is Sunday, 1 is Monday ... 6 is Saturday, as in scheduled transactions and JavaScript. They used to count from the locale's first day of week in the calculation, while the picker always showed 1 as Monday, so the same budget covered different days on different devices. Saved data must make sense without knowing the locale, because we want other clients, such as a website, to read it. The locale only sets the order in selectors and the default days of a new budget.

The period is the last one that has started and lasts `(end - start + 7) % 7 + 1` days. On days between two periods of a partial week it is still the finished one.

A migration saves Sunday as 0 instead of 7 and fills empty days with the device locale's week. It does not convert days by region: in Sunday-first regions existing budgets now cover the days their labels show (1-7 was Sunday-Saturday, now Monday-Sunday).

Considered: start day plus length, and locale-relative numbers plus a saved first day of week. Both need a new column or a new meaning of `EndDate`, and the second makes every client convert.

Known gap, accepted: budgets sync between devices, and older app versions read 0 as Monday until they are updated. Newer versions read a synced 7 as Sunday.
