package ru.alexeystarchikov.moneywallet.helpers

import androidx.fragment.app.Fragment
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.dagger.components.AppComponent

fun Fragment.getAppComponent(): AppComponent = (requireActivity().application as App).appComponent
