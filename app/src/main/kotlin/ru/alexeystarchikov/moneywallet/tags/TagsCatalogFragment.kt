package ru.alexeystarchikov.moneywallet.tags

import android.os.Bundle
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import ru.alexeystarchikov.moneywallet.Dagger.App
import ru.alexeystarchikov.moneywallet.ProjectsCatalogFragment
import javax.inject.Inject

class TagsCatalogFragment: Fragment() {
    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (activity?.application as App).appComponent.inject(this)
//        viewModel = ViewModelProvider(requireActivity(), viewModelFactory).get(ProjectsViewModel::class.java)
    }

    companion object {
        fun newInstance(): TagsCatalogFragment {
            val fragment = TagsCatalogFragment()
            val args = Bundle()
            //        args.putInt(ARG_ACCOUNT_ID, accountId);
            fragment.arguments = args
            return fragment
        }
    }
}