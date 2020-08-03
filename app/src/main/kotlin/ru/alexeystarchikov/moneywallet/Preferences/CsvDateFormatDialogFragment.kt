package ru.alexeystarchikov.moneywallet.Preferences

import android.view.ViewGroup
import androidx.fragment.app.DialogFragment
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.helpers.TouchHelper.ActionCompletionContract

class CsvDateFormatDialogFragment : DialogFragment() {
    class DateAdapter(private val format: String, private val touchHelper: ItemTouchHelper) : RecyclerView.Adapter<RecyclerView.ViewHolder>(), ActionCompletionContract {
        private val items: MutableList<String> = mutableListOf()
        private val textMap: Map<String, Int> = hashMapOf(
                "d" to R.string.day_text,
                "M" to R.string.month_text,
                "y" to R.string.year_text
        )

        init {
            val pos = arrayOf(format.indexOf("d"), format.indexOf("M"), format.indexOf("y"))
            pos.sort()
            pos.forEach { p ->
                when (p) {
                    format.indexOf("d") -> items.add("d")
                    format.indexOf("M") -> items.add("M")
                    format.indexOf("y") -> items.add("y")
                }
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            TODO("Not yet implemented")
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            TODO("Not yet implemented")
        }

        override fun getItemCount(): Int = items.size

        override fun onViewMoved(oldPosition: Int, newPosition: Int) {
            items.add(newPosition, items.removeAt(oldPosition))
            notifyItemMoved(oldPosition, newPosition)
        }

        override fun onViewSwiped(position: Int) {
            TODO("Not yet implemented")
        }
    }
}