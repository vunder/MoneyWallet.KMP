package ru.alexeystarchikov.moneywallet.dotmim.sync

import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncColumn
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncColumns
import ru.alexeystarchikov.moneywallet.dotmim.sync.set.SyncNamedItem

class Extensions {
    fun SyncColumns?.compareWith(other: SyncColumns?): Boolean {
        // checking null ref
        if ((this == null && other != null) || (this != null && other == null))
            return false

        // If both are null, return true
        if (this == null && other == null)
            return true

        if (this!!.size != other!!.size)
            return false;

        // Check all items are identical
        return this.all { sourceItem ->
            other.any { otherItem ->
                val cSourceItem = sourceItem as? SyncNamedItem<SyncColumn>
                val cOtherItem = otherItem as? SyncNamedItem<SyncColumn>

                if (cSourceItem != null && cOtherItem != null)
                    return cSourceItem.equalsByProperties(otherItem);
                else
                    return sourceItem.equals(otherItem);

            }
        }
    }
}
