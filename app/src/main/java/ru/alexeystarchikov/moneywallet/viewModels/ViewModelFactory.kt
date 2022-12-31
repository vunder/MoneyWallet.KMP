package ru.alexeystarchikov.moneywallet.viewModels

import javax.inject.Inject
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import java.lang.Exception
import java.lang.RuntimeException
import javax.inject.Provider
import javax.inject.Singleton

@Singleton
class ViewModelFactory @Inject constructor(
        private val creators: Map<Class<out ViewModel>, @JvmSuppressWildcards Provider<ViewModel>>
) : ViewModelProvider.Factory {
    private var transactionEditViewModel: TransactionEditViewModel? = null

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        var creator: Provider<out ViewModel>? = creators[modelClass]
        if (creator == null) {
            for ((key, value) in creators) {
                if (modelClass.isAssignableFrom(key)) {
                    creator = value
                    break
                }
            }
        }
        requireNotNull(creator) { "unknown model class $modelClass" }
        return try {
//            if (TransactionEditViewModel::class.java.isAssignableFrom(modelClass)) {
//                if (transactionEditViewModel == null) {
//                    transactionEditViewModel = creator.get() as TransactionEditViewModel
//                }
//                return transactionEditViewModel as T
//            }
            creator.get() as T
        } catch (e: Exception) {
            throw RuntimeException(e)
        }
    }

    fun clear() {
        transactionEditViewModel = null
    }
}
