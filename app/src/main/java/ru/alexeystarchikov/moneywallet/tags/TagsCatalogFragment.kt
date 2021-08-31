package ru.alexeystarchikov.moneywallet.tags

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.brandongogetap.stickyheaders.StickyLayoutManager
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.viewModels.TagsViewModel
import ru.alexeystarchikov.moneywallet.databinding.FragmentCatalogsTagsBinding
import javax.inject.Inject

class TagsCatalogFragment private constructor() : Fragment() {
    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    private lateinit var viewModel: TagsViewModel
    private var adapter: GroupedTagsAdapter? = null
    private var _binding: FragmentCatalogsTagsBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (activity?.application as App).appComponent.inject(this)
        viewModel =
            ViewModelProvider(requireActivity(), viewModelFactory).get(TagsViewModel::class.java)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCatalogsTagsBinding.inflate(inflater, container, false)
        adapter = GroupedTagsAdapter { tag ->
            lifecycleScope.launch {
                TagDialogFragment.edit(parentFragmentManager, tag.id).collect()
            }
        }
        binding.recyclerView.layoutManager =
            StickyLayoutManager(context, adapter).apply { elevateHeaders(true) }
        binding.recyclerView.adapter = adapter
        binding.addTag.setOnClickListener {
            lifecycleScope.launch {
                TagDialogFragment.edit(parentFragmentManager).collect()
            }
        }
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel.tags.observe(viewLifecycleOwner) {
            adapter?.setItems(it)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        fun newInstance(): TagsCatalogFragment =
            TagsCatalogFragment()
    }
}
