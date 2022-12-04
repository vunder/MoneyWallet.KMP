package ru.alexeystarchikov.moneywallet.preferences

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.CompoundButton
import android.widget.ImageView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.checkbox.MaterialCheckBox
import ru.alexeystarchikov.moneywallet.dataExport.ExportField
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.databinding.DialogCsvFieldsReoderBinding
import ru.alexeystarchikov.moneywallet.helpers.TouchHelper
import ru.alexeystarchikov.moneywallet.helpers.TouchHelper.ActionCompletionContract
import java.util.*

class CsvFieldsOrderDialogFragment : DialogFragment() {
    //context: Context?, attrs: AttributeSet?
    private var adapter: FieldsAdapter? = null

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val binding = DialogCsvFieldsReoderBinding.inflate(layoutInflater)
        adapter = FieldsAdapter()
        val helper = TouchHelper(adapter!!)
        val touchHelper = ItemTouchHelper(helper)
        adapter!!.setTouchHelper(touchHelper)
        touchHelper.attachToRecyclerView(binding.recyclerView)
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        binding.recyclerView.adapter = adapter
        return AlertDialog.Builder(requireContext())
                .setCancelable(true)
                .setPositiveButton(R.string.dialog_ok) { _: DialogInterface?, _: Int -> saveOrder() }
                .setNegativeButton(R.string.dialog_cancel, null)
                .setView(binding.root)
                .create()
    }

    private fun saveOrder() {
        val map = mutableMapOf<ExportField, Boolean>()
        for (field in adapter!!.items) {
            map[field] = adapter!!.map[field] ?: error("saveOrder map")
        }
        ExportField.setFieldsOrder(requireContext(), map)
    }

    private inner class FieldsAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>(), ActionCompletionContract {
        val map = ExportField.getFieldsOrder(context!!)
        val items: MutableList<ExportField> = ArrayList(map.keys)
        private var touchHelper: ItemTouchHelper? = null
        private val textMap: Map<ExportField, Int> = hashMapOf(
                ExportField.Account to R.string.AccountText,
                ExportField.Date to R.string.DateText,
                ExportField.Number to R.string.NumberText,
                ExportField.Category to R.string.CategoryText,
                ExportField.Receiver to R.string.ReceiverText,
                ExportField.Project to R.string.ProjectText,
                ExportField.Amount to R.string.AmountText,
                ExportField.Confirmation to R.string.IsConfirmedText,
                ExportField.Notes to R.string.MemoText,
                ExportField.Tags to R.string.transaction_editor_field_tags,
                ExportField.Location to R.string.transaction_set_location
        )

        fun setTouchHelper(touchHelper: ItemTouchHelper?) {
            this.touchHelper = touchHelper
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val itemView = LayoutInflater.from(context).inflate(R.layout.list_item_export_field, parent, false)
            return object : RecyclerView.ViewHolder(itemView) {}
        }

        @SuppressLint("ClickableViewAccessibility")
        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            val checkBox = holder.itemView.findViewById<MaterialCheckBox>(R.id.checkBox)
            checkBox.setOnCheckedChangeListener { _: CompoundButton?, isChecked: Boolean ->
                val p = holder.bindingAdapterPosition
                map[items[p]] = isChecked
            }
            val key = items[position]
            val title = textMap[key]
            checkBox.text = title?.let { getString(it) } ?: key.toString()
            val state = map[key]
            checkBox.isChecked = state ?: true
            val reorderImageView = holder.itemView.findViewById<ImageView>(R.id.reorder)
            reorderImageView.setOnLongClickListener { true }
            reorderImageView.setOnTouchListener { _: View?, motionEvent: MotionEvent ->
                if (motionEvent.actionMasked == MotionEvent.ACTION_DOWN) {
                    touchHelper!!.startDrag(holder)
                }
                false
            }
        }

        override fun getItemCount(): Int {
            return items.size
        }

        override fun onViewMoved(oldPosition: Int, newPosition: Int) {
            items.add(newPosition, items.removeAt(oldPosition))
            notifyItemMoved(oldPosition, newPosition)
        }

        override fun onViewSwiped(position: Int) {}
    }
}
