package ru.alexeystarchikov.moneywallet.Preferences

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.DialogFragment
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.TouchHelper
import ru.alexeystarchikov.moneywallet.helpers.TouchHelper.ActionCompletionContract
import java.text.SimpleDateFormat
import java.util.*

class CsvDateFormatDialogFragment : DialogFragment() {
    private lateinit var adapter: DateAdapter

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_csv_date_format, null, false)
        val recyclerView: RecyclerView = view.findViewById(R.id.recycler_view)
        adapter = DateAdapter(PreferencesHelper.getExportDateFormat(PreferenceManager.getDefaultSharedPreferences(context)))
        val helper = TouchHelper(adapter)
        val touchHelper = ItemTouchHelper(helper)
        adapter.touchHelper = touchHelper
        touchHelper.attachToRecyclerView(recyclerView)
        recyclerView.layoutManager = LinearLayoutManager(context)
        recyclerView.adapter = adapter

        return AlertDialog.Builder(context)
                .setCancelable(true)
                .setPositiveButton(R.string.dialog_ok) { _, _ -> saveFormat() }
                .setNegativeButton(R.string.dialog_cancel, null)
                .setView(view)
                .create()
    }

    private fun saveFormat() {
        PreferencesHelper.setExportDateFormat(PreferenceManager.getDefaultSharedPreferences(context), adapter.getFormat())
    }

    class DateAdapter(private val format: String) : RecyclerView.Adapter<RecyclerView.ViewHolder>(), ActionCompletionContract {
        private val items: MutableList<Char> = mutableListOf()
        private val textMap: Map<Char, Int> = hashMapOf(
                'd' to R.string.day_text,
                'M' to R.string.month_text,
                'y' to R.string.year_text
        )
        lateinit var touchHelper: ItemTouchHelper

        init {
            val pos = arrayOf(format.indexOf("d"), format.indexOf("M"), format.indexOf("y"))
            pos.sort()
            pos.forEach { p ->
                when (p) {
                    format.indexOf("d") -> items.add('d')
                    format.indexOf("M") -> items.add('M')
                    format.indexOf("y") -> items.add('y')
                }
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val itemView = LayoutInflater.from(parent.context).inflate(R.layout.list_item_date_format, parent, false)
            return object : RecyclerView.ViewHolder(itemView) {}
        }

        @SuppressLint("ClickableViewAccessibility")
        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            val textView = holder.itemView.findViewById<TextView>(R.id.textView)
            val key = items[position]
            val title = textMap[key]
            textView.text = title?.let { holder.itemView.context.getString(it) } ?: key.toString()
            val reorderImageView = holder.itemView.findViewById<ImageView>(R.id.reorder)
            reorderImageView.setOnLongClickListener { true }
            reorderImageView.setOnTouchListener { _: View?, motionEvent: MotionEvent ->
                if (motionEvent.actionMasked == MotionEvent.ACTION_DOWN) {
                    touchHelper.startDrag(holder)
                }
                false
            }
        }

        override fun getItemCount(): Int = items.size

        override fun onViewMoved(oldPosition: Int, newPosition: Int) {
            items.add(newPosition, items.removeAt(oldPosition))
            notifyItemMoved(oldPosition, newPosition)
        }

        override fun onViewSwiped(position: Int) {
            TODO("Not yet implemented")
        }

        fun getFormat(): String {
            val localFormat = (SimpleDateFormat.getDateInstance(SimpleDateFormat.SHORT, Locale.getDefault()) as SimpleDateFormat).toPattern()
            var format = ""
            items.forEachIndexed { i, x ->
                val count = localFormat.count { c -> c == x }
                format += x.toString().repeat(count)
                if (i < (items.size - 1))
                    format += "."
            }
            return format
        }
    }
}