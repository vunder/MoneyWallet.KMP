package ru.alexeystarchikov.moneywallet.Cloud;

import org.junit.Assert;
import org.junit.Test;

import ru.alexeystarchikov.moneywallet.Cloud.models.LocationModel;
import ru.alexeystarchikov.moneywallet.Cloud.models.TransactionModel;

public class XmlGeneratorFactoryUnitTest {

    @Test
    public void newTransactionXml() {
        TransactionModel model = new TransactionModel(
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
                new LocationModel(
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
        );
        byte[] bytes = XmlGeneratorFactory.SerializeTransaction(null, model, "some_sender", "some_receiver");
        Assert.assertNotNull(bytes);
        String xml = new String(bytes);
        Assert.assertNotNull(xml);
        String expectedXml = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"no\"?><Transaction><Sender>some_sender</Sender><Dest>some_receiver</Dest><Operation>Add</Operation><ID>123</ID><Account>My wallet cash</Account><Date>22.11.2018</Date><Receiver>Cafe</Receiver><Amount>-100</Amount><Category>Category</Category><Project>Project1:Project2</Project><Memo>Some notes;</Memo><Number>5522</Number><IsConfirmed>true</IsConfirmed><Contact>John</Contact><Position><ID>7556</ID><Latitude>12.34</Latitude><Longitude>54.64</Longitude><Accuracy>4.3</Accuracy><Altitude>0.0</Altitude><AltitudeAccuracy>0.0</AltitudeAccuracy><Source>GPS</Source></Position></Transaction>";
        Assert.assertEquals(expectedXml, xml);
    }

    @Test
    public void deleteTransactionXml() {
        TransactionModel model = new TransactionModel(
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
                new LocationModel(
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
        );
        byte[] bytes = XmlGeneratorFactory.SerializeTransaction(model, null, "some_sender", "some_receiver");
        Assert.assertNotNull(bytes);
        String xml = new String(bytes);
        Assert.assertNotNull(xml);
        String expectedXml = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"no\"?><Transaction><Sender>some_sender</Sender><Dest>some_receiver</Dest><Operation>Delete</Operation><ID>123</ID><Account>My wallet cash</Account><Date>22.11.2018</Date><Receiver>Cafe</Receiver><Amount>-100</Amount><Category>Category</Category><Project>Project1:Project2</Project><Memo>Some notes;</Memo><Number>5522</Number><IsConfirmed>true</IsConfirmed><Contact>John</Contact><Position><ID>7556</ID><Latitude>12.34</Latitude><Longitude>54.64</Longitude><Accuracy>4.3</Accuracy><Altitude>0.0</Altitude><AltitudeAccuracy>0.0</AltitudeAccuracy><Source>GPS</Source></Position></Transaction>";
        Assert.assertEquals(expectedXml, xml);
    }

}
