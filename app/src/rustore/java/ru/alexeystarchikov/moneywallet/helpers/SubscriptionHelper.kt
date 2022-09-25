package ru.alexeystarchikov.moneywallet.helpers

import android.app.Activity
import android.content.Intent
import android.view.View
import kotlinx.coroutines.CoroutineScope
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.LicenseService
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.MSALWrapper
import ru.alexeystarchikov.moneywallet.synchronization.domain.service.PurchaseService
import java.io.Closeable

class SubscriptionHelper(
    private val purchaseService: PurchaseService,
    private val licenseService: LicenseService,
    private val msalWrapper: MSALWrapper,
    private val scope: CoroutineScope
) : Closeable {
    //    private var rustoreBillingClient: BillingClient? = null
    private var showProgressHandler: ((String) -> Unit)? = null
    private var hideProgressHandler: (() -> Unit)? = null
    private var errorHandler: (() -> Unit)? = null

    fun setShowProgressHandler(handler: ((String) -> Unit)?) {
        this.showProgressHandler = handler
    }

    fun setHideProgressHandler(handler: (() -> Unit)?) {
        this.hideProgressHandler = handler
    }

    fun setErrorHandler(handler: (() -> Unit)?) {
        this.errorHandler = handler
    }

    fun launchBilling(activity: Activity, view: View) {
//        TODO("not implemented")
    }

    fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
    }

    override fun close() {
    }
}
