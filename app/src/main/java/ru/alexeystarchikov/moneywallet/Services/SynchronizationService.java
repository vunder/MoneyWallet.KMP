package ru.alexeystarchikov.moneywallet.Services;

import android.app.Activity;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;
import android.text.TextUtils;

import org.jetbrains.annotations.NotNull;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.Result;
import javax.xml.transform.Source;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;

import ru.alexeystarchikov.moneywallet.Cloud.Models.LocationModel;
import ru.alexeystarchikov.moneywallet.Cloud.Models.SplitModel;
import ru.alexeystarchikov.moneywallet.Cloud.Models.TransactionModel;
import ru.alexeystarchikov.moneywallet.Cloud.OneDriveClientWrapper;


public class SynchronizationService {

    private static SynchronizationService mInstance;
    private static Object mLock = new Object();

    public static SynchronizationService getInstance(Activity activity) {
//        if (mInstance == null) {
//            synchronized (mLock) {
//                if (mInstance == null) {
//                    mInstance = new SynchronizationService(activity);
//                }
//            }
//        }
//        return mInstance;
        return new SynchronizationService(activity);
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

    public void sendTransaction(TransactionModel oldModel, TransactionModel newModel) {
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(mActivity);
        String sender = PreferenceManager.getDefaultSharedPreferences(mActivity).getString("sync_device_name", "");
        if (preferences.getBoolean("sync_enabled", false)) {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            for (String subscriber : getSubsribers()) {
                try {
                    DocumentBuilder builder = factory.newDocumentBuilder();
                    Document dom = builder.newDocument();
                    Element root = dom.createElement("Transaction");
                    dom.appendChild(root);

                    root.appendChild(createElement(dom, "Sender", sender));
                    root.appendChild(createElement(dom, "Dest", subscriber));

                    if (oldModel == null && newModel != null) {
                        root.appendChild(createElement(dom, "Operation", "Add"));
                        writeTransactionToDOM(dom, root, newModel);
                    } else if (oldModel != null && newModel != null) {
                        root.appendChild(createElement(dom, "Operation", "Edit"));
                        Element sourceElement = dom.createElement("SourceTransaction");
                        root.appendChild(sourceElement);
                        writeTransactionToDOM(dom, sourceElement, oldModel);
                        writeTransactionToDOM(dom, root, newModel);
                    } else if (oldModel != null && newModel == null) {
                        root.appendChild(createElement(dom, "Operation", "Delete"));
                        writeTransactionToDOM(dom, root, oldModel);
                    }

                    Transformer transformer = TransformerFactory.newInstance().newTransformer();
                    ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
                    Result output = new StreamResult(byteArrayOutputStream);
                    Source input = new DOMSource(dom);
                    transformer.transform(input, output);

                    OneDriveClientWrapper wrapper = OneDriveClientWrapper.getInstance(mActivity);
                    if (wrapper.isSyncEnabled()) {
                        String filename = Long.toString(Calendar.getInstance().getTime().getTime()) + "_" + sender + "_" + subscriber + ".xml";
                        if (wrapper.isNetworkEnabled()) {
                            wrapper.sendTransaction(
                                    subscriber,
                                    filename,
                                    byteArrayOutputStream.toByteArray()
                            ).subscribe();
                        } else {
                            File folder = new File(mActivity.getFilesDir().getPath() + "/SyncSend");
                            if (!folder.exists()) {
                                folder.mkdir();
                            }
                            File file = new File(folder, filename);
                            FileOutputStream outputStream = new FileOutputStream(file);
                            outputStream.write(byteArrayOutputStream.toByteArray());
                            outputStream.close();
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
    }

    public void sendCache() {
        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(mActivity);
        if (preferences.getBoolean("sync_enabled", false)) {
            File folder = new File(mActivity.getFilesDir().getPath() + "/SyncSend");
            if (folder.exists()) {
                File[] files = folder.listFiles();
                DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
                for (int i = 0; i < files.length; ++i) {
                    try {
                        FileInputStream inputStream = new FileInputStream(files[i]);
                        OneDriveClientWrapper wrapper = OneDriveClientWrapper.getInstance(mActivity);
                        boolean fileDeleteFlag = false;
                        if (wrapper.isSyncEnabled()) {
                            if (wrapper.isNetworkEnabled()) {
                                Transformer transformer = TransformerFactory.newInstance().newTransformer();
                                ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
                                Result output = new StreamResult(byteArrayOutputStream);
                                Source input = new StreamSource(inputStream);
                                transformer.transform(input, output);

                                String text = new String(byteArrayOutputStream.toByteArray());
                                String subscriber = text.substring(
                                        text.indexOf("<Dest>") + 6,
                                        text.indexOf("</Dest>")
                                );

                                wrapper.sendTransaction(
                                        subscriber,
                                        files[i].getName(),
                                        byteArrayOutputStream.toByteArray()
                                ).subscribe();
                                fileDeleteFlag = true;
                            }
                        }
                        inputStream.close();
                        if (fileDeleteFlag)
                            files[i].delete();
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            }
        }
    }

    private void writeTransactionToDOM(Document dom, Element element, TransactionModel model) {
        writeTransactionBodyToDOM(dom, element, model);
        if (model.OtherTransaction != null) {
            Element positionElement = dom.createElement("OtherTransaction");
            element.appendChild(positionElement);
            writeTransactionBodyToDOM(dom, positionElement, model.OtherTransaction);
        }
    }

    private void writeTransactionBodyToDOM(Document dom, Element element, TransactionModel model) {
        element.appendChild(createElement(dom, "ID", model.ID));
        element.appendChild(createElement(dom, "Account", model.Account));
        element.appendChild(createElement(dom, "Date", model.Date));
        if (model.Receiver != null) {
            element.appendChild(createElement(dom, "Receiver", model.Receiver));
        }
        element.appendChild(createElement(dom, "Amount", model.Amount));
        if (model.Category != null) {
            element.appendChild(createElement(dom, "Category", model.Category));
        }
        if (model.Project != null) {
            element.appendChild(createElement(dom, "Project", model.Project));
        }
        if (model.Memo != null) {
            element.appendChild(createElement(dom, "Memo", model.Memo));
        }
        if (model.Number != null) {
            element.appendChild(createElement(dom, "Number", model.Number));
        }
        element.appendChild(createElement(dom, "IsConfirmed", model.IsConfirmed ? "true" : "false"));
        if (model.Contact != null) {
            element.appendChild(createElement(dom, "Contact", model.Contact));
        }
        if (model.Splits != null) {
            Element splitsElement = dom.createElement("Splits");
            element.appendChild(splitsElement);
            for (int i = 0; i < model.Splits.size(); ++i) {
                Element splitElement = dom.createElement("Split");
                splitsElement.appendChild(splitElement);
                writeSplitToDOM(dom, splitElement, model.Splits.get(i));
            }
        }
        if (model.Position != null) {
            Element positionElement = dom.createElement("Position");
            element.appendChild(positionElement);
            writeLocationToDOM(dom, positionElement, model.Position);
        }
    }

    private void writeSplitToDOM(Document dom, Element element, SplitModel model) {
        element.appendChild(createElement(dom, "ID", model.ID));
        element.appendChild(createElement(dom, "Amount", model.Amount));
        if (model.Category != null) {
            element.appendChild(createElement(dom, "Category", model.Category));
        }
        if (model.Project != null) {
            element.appendChild(createElement(dom, "Project", model.Project));
        }
        if (model.Memo != null) {
            element.appendChild(createElement(dom, "Memo", model.Memo));
        }
    }

    private void writeLocationToDOM(Document dom, Element element, LocationModel model) {
        element.appendChild(createElement(dom, "ID", model.ID));
        element.appendChild(createElement(dom, "Latitude", model.Latitude));
        element.appendChild(createElement(dom, "Longitude", model.Longitude));
        element.appendChild(createElement(dom, "Accuracy", model.Accuracy));
        if (model.Altitude != null) {
            element.appendChild(createElement(dom, "Altitude", model.Altitude));
        }
        element.appendChild(createElement(dom, "AltitudeAccuracy", model.AltitudeAccuracy));
        element.appendChild(createElement(dom, "Source", model.Source));
    }

    private Element createElement(Document dom, String elementName, String elementValue) {
        Element element = dom.createElement(elementName);
        element.setTextContent(elementValue);
        return element;
    }

    public interface SynchronizationInterface {
        void onAddTransaction(TransactionModel model);
        void onEditTransaction(TransactionModel oldModel, TransactionModel newModel);
        void onRemoveTransaction(TransactionModel model);
    }

    public void receiveTransaction(@NotNull byte[] data, @NotNull SynchronizationInterface sync) {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        try
        {
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document dom = builder.parse(new ByteArrayInputStream(data));
            Element root = dom.getDocumentElement();
            String operation = "";
            String sender = "";
            String dest = "";
            Node sourceTransactionNode = null;
            NodeList nodes = root.getChildNodes();
            for (int i = 0; i < nodes.getLength(); ++i ) {
                Node node = nodes.item(i);
                switch (node.getNodeName()) {
                    case "Operation":
                        operation = node.getTextContent();
                        break;
                    case "Sender":
                        sender = node.getTextContent();
                        break;
                    case "Dest":
                        dest = node.getTextContent();
                        break;
                    case "SourceTransaction":
                        sourceTransactionNode = node;
                        break;
                }
            }
            if (dest.equals(PreferenceManager.getDefaultSharedPreferences(mActivity).getString("sync_device_name", "")) &&
                    getSubsribers().contains(sender)) {
                TransactionModel newModel = parseModel(root);
                if (operation.equals("Add")) {
                    sync.onAddTransaction(newModel);
                } else if (operation.equals("Edit")) {
                    TransactionModel oldModel = parseModel(sourceTransactionNode);
                    sync.onEditTransaction(oldModel, newModel);
                } else if (operation.equals("Delete")) {
                    sync.onRemoveTransaction(newModel);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private TransactionModel parseModel(Node elementNode) {
        TransactionModel model = new TransactionModel();
        parseModelBody(model, elementNode);
        NodeList nodes = elementNode.getChildNodes();
        for (int i = 0; i < nodes.getLength(); ++i) {
            if (nodes.item(i).getNodeName().equals("OtherTransaction")) {
                model.OtherTransaction = new TransactionModel();
                parseModelBody(model.OtherTransaction, nodes.item(i));
            }
        }
        return model;
    }

    private void parseModelBody(TransactionModel model, Node elementNode) {
        NodeList nodes = elementNode.getChildNodes();
        for (int i = 0; i < nodes.getLength(); ++i) {
            Node node = nodes.item(i);
            switch (node.getNodeName()) {
                case "ID":
                    model.ID = node.getTextContent();
                    break;
                case "Account":
                    model.Account = node.getTextContent();
                    break;
                case "Date":
                    model.Date = node.getTextContent();
                    break;
                case "Receiver":
                    model.Receiver = node.getTextContent();
                    break;
                case "Amount":
                    model.Amount = node.getTextContent();
                    break;
                case "Category":
                    model.Category = node.getTextContent();
                    break;
                case "Project":
                    model.Project = node.getTextContent();
                    break;
                case "Memo":
                    model.Memo = node.getTextContent();
                    break;
                case "Number":
                    model.Number = node.getTextContent();
                    break;
                case "IsConfirmed":
                    model.IsConfirmed = node.getTextContent().equals("true");
                    break;
                case "Contact":
                    model.Contact = node.getTextContent();
                    break;
                case "Splits":
                    NodeList splitNodes = node.getChildNodes();
                    model.Splits = new ArrayList<>();
                    for (int j = 0; j < splitNodes.getLength(); ++j) {
                        if (splitNodes.item(j).getNodeName().equals("Split")) {
                            model.Splits.add(parseSplitModel(splitNodes.item(j)));
                        }
                    }
                    break;
                case "Position":
                    model.Position = parseLocationModel(node);
                    break;
            }
        }
    }

    private SplitModel parseSplitModel(@NotNull Node elementNode) {
        SplitModel model = new SplitModel();
        NodeList nodes = elementNode.getChildNodes();
        for (int i = 0; i < nodes.getLength(); ++i) {
            Node node = nodes.item(i);
            switch (node.getNodeName()) {
                case "ID":
                    model.ID = node.getTextContent();
                    break;
                case "Amount":
                    model.Amount = node.getTextContent();
                    break;
                case "Category":
                    model.Category = node.getTextContent();
                    break;
                case "Project":
                    model.Project = node.getTextContent();
                    break;
                case "Memo":
                    model.Memo = node.getTextContent();
                    break;
            }
        }
        return model;
    }

    private static LocationModel parseLocationModel(@NotNull Node elementNode) {
        LocationModel model = new LocationModel();
        NodeList nodes = elementNode.getChildNodes();
        for (int i = 0; i < nodes.getLength(); ++i) {
            Node node = nodes.item(i);
            switch (node.getNodeName()) {
                case "ID":
                    model.ID = node.getTextContent();
                    break;
                case "Latitude":
                    model.Latitude = node.getTextContent();
                    break;
                case "Longitude":
                    model.Longitude = node.getTextContent();
                    break;
                case "Accuracy":
                    model.Accuracy = node.getTextContent();
                    break;
                case "Altitude":
                    model.Altitude = node.getTextContent();
                    break;
                case "AltitudeAccuracy":
                    model.AltitudeAccuracy = node.getTextContent();
                    break;
                case "Source":
                    model.Source = node.getTextContent();
                    break;
            }
        }
        return model;
    }

}
