package ru.alexeystarchikov.moneywallet.dotmim.sync.parameter

import kotlinx.serialization.Serializable
import ru.alexeystarchikov.moneywallet.dotmim.sync.ArrayListLikeSerializer

@Serializable(with = SyncParametersSerializer::class)
class SyncParameters : ArrayList<SyncParameter>()

object SyncParametersSerializer : ArrayListLikeSerializer<SyncParameters, SyncParameter>(SyncParameter.serializer())
