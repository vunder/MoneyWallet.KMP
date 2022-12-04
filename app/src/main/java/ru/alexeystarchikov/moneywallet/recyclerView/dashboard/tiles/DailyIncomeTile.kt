package ru.alexeystarchikov.moneywallet.recyclerView.dashboard.tiles

import android.view.LayoutInflater
import android.view.ViewGroup
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.recyclerView.dashboard.TileHolder

class DailyIncomeTile(parent: ViewGroup) : TileHolder(
    LayoutInflater.from(parent.context).inflate(R.layout.tile_daily_income, parent, false)
) {
}
