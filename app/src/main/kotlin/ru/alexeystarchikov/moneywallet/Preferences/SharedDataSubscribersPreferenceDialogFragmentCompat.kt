package ru.alexeystarchikov.moneywallet.Preferences

import android.os.Bundle
import android.text.TextUtils
import android.util.SparseBooleanArray
import android.view.View
import android.widget.ArrayAdapter
import androidx.preference.PreferenceDialogFragmentCompat
import androidx.preference.PreferenceManager
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers
import io.reactivex.rxjava3.schedulers.Schedulers
import ru.alexeystarchikov.moneywallet.Cloud.OneDriveClientWrapper
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.databinding.DialogPrefSharedDataBinding
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import java.util.*
import java.util.regex.Pattern
import javax.inject.Inject

class SharedDataSubscribersPreferenceDialogFragmentCompat : PreferenceDialogFragmentCompat() {
    @Inject
    lateinit var mWrapper: OneDriveClientWrapper

    private val mSubscribers: MutableList<String> = ArrayList()
    private var mCheckedItems: SparseBooleanArray? = null
    private var _binding: DialogPrefSharedDataBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (activity?.application as App).appComponent.inject(this)
    }

    override fun onBindDialogView(dialogView: View?) {
        super.onBindDialogView(dialogView)
        _binding = DialogPrefSharedDataBinding.bind(dialogView!!)
        val deviceName = PreferenceManager.getDefaultSharedPreferences(context).getString(PreferencesHelper.SHARED_DATA_DEVICE_NAME, "")
        if (deviceName.isNullOrBlank()) return
        val adapter = ArrayAdapter<String>(requireContext(), android.R.layout.simple_list_item_multiple_choice)
        mSubscribers.clear()
        mWrapper
                .subscribers
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(
                        {
                            if (it != deviceName) {
                                mSubscribers.add(it)
                                adapter.add(it)
                            }
                        },
                        {
                            _binding?.syncDialogProgressBar?.visibility = View.GONE
                        },
                        {
                            binding.syncDialogSubscribersList.adapter = adapter
                            for (item in items) {
                                val pos = mSubscribers.indexOf(item)
                                if (pos > -1) {
                                    _binding?.syncDialogSubscribersList?.setItemChecked(pos, true)
                                }
                            }
                            mCheckedItems = _binding?.syncDialogSubscribersList?.checkedItemPositions
                            _binding?.syncDialogSubscribersList?.setOnItemClickListener { _, _, _, _ -> mCheckedItems = _binding?.syncDialogSubscribersList?.checkedItemPositions }
                            _binding?.syncDialogProgressBar?.visibility = View.GONE
                        }
                )
    }

    override fun onDialogClosed(positiveResult: Boolean) {
        if (positiveResult && mCheckedItems != null) {
            val items: MutableList<String?> = ArrayList()
            for (i in 0 until mCheckedItems!!.size()) {
                if (mCheckedItems!!.valueAt(i)) {
                    items.add(mSubscribers[mCheckedItems!!.keyAt(i)])
                }
            }
            val value = TextUtils.join(",", items)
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
