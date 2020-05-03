package ru.alexeystarchikov.moneywallet.DataExport;

import java.io.OutputStream;
import java.util.Date;

public interface DataExporter {
    void exportAllAccounts(Date startDate, Date endDate, OutputStream outputStream);
    void exportSingleAccount(Date startDate, Date endDate, int accountId, OutputStream outputStream);
}
