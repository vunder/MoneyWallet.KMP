package ru.alexeystarchikov.moneywallet.cloud

import org.junit.Assert
import org.junit.Test
import ru.alexeystarchikov.moneywallet.cloud.XmlGeneratorFactory.serializeTransaction
import ru.alexeystarchikov.moneywallet.cloud.models.TransactionModel
import ru.alexeystarchikov.moneywallet.cloud.models.LocationModel
import ru.alexeystarchikov.moneywallet.cloud.XmlGeneratorFactory

class XmlGeneratorFactoryUnitTest {
    @Test
    fun newTransactionXml() {
        val model = TransactionModel(
                "123",
                "My wallet cash",
                "22.11.2018",
                "Cafe",
                "-100",
                "Category",
                "Project1:Project2",
                "Some notes;",
                "5522",
                true,
                "John",
                null,
                LocationModel(
                        "7556",
                        "12.34",
                        "54.64",
                        "4.3",
                        "0.0",
                        "0.0",
                        "GPS"
                ),
                null,
                null
        )
        val bytes = serializeTransaction(null, model, "some_sender", "some_receiver", false)
        Assert.assertNotNull(bytes)
        val xml = String(bytes!!)
        Assert.assertNotNull(xml)
        val expectedXml = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"no\"?><Transaction><Sender>some_sender</Sender><Dest>some_receiver</Dest><Operation>Add</Operation><ID>123</ID><Account>My wallet cash</Account><Date>22.11.2018</Date><Receiver>Cafe</Receiver><Amount>-100</Amount><Category>Category</Category><Project>Project1:Project2</Project><Memo>Some notes;</Memo><Number>5522</Number><IsConfirmed>true</IsConfirmed><Contact>John</Contact><Position><ID>7556</ID><Latitude>12.34</Latitude><Longitude>54.64</Longitude><Accuracy>4.3</Accuracy><Altitude>0.0</Altitude><AltitudeAccuracy>0.0</AltitudeAccuracy><Source>GPS</Source></Position></Transaction>"
        Assert.assertEquals(expectedXml, xml)
    }

    @Test
    fun deleteTransactionXml() {
        val model = TransactionModel(
                "123",
                "My wallet cash",
                "22.11.2018",
                "Cafe",
                "-100",
                "Category",
                "Project1:Project2",
                "Some notes;",
                "5522",
                true,
                "John",
                null,
                LocationModel(
                        "7556",
                        "12.34",
                        "54.64",
                        "4.3",
                        "0.0",
                        "0.0",
                        "GPS"
                ),
                null,
                null
        )
        val bytes = serializeTransaction(model, null, "some_sender", "some_receiver", false)
        Assert.assertNotNull(bytes)
        val xml = String(bytes!!)
        Assert.assertNotNull(xml)
        val expectedXml = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"no\"?><Transaction><Sender>some_sender</Sender><Dest>some_receiver</Dest><Operation>Delete</Operation><ID>123</ID><Account>My wallet cash</Account><Date>22.11.2018</Date><Receiver>Cafe</Receiver><Amount>-100</Amount><Category>Category</Category><Project>Project1:Project2</Project><Memo>Some notes;</Memo><Number>5522</Number><IsConfirmed>true</IsConfirmed><Contact>John</Contact><Position><ID>7556</ID><Latitude>12.34</Latitude><Longitude>54.64</Longitude><Accuracy>4.3</Accuracy><Altitude>0.0</Altitude><AltitudeAccuracy>0.0</AltitudeAccuracy><Source>GPS</Source></Position></Transaction>"
        Assert.assertEquals(expectedXml, xml)
    }
}
