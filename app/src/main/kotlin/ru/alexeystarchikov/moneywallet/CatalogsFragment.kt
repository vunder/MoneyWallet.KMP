package ru.alexeystarchikov.moneywallet

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import ru.alexeystarchikov.moneywallet.Dagger.App
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.databinding.FragmentCatalogsBinding
import ru.alexeystarchikov.moneywallet.tags.TagsCatalogFragment
import javax.inject.Inject

class CatalogsFragment : Fragment() {
    @Inject
    lateinit var database: MoneyWalletDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (requireActivity().application as App).appComponent.inject(this)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?,
                              savedInstanceState: Bundle?): View? {
        setHasOptionsMenu(true)
        // Inflate the layout for this fragment
        val binding = FragmentCatalogsBinding.inflate(inflater, container, false)
        binding.viewpager.adapter = object : FragmentStateAdapter(requireActivity()) {
            override fun createFragment(position: Int): Fragment {
                when (position) {
                    0 -> return ReceiversCatalogFragment.newInstance()
                    1 -> return CategoriesCatalogFragment.newInstance()
                    2 -> return ProjectsCatalogFragment.newInstance()
                    3 -> return TagsCatalogFragment.newInstance()
                }
                return ReceiversCatalogFragment.newInstance()
            }

            override fun getItemCount(): Int {
                return 4
            }
        }
        TabLayoutMediator(binding.tabs, binding.viewpager) { tab: TabLayout.Tab, position: Int ->
            when (position) {
                0 -> tab.setText(R.string.catalogs_receivers)
                1 -> tab.setText(R.string.catalogs_categories)
                2 -> tab.setText(R.string.catalogs_projects)
                3 -> tab.setText(R.string.transaction_editor_field_tags)
            }
        }.attach()
        return binding.root
    }

    companion object {
        fun newInstance(): CatalogsFragment {
            val fragment = CatalogsFragment()
            val args = Bundle()
            //        args.putInt(ARG_ACCOUNT_ID, accountId);
            fragment.arguments = args
            return fragment
        }
    }
}