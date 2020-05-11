package ru.alexeystarchikov.moneywallet.Dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

import androidx.room.RawQuery;
import androidx.room.Update;
import androidx.sqlite.db.SimpleSQLiteQuery;
import androidx.sqlite.db.SupportSQLiteQuery;

import ru.alexeystarchikov.moneywallet.Models.Receiver;
import ru.alexeystarchikov.moneywallet.Models.ReceiverWithLocation;

@Dao
public abstract class ReceiverDao {

    @Insert
    public abstract long add(Receiver receiver);

    @Update
    public abstract void update(Receiver receiver);

    @Delete
    public abstract void delete(Receiver receiver);

    @Query("SELECT * FROM Receiver WHERE ReceiverID=:id")
    public abstract Receiver get(Integer id);

    @Query("SELECT * FROM Receiver ORDER BY Name")
    public abstract List<Receiver> all();

    @Query("SELECT count(*) > 0 FROM Receiver")
    public abstract LiveData<Boolean> hasItems();

    @Query("SELECT * FROM Receiver ORDER BY Name")
    public abstract LiveData<List<Receiver>> getAll();

    @Query("SELECT * FROM Receiver WHERE Name LIKE '%' || :query || '%' ORDER BY Name")
    public abstract LiveData<List<Receiver>> getAll(String query);

    @Query("SELECT * FROM Receiver WHERE Name=:name LIMIT 1")
    public abstract Receiver find(String name);

    public List<ReceiverWithLocation> getClosestReceivers(double lat, double lon) {
        double fudge = Math.pow(Math.cos(Math.toRadians(lat)), 2);
        String query = "SELECT Receiver.*, Latitude, Longitude FROM (\n" +
                "   SELECT ReceiverReceiverID, Latitude, Longitude, min(d) as min_d FROM (\n" +
                "      SELECT\n" +
                "         ((?-Latitude)*(?-Latitude)+(?-Longitude)*(?-Longitude)*?) AS d,\n" +
                "         `Transaction`.*,\n" +
                "         Latitude, Longitude\n" +
                "      FROM TransactionLocation\n" +
                "      INNER JOIN `Transaction` ON `Transaction`.TransactionID=TransactionLocation.ParentTransactionTransactionID\n" +
                "      WHERE `Transaction`.ReceiverReceiverID IS NOT NULL\n" +
                "   )\n" +
                "   GROUP BY ReceiverReceiverID\n" +
                "   ORDER BY min_d\n" +
                "   LIMIT 5\n" +
                ")\n" +
                "INNER JOIN Receiver ON Receiver.ReceiverID=ReceiverReceiverID";
        return getReceivers(new SimpleSQLiteQuery(query, new Object[]{lat, lat, lon, lon, fudge}));
    }

    @RawQuery(observedEntities = ReceiverWithLocation.class)
    abstract List<ReceiverWithLocation> getReceivers(SupportSQLiteQuery query);
}
