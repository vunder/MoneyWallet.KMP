package ru.alexeystarchikov.moneywallet.helpers

import androidx.compose.ui.graphics.ImageBitmap

expect fun decodeSampledBitmapFromResource(
    bytes: ByteArray,
    reqWidth: Int,
    reqHeight: Int
): ImageBitmap