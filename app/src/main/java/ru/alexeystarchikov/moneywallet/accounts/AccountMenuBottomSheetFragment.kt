package ru.alexeystarchikov.moneywallet.accounts

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.AbstractSavedStateViewModelFactory
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.dagger.modules.DetailsFragmentQualifier
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.databinding.AccountItemMenuBinding
import ru.alexeystarchikov.moneywallet.helpers.decodeSampledBitmapFromResource
import ru.alexeystarchikov.moneywallet.helpers.getImageResource
import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.viewModels.AccountDetailsViewModel
import javax.inject.Inject

@AndroidEntryPoint
class AccountMenuBottomSheetFragment private constructor(
    private val account: AccountWithCurrency
) : BottomSheetDialogFragment() {
    var onProjection: ((Account) -> Unit)? = null
    var onEditAccount: ((Account) -> Unit)? = null
    var onDeleteAccount: ((Account) -> Unit)? = null

    @DetailsFragmentQualifier
    @Inject
    lateinit var factory: AbstractSavedStateViewModelFactory

    private lateinit var mViewModel: AccountDetailsViewModel
    private var mDetails: List<Pair<String, String>>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        var klass: Class<*>? = null
        try {
            klass =
                Class.forName(BuildConfig.APPLICATION_ID + ".viewModels." + account.account.type.name + "AccountDetailsViewModel")
        } catch (ignored: ClassNotFoundException) {
        }
        if (klass == null)
            klass = AccountDetailsViewModel::class.java
        mViewModel = ViewModelProvider(
            requireActivity(),
            factory
        )[klass as Class<ViewModel>] as AccountDetailsViewModel

        mViewModel.setAccountId(account.account.id)
    }

    @SuppressLint("SetTextI18n")
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val binding = AccountItemMenuBinding.inflate(inflater, container, false)

        if (account.account.hasImage() && account.account.image != null) {
            try {
                val bmp = decodeSampledBitmapFromResource(account.account.image!!, 100, 100)
                binding.accountImage.setImageBitmap(bmp)
            } catch (e: Exception) {
                binding.accountImage.setImageResource(account.account.type.getImageResource())
            }
        } else {
            binding.accountImage.setImageResource(account.account.type.getImageResource())
        }
        binding.accountName.text = "${account.account.name} [${account.currency.isoCode}]"

        lifecycleScope.launch {
            mViewModel.additionalDetails.collect {
                mDetails = it
                binding.detailsIcon.visibility =
                    if (it.isNotEmpty()) View.VISIBLE else View.INVISIBLE
            }
        }

        lifecycleScope.launch {
            mViewModel.hasProjection.collect {
                binding.projection.visibility = if (it) View.VISIBLE else View.GONE
            }
        }

        binding.projection.setOnClickListener {
            lifecycleScope.launch {
                delay(200)
                onProjection?.invoke(account.account)
                dismissAllowingStateLoss()
            }
        }
        binding.edit.setOnClickListener {
            lifecycleScope.launch {
                delay(200)
                onEditAccount?.invoke(account.account)
                dismissAllowingStateLoss()
            }
        }
        binding.delete.setOnClickListener {
            lifecycleScope.launch {
                delay(200)
                onDeleteAccount?.invoke(account.account)
                dismissAllowingStateLoss()
            }
        }
        binding.detailsIcon.setOnClickListener {
            if (mDetails?.isNotEmpty() == true) {
                this.dismiss()
                AccountDetailsBottomSheetFragment.show(
                    requireActivity().supportFragmentManager,
                    account,
                    mDetails!!
                )
            }
        }

        return binding.root
    }

    companion object {
        fun newInstance(account: AccountWithCurrency) = AccountMenuBottomSheetFragment(account)
    }
}
