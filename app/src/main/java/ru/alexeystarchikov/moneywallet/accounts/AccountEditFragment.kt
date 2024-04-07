package ru.alexeystarchikov.moneywallet.accounts

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.AdapterView.OnItemSelectedListener
import android.widget.ArrayAdapter
import android.widget.CompoundButton
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.os.bundleOf
import androidx.exifinterface.media.ExifInterface
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentTransaction
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.commit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.AccountWithCurrency
import ru.alexeystarchikov.moneywallet.databinding.FragmentAccountEditBinding
import ru.alexeystarchikov.moneywallet.dialogs.AmountDialogFragment
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper.updateAllWidgets
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.decodeSampledBitmapFromResource
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getImageResource
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.rxExtensions.textChangesFlow
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import ru.alexeystarchikov.moneywallet.viewModels.AccountEditViewModel
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.math.BigDecimal
import java.util.UUID
import javax.inject.Inject

@AndroidEntryPoint
class AccountEditFragment : FragmentBase() {
    @Inject
    lateinit var database: MoneyWalletDatabase

    private var _binding: FragmentAccountEditBinding? = null
    private val binding get() = _binding!!
    private val viewModel: AccountEditViewModel by activityViewModels()
    private var currencies: List<Currency?>? = null

    private var picturePickerObserver = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { processPictureIntent(it) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val accountId = arguments?.getUUID(ARG_ACCOUNT_ID) ?: emptyGuid()
        val accountType = AccountType.fromInt(arguments?.getInt(ARG_ACCOUNT_TYPE, 0) ?: 0)

        lifecycleScope.launch {
            viewModel.init(accountId, accountType)
        }
        activity?.setTitle(if (accountId.isNotEmpty()) R.string.account_edit_title else R.string.account_create_title)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAccountEditBinding.inflate(inflater, container, false)

        val accountTypeAdapter = ArrayAdapter(
            requireContext(), android.R.layout.simple_list_item_1, arrayOf(
                getString(R.string.account_type_cash),
                getString(R.string.account_type_bankaccount),
                getString(R.string.account_type_debitcard),
                getString(R.string.account_type_creditcard),
                getString(R.string.account_type_credit),
                getString(R.string.account_type_investments),
                getString(R.string.account_type_loan),
                getString(R.string.account_type_deposit),
                getString(R.string.account_type_other)
            )
        )
        binding.type.adapter = accountTypeAdapter
        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                binding.name.textChangesFlow()
                    .distinctUntilChanged()
                    .collectLatest { value -> viewModel.setName(value) }
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                binding.description.textChangesFlow()
                    .distinctUntilChanged()
                    .collectLatest { value -> viewModel.setDescription(value) }
            }
        }
        binding.image.setOnClickListener {
            picturePickerObserver.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        binding.clearImageButton.setOnClickListener { viewModel.setImage(null) }
        binding.status.setOnCheckedChangeListener { _: CompoundButton?, x: Boolean ->
            viewModel.setOpened(x)
        }
        binding.consider.setOnCheckedChangeListener { _: CompoundButton?, x: Boolean ->
            viewModel.setConsidered(x)
        }
        binding.initialBalance.setOnClickListener { initialBalanceClick() }
        binding.type.onItemSelectedListener = object : OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long
            ) {
                viewModel.setType(if (position < 8) AccountType.fromInt(position) else AccountType.Other)
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        binding.currency.onItemSelectedListener = object : OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long
            ) {
                viewModel.setCurrency(currencies!![position]!!)
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        binding.save.setOnClickListener { saveClick() }

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewLifecycleOwner.lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                launch {
                    viewModel.editMode().collect { editMode ->
                        binding.initialBalance.visibility =
                            if (editMode) View.GONE else View.VISIBLE
                        binding.initialBalanceTitle.visibility =
                            if (editMode) View.GONE else View.VISIBLE
                        binding.type.visibility = if (editMode) View.GONE else View.VISIBLE
                        binding.typeTitle.visibility = if (editMode) View.GONE else View.VISIBLE
                        if (!editMode) {
                            binding.statusTitle.visibility = View.GONE
                            binding.status.visibility = View.GONE
                            binding.statusValue.visibility = View.GONE
                        }
                    }
                }
                launch {
                    viewModel.name().collect { text ->
                        val oldText =
                            if (binding.name.text != null) binding.name.text.toString() else null
                        if (text != oldText) {
                            binding.name.setText(text)
                            if (text.isNotBlank()) {
                                binding.nameLayout.error = null
                            }
                        }
                    }
                }
                launch {
                    viewModel.type().collect { type ->
                        binding.type.setSelection(type.ordinal)
                        updateAccountTypeView()
                        updateAccountImage(viewModel.image)
                    }
                }
                launch {
                    viewModel.initialBalanceText()
                        .collect { binding.initialBalance.text = it }
                }
                launch {
                    viewModel.opened().collect {
                        binding.status.isChecked = it
                        binding.statusValue.setText(
                            if (it) R.string.account_edit_state_open else R.string.account_edit_state_closed
                        )
                        binding.statusTitle.visibility = View.GONE
                    }
                }
                launch {
                    viewModel.considered().collect { binding.consider.isChecked = it }
                }
                launch {
                    viewModel.description().collect { text ->
                        val oldText = binding.description.text.toString()
                        if (text != oldText) {
                            binding.description.setText(text)
                        }
                    }
                }
                launch {
                    viewModel.image().collect(::updateAccountImage)
                }
                launch {
                    combine(
                        viewModel.allCurrencies(),
                        viewModel.currency().filterNotNull()
                    ) { a, b ->
                        Pair(a, b)
                    }.collect {
                        currencies = it.first
                        val adapter =
                            ArrayAdapter<String>(
                                requireContext(),
                                android.R.layout.simple_list_item_1
                            )
                        for (currency in it.first) {
                            adapter.add("${currency.isoCode}, ${currency.suffix}")
                        }
                        binding.currency.adapter = adapter

                        for (i in currencies!!.indices) {
                            if (currencies!![i] != null && it.second.id == currencies!![i]!!.id) {
                                binding.currency.setSelection(i)
                                break
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    override fun onDestroy() {
        super.onDestroy()
        picturePickerObserver.unregister()
    }

    private fun initialBalanceClick() {
        lifecycleScope.launch {
            AmountDialogFragment.compute(
                requireActivity().supportFragmentManager,
                viewModel.getInitialBalance()!!,
                viewModel.currency!!,
                false
            ).collect { viewModel.setInitialBalance(it) }
        }
    }

    private fun saveClick() {
        if (viewModel.name.isNullOrBlank()) {
            binding.nameLayout.error = getString(R.string.account_edit_name_empty_error)
            return
        } else {
            binding.nameLayout.error = null
        }
        val updatedAccount = viewModel.save(requireContext())
        GlobalBus.post(DataChangeNotification("AccountWithCurrency", AccountWithCurrency().apply {
            account = updatedAccount
            currency = viewModel.currency!!
        }))
        if (viewModel.getInitialBalance()!!.compareTo(BigDecimal.ZERO) != 0) {
            updateAllWidgets(context)
        }
        requireActivity().onBackPressedDispatcher.onBackPressed()
    }

    private fun processPictureIntent(uri: Uri?) {
        if (uri != null) {
            var bitmap: Bitmap? = null
            var rotation = 0
            try {
                var inputStream = requireContext().contentResolver.openInputStream(uri)
                if (inputStream != null) {
                    bitmap = BitmapFactory.decodeStream(inputStream)
                    inputStream.close()
                }
                inputStream = requireContext().contentResolver.openInputStream(uri)
                if (inputStream != null) {
                    val exif = ExifInterface(inputStream)
                    val exifRotation = exif.getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                    rotation = exifToDegrees(exifRotation)
                    inputStream.close()
                }
            } catch (e: IOException) {
                CrashesHelper.logError(
                    e,
                    "AccountEditFragment.processPictureIntent.from-stream"
                )
                rotation = 0
            }
            bitmap?.let { setAccountBitmap(it, rotation) }
        }
    }

    private fun exifToDegrees(exifOrientation: Int): Int =
        when (exifOrientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }

    private fun getResizedBitmap(bm: Bitmap, newWidth: Int, newHeight: Int, rotation: Int): Bitmap {
        val width = bm.width
        val height = bm.height
        val scaleWidth = newWidth.toFloat() / width
        val scaleHeight = newHeight.toFloat() / height
        // CREATE A MATRIX FOR THE MANIPULATION
        val matrix = Matrix()
        // RESIZE THE BIT MAP
        matrix.postScale(scaleWidth, scaleHeight)
        if (rotation != 0) {
            matrix.postRotate(rotation.toFloat())
        }

        // "RECREATE" THE NEW BITMAP
        return Bitmap.createBitmap(
            bm, 0, 0, width, height, matrix, false
        )
    }

    private fun setAccountBitmap(bitmap: Bitmap, rotation: Int) {
        var accountBitmap = bitmap
        if (accountBitmap.width > IMAGE_MAX_SIZE || accountBitmap.height > IMAGE_MAX_SIZE) {
            val width: Int
            val height: Int
            if (accountBitmap.width > accountBitmap.height) {
                width = IMAGE_MAX_SIZE
                height = accountBitmap.height * IMAGE_MAX_SIZE / accountBitmap.width
            } else {
                height = IMAGE_MAX_SIZE
                width = accountBitmap.width * IMAGE_MAX_SIZE / accountBitmap.height
            }
            val resizedBitmap = getResizedBitmap(bitmap, width, height, rotation)
            accountBitmap.recycle()
            accountBitmap = resizedBitmap
        }
        val stream = ByteArrayOutputStream()
        accountBitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        viewModel.setImage(stream.toByteArray())
        try {
            stream.close()
        } catch (e: IOException) {
            CrashesHelper.logError(e, "AccountEditFragment.setAccountBitmap.close-stream")
        }
    }

    private fun updateAccountImage(data: ByteArray?) {
        if (data != null) {
//            val bitmap = BitmapFactory.decodeByteArray(viewModel.image, 0, viewModel.image!!.size)
            try {
                val bitmap = decodeSampledBitmapFromResource(data, 100, 100)
                binding.image.setImageBitmap(bitmap)
                binding.clearImageButton.visibility = View.VISIBLE
            } catch (exception: Throwable) {
//                val properties: MutableMap<String, String> = HashMap()
//                properties["Source"] = "AccountEditFragment AccountHolder.bind"
//                properties["Image size"] = viewModel.image!!.size.toString()
//                CrashesHelper.logError(exception, properties, listOf(ErrorAttachmentLog.attachmentWithBinary(viewModel.image!!, "image.dat", "application/octet-stream")))
                binding.image.setImageResource(viewModel.type().value.getImageResource())
            }
        } else {
            binding.clearImageButton.visibility = View.GONE
            binding.image.setImageResource(viewModel.type().value.getImageResource())
        }
    }

    private fun updateAccountTypeView() {
        val accountType = viewModel.type

        var klass: Class<*>? = null
        try {
            klass =
                Class.forName(BuildConfig.APPLICATION_ID + ".accounts." + accountType.name + "EditFragment")
        } catch (ignored: ClassNotFoundException) {
        }

        val fragmentManager = parentFragmentManager
        fragmentManager.findFragmentById(R.id.account_additional)?.let {
            // Resetting additional info when changing account type
            viewModel.setAdditionalInfo(null)
        }
        if (klass == null) {
            fragmentManager.findFragmentById(R.id.account_additional)?.let {
                fragmentManager.commit {
                    remove(it)
                    setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
                }
            }
        } else {
            try {
                fragmentManager.commit {
                    replace(R.id.account_additional, (klass.newInstance() as Fragment))
                    setTransition(FragmentTransaction.TRANSIT_FRAGMENT_OPEN)
                }
            } catch (e: IllegalAccessException) {
                val properties = hashMapOf(
                    "Source" to "AccountEditFragment.updateAccountTypeView",
                    "ViewType" to viewModel.type.name,
                    "class" to klass.name
                )
                CrashesHelper.logError(e, properties, null)
            } catch (e: java.lang.InstantiationException) {
                val properties: MutableMap<String, String> = hashMapOf(
                    "Source" to "AccountEditFragment.updateAccountTypeView",
                    "ViewType" to viewModel.type.name,
                    "class" to klass.name
                )
                CrashesHelper.logError(e, properties)
            }
        }
    }

    companion object {
        private const val ARG_ACCOUNT_ID = "ACCOUNT_ID"
        private const val ARG_ACCOUNT_TYPE = "ACCOUNT_TYPE"

        fun newInstance(accountId: UUID, type: AccountType): AccountEditFragment =
            AccountEditFragment().apply {
                arguments =
                    bundleOf(ARG_ACCOUNT_ID to accountId.asString(), ARG_ACCOUNT_TYPE to type.value)
            }

        private const val IMAGE_MAX_SIZE = 400
    }
}
