package ru.alexeystarchikov.moneywallet

import android.annotation.SuppressLint
import android.content.Context
import android.content.DialogInterface
import android.content.DialogInterface.OnMultiChoiceClickListener
import android.util.AttributeSet
import android.widget.ArrayAdapter
import android.widget.SpinnerAdapter
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.AppCompatSpinner
import java.util.*
import kotlin.collections.ArrayList

class Item(val name: String = "", val value: Boolean = false)

class MultiSelectionSpinner : AppCompatSpinner, OnMultiChoiceClickListener {
    private var mItems: List<Item> = ArrayList()
    private var selection: BooleanArray? = null
    private var adapter: ArrayAdapter<String>
    var listener: (() -> Unit)? = null

    constructor(context: Context) : super(context) {
        adapter = ArrayAdapter<String>(context,
                android.R.layout.simple_spinner_item)
        super.setAdapter(adapter)
    }

    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs) {
        adapter = ArrayAdapter<String>(context,
                android.R.layout.simple_spinner_item)
        super.setAdapter(adapter)
    }

    override fun onClick(dialog: DialogInterface, which: Int, isChecked: Boolean) {
        if (selection != null && which < selection!!.size) {
            selection!![which] = isChecked
            adapter.clear()
            adapter.add(buildSelectedItemString())
        } else {
            throw IllegalArgumentException(
                    "Argument 'which' is out of bounds.")
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun performClick(): Boolean {
        val builder: AlertDialog.Builder = AlertDialog.Builder(context)
        val itemNames = arrayOfNulls<String>(mItems.size)
        for (i in mItems.indices) {
            itemNames[i] = mItems[i].name
        }
        builder.setMultiChoiceItems(itemNames, selection, this)
        builder.setPositiveButton(R.string.dialog_ok) { _, _ ->
            // Do nothing
            listener?.invoke()
        }
        builder.show()
        return true
    }

    override fun setAdapter(adapter: SpinnerAdapter?) {
        throw RuntimeException(
                "setAdapter is not supported by MultiSelectSpinner.")
    }

    fun setItems(items: List<String>) {
        this.mItems = items.map { Item(it) }
        selection = BooleanArray(this.mItems.size)
        adapter.clear()
        adapter.add("")
        Arrays.fill(selection!!, false)
    }

    fun setSelection(selection: List<String>) {
        for (i in this.selection!!.indices) {
            this.selection!![i] = false
        }
        for (sel in selection) {
            for (j in mItems.indices) {
                if (mItems[j].name == sel) {
                    this.selection!![j] = true
                }
            }
        }
        adapter.clear()
        adapter.add(buildSelectedItemString())
    }

    private fun buildSelectedItemString(): String {
        val sb = StringBuilder()
        var foundOne = false
        for (i in mItems.indices) {
            if (selection!![i]) {
                if (foundOne) {
                    sb.append(", ")
                }
                foundOne = true
                sb.append(mItems[i].name)
            }
        }
        return sb.toString()
    }

    val selectedItems: ArrayList<Item>
        get() {
            val selectedItems: ArrayList<Item> = ArrayList()
            for (i in mItems.indices) {
                if (selection!![i]) {
                    selectedItems.add(mItems[i])
                }
            }
            return selectedItems
        }
}
