package ru.alexeystarchikov.moneywallet.dashboard

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.view.MenuProvider
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.collections.immutable.toImmutableList
import ru.alexeystarchikov.moneywallet.ComposableFragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.main_screen.budgets.application.BudgetsViewModel
import ru.alexeystarchikov.moneywallet.domain.PreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.helpers.BillingHelper
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import ru.alexeystarchikov.moneywallet.helpers.resetTime
import ru.alexeystarchikov.moneywallet.helpers.startScanQrCode
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.application.DashboardViewModel
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.presendation.DashboardContent
import ru.alexeystarchikov.moneywallet.main_screen.schedule.application.ScheduledTransactionsViewModel
import java.math.BigDecimal
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject

//@AndroidEntryPoint
//class DashboardFragment : ComposableFragmentBase() {
//
//    private fun startQrScanFlow(): Boolean {
//        if (!preferenceAccessor.isProVersion) {
//            AlertDialog.Builder(requireContext())
//                .setTitle(R.string.prefs_purchase_unlock_title)
//                .setMessage(R.string.qrcode_not_available_in_free_version)
//                .setPositiveButton(R.string.dialog_purchase) { _, _ ->
//                    mBillingHelper = BillingHelper(requireActivity())
//                        .setOnPurchaseListener {
//                            PreferencesHelper.fulfillProVersion(requireContext(), it)
//                            if (it) startScanQrCode(requireActivity())
//                            mBillingHelper = null
//                        }
//                        .also { it.purchaseProVersion() }
//                }
//                .setNegativeButton(R.string.dialog_no, null)
//                .show()
//            return false
//        }
//
//        if (viewModel.noAccounts()) {
//            AlertDialog.Builder(requireContext())
//                .setTitle(R.string.transaction_create_title)
//                .setMessage(R.string.transaction_cannot_create_without_accounts)
//                .setPositiveButton(R.string.dialog_ok, null)
//                .show()
//            return false
//        }
//
//        startScanQrCode(requireActivity())
//
//        return true
//    }
//
//    companion object {
//        fun newInstance(): DashboardFragment {
//            val fragment = DashboardFragment()
//            val args = Bundle()
//            fragment.arguments = args
//            return fragment
//        }
//    }
//}
