package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.preat.peekaboo.image.picker.toImageBitmap
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.budget_delete
import moneywallet.composeapp.generated.resources.dialog_no
import moneywallet.composeapp.generated.resources.new_item
import moneywallet.composeapp.generated.resources.transaction_editor_images
import moneywallet.composeapp.generated.resources.transaction_editor_images_delete_message
import moneywallet.composeapp.generated.resources.transaction_editor_images_delete_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.domain.AppServices
import ru.alexeystarchikov.moneywallet.domain.FileManager
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.new
import ru.alexeystarchikov.moneywallet.presentation.ContextMenuText
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import ru.alexeystarchikov.moneywallet.transaction_edit.application.TransactionEditViewModel
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionImageData
import kotlin.uuid.Uuid

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionImagesScreen(
    modifier: Modifier = Modifier,
    viewModel: TransactionEditViewModel,
    onGoBack: () -> Unit
) {
    val selectedImages = remember { mutableStateListOf<TransactionImageData>() }
    val selectionMode = remember {
        derivedStateOf { selectedImages.size > 0 }
    }
    val deleteImagesDialog = remember { mutableStateOf(false) }
//    val imageResizeDialog = remember { mutableStateOf(false) }
//    val currentImageSize = remember { mutableIntStateOf(0) }
//    val bitmapToResize = remember { mutableStateOf<Bitmap?>(null) }
//    val bitmapRotation = remember { mutableIntStateOf(0) }
//    val imageResizeDoneDialog = remember { mutableStateOf(false) }

//    val scope = rememberCoroutineScope()
//    val resizeOptions = ResizeOptions(
//        resizeThresholdBytes = IMAGE_MAX_SIZE.toLong()
//    )
//    val singleImagePicker = rememberImagePickerLauncher(
//        selectionMode = SelectionMode.Single,
//        scope = scope,
//        resizeOptions = resizeOptions,
//        onResult = { byteArrays ->
//            byteArrays.firstOrNull()?.let { bytes ->
////                if (bytes.size > IMAGE_RECOMMENDED_SIZE) {
////                    //Need to reduce size
////                    currentImageSize.intValue = bytes.size
////                    bitmapToResize.value = bitmap
////                    imageResizeDialog.value = true
////                } else {
//                viewModel.addImage(bytes)
////                }
//            }
//        }
//    )
    var selectImage by remember { mutableStateOf(false) }
    if (selectImage) {
        val appService = koinInject<AppServices>()
        appService.SelectImage(
            onSelect = {
                selectImage = false
                it.buffered().use { b -> viewModel.addImage(b.readByteArray()) }
            },
            onError = {
                selectImage = false
            }
        )
    }
//    val picturePickerObserver =
//        rememberLauncherForActivityResult(contract = ActivityResultContracts.PickVisualMedia()) { uri ->
//            if (uri == null)
//                return@rememberLauncherForActivityResult
//
//            val bitmap = localContext.contentResolver.openInputStream(uri).use {
//                BitmapFactory.decodeStream(it)
//            }
//            val rotation = localContext.contentResolver.openInputStream(uri).use {
//                if (it == null)
//                    return@use 0
//                val exif = ExifInterface(it)
//                val exifRotation = exif.getAttributeInt(
//                    ExifInterface.TAG_ORIENTATION,
//                    ExifInterface.ORIENTATION_NORMAL
//                )
//                exifRotation.exifToDegrees()
//            }
//            bitmap?.let {
//                val bytes = bitmapToJPEGByteArray(it)
//                if (bytes != null) {
//                    if (bytes.size > IMAGE_RECOMMENDED_SIZE) {
//                        //Need to reduce size
//                        currentImageSize.intValue = bytes.size
//                        bitmapToResize.value = bitmap
//                        bitmapRotation.intValue = rotation
//                        imageResizeDialog.value = true
//                    } else {
//                        bitmap.recycle()
//                        viewModel.addImage(bytes)
//                    }
//                }
//            }
//        }

//    TransactionImageResizeDialog(
//        visibleState = imageResizeDialog,
//        currentSize = currentImageSize,
//        onResizeSmall = {
//            imageResizeDialog.value = false
//
//            val bytes =
//                doResize(bitmapToResize.value!!, IMAGE_RECOMMENDED_SIZE, bitmapRotation.intValue)
//            currentImageSize.intValue = bytes.size
//            imageResizeDoneDialog.value = true
//            viewModel.addImage(bytes)
//
//            bitmapToResize.value?.recycle()
//        },
//        onResizeBig = {
//            imageResizeDialog.value = false
//
//            val bytes = doResize(bitmapToResize.value!!, IMAGE_MAX_SIZE, bitmapRotation.intValue)
//            currentImageSize.intValue = bytes.size
//            imageResizeDoneDialog.value = true
//            viewModel.addImage(bytes)
//
//            bitmapToResize.value?.recycle()
//        },
//        onDismiss = {
//            imageResizeDialog.value = false
//            bitmapToResize.value?.recycle()
//        }
//    )
//    TransactionImageResizeDoneDialog(
//        visibleState = imageResizeDoneDialog,
//        currentSize = currentImageSize,
//        onDismiss = { imageResizeDoneDialog.value = false }
//    )

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = LocalSnackbarHostState.current) },
        topBar = {
            TopAppBar(
                colors = topAppBarColorsDefault(),
                title = {
                    Text(
                        if (selectionMode.value)
                            selectedImages.size.toString()
                        else
                            stringResource(Res.string.transaction_editor_images)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (selectionMode.value)
                            selectedImages.clear()
                        else
                            onGoBack()
                    }) {
                        Icon(
                            if (selectionMode.value)
                                Icons.Default.Clear
                            else
                                Icons.AutoMirrored.Default.ArrowBack,
                            null
                        )
                    }
                },
                actions = {
                    if (selectionMode.value) {
                        var dropDown by remember { mutableStateOf(false) }
                        IconButton(onClick = { dropDown = true }) {
                            Icon(Icons.Default.MoreVert, null)
                        }
                        DropdownMenu(expanded = dropDown, onDismissRequest = { dropDown = false }) {
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.Delete, null) },
                                text = { ContextMenuText(stringResource(Res.string.budget_delete)) },
                                onClick = {
                                    dropDown = false
                                    deleteImagesDialog.value = true
                                }
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = {
//                singleImagePicker.launch()
                selectImage = true
            }) {
                Icon(Icons.Default.Image, stringResource(Res.string.new_item))
            }
        }
    ) { contentPadding ->
        val images by viewModel.images.collectAsState()

        if (deleteImagesDialog.value) {
            AlertDialog(
                onDismissRequest = { deleteImagesDialog.value = false },
                title = { Text(stringResource(Res.string.transaction_editor_images_delete_title)) },
                text = {
                    Text(
                        stringResource(
                            Res.string.transaction_editor_images_delete_message,
                            selectedImages.size
                        )
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        deleteImagesDialog.value = false
                        viewModel.deleteImages(selectedImages.toList())
                        selectedImages.clear()
                    }) {
                        Text(stringResource(Res.string.budget_delete))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { deleteImagesDialog.value = false }) {
                        Text(stringResource(Res.string.dialog_no))
                    }
                }
            )
        }

        val isPortraitOrientation = currentPlatform.isPortrait()
        val haptics = LocalHapticFeedback.current
        val fileManager = koinInject<FileManager>()
        val appServices = koinInject<AppServices>()
        LazyVerticalGrid(
            modifier = Modifier.padding(contentPadding),
            columns = GridCells.Fixed(count = if (isPortraitOrientation) 2 else 4)
        ) {
            items(
                items = images,
                key = { if (it.id.isNotEmpty()) it.id else Uuid.new() }
            ) { image ->
                ImageItem(
                    image,
                    isSelected = selectedImages.contains(image),
                    onClick = {
                        if (selectedImages.isNotEmpty()) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (selectedImages.contains(image))
                                selectedImages.remove(image)
                            else
                                selectedImages.add(image)
                        } else {
                            viewImage(image, fileManager, appServices)
                        }
                    },
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        selectedImages.add(image)
                    }
                )
            }
        }
    }
}

private fun viewImage(
    transactionImage: TransactionImageData,
    fileManager: FileManager,
    appServices: AppServices
) {
    if (transactionImage is TransactionImageData.Remove)
        return

    val filename = transactionImage.id.asString() + ".jpg"
    val imagesFolder = fileManager.getImagesFolder()
    if (!SystemFileSystem.exists(imagesFolder)) {
        SystemFileSystem.createDirectories(imagesFolder)
    } else {
        val files = fileManager.listFiles(imagesFolder.toString())
        for (file in files) {
            SystemFileSystem.delete(Path(imagesFolder, file))
        }
    }
    val filePath = Path(imagesFolder, filename)
    try {
        val bytes = if (transactionImage is TransactionImageData.Image)
            transactionImage.data
        else
            (transactionImage as TransactionImageData.Add).data
        SystemFileSystem.sink(filePath).use {
            it.buffered().write(bytes)
        }
    } catch (e: Exception) {
        val properties = mutableMapOf(
            "Source" to "TransactionImagesFragment.viewImage",
            "filename" to filename,
            "imagesFolder" to imagesFolder.toString()
        )
//        val bytes = if (transactionImage is TransactionImageData.Image)
//            transactionImage.data
//        else
//            (transactionImage as TransactionImageData.Add).data
        CrashesHelper.logError(
            e,
            properties,
//            ErrorAttachmentLog.attachmentWithBinary(
//                bytes,
//                "image.img",
//                "image/png"
//            )
        )
        return
    }
    appServices.openImage(filePath.toString())
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ImageItem(
    image: TransactionImageData,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val bitmap = when (image) {
        is TransactionImageData.Image -> image.data.toImageBitmap()// decodeSampledBitmapFromResource(image.data, 100, 100)
        is TransactionImageData.Add -> image.data.toImageBitmap()// decodeSampledBitmapFromResource(image.data, 100, 100)
        else -> return
    }

    Box(
        modifier = Modifier
            .padding(5.dp)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Column {
            Image(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 160.dp)
                    .scale(if (isSelected) 0.75f else 1f),
                bitmap = bitmap,
                contentScale = ContentScale.Crop,
                contentDescription = null
            )
            Text(
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                text = "Width=${bitmap.width} Height=${bitmap.height}"
            )
        }
        if (isSelected)
            Icon(
                modifier = Modifier.align(Alignment.TopStart),
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
    }
}

//private fun Int.exifToDegrees(): Int =
//    when (this) {
//        ExifInterface.ORIENTATION_ROTATE_90 -> {
//            90
//        }
//
//        ExifInterface.ORIENTATION_ROTATE_180 -> {
//            180
//        }
//
//        ExifInterface.ORIENTATION_ROTATE_270 -> {
//            270
//        }
//
//        else -> 0
//    }

//private fun bitmapToJPEGByteArray(bitmap: Bitmap): ByteArray? {
//    return try {
//        val stream = ByteArrayOutputStream()
//        bitmap.compress(Bitmap.CompressFormat.JPEG, 100, stream)
//        val bytes = stream.toByteArray()
//        stream.close()
//        bytes
//    } catch (e: IOException) {
//        CrashesHelper.logError(e, "TransactionImagesFragment.bitmapToJPEGByteArray")
//        null
//    }
//}
//
//private fun doResize(bitmap: Bitmap, desiredSize: Int, rotation: Int): ByteArray {
//    var bytes: ByteArray?
//    var scale = 0.9f
//    do {
//        //Reducing by 10% until we'd fix image size limit
//        val reducedBitmap = reduceSize(bitmap, scale, rotation)
//        bytes = bitmapToJPEGByteArray(reducedBitmap)
//        reducedBitmap.recycle()
//        scale *= 0.9f
//    } while (bytes!!.size > desiredSize)
//    bitmap.recycle()
//    return bytes
//}
//
//private fun reduceSize(bitmap: Bitmap, scale: Float, rotation: Int): Bitmap {
//    val width = bitmap.width
//    val height = bitmap.height
//    // CREATE A MATRIX FOR THE MANIPULATION
//    val matrix = Matrix()
//    // RESIZE THE BIT MAP
//    matrix.postScale(scale, scale)
//    if (rotation != 0) matrix.postRotate(rotation.toFloat())
//
//    // "RECREATE" THE NEW BITMAP
//    return Bitmap.createBitmap(bitmap, 0, 0, width, height, matrix, false)
//}

const val IMAGE_MAX_SIZE = 1024 * 1024 //1Mb
const val IMAGE_RECOMMENDED_SIZE = 200 * 1024 //200Kb
