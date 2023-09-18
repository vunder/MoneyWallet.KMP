package ru.alexeystarchikov.moneywallet.cloud

import com.microsoft.appcenter.crashes.ingestion.models.ErrorAttachmentLog
import org.w3c.dom.Document
import org.w3c.dom.Element
import ru.alexeystarchikov.moneywallet.cloud.models.LocationModel
import ru.alexeystarchikov.moneywallet.cloud.models.SplitModel
import ru.alexeystarchikov.moneywallet.cloud.models.TransactionModel
import ru.alexeystarchikov.moneywallet.core.helpers.CrashesHelper
import java.io.ByteArrayOutputStream
import java.util.*
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.transform.OutputKeys
import javax.xml.transform.Result
import javax.xml.transform.Source
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult

object XmlGeneratorFactory {
    @JvmStatic
    fun serializeTransaction(oldModel: TransactionModel?, newModel: TransactionModel?,
                             sender: String, receiver: String, indent: Boolean =true): ByteArray? {
        val factory = DocumentBuilderFactory.newInstance()
        try {
            val builder = factory.newDocumentBuilder()
            val dom = builder.newDocument()
            val root = dom.createElement("Transaction")
            dom.appendChild(root)
            root.appendChild(createElement(dom, "Sender", sender))
            root.appendChild(createElement(dom, "Dest", receiver))
            if (oldModel == null && newModel != null) {
                root.appendChild(createElement(dom, "Operation", "Add"))
                writeTransactionToDOM(dom, root, newModel)
            } else if (oldModel != null && newModel != null) {
                root.appendChild(createElement(dom, "Operation", "Edit"))
                val sourceElement = dom.createElement("SourceTransaction")
                root.appendChild(sourceElement)
                writeTransactionToDOM(dom, sourceElement, oldModel)
                writeTransactionToDOM(dom, root, newModel)
            } else if (oldModel != null && newModel == null) {
                root.appendChild(createElement(dom, "Operation", "Delete"))
                writeTransactionToDOM(dom, root, oldModel)
            }
            try {
                val transformer = TransformerFactory.newInstance().newTransformer().apply {
                    if (indent) {
                        setOutputProperty(OutputKeys.INDENT, "yes")
                        setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "4")
                    }
                }
                ByteArrayOutputStream().use { byteArrayOutputStream ->
                    val output: Result = StreamResult(byteArrayOutputStream)
                    val input: Source = DOMSource(dom)
                    transformer.transform(input, output)
                    return byteArrayOutputStream.toByteArray()
                }
            } catch (e: Exception) {
                val properties = mutableMapOf(
                        "Source" to "Transform DOM to byte array",
                        "Sender" to sender,
                        "Receiver" to receiver,
                        "OldModel" to (oldModel != null).toString(),
                        "NewModel" to (newModel != null).toString()
                )
                val attachments = ArrayList<ErrorAttachmentLog>()
                if (oldModel != null) {
                    attachments.add(serialize(oldModel, "old-model.txt"))
                }
                if (newModel != null) {
                    attachments.add(serialize(newModel, "new-model.txt"))
                }
                CrashesHelper.logError(e, properties, *attachments.toTypedArray())
                return null
            }
        } catch (e: Exception) {
            val properties = mutableMapOf(
                    "Source" to "Transform DOM",
                    "Sender" to sender,
                    "Receiver" to receiver,
                    "OldModel" to (oldModel != null).toString(),
                    "NewModel" to (newModel != null).toString()
            )
            val attachments = ArrayList<ErrorAttachmentLog>()
            if (oldModel != null) {
                attachments.add(serialize(oldModel, "old-model.txt"))
            }
            if (newModel != null) {
                attachments.add(serialize(newModel, "new-model.txt"))
            }
            CrashesHelper.logError(e, properties, *attachments.toTypedArray())
            return null
        }
    }

    private fun serialize(model: TransactionModel, filename: String): ErrorAttachmentLog {
        val sb = StringBuilder(1000)
        serialize(model, sb, "")
        if (model.OtherTransaction != null) serialize(model, sb, "Other.")
        return ErrorAttachmentLog.attachmentWithText(sb.toString(), filename)
    }

    private fun serialize(model: TransactionModel, builder: StringBuilder, prefix: String) {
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
                .append(prefix).append("Contact=").append(model.Contact)
        if (model.Splits != null && model.Splits!!.isNotEmpty()) {
            for (splitModel in model.Splits!!) {
                val index = model.Splits!!.indexOf(splitModel).toString()
                builder
                        .append(prefix).append("Split").append(index).append(".ID=").append(splitModel.ID).append("\r\n")
                        .append(prefix).append("Split").append(index).append(".Amount=").append(splitModel.Amount).append("\r\n")
                        .append(prefix).append("Split").append(index).append(".Category=").append(splitModel.Category).append("\r\n")
                        .append(prefix).append("Split").append(index).append(".Project =").append(splitModel.Project).append("\r\n")
                        .append(prefix).append("Split").append(index).append(".Memo=").append(splitModel.Memo).append("\r\n")
            }
        }
        if (model.Position != null) {
            builder
                    .append(prefix).append("Position.ID=").append(model.Position!!.ID).append("\r\n")
                    .append(prefix).append("Position.Latitude=").append(model.Position!!.Latitude).append("\r\n")
                    .append(prefix).append("Position.Longitude=").append(model.Position!!.Longitude).append("\r\n")
                    .append(prefix).append("Position.Accuracy=").append(model.Position!!.Accuracy).append("\r\n")
                    .append(prefix).append("Position.Altitude=").append(model.Position!!.Altitude).append("\r\n")
                    .append(prefix).append("Position.AltitudeAccuracy=").append(model.Position!!.AltitudeAccuracy).append("\r\n")
                    .append(prefix).append("Position.Source=").append(model.Position!!.Source).append("\r\n")
        }
        if (model.Tags != null && model.Tags!!.isNotEmpty()) {
            builder.append(prefix).append("Tags=").append(model.Tags!!.joinToString(",")).append("\r\n")
        }
    }

    private fun writeTransactionToDOM(dom: Document, element: Element, model: TransactionModel) {
        writeTransactionBodyToDOM(dom, element, model)
        if (model.OtherTransaction != null) {
            val positionElement = dom.createElement("OtherTransaction")
            element.appendChild(positionElement)
            writeTransactionBodyToDOM(dom, positionElement, model.OtherTransaction)
        }
    }

    private fun writeTransactionBodyToDOM(dom: Document, element: Element, model: TransactionModel?) {
        element.appendChild(createElement(dom, "ID", model!!.ID))
        element.appendChild(createElement(dom, "Account", model.Account))
        element.appendChild(createElement(dom, "Date", model.Date))
        if (model.Receiver != null) {
            element.appendChild(createElement(dom, "Receiver", model.Receiver))
        }
        element.appendChild(createElement(dom, "Amount", model.Amount))
        if (model.Category != null) {
            element.appendChild(createElement(dom, "Category", model.Category))
        }
        if (model.Project != null) {
            element.appendChild(createElement(dom, "Project", model.Project))
        }
        if (model.Memo != null) {
            element.appendChild(createElement(dom, "Memo", model.Memo))
        }
        if (model.Number != null) {
            element.appendChild(createElement(dom, "Number", model.Number))
        }
        element.appendChild(createElement(dom, "IsConfirmed", if (model.IsConfirmed) "true" else "false"))
        if (model.Contact != null) {
            element.appendChild(createElement(dom, "Contact", model.Contact))
        }
        if (model.Splits != null) {
            val splitsElement = dom.createElement("Splits")
            element.appendChild(splitsElement)
            for (i in model.Splits!!.indices) {
                val splitElement = dom.createElement("Split")
                splitsElement.appendChild(splitElement)
                writeSplitToDOM(dom, splitElement, model.Splits!![i])
            }
        }
        if (model.Position != null) {
            val positionElement = dom.createElement("Position")
            element.appendChild(positionElement)
            writeLocationToDOM(dom, positionElement, model.Position)
        }
        if (model.Tags != null) {
            val tagsElement = dom.createElement("Tags")
            element.appendChild(tagsElement)
            for (tag in model.Tags!!) {
                tagsElement.appendChild(createElement(dom, "string", tag))
            }
        }
    }

    private fun writeSplitToDOM(dom: Document, element: Element, model: SplitModel) {
        element.appendChild(createElement(dom, "ID", model.ID))
        element.appendChild(createElement(dom, "Amount", model.Amount))
        if (model.Category != null) {
            element.appendChild(createElement(dom, "Category", model.Category))
        }
        if (model.Project != null) {
            element.appendChild(createElement(dom, "Project", model.Project))
        }
        if (model.Memo != null) {
            element.appendChild(createElement(dom, "Memo", model.Memo))
        }
    }

    private fun writeLocationToDOM(dom: Document, element: Element, model: LocationModel?) {
        element.appendChild(createElement(dom, "ID", model!!.ID))
        element.appendChild(createElement(dom, "Latitude", model.Latitude))
        element.appendChild(createElement(dom, "Longitude", model.Longitude))
        element.appendChild(createElement(dom, "Accuracy", model.Accuracy))
        if (model.Altitude != null) {
            element.appendChild(createElement(dom, "Altitude", model.Altitude))
        }
        if (model.AltitudeAccuracy != null) {
            element.appendChild(createElement(dom, "AltitudeAccuracy", model.AltitudeAccuracy))
        }
        element.appendChild(createElement(dom, "Source", model.Source))
    }

    private fun createElement(dom: Document, elementName: String, elementValue: String?): Element {
        val element = dom.createElement(elementName)
        element.textContent = elementValue
        return element
    }
}
