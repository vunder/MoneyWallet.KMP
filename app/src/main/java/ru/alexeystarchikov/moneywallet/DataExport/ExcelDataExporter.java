package ru.alexeystarchikov.moneywallet.DataExport;

import android.content.Context;
import android.database.Cursor;
import android.text.TextUtils;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.IOException;
import java.io.OutputStream;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Account;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.Models.DateTypeConverter;
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.Models.Receiver;
import ru.alexeystarchikov.moneywallet.Models.Transaction;

public class ExcelDataExporter implements DataExporter {
    private Map<ExportField, Boolean> fieldsOrder;
    private MoneyWalletDatabase database;
    private Map<Integer, String> accountNames = new HashMap<>();
    private Map<Integer, String> categoryNames = new HashMap<>();
    private Map<Integer, String> projectNames = new HashMap<>();
    private Map<Integer, String> receiverNames = new HashMap<>();

    public ExcelDataExporter(Context context, MoneyWalletDatabase database) {
        this.fieldsOrder = ExportField.getFieldsOrder(context);
        this.database = database;
    }

    @Override
    public void exportAllAccounts(Date startDate, Date endDate, OutputStream outputStream) {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("All accounts");
            exportTransactions(
                    workbook,
                    sheet,
                    "SELECT `Transaction`.*, (SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=`Transaction`.TransactionID) AS HasSplits, (SELECT COUNT(*) FROM TagTransaction WHERE TagTransaction.TransactionId = `Transaction`.TransactionID) AS TagsCount, TransactionLocation.Latitude, TransactionLocation.Longitude FROM `Transaction` LEFT JOIN TransactionLocation ON TransactionLocation.ParentTransactionTransactionID=`Transaction`.TransactionID WHERE (Date>=?) AND (Date<?) ORDER BY Date",
                    new Object[]{DateTypeConverter.toString(startDate), DateTypeConverter.toString(endDate)}
            );
            for (Account account : database.getAccountDao().all()) {
                Sheet accountSheet = workbook.createSheet(account.getName());
                exportTransactions(
                        workbook,
                        accountSheet,
                        "SELECT `Transaction`.*, (SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=`Transaction`.TransactionID) AS HasSplits, (SELECT COUNT(*) FROM TagTransaction WHERE TagTransaction.TransactionId = `Transaction`.TransactionID) AS TagsCount, TransactionLocation.Latitude, TransactionLocation.Longitude FROM `Transaction` LEFT JOIN TransactionLocation ON TransactionLocation.ParentTransactionTransactionID=`Transaction`.TransactionID WHERE (Date>=?) AND (Date<?) AND (AccountAccountID=?) ORDER BY Date",
                        new Object[]{DateTypeConverter.toString(startDate), DateTypeConverter.toString(endDate), account.getId()}
                );
            }
            workbook.write(outputStream);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void exportSingleAccount(Date startDate, Date endDate, int accountId, OutputStream outputStream) {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet(database.getAccountDao().get(accountId).getName());
            exportTransactions(
                    workbook,
                    sheet,
                    "SELECT `Transaction`.*, (SELECT count(*) FROM Split WHERE ParentTransactionTransactionID=`Transaction`.TransactionID) AS HasSplits, (SELECT COUNT(*) FROM TagTransaction WHERE TagTransaction.TransactionId = `Transaction`.TransactionID) AS TagsCount, TransactionLocation.Latitude, TransactionLocation.Longitude FROM `Transaction` LEFT JOIN TransactionLocation ON TransactionLocation.ParentTransactionTransactionID=`Transaction`.TransactionID WHERE (Date>=?) AND (Date<?) AND (AccountAccountID=?) ORDER BY Date",
                    new Object[]{DateTypeConverter.toString(startDate), DateTypeConverter.toString(endDate), accountId}
            );
            workbook.write(outputStream);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void exportTransactions(Workbook workbook, Sheet sheet, String sqlQuery, Object[] queryParameter) {
        Cursor cursor = database.query(String.format("SELECT COUNT(*) FROM (%s)", sqlQuery), queryParameter);
        int count = cursor.moveToNext() ? cursor.getInt(0) : 0;
        cursor.close();
        if (count <= 0)
            return;

        Font headerFont = workbook.createFont();
        headerFont.setBold(true);
        headerFont.setFontHeightInPoints((short) 14);
        headerFont.setColor(IndexedColors.RED.getIndex());

        CellStyle headerCellStyle = workbook.createCellStyle();
        headerCellStyle.setFont(headerFont);

        Row headerRow = sheet.createRow(0);
        int i = 0;
        for (Map.Entry<ExportField, Boolean> entry : fieldsOrder.entrySet()) {
            if (entry.getValue()) {
                Cell cell = headerRow.createCell(i++);
                cell.setCellValue(entry.getKey().toString());
            }
        }

        CellStyle dateCellStyle = workbook.createCellStyle();
        dateCellStyle.setDataFormat((short)22);

        cursor = database.query(sqlQuery, queryParameter);
        int rowNum = 1;
        while (cursor.moveToNext()) {
            if (cursor.isNull(0))
                continue;

            int fieldIndex = 0;
            Row row = sheet.createRow(rowNum++);
            for (ExportField field : fieldsOrder.keySet()) {
                Boolean visibility = fieldsOrder.get(field);
                if (visibility == null || !visibility) {
                    continue;
                }
                Cell cell = row.createCell(fieldIndex++);
                switch (field) {
                    case Account:
                        cell.setCellValue(resolveAccount(
                                cursor.getInt(cursor.getColumnIndex("AccountAccountID"))
                        ));
                        break;
                    case Date:
                        // Putting date/time without formatting
                        Date date = DateTypeConverter.toDate(cursor.getString(cursor.getColumnIndex("Date")));
                        if (date != null)
                            cell.setCellValue(date);
                        cell.setCellStyle(dateCellStyle);
                        break;
                    case Number:
                        cell.setCellValue(
                                cursor.getString(cursor.getColumnIndex("Number"))
                        );
                        break;
                    case Category:
                        int colIndex = cursor.getColumnIndex("CategoryCategoryID");
                        Integer categoryId = cursor.isNull(colIndex) ? null : cursor.getInt(colIndex);
                        colIndex = cursor.getColumnIndex("OtherTransactionTransactionID");
                        Integer otherId = cursor.isNull(colIndex) ? null : cursor.getInt(colIndex);
                        cell.setCellValue(resolveCategory(
                                categoryId,
                                otherId
                        ));
                        break;
                    case Receiver:
                        colIndex = cursor.getColumnIndex("ReceiverReceiverID");
                        if (!cursor.isNull(colIndex))
                            cell.setCellValue(resolveReceiver(
                                    cursor.getInt(colIndex)
                            ));
                        break;
                    case Project:
                        colIndex = cursor.getColumnIndex("ProjectProjectID");
                        if (!cursor.isNull(colIndex))
                            cell.setCellValue(resolveProject(
                                    cursor.getInt(colIndex)
                            ));
                        break;
                    case Amount:
                        cell.setCellValue(cursor.getDouble(cursor.getColumnIndex("Amount")));
                        break;
                    case Confirmation:
                        colIndex = cursor.getColumnIndex("IsConfirmed");
                        if (!cursor.isNull(colIndex) && cursor.getInt(colIndex) != 0)
                            cell.setCellValue("X");
                        break;
                    case Notes:
                        cell.setCellValue(
                                cursor.getString(cursor.getColumnIndex("Memo"))
                        );
                        break;
                    case Tags:
                        if (cursor.getInt(cursor.getColumnIndex("TagsCount")) > 0) {
                            cell.setCellValue(
                                    TextUtils.join(",", database.getTagDao().getTags(cursor.getInt(0)))
                            );
                        }
                        break;
                    case Location:
                        if (!cursor.isNull(cursor.getColumnIndex("Latitude"))) {
                            cell.setCellValue(
                                    cursor.getString(cursor.getColumnIndex("Latitude"))
                                    + ";"
                                    + cursor.getString(cursor.getColumnIndex("Longitude"))
                            );
                        }
                        break;
                }
            }
            if (cursor.getInt(cursor.getColumnIndex("HasSplits")) > 0) {
                int transactionId = cursor.getInt(cursor.getColumnIndex("TransactionID"));
                try (Cursor splitCursor = database.query("SELECT * FROM Split WHERE ParentTransactionTransactionID=?", new Object[]{transactionId})) {
                    while (splitCursor.moveToNext()) {
                        row = sheet.createRow(rowNum++);
                        fieldIndex = 0;
                        for (ExportField field : fieldsOrder.keySet()) {
                            Boolean visibility = fieldsOrder.get(field);
                            if (visibility == null || !visibility) {
                                continue;
                            }
                            Cell cell = row.createCell(fieldIndex++);
                            switch (field) {
                                case Account:
                                case Date:
                                case Number:
                                case Receiver:
                                case Confirmation:
                                case Tags:
                                case Location:
                                    break;
                                case Category:
                                    int colIndex = splitCursor.getColumnIndex("CategoryCategoryID");
                                    Integer categoryId = splitCursor.isNull(colIndex) ? null : splitCursor.getInt(colIndex);
                                    cell.setCellValue(resolveCategory(
                                            categoryId,
                                            null
                                    ));
                                    break;
                                case Project:
                                    colIndex = splitCursor.getColumnIndex("ProjectProjectID");
                                    if (!splitCursor.isNull(colIndex))
                                        cell.setCellValue(resolveProject(
                                                splitCursor.getInt(colIndex)
                                        ));
                                    break;
                                case Amount:
                                    cell.setCellValue(splitCursor.getDouble(splitCursor.getColumnIndex("Amount")));
                                    break;
                                case Notes:
                                    cell.setCellValue(
                                            splitCursor.getString(splitCursor.getColumnIndex("Memo"))
                                    );
                                    break;
                            }
                        }
                    }
                }
            }
        }
        cursor.close();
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
