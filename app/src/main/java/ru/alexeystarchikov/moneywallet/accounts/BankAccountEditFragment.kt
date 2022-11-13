package ru.alexeystarchikov.moneywallet.accounts

import android.app.DatePickerDialog
import android.os.Bundle
import android.text.format.DateFormat
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.DatePicker
import android.widget.TextView
import androidx.lifecycle.ViewModelProvider
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.dialogs.AmountDialogFragment
import ru.alexeystarchikov.moneywallet.databinding.FragmentAccountEditBankAccountBinding
import ru.alexeystarchikov.moneywallet.helpers.AccountHelper
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.services.TimeService
import ru.alexeystarchikov.moneywallet.viewModels.BankAccountAccountEditViewModel
import java.math.BigDecimal
import java.util.*
import javax.inject.Inject

class BankAccountEditFragment : FragmentBase() {
    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    @Inject
    lateinit var timeService: TimeService

    lateinit var viewModel: BankAccountAccountEditViewModel
    private var _binding: FragmentAccountEditBankAccountBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (requireActivity().application as App).appComponent.inject(this)
        viewModel = ViewModelProvider(
            requireActivity(),
            viewModelFactory
        )[BankAccountAccountEditViewModel::class.java]
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAccountEditBankAccountBinding.inflate(inflater, container, false)
        binding.accountInterestRate.setOnClickListener { interestRateClick() }
        binding.startDate.setOnClickListener { startDateClick() }
        binding.startDate.setOnTouchListener { v, e -> startDateTouch(v as TextView, e) }
        binding.endDate.setOnClickListener { endDateClick() }
        binding.endDate.setOnTouchListener { v, e -> endDateTouch(v as TextView, e) }

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel.additionalInfo().observe(viewLifecycleOwner) { info: String? ->
            val interestRate = AccountHelper.getValue(info, Account.INTEREST_RATE_INFO, 0.0)
            binding.accountInterestRate.text = String.format(
                Locale.getDefault(),
                "%.${viewModel.currency!!.digits}f%%",
                interestRate
            )

            val dateFormat = DateFormat.getDateFormat(requireContext())
            val savingStartDate =
                AccountHelper.getValue(info, Account.SAVING_ACCOUNT_START_DATE, Date())
            binding.startDate.text = dateFormat.format(savingStartDate)

            val savingEndDate =
                AccountHelper.getValue(info, Account.SAVING_ACCOUNT_END_DATE, Date())
            binding.endDate.text = dateFormat.format(savingEndDate)
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    private fun interestRateClick() {
        val interestRate = viewModel.getAdditionalValue(Account.INTEREST_RATE_INFO, 0.0)
        val dialog = AmountDialogFragment.newInstance(
            BigDecimal.valueOf(interestRate),
            viewModel.currency!!,
            false
        )
        dialog.setAmountDialogListener {
            viewModel.setAdditionalValue(
                Account.INTEREST_RATE_INFO,
                it.abs().toDouble()
            )
        }
        dialog.show(requireActivity().supportFragmentManager, "InterestRateValueEditDialog")
    }

    private fun startDateClick() {
        val calendar = timeService.getCurrent()
        calendar.time = viewModel.startDate
        val datePickerDialog = DatePickerDialog(
            requireContext(),
            { _: DatePicker?, year: Int, month: Int, dayOfMonth: Int ->
                val calendar2 = timeService.getCurrent()
                calendar2.time = viewModel.startDate
                calendar2[Calendar.YEAR] = year
                calendar2[Calendar.MONTH] = month
                calendar2[Calendar.DAY_OF_MONTH] = dayOfMonth
                viewModel.startDate = calendar2.time
            },
            calendar[Calendar.YEAR], calendar[Calendar.MONTH], calendar[Calendar.DAY_OF_MONTH]
        )
        datePickerDialog.show()
    }

    private fun startDateTouch(v: TextView, event: MotionEvent): Boolean {
        val drawableLeft = 0
        //                final int DRAWABLE_TOP = 1;
//                final int DRAWABLE_RIGHT = 2;
//                final int DRAWABLE_BOTTOM = 3;
        val drawables = v.compoundDrawables
        return if (drawables.isNotEmpty() && event.action == MotionEvent.ACTION_UP) {
            if (event.x <= (drawables[drawableLeft]?.bounds?.width() ?: 0)) {
                v.callOnClick()
                true
            } else {
                v.performClick()
            }
        } else false
    }

    private fun endDateClick() {
        val calendar = timeService.getCurrent()
        calendar.time = viewModel.endDate
        val datePickerDialog = DatePickerDialog(
            requireContext(),
            { _: DatePicker?, year: Int, month: Int, dayOfMonth: Int ->
                val calendar2 = timeService.getCurrent()
                calendar2.time = viewModel.endDate
                calendar2[Calendar.YEAR] = year
                calendar2[Calendar.MONTH] = month
                calendar2[Calendar.DAY_OF_MONTH] = dayOfMonth
                viewModel.endDate = calendar2.time
            },
            calendar[Calendar.YEAR], calendar[Calendar.MONTH], calendar[Calendar.DAY_OF_MONTH]
        )
        datePickerDialog.show()
    }

    private fun endDateTouch(v: TextView, event: MotionEvent): Boolean {
        val drawableLeft = 0
        //                final int DRAWABLE_TOP = 1;
//                final int DRAWABLE_RIGHT = 2;
//                final int DRAWABLE_BOTTOM = 3;
        val drawables = v.compoundDrawables
        return if (drawables.isNotEmpty() && event.action == MotionEvent.ACTION_UP) {
            if (event.x <= (drawables[drawableLeft]?.bounds?.width() ?: 0)) {
                v.callOnClick()
                true
            } else {
                v.performClick()
            }
        } else false
    }
}
