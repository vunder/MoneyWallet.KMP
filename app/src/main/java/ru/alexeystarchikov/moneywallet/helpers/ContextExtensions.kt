package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.util.TypedValue
import androidx.core.app.ActivityCompat
import ru.alexeystarchikov.moneywallet.R

fun Context.isPermissionGranted(permission: String): Boolean =
    ActivityCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
