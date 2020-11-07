package ru.alexeystarchikov.moneywallet.Preferences

import androidx.preference.PreferenceDialogFragmentCompat
import ru.alexeystarchikov.moneywallet.helpers.AutoFillingFieldsHelper
import android.os.Bundle
import android.view.View
import ru.alexeystarchikov.moneywallet.databinding.DialogPrefAutoFillingFieldsBinding

class AutoFillingFieldsPreferenceDialogFragmentCompat : PreferenceDialogFragmentCompat() {
    private var _binding: DialogPrefAutoFillingFieldsBinding? = null
    private val binding get() = _binding!!

    override fun onBindDialogView(v: View?) {
        super.onBindDialogView(v)
        _binding = DialogPrefAutoFillingFieldsBinding.bind(v!!)
        binding.all.setOnCheckedChangeListener { _, checked -> allChecked(checked) }

        val preference = preference
        if (preference is AutoFillingFieldsPreference) {
            currentState = preference.value
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    override fun onDialogClosed(positiveResult: Boolean) {
        if (positiveResult) {
            val preference = preference
            if (preference is AutoFillingFieldsPreference) {
                val value = currentState
                if (preference.callChangeListener(value)) {
                    preference.value = value
                }
            }
        }
    }

    private fun allChecked(checked: Boolean) {
        binding.account.isEnabled = !checked
        binding.amount.isEnabled = !checked
        binding.category.isEnabled = !checked
        binding.project.isEnabled = !checked
        binding.contact.isEnabled = !checked
        binding.memo.isEnabled = !checked
        binding.splits.isEnabled = !checked
    }

    private var currentState: String?
        get() {
            val helper = AutoFillingFieldsHelper()
            helper.setAllFields(binding.all.isChecked)
            helper.setAccount(binding.account.isChecked)
            helper.setAmount(binding.amount.isChecked)
            helper.setCategory(binding.category.isChecked)
            helper.setProject(binding.project.isChecked)
            helper.setContact(binding.contact.isChecked)
            helper.setMemo(binding.memo.isChecked)
            helper.setSplits(binding.splits.isChecked)
            return helper.state
        }
        private set(value) {
            val helper = AutoFillingFieldsHelper(value)
            binding.all.isChecked = helper.allFields()
            binding.account.isChecked = helper.account()
            binding.amount.isChecked = helper.amount()
            binding.category.isChecked = helper.category()
            binding.project.isChecked = helper.project()
            binding.contact.isChecked = helper.contact()
            binding.memo.isChecked = helper.memo()
            binding.splits.isChecked = helper.splits()
        }

    companion object {
        fun newInstance(key: String?): AutoFillingFieldsPreferenceDialogFragmentCompat {
            val fragment = AutoFillingFieldsPreferenceDialogFragmentCompat()
            val b = Bundle(1)
            b.putString(ARG_KEY, key)
            fragment.arguments = b
            return fragment
        }
    }
}
