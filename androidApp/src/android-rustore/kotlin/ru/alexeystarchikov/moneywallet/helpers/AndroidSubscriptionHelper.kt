package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.domain.AndroidSubscriptionHelper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.AuthLayerWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.ServerLicenseService
import java.io.Closeable

@Suppress("UNUSED_PARAMETER")
class AndroidSubscriptionHelper(
    private val context: Context,
    private val purchaseService: ServerLicenseService,
    private val licenseService: LicenseService,
    private val authWrapper: AuthLayerWrapper,
    private val scope: CoroutineScope,
    private val crashLogger: CrashLogger
) : AndroidSubscriptionHelper, Closeable {
    override fun isAvailable() = true

    override fun setShowProgressHandler(handler: ((String) -> Unit)?) {}

    override fun setHideProgressHandler(handler: (() -> Unit)?) {}

    override fun setErrorHandler(handler: (() -> Unit)?) {}

    override fun launchBilling(onError: (String) -> Unit) {
        onError(context.getString(R.string.ru_store_payments_not_supported))
    }

    override fun onActivityResult(requestCode: Int, data: Intent?) {}

    override fun onNewIntent(intent: Intent?) {}

    override fun close() {}
}
