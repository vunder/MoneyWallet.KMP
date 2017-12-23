package ru.alexeystarchikov.moneywallet.Services;

import android.app.Activity;
import android.preference.PreferenceManager;
import android.text.TextUtils;

import org.w3c.dom.Document;
import org.w3c.dom.Element;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.Models.TransactionLocation;


public class SynchronizationService {

    private static SynchronizationService mInstance;
    private static Object mLock = new Object();

    public static SynchronizationService getInstance(Activity activity) {
        if (mInstance == null) {
            synchronized (mLock) {
                if (mInstance == null) {
                    mInstance = new SynchronizationService(activity);
                }
            }
        }
        return mInstance;
    }

    private Activity mActivity;

    private SynchronizationService(Activity activity) {
        this.mActivity = activity;
    }

    private List<String> getSubsribers() {
        List<String> list = new ArrayList<>();
        String value = PreferenceManager.getDefaultSharedPreferences(mActivity)
                .getString("sync_subscribers", "");
        Collections.addAll(list, TextUtils.split(value, ","));
        return list;
    }

    public void createTransaction(int transactionId) {
        MoneyWalletDatabase db = MoneyWalletDatabase.getInstance(mActivity.getApplicationContext());
        Transaction transaction = db
                .getTransactionDao()
                .get(transactionId);
        TransactionLocation location = db
                .getTransactionDao()
                .getLocation(transactionId);
        for (String subscriber : getSubsribers()) {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            try {
                DocumentBuilder builder = factory.newDocumentBuilder();
                Document dom = builder.newDocument();
                Element root = dom.createElement("Transaction");
                dom.appendChild(root);
                root.appendChild(createElement(dom, "Operation", "Add"));
                root.appendChild(createElement(dom, "Sender", PreferenceManager.getDefaultSharedPreferences(mActivity).getString("sync_device_name", "")));
                root.appendChild(createElement(dom, "Dest", subscriber));
                root.appendChild(createElement(dom, "ID", Integer.toString(transactionId)));
                root.appendChild(createElement(dom, "Account", db.getAccountDao().get(transaction.getAccountId()).getName()));
                root.appendChild(createElement(dom, "Date", new SimpleDateFormat("yyyy-MM-dd hh:mm:ss").format(transaction.getDate())));
                if (transaction.getReceiverId() != null) {
                    root.appendChild(createElement(dom, "Receiver", db.getReceiverDao().get(transaction.getReceiverId()).getName()));
                }
                root.appendChild(createElement(dom, "Amount", transaction.getAmount().toString()));
                if (transaction.getCategoryId() != null) {
                    root.appendChild(createElement(dom, "Category", db.getCategoryDao().get(transaction.getCategoryId()).getFullName()));
                }
                if (transaction.getProjectId() != null) {
                    root.appendChild(createElement(dom, "Project", db.getProjectDao().get(transaction.getProjectId()).getFullName()));
                }
                if (transaction.getMemo() != null && transaction.getMemo().trim().length() > 0) {
                    root.appendChild(createElement(dom, "Memo", transaction.getMemo()));
                }
                if (transaction.getNumber() != null && transaction.getNumber().trim().length() > 0) {
                    root.appendChild(createElement(dom, "Number", transaction.getNumber()));
                }
                root.appendChild(createElement(dom, "IsConfirmed", transaction.isConfirmed() ? "true" : "false"));
                if (location != null) {
                    Element position = dom.createElement("Position");
                    root.appendChild(position);
                    position.appendChild(createElement(dom, "ID", Integer.toString(location.getId())));
                    position.appendChild(createElement(dom, "Latitude", Double.toString(location.getLatitude())));
                    position.appendChild(createElement(dom, "Longutude", Double.toString(location.getLongitude())));
                    position.appendChild(createElement(dom, "Accuracy", Double.toString(location.getAccuracy())));
                    if (location.getAltitude() != null) {
                        position.appendChild(createElement(dom, "Altitude", Double.toString(location.getAltitude())));
                    }
                    position.appendChild(createElement(dom, "AltitudeAccuracy", Double.toString(location.getAltitudeAccuracy())));
                    position.appendChild(createElement(dom, "Source", location.getLocationSource().toString()));
                }
            } catch (ParserConfigurationException e) {
                e.printStackTrace();
            }
        }
    }

    private Element createElement(Document dom, String elementName, String elementValue) {
        Element element = dom.createElement(elementName);
        element.setNodeValue(elementValue);
        return element;
    }

}
