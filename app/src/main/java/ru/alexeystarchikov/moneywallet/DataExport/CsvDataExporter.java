package ru.alexeystarchikov.moneywallet.DataExport;

import android.content.Context;
import android.database.Cursor;
import android.text.TextUtils;

import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.Models.DateTypeConverter;
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.Models.Receiver;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.StringUtils;

public class CsvDataExporter implements DataExporter {
    private Map<ExportField, Boolean> fieldsOrder;
    private MoneyWalletDatabase database;
    private Map<Integer, String> accountNames = new HashMap<>();
    private Map<Integer, String> categoryNames = new HashMap<>();
    private Map<Integer, String> projectNames = new HashMap<>();
    private Map<Integer, String> receiverNames = new HashMap<>();
    private Pattern regEx = Pattern.compile("[,\"\\r\\n]");

    public CsvDataExporter(Context context, MoneyWalletDatabase database) {
        this.fieldsOrder = ExportField.getFieldsOrder(context);
        this.database = database;
    }

    @Override
    public void exportAllAccounts(Date startDate, Date endDate, OutputStream outputStream) {
        try (Writer writer = new OutputStreamWriter(outputStream, StandardCharsets.UTF_8)) {
            exportTransactions(
                    writer,
                    "SELECT `Transaction`.*, (SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=`Transaction`.TransactionID) AS HasSplits, (SELECT COUNT(*) FROM TagTransaction WHERE TagTransaction.TransactionId = `Transaction`.TransactionID) AS TagsCount, TransactionLocation.Latitude, TransactionLocation.Longitude FROM `Transaction` LEFT JOIN TransactionLocation ON TransactionLocation.ParentTransactionTransactionID=`Transaction`.TransactionID WHERE (Date>=?) AND (Date<?) ORDER BY Date",
                    new Object[]{DateTypeConverter.toString(startDate), DateTypeConverter.toString(endDate)}
            );
            writer.flush();
        } catch (IOException ignored) {
        }
    }

    @Override
    public void exportSingleAccount(Date startDate, Date endDate, int accountId, OutputStream outputStream) {
        try (Writer writer = new OutputStreamWriter(outputStream)) {
            exportTransactions(
                    writer,
                    "SELECT `Transaction`.*, (SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=`Transaction`.TransactionID) AS HasSplits, (SELECT COUNT(*) FROM TagTransaction WHERE TagTransaction.TransactionId = `Transaction`.TransactionID) AS TagsCount, TransactionLocation.Latitude, TransactionLocation.Longitude FROM `Transaction` LEFT JOIN TransactionLocation ON TransactionLocation.ParentTransactionTransactionID=`Transaction`.TransactionID WHERE (Date>=?) AND (Date<?) AND (AccountAccountID=?) ORDER BY Date",
                    new Object[]{DateTypeConverter.toString(startDate), DateTypeConverter.toString(endDate), accountId}
            );
            writer.flush();
        } catch (IOException ignored) {
        }
    }

    private void exportTransactions(Writer writer, String sqlQuery, Object[] queryParameter) {
        Cursor cursor = database.query(String.format("SELECT COUNT(*) FROM (%s)", sqlQuery), queryParameter);
        int count = cursor.moveToNext() ? cursor.getInt(0) : 0;
        cursor.close();
        if (count <= 0)
            return;

        int fieldsCount = 0;
        for (Map.Entry<ExportField, Boolean> entry : fieldsOrder.entrySet()) {
            if (entry.getValue())
                ++fieldsCount;
        }
        try {
            int i = 0;
            for (Map.Entry<ExportField, Boolean> entry : fieldsOrder.entrySet()) {
                if (entry.getValue())
                    writer.append(entry.getKey().toString());
                if (i++ < (fieldsCount - 1) && entry.getValue())
                    writer.append(",");
            }
            writer.append("\r\n");
        } catch (IOException ignored) {
        }

//        DateFormat sdf = new SimpleDateFormat("dd.MM.yyyy HH:mm:ss", Locale.getDefault());
        cursor = database.query(sqlQuery, queryParameter);
        while (cursor.moveToNext()) {
            if (cursor.isNull(0))
                continue;

            try {
                int fieldIndex = 0;
                for (ExportField field : fieldsOrder.keySet()) {
                    Boolean visibility = fieldsOrder.get(field);
                    if (visibility == null || !visibility) {
                        ++fieldIndex;
                        continue;
                    }
                    switch (field) {
                        case Account:
                            writer.append(quoteText(resolveAccount(
                                    cursor.getInt(cursor.getColumnIndex("AccountAccountID"))
                            )));
                            break;
                        case Date:
                            // Putting date/time without formatting
                            writer.append(quoteText(cursor.getString(cursor.getColumnIndex("Date"))));
//                            Date date = DateTypeConverter.toDate(cursor.getString(cursor.getColumnIndex("Date")));
//                            if (date != null)
//                                writer.append(quoteText(sdf.format(date)));
                            break;
                        case Number:
                            writer.append(quoteText(
                                    cursor.getString(cursor.getColumnIndex("Number"))
                            ));
                            break;
                        case Category:
                            int colIndex = cursor.getColumnIndex("CategoryCategoryID");
                            Integer categoryId = cursor.isNull(colIndex) ? null : cursor.getInt(colIndex);
                            colIndex = cursor.getColumnIndex("OtherTransactionTransactionID");
                            Integer otherId = cursor.isNull(colIndex) ? null : cursor.getInt(colIndex);
                            writer.append(quoteText(resolveCategory(
                                    categoryId,
                                    otherId
                            )));
                            break;
                        case Receiver:
                            colIndex = cursor.getColumnIndex("ReceiverReceiverID");
                            if (!cursor.isNull(colIndex))
                                writer.append(quoteText(resolveReceiver(
                                        cursor.getInt(colIndex)
                                )));
                            break;
                        case Project:
                            colIndex = cursor.getColumnIndex("ProjectProjectID");
                            if (!cursor.isNull(colIndex))
                                writer.append(quoteText(resolveProject(
                                        cursor.getInt(colIndex)
                                )));
                            break;
                        case Amount:
                            writer.append(quoteText(Double.toString(
                                    cursor.getDouble(cursor.getColumnIndex("Amount"))
                            )));
                            break;
                        case Confirmation:
                            colIndex = cursor.getColumnIndex("IsConfirmed");
                            if (!cursor.isNull(colIndex) && cursor.getInt(colIndex) != 0)
                                writer.append(quoteText("X"));
                            break;
                        case Notes:
                            writer.append(quoteText(
                                    cursor.getString(cursor.getColumnIndex("Memo"))
                            ));
                            break;
                        case Tags:
                            if (cursor.getInt(cursor.getColumnIndex("TagsCount")) > 0) {
                                writer.append(quoteText(
                                        TextUtils.join(",", database.getTagDao().getTags(cursor.getInt(0)))
                                ));
                            }
                            break;
                        case Location:
                            if (!cursor.isNull(cursor.getColumnIndex("Latitude"))) {
                                writer.append(quoteText(
                                        cursor.getString(cursor.getColumnIndex("Latitude"))
                                        + ";"
                                        + cursor.getString(cursor.getColumnIndex("Longitude"))
                                ));
                            }
                            break;
                    }
                    if (fieldIndex++ < (fieldsCount - 1))
                        writer.append(",");
                }
                writer.append("\r\n");
                if (cursor.getInt(cursor.getColumnIndex("HasSplits")) > 0) {
                    int transactionId = cursor.getInt(cursor.getColumnIndex("TransactionID"));
                    try (Cursor splitCursor = database.query("SELECT * FROM Split WHERE ParentTransactionTransactionID=?", new Object[]{transactionId})) {
                        while (splitCursor.moveToNext()) {
                            fieldIndex = 0;
                            for (ExportField field : fieldsOrder.keySet()) {
                                Boolean visibility = fieldsOrder.get(field);
                                if (visibility == null || !visibility) {
                                    ++fieldIndex;
                                    continue;
                                }
                                switch (field) {
                                    case Account:
                                    case Date:
                                    case Receiver:
                                    case Number:
                                    case Confirmation:
                                    case Tags:
                                    case Location:
                                        break;
                                    case Category:
                                        int colIndex = splitCursor.getColumnIndex("CategoryCategoryID");
                                        Integer categoryId = splitCursor.isNull(colIndex) ? null : splitCursor.getInt(colIndex);
                                        writer.append(quoteText(resolveCategory(
                                                categoryId,
                                                null
                                        )));
                                        break;
                                    case Project:
                                        colIndex = splitCursor.getColumnIndex("ProjectProjectID");
                                        if (!splitCursor.isNull(colIndex))
                                            writer.append(quoteText(resolveProject(
                                                    splitCursor.getInt(colIndex)
                                            )));
                                        break;
                                    case Amount:
                                        writer.append(quoteText(Double.toString(
                                                splitCursor.getDouble(splitCursor.getColumnIndex("Amount"))
                                        )));
                                        break;
                                    case Notes:
                                        writer.append(quoteText(
                                                splitCursor.getString(splitCursor.getColumnIndex("Memo"))
                                        ));
                                        break;
                                }
                                if (fieldIndex++ < (fieldsCount - 1))
                                    writer.append(",");
                            }
                            writer.append("\r\n");
                        }
                    }
                }
            } catch (IOException ignored) {
            }
        }
        cursor.close();
    }

    private String quoteText(String text) {
        if (text == null)
            return "";
        return !StringUtils.isEmpty(text) && regEx.matcher(text).find()
                ? String.format("\"%s\"", text.replace("\"", "\"\""))
                : text;
    }

    private String resolveAccount(Integer accountId) {
        if (accountId == null)
            return "";
        if (!accountNames.containsKey(accountId)) {
            Account account = database.getAccountDao().get(accountId);
            accountNames.put(accountId, account != null ? account.getName() : "(account with id " + accountId + " does not exists)");
        }
        return accountNames.get(accountId);
    }

    private String resolveProject(Integer projectId) {
        if (projectId == null)
            return "";
        if (!projectNames.containsKey(projectId)) {
            Project project = database.getProjectDao().get(projectId);
            projectNames.put(projectId, project != null ? project.getFullName() : "(project with id " + projectId + " does not exists)");
        }
        return projectNames.get(projectId);
    }

    private String resolveCategory(Integer categoryId, Integer otherTransactionId) {
        if (categoryId == null && otherTransactionId == null)
            return "";
        if (categoryId != null) {
            if (!categoryNames.containsKey(categoryId)) {
                Category category = database.getCategoryDao().get(categoryId);
                categoryNames.put(categoryId, category != null ? category.getFullName() : "(category with id " + categoryId + " does not exists)");
            }
            return categoryNames.get(categoryId);
        } else {
            Transaction transaction = database.getTransactionDao().get(otherTransactionId);
            if (transaction != null) {
                return "[" + resolveAccount(transaction.getAccountId()) + "]";
            } else {
                return "(other transaction with id " + otherTransactionId + " does not exists)";
            }
        }
    }

    private String resolveReceiver(Integer receiverId) {
        if (receiverId == null)
            return "";
        if (!receiverNames.containsKey(receiverId)) {
            Receiver receiver = database.getReceiverDao().get(receiverId);
            receiverNames.put(receiverId, receiver != null ? receiver.getName() : "(receiver with id " + receiverId + " does not exists)");
        }
        return receiverNames.get(receiverId);
    }
}
