package ru.alexeystarchikov.moneywallet.dagger.modules

import androidx.fragment.app.Fragment
import androidx.lifecycle.AbstractSavedStateViewModelFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.FragmentComponent
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.services.TimeService
import ru.alexeystarchikov.moneywallet.viewModels.AccountDetailsViewModelFactory
import javax.inject.Qualifier

@Module
@InstallIn(FragmentComponent::class)
object DetailsDI {
    @DetailsFragmentQualifier
    @Provides
    fun provideFactory(
        database: MoneyWalletDatabase,
        timeService: TimeService,
        fragment: Fragment
    ): AbstractSavedStateViewModelFactory {
        return AccountDetailsViewModelFactory(database, timeService, fragment, fragment.arguments)
    }
}

@Qualifier
annotation class DetailsFragmentQualifier
