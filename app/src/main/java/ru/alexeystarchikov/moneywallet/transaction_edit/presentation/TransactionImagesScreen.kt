package ru.alexeystarchikov.moneywallet.transaction_edit.presentation

import android.content.DialogInterface
import android.content.res.Configuration
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ru.alexeystarchikov.moneywallet.LocalSnackbarHostState
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.helpers.decodeSampledBitmapFromResource
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.presentation.ui.topAppBarColorsDefault
import ru.alexeystarchikov.moneywallet.transaction_edit.application.TransactionEditViewModel1
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionImageData
import ru.alexeystarchikov.moneywallet.transactions.presentation.ContextMenuText
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionImagesScreen(
    modifier: Modifier = Modifier,
    viewModel: TransactionEditViewModel1,
    onGoBack: () -> Unit
) {
    val selectedImages = remember { mutableStateListOf<TransactionImageData>() }
    val selectionMode = remember {
        derivedStateOf { selectedImages.size > 0 }
    }
    val deleteImagesDialog = remember { mutableStateOf(false) }

    val localContext = LocalContext.current
    val picturePickerObserver = rememberLauncherForActivityResult(contract = ActivityResultContracts.PickVisualMedia()) {uri->
        if (uri == null)
            return@rememberLauncherForActivityResult

        localContext.contentResolver.openInputStream(uri).use { stream ->
            stream?.readBytes()?.let { viewModel.addImage(it) }
        }
    }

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
                            stringResource(id = R.string.transaction_editor_images)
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
                                text = { ContextMenuText(stringResource(id = R.string.budget_delete)) },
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
                picturePickerObserver.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }) {
                Icon(Icons.Default.Image, stringResource(id = R.string.new_item))
            }
        }
    ) { contentPadding ->
        val images by viewModel.images.collectAsState()

        if (deleteImagesDialog.value) {
            AlertDialog(
                onDismissRequest = { deleteImagesDialog.value = false },
                title = { Text(stringResource(id = R.string.transaction_editor_images_delete_title)) },
                text = {
                    Text(
                        stringResource(
                            id = R.string.transaction_editor_images_delete_message,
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
                        Text(stringResource(id = R.string.budget_delete))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { deleteImagesDialog.value = false }) {
                        Text(stringResource(id = R.string.dialog_no))
                    }
                }
            )
        }

        val configuration = LocalConfiguration.current
        val orientation = remember(configuration) { configuration.orientation }
        LazyVerticalGrid(
            modifier = Modifier.padding(contentPadding),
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
                        } else {
//                            viewImage(image, requireActivity())
                        }
                    },
                    onLongClick = {
                        if (selectedImages.isEmpty()) {
                            selectedImages.add(image)
                        }
                    }
                )
            }
        }
    }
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
        is TransactionImageData.Image -> decodeSampledBitmapFromResource(image.data, 100, 100)
        is TransactionImageData.Add -> decodeSampledBitmapFromResource(image.data, 100, 100)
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
