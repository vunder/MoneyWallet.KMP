package ru.alexeystarchikov.moneywallet.Cloud;

import android.text.TextUtils;

import androidx.annotation.Nullable;

import com.microsoft.appcenter.crashes.Crashes;
import com.microsoft.appcenter.crashes.ingestion.models.ErrorAttachmentLog;

import org.w3c.dom.Document;
import org.w3c.dom.Element;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.Result;
import javax.xml.transform.Source;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import ru.alexeystarchikov.moneywallet.Cloud.Models.LocationModel;
import ru.alexeystarchikov.moneywallet.Cloud.Models.SplitModel;
import ru.alexeystarchikov.moneywallet.Cloud.Models.TransactionModel;

public class XmlGeneratorFactory {

    @Nullable
    public static byte[] SerializeTransaction(TransactionModel oldModel, TransactionModel newModel,
                                              String sender, String receiver) {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        try {
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document dom = builder.newDocument();
            Element root = dom.createElement("Transaction");
            dom.appendChild(root);

            root.appendChild(createElement(dom, "Sender", sender));
            root.appendChild(createElement(dom, "Dest", receiver));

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

            try {
                Transformer transformer = TransformerFactory.newInstance().newTransformer();
                try (ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream()) {
                    Result output = new StreamResult(byteArrayOutputStream);
                    Source input = new DOMSource(dom);
                    transformer.transform(input, output);

                    return byteArrayOutputStream.toByteArray();
                }
            } catch (Exception e) {
                Map<String, String> properties = new HashMap<String, String>() {{
                    put("Source", "Transform DOM to byte array");
                    put("Sender", sender);
                    put("Receiver", receiver);
                    put("OldModel", Boolean.toString(oldModel != null));
                    put("NewModel", Boolean.toString(newModel != null));
                }};
                List<ErrorAttachmentLog> attachments = new ArrayList<>();
                if (oldModel != null) {
                    attachments.add(serialize(oldModel, "old-model.txt"));
                }
                if (newModel != null) {
                    attachments.add(serialize(newModel, "new-model.txt"));
                }
                Crashes.trackError(e, properties, attachments);
                return null;
            }
        } catch (Exception e) {
            Map<String, String> properties = new HashMap<String, String>() {{
                put("Source", "Transform DOM");
                put("Sender", sender);
                put("Receiver", receiver);
                put("OldModel", Boolean.toString(oldModel != null));
                put("NewModel", Boolean.toString(newModel != null));
            }};
            List<ErrorAttachmentLog> attachments = new ArrayList<>();
            if (oldModel != null) {
                attachments.add(serialize(oldModel, "old-model.txt"));
            }
            if (newModel != null) {
                attachments.add(serialize(newModel, "new-model.txt"));
            }
            Crashes.trackError(e, properties, attachments);
            return null;
        }
    }

    private static ErrorAttachmentLog serialize(TransactionModel model, String filename) {
        StringBuilder sb = new StringBuilder(1000);
        serialize(model, sb, "");
        if (model.OtherTransaction != null)
            serialize(model, sb, "Other.");
        return ErrorAttachmentLog.attachmentWithText(sb.toString(), filename);
    }

    private static void serialize(TransactionModel model, StringBuilder builder, String prefix) {
        builder
                .append(prefix).append("ID=").append(model.ID).append("\r\n")
                .append(prefix).append("Account=").append(model.Account).append("\r\n")
                .append(prefix).append("Date=").append(model.Date).append("\r\n")
                .append(prefix).append("Receiver=").append(model.Receiver).append("\r\n")
                .append(prefix).append("Amount=").append(model.Amount).append("\r\n")
                .append(prefix).append("Category=").append(model.Category).append("\r\n")
                .append(prefix).append("Project=").append(model.Project).append("\r\n")
                .append(prefix).append("Memo=").append(model.Memo).append("\r\n")
                .append(prefix).append("Number=").append(model.Number).append("\r\n")
                .append(prefix).append("IsConfirmed=").append(model.IsConfirmed).append("\r\n")
                .append(prefix).append("Contact=").append(model.Contact);
        if (model.Splits != null && !model.Splits.isEmpty()) {
            for (SplitModel splitModel : model.Splits) {
                String index = String.valueOf(model.Splits.indexOf(splitModel));
                builder
                        .append(prefix).append("Split").append(index).append(".ID=").append(splitModel.ID).append("\r\n")
                        .append(prefix).append("Split").append(index).append(".Amount=").append(splitModel.Amount).append("\r\n")
                        .append(prefix).append("Split").append(index).append(".Category=").append(splitModel.Category).append("\r\n")
                        .append(prefix).append("Split").append(index).append(".Project =").append(splitModel.Project).append("\r\n")
                        .append(prefix).append("Split").append(index).append(".Memo=").append(splitModel.Memo).append("\r\n");
            }
        }
        if (model.Position != null) {
            builder
                    .append(prefix).append("Position.ID=").append(model.Position.ID).append("\r\n")
                    .append(prefix).append("Position.Latitude=").append(model.Position.Latitude).append("\r\n")
                    .append(prefix).append("Position.Longitude=").append(model.Position.Longitude).append("\r\n")
                    .append(prefix).append("Position.Accuracy=").append(model.Position.Accuracy).append("\r\n")
                    .append(prefix).append("Position.Altitude=").append(model.Position.Altitude).append("\r\n")
                    .append(prefix).append("Position.AltitudeAccuracy=").append(model.Position.AltitudeAccuracy).append("\r\n")
                    .append(prefix).append("Position.Source=").append(model.Position.Source).append("\r\n");
        }
        if (model.Tags != null && !model.Tags.isEmpty()) {
            builder.append(prefix).append("Tags=").append(TextUtils.join(",", model.Tags)).append("\r\n");
        }
    }

    private static void writeTransactionToDOM(Document dom, Element element, TransactionModel model) {
        writeTransactionBodyToDOM(dom, element, model);
        if (model.OtherTransaction != null) {
            Element positionElement = dom.createElement("OtherTransaction");
            element.appendChild(positionElement);
            writeTransactionBodyToDOM(dom, positionElement, model.OtherTransaction);
        }
    }

    private static void writeTransactionBodyToDOM(Document dom, Element element, TransactionModel model) {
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
        if (model.Tags != null) {
            Element tagsElement = dom.createElement("Tags");
            element.appendChild(tagsElement);
            for (String tag : model.Tags) {
                tagsElement.appendChild(createElement(dom, "string", tag));
            }
        }
    }

    private static void writeSplitToDOM(Document dom, Element element, SplitModel model) {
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

    private static void writeLocationToDOM(Document dom, Element element, LocationModel model) {
        element.appendChild(createElement(dom, "ID", model.ID));
        element.appendChild(createElement(dom, "Latitude", model.Latitude));
        element.appendChild(createElement(dom, "Longitude", model.Longitude));
        element.appendChild(createElement(dom, "Accuracy", model.Accuracy));
        if (model.Altitude != null) {
            element.appendChild(createElement(dom, "Altitude", model.Altitude));
        }
        if (model.AltitudeAccuracy != null) {
            element.appendChild(createElement(dom, "AltitudeAccuracy", model.AltitudeAccuracy));
        }
        element.appendChild(createElement(dom, "Source", model.Source));
    }

    private static Element createElement(Document dom, String elementName, String elementValue) {
        Element element = dom.createElement(elementName);
        element.setTextContent(elementValue);
        return element;
    }

}
