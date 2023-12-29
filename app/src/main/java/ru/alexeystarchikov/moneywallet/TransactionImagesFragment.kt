package ru.alexeystarchikov.moneywallet

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import android.view.*
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.appcompat.app.AlertDialog
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.FileProvider
import androidx.core.view.MenuProvider
import androidx.exifinterface.media.ExifInterface
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.microsoft.appcenter.crashes.ingestion.models.ErrorAttachmentLog
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.channelFlow
import ru.alexeystarchikov.moneywallet.helpers.CrashesHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.decodeSampledBitmapFromResource
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.models.TransactionImage
import ru.alexeystarchikov.moneywallet.viewModels.TransactionEditViewModel
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.*

@AndroidEntryPoint
class TransactionImagesFragment : ComposableFragmentBase(), MenuProvider {
    private val viewModel: TransactionEditViewModel by activityViewModels()

    private var mMenu: Menu? = null
    private var permissionsObserver =
        registerForActivityResult(RequestMultiplePermissions()) { map: Map<String, Boolean> ->
            if (map.containsValue(true)) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                    cameraPickerObserver.launch(null)
                else
                    pictureObserver.launch(null)
            }
        }
    private var pictureObserver = registerForActivityResult(PictureContract()) { data: Intent? ->
        data?.let {
            processPictureIntent(it)
        }
    }
    private var picturePickerObserver = registerForActivityResult(
        PicturePickerContract()
    ) { data: Intent? -> data?.let { processPictureIntent(it) } }
    private var cameraPickerObserver = registerForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { data: Bitmap? -> data?.let { addBitmap(it, 0) } }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        activity?.setTitle(R.string.transaction_editor_images)

        requireActivity().onBackPressedDispatcher.addCallback(this, onBackPressedCallback)
    }

    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            if (selectedImagesState.isNotEmpty()) {
                selectedImagesState.clear()
                updateSelectionMode()
            } else {
                this.remove()
                activity?.onBackPressedDispatcher?.onBackPressed()
            }
        }
    }

    private val selectedImagesState = mutableStateListOf<TransactionImage>()

    @Composable
    override fun ComposableContent() {
        val images by viewModel.images().collectAsStateWithLifecycle(emptyList())
        val selectedImages = remember { selectedImagesState }

        Log.d("", "images=${images.size} selected=${selectedImages.size}")

        if (selectedImages.size > images.size)
            return

        val orientation = LocalContext.current.resources.configuration.orientation
        LazyVerticalGrid(
            columns = GridCells.Fixed(count = if (orientation == Configuration.ORIENTATION_PORTRAIT) 2 else 4)
        ) {
            items(
                items = images,
                key = { if (it.id.isNotEmpty()) it.id else UUID.randomUUID() }
            ) { image ->
                ImageItem(
                    image,
                    isSelected = selectedImages.contains(image),
                    onClick = {
                        if (selectedImages.isNotEmpty()) {
                            if (selectedImages.contains(image))
                                selectedImages.remove(image)
                            else
                                selectedImages.add(image)
                            updateSelectionMode()
                        } else {
                            viewImage(image, requireActivity())
                        }
                    },
                    onLongClick = {
                        if (selectedImages.isEmpty()) {
                            selectedImages.add(image)
                            updateSelectionMode()
                        }
                    }
                )
            }
        }
    }

    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    private fun ImageItem(
        image: TransactionImage,
        isSelected: Boolean,
        onClick: () -> Unit,
        onLongClick: () -> Unit
    ) {
        Box(
            modifier = Modifier
                .padding(5.dp)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                )
        ) {
            Column {
                val bitmap = decodeSampledBitmapFromResource(image.image!!, 100, 100)
                Image(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 160.dp)
                        .scale(if (isSelected) 0.75f else 1f),
                    bitmap = bitmap.asImageBitmap(),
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
                    tint = colorResource(id = R.color.colorPrimary)
                )
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        requireActivity().addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.RESUMED)
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
        this.mMenu = menu
        menuInflater.inflate(R.menu.menu_transaction_images, menu)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            menu.removeItem(R.id.menu_image_add_camera)
        }
    }

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
        when (menuItem.itemId) {
            R.id.menu_image_add -> {
                selectImage(false)
                return true
            }

            R.id.menu_image_add_camera -> {
                selectImage(true)
                return true
            }

            R.id.menu_image_delete -> {
                if (selectedImagesState.isNotEmpty()) {
                    AlertDialog.Builder(requireContext())
                        .setTitle(R.string.transaction_editor_images_delete_title)
                        .setMessage(
                            getString(
                                R.string.transaction_editor_images_delete_message,
                                selectedImagesState.size
                            )
                        )
                        .setNegativeButton(R.string.dialog_no, null)
                        .setPositiveButton(R.string.budget_delete) { _: DialogInterface?, _: Int ->
                            viewModel.deleteImages(selectedImagesState)
                            selectedImagesState.clear()
                            updateSelectionMode()
                        }
                        .show()
                }
                return true
            }
        }
        return false
    }

    override fun onDestroy() {
        super.onDestroy()
        permissionsObserver.unregister()
        pictureObserver.unregister()
        picturePickerObserver.unregister()
        cameraPickerObserver.unregister()
    }

    private fun requestPicturePermissions() {
        val permissions = mutableListOf(Manifest.permission.CAMERA)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU)
            permissions.add(Manifest.permission.READ_EXTERNAL_STORAGE)
        permissionsObserver.launch(permissions.toTypedArray())
    }

    private fun processPictureIntent(data: Intent) {
        val extras = data.extras
        if (extras != null && extras.containsKey("data")) {
            val selectedImage = data.extras!!["data"] as Bitmap?
            if (selectedImage != null) {
                addBitmap(selectedImage, 0)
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
                        "TransactionImagesFragment.processPictureIntent.from-stream"
                    )
                    rotation = 0
                }
                bitmap?.let { addBitmap(it, rotation) }
            }
        }
    }

    private fun updateSelectionMode() {
        val actionBar = (activity as? SingleFragmentActivity)?.supportActionBar ?: return
        val selectionMode = selectedImagesState.isNotEmpty()
        actionBar.title =
            if (selectionMode)
                selectedImagesState.size.toString()
            else
                getString(R.string.transaction_editor_images)
        actionBar.setHomeAsUpIndicator(if (selectionMode) R.drawable.ic_clear_black_24dp else R.drawable.ic_arrow_back_black_24dp)
        mMenu?.findItem(R.id.menu_image_add)?.isVisible = !selectionMode
        mMenu?.findItem(R.id.menu_image_delete)?.isVisible = selectionMode
    }

    private fun selectImage(useCamera: Boolean) {
        if (!useCamera && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            picturePickerObserver.launch(null)
            return
        }

        val hasCamera = ActivityCompat.checkSelfPermission(
            requireActivity(),
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        val hasStorage =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU && ActivityCompat.checkSelfPermission(
                requireActivity(),
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        if (!hasCamera && !hasStorage) {
            if (ActivityCompat.shouldShowRequestPermissionRationale(
                    requireActivity(),
                    Manifest.permission.CAMERA
                ) || ActivityCompat.shouldShowRequestPermissionRationale(
                    requireActivity(),
                    Manifest.permission.READ_EXTERNAL_STORAGE
                )
            ) {
                AlertDialog.Builder(requireActivity())
                    .setTitle(R.string.dialog_permissions_image_select_request_title)
                    .setMessage(R.string.dialog_permissions_image_select_request_message)
                    .setPositiveButton(R.string.dialog_permissions_request) { _: DialogInterface?, _: Int -> requestPicturePermissions() }
                    .setNegativeButton(R.string.dialog_permissions_deny, null)
                    .show()
            } else {
                //User selected "never ask", showing dialog again
                AlertDialog.Builder(requireActivity())
                    .setTitle(R.string.dialog_permissions_image_select_request_title)
                    .setMessage(R.string.dialog_permissions_image_select_force_request_message)
                    .setPositiveButton(R.string.dialog_permissions_open_settings) { _: DialogInterface?, _: Int ->
                        startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", requireActivity().packageName, null)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        })
                    }
                    .setNegativeButton(R.string.dialog_cancel, null)
                    .show()
                //If first time - request permissions, otherwise - open dialog to allow from settings
//                requestPicturePermissions()
            }
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                cameraPickerObserver.launch(null)
            else
                pictureObserver.launch(null)
        }
    }

    private fun addBitmap(bitmap: Bitmap, rotation: Int) {
        val bytes = bitmapToJPEGByteArray(bitmap)
        if (bytes != null) {
            if (bytes.size > IMAGE_RECOMMENDED_SIZE) {
                //Need to reduce size
                lifecycleScope.launch {
                    reduceImageSize(bitmap, bytes.size, rotation)
                        .collect { viewModel.addImage(it) }
                }
            } else {
                viewModel.addImage(bytes)
                bitmap.recycle()
            }
        }
    }

    private fun exifToDegrees(exifOrientation: Int): Int {
        return when (exifOrientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> {
                90
            }

            ExifInterface.ORIENTATION_ROTATE_180 -> {
                180
            }

            ExifInterface.ORIENTATION_ROTATE_270 -> {
                270
            }

            else -> 0
        }
    }

    private fun reduceImageSize(bitmap: Bitmap, currentSize: Int, rotation: Int) = channelFlow {
        if (context != null) {
            AlertDialog.Builder(requireContext())
                .setTitle(R.string.transaction_editor_images_need_to_resize_title)
                .setMessage(
                    getString(
                        R.string.transaction_editor_images_need_to_resize_message,
                        currentSize / 1024f / 1024f,
                        IMAGE_RECOMMENDED_SIZE / 1024f,
                        IMAGE_MAX_SIZE / 1024f / 1024f
                    )
                )
                .setNegativeButton(R.string.transaction_editor_images_need_to_resize_reject) { _: DialogInterface?, _: Int ->
                    lifecycleScope.launch {
                        this@channelFlow.close()
                    }
                }
                .setPositiveButton(
                    getString(
                        R.string.transaction_editor_images_need_to_resize_resize_max,
                        IMAGE_MAX_SIZE / 1024f / 1024f
                    )
                ) { _: DialogInterface?, _: Int ->
                    viewLifecycleOwner.lifecycleScope.launch {
                        val bytes = doResize(bitmap, IMAGE_MAX_SIZE, rotation)
                        withContext(Dispatchers.Main) {
                            AlertDialog.Builder(requireContext())
                                .setTitle(
                                    getString(
                                        R.string.transaction_editor_images_need_to_resize_resized,
                                        bytes.size / 1024f / 1024f
                                    )
                                )
                                .setPositiveButton(R.string.dialog_ok) { _: DialogInterface?, _: Int ->
                                    lifecycleScope.launch {
                                        this@channelFlow.send(bytes)
                                        this@channelFlow.close()
                                    }
                                }
                                .show()
                        }
                    }
                }
                .setNeutralButton(
                    getString(
                        R.string.transaction_editor_images_need_to_resize_resize_rec,
                        IMAGE_RECOMMENDED_SIZE / 1024f
                    )
                ) { _: DialogInterface?, _: Int ->
                    viewLifecycleOwner.lifecycleScope.launch {
                        val bytes = doResize(bitmap, IMAGE_RECOMMENDED_SIZE, rotation)
                        withContext(Dispatchers.Main) {
                            AlertDialog.Builder(requireContext())
                                .setTitle(
                                    getString(
                                        R.string.transaction_editor_images_need_to_resize_resized,
                                        bytes.size / 1024f / 1024f
                                    )
                                )
                                .setPositiveButton(R.string.dialog_ok) { _: DialogInterface?, _: Int ->
                                    lifecycleScope.launch {
                                        this@channelFlow.send(bytes)
                                        this@channelFlow.close()
                                    }
                                }
                                .show()
                        }
                    }
                }
                .setCancelable(true)
                .show()
            awaitClose()
        } else {
            val bytes = doResize(bitmap, IMAGE_MAX_SIZE, rotation)
            this@channelFlow.send(bytes)
        }
    }

    private fun bitmapToJPEGByteArray(bitmap: Bitmap): ByteArray? {
        return try {
            val stream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 100, stream)
            val bytes = stream.toByteArray()
            stream.close()
            bytes
        } catch (e: IOException) {
            CrashesHelper.logError(e, "TransactionImagesFragment.bitmapToJPEGByteArray")
            null
        }
    }

    private fun doResize(bitmap: Bitmap, desiredSize: Int, rotation: Int): ByteArray {
        var bytes: ByteArray?
        var scale = 0.9f
        do {
            //Reducing by 10% until we'd fix image size limit
            val reducedBitmap = reduceSize(bitmap, scale, rotation)
            bytes = bitmapToJPEGByteArray(reducedBitmap)
            reducedBitmap.recycle()
            scale *= 0.9f
        } while (bytes!!.size > desiredSize)
        bitmap.recycle()
        return bytes
    }

    private fun reduceSize(bitmap: Bitmap, scale: Float, rotation: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        // CREATE A MATRIX FOR THE MANIPULATION
        val matrix = Matrix()
        // RESIZE THE BIT MAP
        matrix.postScale(scale, scale)
        if (rotation != 0) matrix.postRotate(rotation.toFloat())

        // "RECREATE" THE NEW BITMAP
        return Bitmap.createBitmap(bitmap, 0, 0, width, height, matrix, false)
    }

    private fun viewImage(transactionImage: TransactionImage, activity: Activity) {
        if (transactionImage.image == null) return
        val filename = transactionImage.id.asString() + ".jpg"
        val imagesFolder = File(activity.filesDir.path + "/images")
        if (!imagesFolder.exists()) {
            if (!imagesFolder.mkdir()) {
                return
            }
        } else {
            val files = imagesFolder.listFiles()
            if (files != null) {
                for (file in files) {
                    if (!file.delete()) {
                        Log.e(this.javaClass.simpleName, "Not able to delete file " + file.name)
                    }
                }
            }
        }
        try {
            val os = FileOutputStream(imagesFolder.path + "/" + filename)
            os.write(transactionImage.image, 0, transactionImage.image!!.size)
            os.close()
        } catch (e: Exception) {
            val properties = mutableMapOf(
                "Source" to "TransactionImagesFragment.viewImage",
                "filename" to filename,
                "imagesFolder" to imagesFolder.path
            )
            CrashesHelper.logError(
                e,
                properties,
                ErrorAttachmentLog.attachmentWithBinary(
                    transactionImage.image,
                    "image.img",
                    "image/png"
                )
            )
            return
        }
        val file = File(imagesFolder, filename)
        val uri =
            FileProvider.getUriForFile(activity, "${BuildConfig.APPLICATION_ID}.provider", file)
        val shareIntent = Intent()
            .setAction(Intent.ACTION_VIEW)
            .setDataAndType(uri, "image/*")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        val resInfoList = requireActivity().packageManager
            .queryIntentActivities(shareIntent, PackageManager.MATCH_DEFAULT_ONLY)
        for (resolveInfo in resInfoList) {
            val packageName = resolveInfo.activityInfo.packageName
            requireActivity().grantUriPermission(
                packageName,
                uri,
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        activity.startActivity(shareIntent)
    }

    // Using standard picker
    internal class PictureContract : ActivityResultContract<Void?, Intent?>() {
        override fun createIntent(context: Context, input: Void?): Intent {
            val hasCamera = ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
            val hasStorage = ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
            val intentList: MutableList<Intent> = ArrayList()
            val pickIntent = Intent(
                Intent.ACTION_PICK,
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            )
            val takePhotoIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
            return if (hasStorage && hasCamera) {
                addIntentsToList(context, intentList, pickIntent)
                addIntentsToList(context, intentList, takePhotoIntent)
                val chooserIntent = Intent.createChooser(
                    takePhotoIntent,
                    context.getString(R.string.account_edit_pick_image)
                )
                chooserIntent.putExtra(Intent.EXTRA_INITIAL_INTENTS, intentList.toTypedArray())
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

    // Using Android 13 Photo Picker
    internal class PicturePickerContract : ActivityResultContract<Void?, Intent?>() {
        override fun createIntent(context: Context, input: Void?): Intent =
            Intent(MediaStore.ACTION_PICK_IMAGES).apply {
                type = "image/*"
            }

        override fun parseResult(resultCode: Int, intent: Intent?): Intent? {
            return if (resultCode == Activity.RESULT_OK) intent else null
        }
    }

    companion object {
        private const val IMAGE_MAX_SIZE = 1024 * 1024 //1Mb
        private const val IMAGE_RECOMMENDED_SIZE = 200 * 1024 //200Kb

        fun newInstance(): TransactionImagesFragment = TransactionImagesFragment()
    }
}
