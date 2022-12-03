package ru.alexeystarchikov.moneywallet.recyclerView.dashboard

import android.view.View
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.R

open class TileHolder(itemView: View): RecyclerView.ViewHolder(itemView) {
    fun bind(title: String, value: String) {
        if (title.isNotBlank()) {
            itemView.findViewById<TextView>(R.id.title).text = title
        }
        itemView.findViewById<TextView>(R.id.value).text = value
    }
}
