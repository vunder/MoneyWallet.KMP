package ru.alexeystarchikov.moneywallet.application

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import ru.alexeystarchikov.moneywallet.AndroidApp
import ru.alexeystarchikov.moneywallet.domain.PermissionsController
import kotlin.uuid.Uuid

class AndroidPermissionsController(
    private val context: Context
) : PermissionsController {
    override fun openAppSettings() {
        val intent = Intent().apply {
            action = Settings.ACTION_APPLICATION_DETAILS_SETTINGS
            data = Uri.fromParts("package", context.packageName, null)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }

    override fun canShowNotifications(): Flow<Boolean> {
        val notificationsAllowed = ActivityCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        return flowOf(notificationsAllowed)
    }

    override fun requestNotificationsPermissions() {
        val app = context.applicationContext as? AndroidApp
        val activityResultRegistryOwner = app?.activity as? ActivityResultRegistryOwner ?: return
        val launcher = activityResultRegistryOwner.activityResultRegistry.register(
            Uuid.random().toString(),
            ActivityResultContracts.RequestPermission()
        ) {

        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
            && !NotificationManagerCompat.from(context).areNotificationsEnabled()
        )
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    override fun hasContactsPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED

    override fun shouldShowContactsRationalDialog(): Boolean = true

    override fun requestContactsPermission(
        granted: () -> Unit,
        declined: (showRational: Boolean) -> Unit
    ) {
        val app = context.applicationContext as AndroidApp
        val activityResultRegistryOwner = app.activity as ActivityResultRegistryOwner
        val launcher = activityResultRegistryOwner.activityResultRegistry.register(
            Uuid.random().toString(),
            ActivityResultContracts.RequestPermission()
        ) { success ->
            if (success)
                granted()
            else
                declined(
                    ActivityCompat.shouldShowRequestPermissionRationale(
                        app.activity!!,
                        Manifest.permission.READ_CONTACTS
                    )
                )
        }

        launcher.launch(Manifest.permission.READ_CONTACTS)
    }

    override fun hasLocationPermission(): Boolean =
        listOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ).any {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        }

    override fun isLocationPermissionAlwaysDenied(): Boolean {
        val app = context.applicationContext as AndroidApp

        val allDenied = listOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ).all {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_DENIED
        }

        val anyRational = listOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ).any {
            ActivityCompat.shouldShowRequestPermissionRationale(
                app.activity ?: return allDenied,
                it
            )
        }

        return allDenied && anyRational
    }

    override fun shouldShowLocationRationalDialog(): Boolean = true

    override fun requestLocationPermission(
        granted: () -> Unit,
        declined: (showRational: Boolean) -> Unit
    ) {
        val app = context.applicationContext as AndroidApp
        val activityResultRegistryOwner = app.activity as ActivityResultRegistryOwner
        val launcher = activityResultRegistryOwner.activityResultRegistry.register(
            Uuid.random().toString(),
            ActivityResultContracts.RequestMultiplePermissions()
        ) { permissions ->
            if (permissions.any { it.value })
                granted()
            else
                declined(
                    permissions.any {
                        ActivityCompat.shouldShowRequestPermissionRationale(
                            app.activity!!,
                            it.key
                        )
                    }
                )
        }

        launcher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    override fun hasAnalyticsPermission(): Boolean = true

    override fun requestAnalyticsPermission() {
//        TODO("Not yet implemented")
    }
}
