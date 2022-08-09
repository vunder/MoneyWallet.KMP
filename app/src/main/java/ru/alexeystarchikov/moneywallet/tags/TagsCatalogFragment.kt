package ru.alexeystarchikov.moneywallet.tags

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.SearchView
import androidx.core.view.MenuProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.RecyclerView
import com.brandongogetap.stickyheaders.StickyLayoutManager
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.viewModels.TagsViewModel
import ru.alexeystarchikov.moneywallet.databinding.FragmentCatalogsTagsBinding
import ru.alexeystarchikov.moneywallet.databinding.TagItemMenuBinding
import ru.alexeystarchikov.moneywallet.helpers.changeSearchViewTextColor
import ru.alexeystarchikov.moneywallet.helpers.collectLatestChange
import ru.alexeystarchikov.moneywallet.models.Tag
import javax.inject.Inject

class TagsCatalogFragment  : FragmentBase(), MenuProvider {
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
            ViewModelProvider(requireActivity(), viewModelFactory)[TagsViewModel::class.java]
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCatalogsTagsBinding.inflate(inflater, container, false)
        adapter = GroupedTagsAdapter { tag ->
            requireActivity().supportFragmentManager.let {
                TagMenuBottomSheetFragment.newInstance(tag).apply {
                    onEdit = ::edit
                    onDelete = ::delete
                    show(it, "TagsCatalog")
                }
            }
        }
        binding.recyclerView.layoutManager =
            StickyLayoutManager(context, adapter).apply { elevateHeaders(true) }
        binding.recyclerView.adapter = adapter
        binding.recyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE) binding.addTag.show()
                super.onScrollStateChanged(recyclerView, newState)
            }

            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                if (dy > 0 || dy < 0 && binding.addTag.isShown) binding.addTag.hide()
            }
        })

        binding.addTag.setOnClickListener {
            lifecycleScope.launch {
                TagDialogFragment.edit(parentFragmentManager).collect()
            }
        }
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        requireActivity().addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.RESUMED)
        lifecycleScope.launchWhenStarted {
            viewModel.tags.collect { adapter?.setItems(it) }
        }
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
        menuInflater.inflate(R.menu.menu_catalogs_receivers, menu)
        val searchView = menu.findItem(R.id.account_details_menu_search).actionView as SearchView
        requireContext().changeSearchViewTextColor(searchView)

        lifecycleScope.launchWhenStarted {
            searchView.collectLatestChange { viewModel.setQuery(it) }
        }
    }

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
        return false
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun edit(tag: Tag) {
        lifecycleScope.launch {
            TagDialogFragment.edit(parentFragmentManager, tag.id).collect()
        }
    }

    private fun delete(tag: Tag) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.tag_delete_title)
            .setMessage(getString(R.string.tag_delete_message, tag.name.trim()))
            .setNegativeButton(R.string.dialog_no, null)
            .setPositiveButton(R.string.tag_delete_button_yes) { _: DialogInterface?, _: Int ->
                viewModel.delete(tag)
            }
            .setCancelable(true)
            .show()
    }

    class TagMenuBottomSheetFragment(
        private val tag: Tag
    ) : BottomSheetDialogFragment() {
        var onEdit: ((Tag) -> Unit)? = null
        var onDelete: ((Tag) -> Unit)? = null

        override fun getTheme(): Int = R.style.BottomSheetDialogTheme

        override fun onCreateDialog(savedInstanceState: Bundle?): Dialog =
            BottomSheetDialog(requireContext(), theme)

        @SuppressLint("SetTextI18n")
        override fun onCreateView(
            inflater: LayoutInflater,
            container: ViewGroup?,
            savedInstanceState: Bundle?
        ): View {
            val binding = TagItemMenuBinding.inflate(inflater, container, false)

            binding.name.text = tag.name
            binding.edit.setOnClickListener { invoke(onEdit) }
            binding.delete.setOnClickListener { invoke(onDelete) }

            return binding.root
        }

        private fun invoke(function: ((Tag) -> Unit)?) {
            lifecycleScope.launch {
                delay(200)
                function?.invoke(tag)
                dismissAllowingStateLoss()
            }
        }

        companion object {
            fun newInstance(tag: Tag) = TagMenuBottomSheetFragment(tag)
        }
    }

    companion object {
        fun newInstance(): TagsCatalogFragment =
            TagsCatalogFragment()
    }
}
