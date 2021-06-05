package ru.alexeystarchikov.moneywallet.dotmim.sync.setup

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer
import ru.alexeystarchikov.moneywallet.dotmim.sync.ArrayListLikeSerializer

@Serializable(with = SetupColumnsSerializer::class)
class SetupColumns : ArrayList<String>()

object SetupColumnsSerializer : ArrayListLikeSerializer<SetupColumns, String>(String.serializer())
