package ru.alexeystarchikov.moneywallet.helpers

import android.app.Activity
import android.content.Intent
import android.view.View
import com.amazon.device.iap.PurchasingListener
import com.amazon.device.iap.PurchasingService
import com.amazon.device.iap.model.ProductDataResponse
import com.amazon.device.iap.model.PurchaseResponse
import com.amazon.device.iap.model.PurchaseUpdatesResponse
import com.amazon.device.iap.model.UserDataResponse
import com.google.android.material.snackbar.Snackbar

class BillingHelper(
    private val activity: Activity
) : PurchasingListener {
    private var purchaseListener: ((purchased: Boolean) -> Unit)? = null

    var showErrorHandler: ((String) -> Unit)? = null

    fun setOnPurchaseListener(listener: ((purchased: Boolean) -> Unit)?): BillingHelper {
        purchaseListener = listener
        showErrorHandler = null
        return this
    }

    fun onNewIntent(intent: Intent?) {}

    fun checkPurchase() {
        createAmazonBilling(startPurchase = false)
    }

    fun purchaseProVersion() {
        createAmazonBilling()
    }

    fun onActivityResult(requestCode: Int, data: Intent?) {
    }

    private fun createAmazonBilling(startPurchase: Boolean = true) {
        PurchasingService.registerListener(activity, this)
        PurchasingService.getUserData()
    }

    override fun onUserDataResponse(response: UserDataResponse?) {
        when (response?.requestStatus) {
            UserDataResponse.RequestStatus.SUCCESSFUL -> PurchasingService.getPurchaseUpdates(false)
            UserDataResponse.RequestStatus.NOT_SUPPORTED -> showError("Amazon Appstore is not supported")
            UserDataResponse.RequestStatus.FAILED -> showError("Error while trying to get purchase status from Amazon Appstore")
            else -> CrashesHelper.d(
                "BillingHelper.onUserDataResponse",
                "Unknown user data response status ${response?.requestStatus}"
            )
        }
    }

    override fun onProductDataResponse(response: ProductDataResponse?) {
        TODO("Not yet implemented")
    }

    override fun onPurchaseResponse(response: PurchaseResponse?) {
        TODO("Not yet implemented")
    }

    override fun onPurchaseUpdatesResponse(response: PurchaseUpdatesResponse?) {
        TODO("Not yet implemented")
    }

    private fun showError(message: String) {
        showErrorHandler?.let {
            it(message)
        } ?: Snackbar.make(
            activity.findViewById<View>(android.R.id.content).rootView,
            message,
            Snackbar.LENGTH_LONG
        ).show()
    }
}
