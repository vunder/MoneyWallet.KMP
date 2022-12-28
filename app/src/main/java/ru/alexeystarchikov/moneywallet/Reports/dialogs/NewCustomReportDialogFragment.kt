package ru.alexeystarchikov.moneywallet.Reports.dialogs

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.models.ReportPresenter
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.databinding.DialogReportNewCustomReportBinding
import ru.alexeystarchikov.moneywallet.rxExtensions.textChangesFlow
import java.util.*
import javax.inject.Inject

class NewCustomReportDialogFragment : DialogFragment() {
    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    private var viewModel: CustomReportViewModel? = null
    private var okListener: View.OnClickListener? = null
    private var cancelListener: View.OnClickListener? = null
    private var _binding: DialogReportNewCustomReportBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (activity?.application as App).appComponent.inject(this)
        val reportsViewModel =
            ViewModelProvider(requireActivity(), viewModelFactory)[ReportsViewModel::class.java]
        val presenter = reportsViewModel.selectedReport.value
        if (presenter != null) {
            viewModel = ViewModelProvider(requireActivity(), viewModelFactory)[presenter.ReportType]
            viewModel?.setPresenter(presenter, requireActivity())
        }
    }

    @SuppressLint("InflateParams")
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogReportNewCustomReportBinding.inflate(layoutInflater)
        setupDialog()
        val builder = AlertDialog.Builder(requireContext())
            .setCancelable(true)
            .setView(binding.root)
            .setTitle(R.string.report_settings_save_new_report)
            .setNegativeButton(R.string.dialog_cancel) { _: DialogInterface?, _: Int ->
                cancelListener?.onClick(
                    null
                )
            }
            .setPositiveButton(R.string.dialog_ok) { _: DialogInterface?, _: Int ->
                okListener?.onClick(
                    null
                )
            }
        return builder.create()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setupDialog() {
        binding.reportName.setText(viewModel!!.presenter!!.Name)
        binding.reportDescription.setText(viewModel!!.presenter!!.Description)
        lifecycleScope.launchWhenStarted {
            binding.reportName.textChangesFlow()
                .collectLatest { refreshDialogOkButton(it.isNotBlank() && !binding.reportDescription.text.isNullOrBlank()) }
        }
        lifecycleScope.launchWhenStarted {
            binding.reportDescription.textChangesFlow()
                .collectLatest { refreshDialogOkButton(it.isNotBlank() && !binding.reportName.text.isNullOrBlank()) }
        }
    }

    private fun refreshDialogOkButton(enabled: Boolean) {
        if (dialog != null) {
            val button = (dialog as AlertDialog?)!!.getButton(AlertDialog.BUTTON_POSITIVE)
            if (button != null) {
                button.isEnabled = enabled
            }
        }
    }

    companion object {
        fun createCustomReport(fragmentManager: FragmentManager?) = channelFlow {
            val dialog = NewCustomReportDialogFragment()
            val args = Bundle()
            dialog.arguments = args
            dialog.okListener = View.OnClickListener {
                if (!dialog.binding.reportName.text.isNullOrBlank() && !dialog.binding.reportDescription.text.isNullOrBlank()) {
                    val currentPresenter = dialog.viewModel!!.presenter
                    val presenter = ReportPresenter(
                        currentPresenter!!.ReportType,
                        dialog.binding.reportName.text.toString(),
                        dialog.binding.reportDescription.text.toString(),
                        UUID.randomUUID().toString()
                    )
                    dialog.lifecycleScope.launch {
                        this@channelFlow.send(presenter)
                        this@channelFlow.close()
                    }
                } else {
                    dialog.lifecycleScope.launch { this@channelFlow.close() }
                }
            }
            dialog.cancelListener =
                View.OnClickListener { dialog.lifecycleScope.launch { this@channelFlow.close() } }
            dialog.show(
                fragmentManager!!,
                NewCustomReportDialogFragment::class.java.simpleName + Date().time
            )
            awaitClose()
        }
    }
}
