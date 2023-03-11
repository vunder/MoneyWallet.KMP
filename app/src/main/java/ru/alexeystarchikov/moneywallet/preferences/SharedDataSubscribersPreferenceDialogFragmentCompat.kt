package ru.alexeystarchikov.moneywallet.preferences

import android.os.Bundle
import android.util.SparseBooleanArray
import android.view.View
import android.widget.ArrayAdapter
import androidx.core.util.forEach
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.preference.PreferenceDialogFragmentCompat
import androidx.preference.PreferenceManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.alexeystarchikov.moneywallet.cloud.CloudService
import ru.alexeystarchikov.moneywallet.databinding.DialogPrefSharedDataBinding
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import java.util.*
import java.util.regex.Pattern
import javax.inject.Inject

@AndroidEntryPoint
class SharedDataSubscribersPreferenceDialogFragmentCompat : PreferenceDialogFragmentCompat() {
    @Inject
    lateinit var mWrapper: CloudService

    private val mSubscribers = ArrayList<String>()
    private var mCheckedItems: SparseBooleanArray? = null
    private var _binding: DialogPrefSharedDataBinding? = null
//    private val binding get() = _binding!!

    override fun onBindDialogView(dialogView: View) {
        super.onBindDialogView(dialogView)
        _binding = DialogPrefSharedDataBinding.bind(dialogView!!)
        val deviceName = PreferenceManager.getDefaultSharedPreferences(requireContext())
            .getString(PreferencesHelper.SHARED_DATA_DEVICE_NAME, "")
        if (deviceName.isNullOrBlank()) return
        val adapter = ArrayAdapter<String>(
            requireContext(),
            android.R.layout.simple_list_item_multiple_choice
        )
        mSubscribers.clear()
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                try {
                    val subscribers = withContext(Dispatchers.IO) {
                        mWrapper.init()
                        mWrapper.getSubscribers()
                    }
                    mSubscribers.addAll(subscribers.filter { it != deviceName })
                    adapter.addAll(subscribers.filter { it != deviceName })

                    _binding?.syncDialogSubscribersList?.adapter = adapter
                    for (item in items) {
                        val pos = mSubscribers.indexOf(item)
                        if (pos > -1) {
                            _binding?.syncDialogSubscribersList?.setItemChecked(pos, true)
                        }
                    }
                    mCheckedItems = _binding?.syncDialogSubscribersList?.checkedItemPositions
                    _binding?.syncDialogSubscribersList?.setOnItemClickListener { _, _, _, _ ->
                        mCheckedItems =
                            _binding?.syncDialogSubscribersList?.checkedItemPositions
                    }
                    _binding?.syncDialogProgressBar?.visibility = View.GONE
                } catch (error: Throwable) {
                    _binding?.syncDialogProgressBar?.visibility = View.GONE
                }
            }
        }
    }

    override fun onDialogClosed(positiveResult: Boolean) {
        if (positiveResult && mCheckedItems != null) {
            val items = ArrayList<String>()
            mCheckedItems!!.forEach { key, value ->
                if (value) {
                    items.add(mSubscribers[key])
                }
            }
            val value = items.joinToString(",")
            val preference = preference
            if (preference is SharedDataSubscribersPreference) {
                if (preference.callChangeListener(value)) {
                    preference.value = value
                    getPreference().summary = value
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private val items: List<String>
        get() {
            val value = (preference as SharedDataSubscribersPreference).value
            return value.split(Pattern.quote(",").toRegex()).toList()
        }

    companion object {
        fun newInstance(key: String?): SharedDataSubscribersPreferenceDialogFragmentCompat {
            val fragment = SharedDataSubscribersPreferenceDialogFragmentCompat()
            val b = Bundle(1)
            b.putString(ARG_KEY, key)
            fragment.arguments = b
            return fragment
        }
    }
}
