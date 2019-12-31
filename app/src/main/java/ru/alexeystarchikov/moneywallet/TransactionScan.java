package ru.alexeystarchikov.moneywallet;

import ru.alexeystarchikov.moneywallet.helpers.ReceiptInfo;

public interface TransactionScan {
    void scan(ReceiptInfo receiptInfo);
}
