package ru.alexeystarchikov.moneywallet.models

import android.os.Parcel
import android.os.Parcelable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.PrimaryKey
import kotlinx.android.parcel.Parcelize
import java.util.*

@Parcelize
@Entity(tableName = "Receiver")
data class Receiver(
        @PrimaryKey(autoGenerate = true)
        @ColumnInfo(name = "ReceiverID")
        var id: Int = 0,

        @ColumnInfo(name = "Name")
        var name: String = "",

        //    public String getFullName() {
        //        return mFullName;
        //    }
        //    public void setFullName(String fullName) {
        //        mFullName = fullName;
        //    }
        //    @ColumnInfo(name = "FullName")
        //    private String mFullName;
        @ColumnInfo(name = "Description")
        var description: String? = null
) : SyncModel(), Parcelable {
    @Ignore
    constructor(name: String) : this(id = 0, name = name)

    override fun equals(other: Any?): Boolean {
        if (other == null) return false
        if (super.equals(other)) return true
        return id == (other as Receiver).id
    }

    override fun hashCode(): Int = super.hashCode()
}