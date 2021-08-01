package ru.alexeystarchikov.moneywallet.preferences

import android.os.Bundle
import android.util.SparseBooleanArray
import android.view.View
import android.widget.ArrayAdapter
import androidx.core.util.forEach
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceDialogFragmentCompat
import androidx.preference.PreferenceManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.withContext
import ru.alexeystarchikov.moneywallet.cloud.OneDriveService
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.databinding.DialogPrefSharedDataBinding
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import java.util.*
import java.util.regex.Pattern
import javax.inject.Inject

class SharedDataSubscribersPreferenceDialogFragmentCompat : PreferenceDialogFragmentCompat() {
    @Inject
    lateinit var mWrapper: OneDriveService

    private val mSubscribers = ArrayList<String>()
    private var mCheckedItems: SparseBooleanArray? = null
    private var _binding: DialogPrefSharedDataBinding? = null
//    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (activity?.application as App).appComponent.inject(this)
    }

    override fun onBindDialogView(dialogView: View?) {
        super.onBindDialogView(dialogView)
        _binding = DialogPrefSharedDataBinding.bind(dialogView!!)
        val deviceName = PreferenceManager.getDefaultSharedPreferences(context)
            .getString(PreferencesHelper.SHARED_DATA_DEVICE_NAME, "")
        if (deviceName.isNullOrBlank()) return
        val adapter = ArrayAdapter<String>(
            requireContext(),
            android.R.layout.simple_list_item_multiple_choice
        )
        mSubscribers.clear()
        lifecycleScope.launchWhenStarted {
            mWrapper.subscribers
                .catch {
                    withContext(Dispatchers.Main) {
                        _binding?.syncDialogProgressBar?.visibility = View.GONE
                    }
                }
                .onCompletion {
                    withContext(Dispatchers.Main) {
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
                    }
                }
                .flowOn(Dispatchers.IO)
                .collect { items ->
                    mSubscribers.addAll(items.filter { it != deviceName })
                    withContext(Dispatchers.Main) {
                        adapter.addAll(items.filter { it != deviceName })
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
