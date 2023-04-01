package ru.alexeystarchikov.moneywallet.dashboard

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.databinding.ListItemDashboardTitleBinding

class TitleAdapter(val tag: String, private val title: String) : RecyclerView.Adapter<TitleAdapter.TitleHolder>() {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TitleHolder {
        val inflater = LayoutInflater.from(parent.context)
        return TitleHolder(ListItemDashboardTitleBinding.inflate(inflater, parent, false))
    }

    override fun getItemCount(): Int = 1

    override fun onBindViewHolder(holder: TitleHolder, position: Int) =
        holder.bind(title)

    class TitleHolder(private val mBinding: ListItemDashboardTitleBinding) :
        RecyclerView.ViewHolder(mBinding.root) {
        fun bind(title: String) {
            mBinding.title.text = title
        }
    }
}
