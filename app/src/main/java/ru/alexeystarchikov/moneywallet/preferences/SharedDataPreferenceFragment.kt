package ru.alexeystarchikov.moneywallet.preferences

import android.content.DialogInterface
import android.content.Intent
import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.lifecycleScope
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.SwitchPreference
import io.reactivex.rxjava3.disposables.Disposable
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collect
import ru.alexeystarchikov.moneywallet.preferences.SharedDataSubscribersPreferenceDialogFragmentCompat.Companion.newInstance
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.cloud.OneDriveService
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper
import javax.inject.Inject

class SharedDataPreferenceFragment : PreferenceFragmentCompat(), OnSharedPreferenceChangeListener {
    @Inject
    lateinit var mWrapper: OneDriveService
    private var initJob: Job? = null
    private var singOutJob: Job? = null
    private var initializedDisposable: Disposable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (activity?.application as App).appComponent.inject(this)
    }

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.preferences_shared_data, rootKey)
        val preference = findPreference<Preference>(PreferencesHelper.SHARED_DATA_SUBSCRIBERS)
        if (preference != null) preference.summary = preferenceManager.sharedPreferences.getString(
            PreferencesHelper.SHARED_DATA_SUBSCRIBERS,
            ""
        )
        if (!PreferencesHelper.isProVersion(requireContext())) {
            val syncEnabledPreference =
                findPreference<SwitchPreference>(PreferencesHelper.SHARED_DATA_ENABLED)
            if (syncEnabledPreference != null) syncEnabledPreference.isChecked = false
        }
    }

    override fun onDisplayPreferenceDialog(preference: Preference?) {
        var dialogFragment: DialogFragment? = null
        if (preference is SharedDataSubscribersPreference) {
            // Create a new instance of TimePreferenceDialogFragment with the key of the related
            // Preference
            dialogFragment = newInstance(preference.getKey())
        }
        if (dialogFragment != null) {
            // The dialog was created (it was one of our custom Preferences), show the dialog for it
            dialogFragment.setTargetFragment(this, 0)
            dialogFragment.show(
                parentFragmentManager, "android.support.v7.preference" +
                        ".PreferenceFragment.DIALOG"
            )
        } else {
            // Dialog creation could not be handled here. Try with the super method.
            super.onDisplayPreferenceDialog(preference)
        }
    }

    override fun onResume() {
        super.onResume()

        // Starting "sync enabled check" dialog
        if (activity?.intent?.extras?.getBoolean("fromSync") != true && PreferencesHelper.getSyncEnabled(
                context
            )
        ) {
            AlertDialog.Builder(requireContext())
                .setTitle(R.string.prefs_shared_data_sync_warning_title)
                .setMessage(R.string.prefs_shared_data_sync_warning_message)
                .setPositiveButton(R.string.prefs_shared_data_sync_warning_reconfigure) { _, _ ->
                    activity?.intent?.apply {
                        putExtra("navigateTo", "sync_preferences")
                    }
                    activity?.onBackPressed()
                }
                .setNegativeButton(R.string.prefs_shared_data_sync_warning_go_back) { _, _ ->
                    PreferencesHelper.setSharedDataEnabled(context, false)
                    activity?.onBackPressed()
                }
                .setNeutralButton(R.string.prefs_shared_data_sync_warning_leave, null)
                .setCancelable(false)
                .show()
        }

        preferenceScreen.sharedPreferences.registerOnSharedPreferenceChangeListener(this)
        updateAvailability()
    }

    override fun onPause() {
        super.onPause()
        preferenceScreen.sharedPreferences.unregisterOnSharedPreferenceChangeListener(this)
        initJob?.cancel()
        initJob = null
        singOutJob?.cancel()
        singOutJob = null
        initializedDisposable?.dispose()
        initializedDisposable = null
    }

    override fun onPreferenceTreeClick(preference: Preference): Boolean {
        when (preference.key) {
            "button_cloud_provider" -> {
                initJob?.cancel()
                initJob = Job()
                CoroutineScope(Dispatchers.IO + initJob!!).launch {
                    mWrapper.init().collect {
                        withContext(Dispatchers.Main) {
                            updateUI(it)
                        }
                        mWrapper.getQuota().collect { quota ->
                            if (quota.remaining <= 10_000_000) {
                                //show insufficient space message
                                AlertDialog.Builder(requireContext())
                                    .setTitle(R.string.onedrive_insufficient_space_title)
                                    .setMessage(
                                        getString(
                                            R.string.onedrive_insufficient_space_message,
                                            quota.remaining / 1024.0 / 1024.0
                                        )
                                    )
                                    .setPositiveButton(R.string.onedrive_insufficient_space_button) { _, _ ->
                                        startActivity(
                                            Intent(
                                                Intent.ACTION_VIEW,
                                                Uri.parse("https://onedrive.live.com/?v=managestorage")
                                            )
                                        )
                                    }
                                    .show()
                            }
                        }
                    }
                }
                return true
            }
            "button_cloud_provider_sign_out" -> {
                AlertDialog.Builder(requireContext())
                    .setTitle(R.string.prefs_shared_data_cloud_provider_sign_out)
                    .setMessage(R.string.prefs_shared_data_cloud_provider_sign_out_ask)
                    .setNegativeButton(R.string.dialog_no, null)
                    .setPositiveButton(R.string.prefs_shared_data_cloud_provider_sign_out) { _: DialogInterface?, _: Int ->
                        initJob?.cancel()
                        initJob = null
                        findPreference<Preference>(preference.key)?.isEnabled = false
                        singOutJob?.cancel()
                        singOutJob = Job()
                        CoroutineScope(Dispatchers.IO + singOutJob!!).launch {
                            mWrapper.signOut().collect {
//                                        preferenceManager.sharedPreferences.edit()
//                                                .putBoolean(PreferencesHelper.SHARED_DATA_ENABLED, false)
//                                                .apply()
                                withContext(Dispatchers.Main) {
                                    updateUI(false)
                                }
                            }
                        }
                    }
                    .setCancelable(true)
                    .show()
                return true
            }
            else -> return super.onPreferenceTreeClick(preference)
        }
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences, key: String) {
        val deviceName =
            sharedPreferences.getString(PreferencesHelper.SHARED_DATA_DEVICE_NAME, "")
        if (deviceName.isNullOrBlank())
            return
        when (key) {
            PreferencesHelper.SHARED_DATA_ENABLED -> {
                findPreference<Preference>(key)?.isEnabled = false
                if (sharedPreferences.getBoolean(key, false)) {
                    activity?.let {
                        Toast.makeText(
                            it,
                            "Registering device \"$deviceName\"...",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    mWrapper
                        .register(deviceName) { success: Boolean ->
                            val keyPreference = findPreference<Preference>(key)
                            keyPreference?.isEnabled = true
                            activity?.let {
                                Toast.makeText(
                                    it,
                                    if (success) "Registered with device name \"$deviceName\"!" else "Error while registering device \"$deviceName\"",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            if (!success) {
                                (keyPreference as? SwitchPreference)?.isChecked = false
                                sharedPreferences.edit()
                                    .putBoolean(PreferencesHelper.SHARED_DATA_ENABLED, false)
                                    .apply()
                            } else {
                                lifecycleScope.launch {
                                    mWrapper.getQuota().collect { quota ->
                                        if (quota.remaining <= 10_000_000) {
                                            //show insufficient space message
                                            AlertDialog.Builder(requireContext())
                                                .setTitle(R.string.onedrive_insufficient_space_title)
                                                .setMessage(
                                                    getString(
                                                        R.string.onedrive_insufficient_space_message,
                                                        quota.remaining / 1024.0 / 1024.0
                                                    )
                                                )
                                                .setPositiveButton(R.string.onedrive_insufficient_space_button) { _, _ ->
                                                    startActivity(
                                                        Intent(
                                                            Intent.ACTION_VIEW,
                                                            Uri.parse("https://onedrive.live.com/?v=managestorage")
                                                        )
                                                    )
                                                }
                                                .show()
                                        }
                                    }
                                }
                            }
                        }
                } else {
                    activity?.let {
                        Toast.makeText(
                            it,
                            "Unregistering device $deviceName...",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    mWrapper
                        .unregister(deviceName) { success: Boolean ->
                            findPreference<Preference>(key)?.isEnabled = true
                            activity?.let {
                                Toast.makeText(
                                    it,
                                    if (success) "Unregistered with device name \"$deviceName\"!" else "Error while unregistering device \"$deviceName\"",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                }
            }
            PreferencesHelper.SHARED_DATA_DEVICE_NAME -> {
                if (sharedPreferences.getBoolean(
                        PreferencesHelper.SHARED_DATA_ENABLED,
                        false
                    )
                ) {
                    findPreference<Preference>(PreferencesHelper.SHARED_DATA_ENABLED)?.isEnabled =
                        false
                    mWrapper
                        .register(deviceName) { success: Boolean ->
                            findPreference<Preference>(PreferencesHelper.SHARED_DATA_ENABLED)?.isEnabled =
                                true
                            activity?.let {
                                Toast.makeText(
                                    it,
                                    if (success) "Registered with device name \"$deviceName\"!" else "Error while registering device \"$deviceName\"",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            if (!success) {
                                sharedPreferences.edit()
                                    .putBoolean(PreferencesHelper.SHARED_DATA_ENABLED, false)
                                    .apply()
                                findPreference<SwitchPreference>(key)?.isChecked = false
                            }
                        }
                }
            }
            PreferencesHelper.SHARED_DATA_SUBSCRIBERS -> findPreference<Preference>(key)?.summary =
                sharedPreferences.getString(key, "")
        }
        updateAvailability()
    }

    private fun updateAvailability() {
        initializedDisposable?.dispose()
        initializedDisposable = mWrapper.isInitialized
            .doOnSuccess { updateUI(it) }
            .subscribe()
    }

    private fun updateUI(initialized: Boolean) {
        val sharedPreferences = preferenceScreen.sharedPreferences
        val syncEnabledPreference =
            findPreference<SwitchPreference>(PreferencesHelper.SHARED_DATA_ENABLED)
        findPreference<Preference>("button_cloud_provider_sign_out")?.apply {
            isEnabled = true
            isVisible = initialized
        }
        val buttonCloudProvider = findPreference<Preference>("button_cloud_provider")
        if (buttonCloudProvider == null || syncEnabledPreference == null) return
        buttonCloudProvider.isEnabled = !initialized
        val syncCategoryPreference = findPreference<Preference>("sync_category")
        if (syncCategoryPreference != null) syncCategoryPreference.isEnabled = initialized
        syncEnabledPreference.isEnabled = initialized &&
                !sharedPreferences.getString(PreferencesHelper.SHARED_DATA_DEVICE_NAME, "")
                    .isNullOrBlank() &&
                !sharedPreferences.getString(PreferencesHelper.SHARED_DATA_SUBSCRIBERS, "")
                    .isNullOrBlank()
        if (!initialized) {
            buttonCloudProvider.setTitle(R.string.prefs_shared_data_cloud_provider)
            if (sharedPreferences.getBoolean(PreferencesHelper.SHARED_DATA_ENABLED, false)) {
                sharedPreferences.edit()
                    .putBoolean(PreferencesHelper.SHARED_DATA_ENABLED, false)
                    .apply()
            }
            buttonCloudProvider.setSummary(R.string.prefs_shared_data_messages_not_signed_in)
        } else {
            buttonCloudProvider.title =
                getString(R.string.prefs_shared_data_cloud_provider) + " (OneDrive)"
            if (sharedPreferences.getString(PreferencesHelper.SHARED_DATA_SUBSCRIBERS, "")
                    .isNullOrBlank()
            ) {
                buttonCloudProvider.setSummary(R.string.prefs_shared_data_messages_no_subscribers)
            } else if (!syncEnabledPreference.isChecked) {
                buttonCloudProvider.setSummary(R.string.prefs_shared_data_messages_sync_disabled)
            } else {
                buttonCloudProvider.summary = ""
            }
        }
    }
}
