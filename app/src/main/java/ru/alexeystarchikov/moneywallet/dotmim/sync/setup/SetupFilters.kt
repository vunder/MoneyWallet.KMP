package ru.alexeystarchikov.moneywallet.dotmim.sync.setup

import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.dotmim.sync.ArrayListLikeSerializer

@Serializable(with = SetupFiltersSerializer::class)
class SetupFilters : ArrayList<SetupFilter>()

object SetupFiltersSerializer : ArrayListLikeSerializer<SetupFilters, SetupFilter>(SetupFilter.serializer())
