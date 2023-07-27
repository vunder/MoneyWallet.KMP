package ru.alexeystarchikov.moneywallet.preferences

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.paging.PagingDataAdapter
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.models.Category
import ru.alexeystarchikov.moneywallet.models.worklog.Work

@AndroidEntryPoint
class SynchronizationLogFragment : Fragment(R.layout.fragment_sync_log) {
    private val viewModel: SynchronizationLogViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val workAdapter = Adapter()
        view.findViewById<RecyclerView>(R.id.sync_log).apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = workAdapter
        }
        lifecycleScope.launch {
            viewModel.log.collect {
                workAdapter.submitData(it)
            }
        }
    }

    private class WorkHolder : RecyclerView.ViewHolder(null!!) {}

    private class Adapter : PagingDataAdapter<Work, WorkHolder>(callback) {
        companion object {
            val callback = object : DiffUtil.ItemCallback<Work>() {
                override fun areItemsTheSame(oldItem: Work, newItem: Work) =
                    oldItem.id == newItem.id

                override fun areContentsTheSame(oldItem: Work, newItem: Work) =
                    oldItem == newItem
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WorkHolder {
            TODO("Not yet implemented")
        }

        override fun onBindViewHolder(holder: WorkHolder, position: Int) {
            TODO("Not yet implemented")
        }
    }
}
