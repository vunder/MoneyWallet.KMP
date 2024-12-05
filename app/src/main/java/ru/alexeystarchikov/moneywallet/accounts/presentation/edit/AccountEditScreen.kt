package ru.alexeystarchikov.moneywallet.accounts.presentation.edit

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.launch
import me.kosert.flowbus.GlobalBus
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.accounts.application.AccountEditViewModel
import ru.alexeystarchikov.moneywallet.accounts.domain.ByteArrayWrapper
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.WidgetHelper
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.math.BigDecimal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountEditScreen(
    viewModel: AccountEditViewModel,
    onAmountClick: () -> Unit,
    onInterestClick: () -> Unit,
    onIncomeTaxClick: () -> Unit,
    onCreditLimitClick: () -> Unit,
    onOverdraftClick: () -> Unit,
    onGoBack: () -> Unit
) {
    val snackbarHostState = LocalSnackbarHostState.current

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            val isNewAccount by viewModel.isNewAccount.collectAsState()
            TopAppBar(
                colors = topAppBarColorsDefault(),
                title = { Text(text = stringResource(id = if (isNewAccount) R.string.account_create_title else R.string.account_edit_title)) },
                navigationIcon = {
                    IconButton(onClick = onGoBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        },
        floatingActionButton = {
            val localContext = LocalContext.current
            val coroutineScope = rememberCoroutineScope()

            FloatingActionButton(onClick = {
                if (viewModel.name.isEmpty()) {
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar(localContext.getString(R.string.account_edit_name_empty_error))
                    }
                } else {
                    val updatedAccount = viewModel.save(localContext)
                    GlobalBus.post(DataChangeNotification("Account", updatedAccount))
                    if (viewModel.getBalanceValue().abs() > BigDecimal(1e-6)) {
                        WidgetHelper.updateAllWidgets(localContext)
                    }
                    onGoBack()
                }
            }) {
                Icon(Icons.Default.Save, null)
            }
        }
    ) { contentPadding ->
        val isNewAccount by viewModel.isNewAccount.collectAsState()
        val type by viewModel.type.collectAsState()
        val currencies by viewModel.currencies.collectAsState()
        val image by viewModel.image.collectAsState()
        val imageData = remember(image) {
            ByteArrayWrapper(image)
        }
        val localContext = LocalContext.current
        val picker =
            rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
                if (uri == null)
                    return@rememberLauncherForActivityResult

                var bitmap: Bitmap? = null
                var rotation = 0
                try {
                    var inputStream = localContext.contentResolver.openInputStream(uri)
                    if (inputStream != null) {
                        bitmap = BitmapFactory.decodeStream(inputStream)
                        inputStream.close()
                    }
                    inputStream = localContext.contentResolver.openInputStream(uri)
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
                bitmap?.let { setAccountBitmap(it, rotation, viewModel::setImage) }
            }
        val balanceText by viewModel.balanceText.collectAsState()
        val currency by viewModel.currency.collectAsState()
        val interestRate by viewModel.interestRate.collectAsState()
        val incomeTax by viewModel.interestRate.collectAsState()
        val creditLimit by viewModel.creditLimit.collectAsState()
        val gracePeriod by viewModel.gracePeriod.collectAsState()
        val gracePeriodDay by viewModel.gracePeriodDay.collectAsState()
        val overdraft by viewModel.overdraft.collectAsState()
        val startDate by viewModel.startDate.collectAsState()
        val endDate by viewModel.endDate.collectAsState()

        AccountEditContent(
            modifier = Modifier
                .padding(contentPadding)
                .padding(16.dp),
            isNew = isNewAccount,
            image = imageData,
            onImageClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            onClearImage = { viewModel.setImage(null) },
            type = type,
            onTypeChange = viewModel::setType,
            name = viewModel.name,
            onNameChange = { viewModel.name = it },
            currency = currency,
            currencies = currencies,
            onCurrencyChange = viewModel::setCurrency,
            balance = balanceText,
            onBalanceClick = onAmountClick,
            isOpen = viewModel.isOpen,
            onOpenChange = { viewModel.isOpen = it },
            consider = viewModel.considerBalance,
            onConsiderChange = { viewModel.considerBalance = it },

            interestRate = interestRate,
            onInterestRateClick = onInterestClick,
            incomeTax = incomeTax,
            onIncomeTaxClick = onIncomeTaxClick,

            creditLimit = creditLimit,
            onCreditLimitClick = onCreditLimitClick,
            gracePeriod = gracePeriod,
            onGracePeriodChange = viewModel::setGracePeriod,
            gracePeriodDay = gracePeriodDay,
            onGracePeriodDayChange = viewModel::setGracePeriodDay,

            overdraft = overdraft,
            onOverdraftClick = onOverdraftClick,

            startDate = startDate,
            onStartDateChange = viewModel::setStartDate,
            endDate = endDate,
            onEndDateChange = viewModel::setEndDate,

            description = viewModel.description,
            onDescriptionChange = { viewModel.description = it }
        )
    }
}

private fun exifToDegrees(exifOrientation: Int): Int =
    when (exifOrientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90
        ExifInterface.ORIENTATION_ROTATE_180 -> 180
        ExifInterface.ORIENTATION_ROTATE_270 -> 270
        else -> 0
    }

private fun setAccountBitmap(bitmap: Bitmap, rotation: Int, setter: (ByteArray) -> Unit) {
    val IMAGE_MAX_SIZE = 400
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
    setter(stream.toByteArray())
    try {
        stream.close()
    } catch (e: IOException) {
        CrashesHelper.logError(e, "setAccountBitmap.close-stream")
    }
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
