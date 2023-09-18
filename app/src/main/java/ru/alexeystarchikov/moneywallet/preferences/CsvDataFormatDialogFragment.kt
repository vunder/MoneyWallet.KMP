package ru.alexeystarchikov.moneywallet.preferences

import android.annotation.SuppressLint
import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.databinding.DialogCsvDataFormatBinding
import ru.alexeystarchikov.moneywallet.core.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.TouchHelper
import ru.alexeystarchikov.moneywallet.helpers.TouchHelper.ActionCompletionContract
import ru.alexeystarchikov.moneywallet.helpers.collectLatestChange
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.*

class CsvDataFormatDialogFragment : DialogFragment() {
    private var _binding: DialogCsvDataFormatBinding? = null
    private val binding get() = _binding!!
    private lateinit var adapter: DateAdapter

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogCsvDataFormatBinding.inflate(layoutInflater)
        val format = PreferencesHelper.getExportDateFormat(requireContext())
        adapter = DateAdapter(format) { x -> updateDateResult(x) }
        val helper = TouchHelper(adapter)
        val touchHelper = ItemTouchHelper(helper)
        adapter.touchHelper = touchHelper
        touchHelper.attachToRecyclerView(binding.recyclerView)
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        binding.recyclerView.adapter = adapter
        binding.decimalSeparator.setText(PreferencesHelper.getExportDecimalSeparator(requireContext()))
        binding.groupSeparator.setText(PreferencesHelper.getExportGroupSeparator(requireContext()))

        val alertDialog = AlertDialog.Builder(requireContext())
            .setCancelable(true)
            .setPositiveButton(R.string.dialog_ok) { _, _ -> saveFormat() }
            .setNegativeButton(R.string.dialog_cancel, null)
            .setView(binding.root)
            .create()

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                binding.decimalSeparator.collectLatestChange { checkNumberFormat(binding.decimalSeparatorLayout) }
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                binding.groupSeparator.collectLatestChange { checkNumberFormat(binding.groupSeparatorLayout) }
            }
        }

        updateDateResult(format)
        checkNumberFormat(null)

        return alertDialog
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun updateDateResult(format: String) {
        try {
            val sdf = SimpleDateFormat(format, Locale.getDefault())
            binding.dateResult.text = sdf.format(Date())
        } catch (e: IllegalArgumentException) {
            val properties = hashMapOf(
                "Source" to "CsvDataFormatDialogFragment.updateDateResult",
                "format" to format,
                "Locale" to Locale.getDefault().toString()
            )
            CrashesHelper.logError(e, properties)
        }
    }

    private fun checkNumberFormat(inputLayout: TextInputLayout?) {
        val isNotEmpty =
            binding.decimalSeparator.text!!.isNotEmpty() && binding.groupSeparator.text!!.isNotEmpty()
        var isFormatCorrect = false
        if (isNotEmpty) {
            try {
                val symbols = DecimalFormatSymbols(Locale.getDefault())
                symbols.decimalSeparator =
                    PreferencesHelper.getExportDecimalSeparator(requireContext()).first()
                symbols.groupingSeparator =
                    PreferencesHelper.getExportGroupSeparator(requireContext()).first()
                val decimalFormat = DecimalFormat(DecimalFormat().toPattern(), symbols)
                decimalFormat.format(123.456)
                inputLayout?.error = null
                isFormatCorrect = true
            } catch (ignored: IllegalArgumentException) {
                isFormatCorrect = false
                inputLayout?.error =
                    getString(R.string.prefs_database_export_csv_data_format_number_wrong_separator)
            }
        } else if (inputLayout != null) {
            inputLayout.error =
                getString(R.string.prefs_database_export_csv_data_format_number_empty_separator)
        }
        val noError = isNotEmpty && isFormatCorrect
        (this.dialog as? AlertDialog)?.getButton(AlertDialog.BUTTON_POSITIVE)?.isEnabled = noError
        if (noError)
            updateNumberResult(
                binding.decimalSeparator.text.toString(),
                binding.groupSeparator.text.toString()
            )
    }

    private fun updateNumberResult(decimal: String, group: String) {
        val symbols = DecimalFormatSymbols(Locale.getDefault())
        symbols.decimalSeparator = decimal.first()
        symbols.groupingSeparator = group.first()
        val format = DecimalFormat(DecimalFormat().toPattern(), symbols)
        binding.numberResult.text = format.format(123456.789)
    }

    private fun saveFormat() {
        PreferencesHelper.setExportDateFormat(requireContext(), adapter.getFormat())
        PreferencesHelper.setExportDecimalSeparator(
            requireContext(),
            binding.decimalSeparator.text.toString()
        )
        PreferencesHelper.setExportGroupSeparator(
            requireContext(),
            binding.groupSeparator.text.toString()
        )
    }

    class DateAdapter(private val format: String, private val listener: (fmt: String) -> Unit) :
        RecyclerView.Adapter<RecyclerView.ViewHolder>(), ActionCompletionContract {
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
            val itemView = LayoutInflater.from(parent.context)
                .inflate(R.layout.list_item_date_format, parent, false)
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
            listener.invoke(getFormat())
        }

        override fun onViewSwiped(position: Int) {
        }

        fun getFormat(): String {
            val localFormat =
                "dd.MM.yyyy"//(SimpleDateFormat.getDateInstance(SimpleDateFormat.SHORT, Locale.getDefault()) as SimpleDateFormat).toPattern()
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
