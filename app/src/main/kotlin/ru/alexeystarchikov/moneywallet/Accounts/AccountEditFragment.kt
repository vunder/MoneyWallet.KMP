package ru.alexeystarchikov.moneywallet.Accounts

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.os.Bundle
import android.os.Parcelable
import android.provider.MediaStore
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.AdapterView.OnItemSelectedListener
import android.widget.ArrayAdapter
import android.widget.CompoundButton
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityCompat
import androidx.exifinterface.media.ExifInterface
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.microsoft.appcenter.crashes.Crashes
import ru.alexeystarchikov.moneywallet.BuildConfig
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.Dialogs.AmountDialogFragment.Companion.newInstance
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.StringUtils.isEmpty
import ru.alexeystarchikov.moneywallet.ViewModels.AccountEditViewModel
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.databinding.FragmentAccountEditBinding
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper.logError
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper.updateAllWidgets
import ru.alexeystarchikov.moneywallet.helpers.decodeSampledBitmapFromResource
import ru.alexeystarchikov.moneywallet.models.AccountType
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.rxExtensions.RxTextView.textChanges
import ru.alexeystarchikov.moneywallet.rxExtensions.RxView.clickEvents
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.math.BigDecimal
import java.util.*
import javax.inject.Inject

class AccountEditFragment private constructor() : Fragment() {
    @Inject
    lateinit var database: MoneyWalletDatabase

    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    private var binding: FragmentAccountEditBinding? = null
    private var viewModel: AccountEditViewModel? = null
    private var currencies: List<Currency?>? = null

    private var permissionsObserver: ActivityResultLauncher<Array<String>> = registerForActivityResult(
            RequestMultiplePermissions()
    ) { map: Map<String?, Boolean?> -> if (map.containsValue(true)) pictureObserver.launch(null) }

    private var pictureObserver: ActivityResultLauncher<Void?> = registerForActivityResult(
            PictureContract()
    ) { data: Intent? -> data?.let { processPictureIntent(it) } }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setHasOptionsMenu(true)
        (activity?.application as App).appComponent.inject(this)
        viewModel = ViewModelProvider(requireActivity(), viewModelFactory).get(AccountEditViewModel::class.java)
        val accountId = arguments?.getInt(ARG_ACCOUNT_ID, 0) ?: 0
        viewModel!!.init(context, accountId)
        activity?.setTitle(if (accountId > 0) R.string.account_edit_title else R.string.account_create_title)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?,
                              savedInstanceState: Bundle?): View? {
        binding = FragmentAccountEditBinding.inflate(inflater, container, false)

        val accountTypeAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, arrayOf(
                getString(R.string.account_type_cash),
                getString(R.string.account_type_bankaccount),
                getString(R.string.account_type_debitcard),
                getString(R.string.account_type_creditcard),
                getString(R.string.account_type_credit),
                getString(R.string.account_type_investments),
                getString(R.string.account_type_loan),
                getString(R.string.account_type_other)
        ))
        binding!!.type.adapter = accountTypeAdapter
        textChanges(binding!!.name).distinctUntilChanged().doOnNext { value: String? -> viewModel!!.setName(value!!) }.subscribe()
        textChanges(binding!!.description).distinctUntilChanged().doOnNext { value: String? -> viewModel!!.setDescription(value) }.subscribe()
        clickEvents(binding!!.image).doOnNext { selectImage() }.subscribe()
        clickEvents(binding!!.clearImageButton).doOnNext { viewModel!!.setImage(null) }.subscribe()
        binding!!.status.setOnCheckedChangeListener { _: CompoundButton?, x: Boolean -> viewModel!!.setOpened(x) }
        binding!!.consider.setOnCheckedChangeListener { _: CompoundButton?, x: Boolean -> viewModel!!.setConsidered(x) }
        clickEvents(binding!!.initialBalance).doOnNext { initialBalanceClick() }.subscribe()
        binding!!.type.onItemSelectedListener = object : OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View, position: Int, id: Long) {
                viewModel!!.setType(if (position < 7) AccountType.fromInt(position) else AccountType.Other)
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        binding!!.currency.onItemSelectedListener = object : OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View, position: Int, id: Long) {
                viewModel!!.setCurrency(currencies!![position]!!)
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        clickEvents(binding!!.save).doOnNext { saveClick() }.subscribe()
        currencies = database
            .currencyDao
            .all
        val adapter = ArrayAdapter<String>(requireContext(), android.R.layout.simple_list_item_1)
        for (currency in database.currencyDao.all) {
            adapter.add("${currency.isoCode}, ${currency.suffix}")
        }
        binding!!.currency.adapter = adapter
        return binding!!.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel!!.editMode().observe(viewLifecycleOwner, { editMode: Boolean ->
            binding!!.initialBalance.visibility = if (editMode) View.GONE else View.VISIBLE
            binding!!.initialBalanceTitle.visibility = if (editMode) View.GONE else View.VISIBLE
            binding!!.type.visibility = if (editMode) View.GONE else View.VISIBLE
            binding!!.typeTitle.visibility = if (editMode) View.GONE else View.VISIBLE
            if (!editMode) {
                binding!!.statusTitle.visibility = View.GONE
                binding!!.status.visibility = View.GONE
                binding!!.statusValue.visibility = View.GONE
            }
        })
        viewModel!!.name().observe(viewLifecycleOwner, { text: String? ->
            val oldText = if (binding!!.name.text != null) binding!!.name.text.toString() else null
            if (text != oldText) {
                binding!!.name.setText(text)
                if (!isEmpty(text)) {
                    binding!!.nameLayout.error = null
                }
            }
        })
        viewModel!!.type().observe(viewLifecycleOwner, { type: AccountType ->
            binding!!.type.setSelection(type.ordinal)
            updateAccountTypeView()
            updateAccountImage()
        })
        viewModel!!.initialBalanceText().observe(viewLifecycleOwner, { text: String? -> binding!!.initialBalance.text = text })
        viewModel!!.opened().observe(viewLifecycleOwner, { flag: Boolean ->
            binding!!.status.isChecked = flag
            binding!!.statusValue.setText(if (flag) R.string.account_edit_state_open else R.string.account_edit_state_closed
            )
            binding!!.statusTitle.visibility = View.GONE
        })
        viewModel!!.considered().observe(viewLifecycleOwner, { checked: Boolean? -> binding!!.consider.isChecked = checked!! })
        viewModel!!.description().observe(viewLifecycleOwner, { text: String? ->
            val oldText = if (binding!!.description.text != null) binding!!.description.text.toString() else null
            if (text != oldText) {
                binding!!.description.setText(text)
            }
        })
        viewModel!!.image().observe(viewLifecycleOwner) { updateAccountImage() }
        viewModel!!.currency().observe(viewLifecycleOwner, { currency: Currency? ->
            for (i in currencies!!.indices) {
                if (currencies!![i] != null && currency!!.id == currencies!![i]!!.id) {
                    binding!!.currency.setSelection(i)
                    break
                }
            }
        })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding = null
    }

    override fun onDestroy() {
        super.onDestroy()
        permissionsObserver.unregister()
        pictureObserver.unregister()
    }

    private fun selectImage() {
        val activity = activity ?: return
        val hasCamera = ActivityCompat.checkSelfPermission(activity, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        val hasStorage = ActivityCompat.checkSelfPermission(activity, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        if (!hasCamera && !hasStorage) {
            if (ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA) || ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.READ_EXTERNAL_STORAGE)) {
                AlertDialog.Builder(activity)
                    .setTitle(R.string.dialog_permissions_image_select_request_title)
                    .setMessage(R.string.dialog_permissions_image_select_request_message)
                    .setPositiveButton(R.string.dialog_permissions_request) { _: DialogInterface?, _: Int -> requestPicturePermissions() }
                    .setNegativeButton(R.string.dialog_permissions_deny, null)
                    .show()
            } else {
                requestPicturePermissions()
            }
        } else {
            pictureObserver.launch(null)
        }
    }

    private fun initialBalanceClick() {
        if (activity == null) return
        val dialog = newInstance(viewModel!!.getInitialBalance()!!, viewModel!!.currency!!, false)
        dialog.setAmountDialogListener { x: BigDecimal? ->
            viewModel!!.setInitialBalance(x)
        }
        dialog.show(requireActivity().supportFragmentManager, "InitialBalanceEditDialog")
    }

    private fun saveClick() {
        if (isEmpty(viewModel!!.name)) {
            binding!!.nameLayout.error = getString(R.string.account_edit_name_empty_error)
            return
        } else {
            binding!!.nameLayout.error = null
        }
        viewModel!!.save(requireContext())
        if (viewModel!!.getInitialBalance()!!.compareTo(BigDecimal.ZERO) != 0) {
            updateAllWidgets(context)
        }
        activity?.onBackPressed()
    }

    private fun requestPicturePermissions() {
        permissionsObserver.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.READ_EXTERNAL_STORAGE))
    }

    private fun processPictureIntent(data: Intent) {
        val extras = data.extras
        if (extras != null && extras.containsKey("data")) {
            val selectedImage = data.extras!!["data"] as Bitmap?
            if (selectedImage != null) {
                setAccountBitmap(selectedImage, 0)
            }
        } else if (context != null) {
            val uri = data.data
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
                        val exifRotation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                        rotation = exifToDegrees(exifRotation)
                        inputStream.close()
                    }
                } catch (e: IOException) {
                    logError(e, "AccountEditFragment.processPictureIntent.from-stream")
                    rotation = 0
                }
                bitmap?.let { setAccountBitmap(it, rotation) }
            }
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
                bm, 0, 0, width, height, matrix, false)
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
        viewModel!!.setImage(stream.toByteArray())
        try {
            stream.close()
        } catch (e: IOException) {
            logError(e, "AccountEditFragment.setAccountBitmap.close-stream")
        }
    }

    private fun updateAccountImage() {
        if (viewModel!!.image != null) {
//            val bitmap = BitmapFactory.decodeByteArray(viewModel!!.image, 0, viewModel!!.image!!.size)
            val bitmap = decodeSampledBitmapFromResource(viewModel!!.image!!, 100, 100)
            binding!!.image.setImageBitmap(bitmap)
            binding!!.clearImageButton.visibility = View.VISIBLE
            return
        }
        binding!!.clearImageButton.visibility = View.GONE
        when (viewModel!!.type) {
            AccountType.BankAccount -> binding!!.image.setImageResource(R.drawable.account_type_bankaccount)
            AccountType.Cash -> binding!!.image.setImageResource(R.drawable.account_type_cash)
            AccountType.Credit -> binding!!.image.setImageResource(R.drawable.account_type_bankloan)
            AccountType.CreditCard, AccountType.DebitCard -> binding!!.image.setImageResource(R.drawable.account_type_card)
            AccountType.Investments -> binding!!.image.setImageResource(R.drawable.account_type_investments)
            AccountType.Loan -> binding!!.image.setImageResource(R.drawable.account_type_loan)
            AccountType.Other -> binding!!.image.setImageResource(R.drawable.account_type_other)
            else -> binding!!.image.setImageResource(android.R.color.transparent)
        }
    }

    private fun updateAccountTypeView() {
        var klass: Class<*>? = null
        try {
            klass = Class.forName(BuildConfig.APPLICATION_ID + ".Accounts." + viewModel!!.type!!.name + "EditFragment")
        } catch (ignored: ClassNotFoundException) {
        }
        val fragmentManager = parentFragmentManager
        if (klass == null) {
            val fragment = fragmentManager.findFragmentById(R.id.account_additional)
            if (fragment != null) {
                fragmentManager.beginTransaction().remove(fragment).commit()
            }
        } else {
            try {
                fragmentManager.beginTransaction().replace(R.id.account_additional, (klass.newInstance() as Fragment)).commit()
            } catch (e: IllegalAccessException) {
                val properties = hashMapOf(
                        "Source" to "AccountEditFragment.updateAccountTypeView",
                        "ViewType" to viewModel!!.type!!.name,
                        "class" to klass.name
                )
                Crashes.trackError(e, properties, null)
            } catch (e: java.lang.InstantiationException) {
                val properties: MutableMap<String, String> = hashMapOf(
                        "Source" to "AccountEditFragment.updateAccountTypeView",
                        "ViewType" to viewModel!!.type!!.name,
                        "class" to klass.name
                )
                Crashes.trackError(e, properties, null)
            }
        }
    }

    internal class PictureContract : ActivityResultContract<Void?, Intent?>() {
        override fun createIntent(context: Context, input: Void?): Intent {
            val hasCamera = ActivityCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
            val hasStorage = ActivityCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
            val intentList: MutableList<Intent> = ArrayList()
            val pickIntent = Intent(Intent.ACTION_PICK,
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
            val takePhotoIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
            return if (hasStorage && hasCamera) {
                addIntentsToList(context, intentList, pickIntent)
                addIntentsToList(context, intentList, takePhotoIntent)
                val chooserIntent = Intent.createChooser(takePhotoIntent, context.getString(R.string.account_edit_pick_image))
                chooserIntent.putExtra(Intent.EXTRA_INITIAL_INTENTS, intentList.toTypedArray<Parcelable>())
                chooserIntent
            } else if (hasStorage) {
                pickIntent
            } else {
                takePhotoIntent
            }
        }

        override fun parseResult(resultCode: Int, intent: Intent?): Intent? {
            return if (resultCode == Activity.RESULT_OK) intent else null
        }

        private fun addIntentsToList(context: Context, list: MutableList<Intent>, intent: Intent) {
            val resInfo = context.packageManager.queryIntentActivities(intent, 0)
            for (resolveInfo in resInfo) {
                val packageName = resolveInfo.activityInfo.packageName
                val targetedIntent = Intent(intent)
                targetedIntent.setPackage(packageName)
                list.add(targetedIntent)
            }
        }
    }

    companion object {
        private const val ARG_ACCOUNT_ID = "ACCOUNT_ID"
        fun newInstance(accountId: Int): AccountEditFragment {
            val fragment = AccountEditFragment()
            val args = Bundle()
            args.putInt(ARG_ACCOUNT_ID, accountId)
            fragment.arguments = args
            return fragment
        }

        private const val IMAGE_MAX_SIZE = 400
    }
}
