package ru.alexeystarchikov.moneywallet.DataExport;

import android.content.Context;
import android.database.Cursor;
import android.util.Log;

import androidx.sqlite.db.SimpleSQLiteQuery;

import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.Models.DateTypeConverter;
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.Models.Receiver;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.StringUtils;

public class CsvDataExporter implements DataExporter {
    private static final int BULK_SIZE = 1000;

    private Map<ExportField, Boolean> fieldsOrder;
    private MoneyWalletDatabase database;
    private Map<Integer, String> accountNames = new HashMap<>();
    private Map<Integer, String> categoryNames = new HashMap<>();
    private Map<Integer, String> projectNames = new HashMap<>();
    private Map<Integer, String> receiverNames = new HashMap<>();

    public CsvDataExporter(Context context, MoneyWalletDatabase database) {
        this.fieldsOrder = ExportField.getFieldsOrder(context);
        this.database = database;
    }

    @Override
    public void exportAllAccounts(Date startDate, Date endDate, OutputStream outputStream) {
        try (Writer writer = new OutputStreamWriter(outputStream, StandardCharsets.UTF_8)) {
            exportTransactions(
                    writer,
                    "SELECT * FROM `Transaction` WHERE (Date>=?) AND (Date<?) ORDER BY Date",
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
                    "SELECT * FROM `Transaction` WHERE (Date>=?) AND (Date<?) AND (AccountAccountID=?) ORDER BY Date",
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
        int index = 0;
        DateFormat sdf = SimpleDateFormat.getDateTimeInstance();
        while (index < count) {
            Log.d("Export", "Export " + index + " of " + count);
            // Fetching data by BULK_SIZE records
            List<Transaction> transactions = database.getTransactionDao().getTransactionsList(new SimpleSQLiteQuery(
                    String.format(Locale.getDefault(), "%s LIMIT %d OFFSET %d", sqlQuery, BULK_SIZE, index), queryParameter
            ));
            for (Transaction transaction : transactions) {
                try {
                    int fieldsCount = 0;
                    for (Map.Entry<ExportField, Boolean> entry : fieldsOrder.entrySet()) {
                        if (entry.getValue())
                            ++fieldsCount;
                    }
                    int fieldIndex = 0;
                    for (ExportField field : fieldsOrder.keySet()) {
                        Boolean visibility = fieldsOrder.get(field);
                        if (visibility == null || !visibility)
                            continue;
                        switch (field) {
                            case Account:
                                writer.append(quoteText(resolveAccount(transaction.getAccountId())));
                                break;
                            case Date:
                                writer.append(quoteText(sdf.format(transaction.getDate())));
                                break;
                            case Number:
                                writer.append(quoteText(transaction.getNumber()));
                                break;
                            case Category:
                                writer.append(quoteText(resolveCategory(transaction.getCategoryId(), transaction.getOtherTransactionId())));
                                break;
                            case Receiver:
                                writer.append(quoteText(resolveReceiver(transaction.getReceiverId())));
                                break;
                            case Project:
                                writer.append(quoteText(resolveProject(transaction.getProjectId())));
                                break;
                            case Amount:
                                writer.append(quoteText(Double.toString(transaction.getAmount().doubleValue())));
                                break;
                            case Confirmation:
                                writer.append(quoteText(transaction.isConfirmed() ? "X" : ""));
                                break;
                            case Notes:
                                writer.append(quoteText(transaction.getMemo()));
                                break;
                        }
                        if (fieldIndex++ < fieldsCount)
                            writer.append(",");
                    }
                    writer.append("\r\n");
                } catch (IOException ignored) {
                }
            }
            index += BULK_SIZE;
        }
    }

    private String quoteText(String text) {
        if (text == null)
            return "";
        return !StringUtils.isEmpty(text) && (text.contains(",") || text.contains("\""))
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
