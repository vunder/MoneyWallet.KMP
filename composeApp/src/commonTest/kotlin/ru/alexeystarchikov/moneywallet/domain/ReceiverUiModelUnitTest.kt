package ru.alexeystarchikov.moneywallet.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class ReceiverUiModelUnitTest {
    private val mall = ReceiverUiModel.SimpleReceiverUiModel(Uuid.random(), "Mall")
    private val shop = ReceiverUiModel.SimpleReceiverUiModel(Uuid.random(), "Shop", "Mall:Shop", mall.id, 1)
    private val desk = ReceiverUiModel.SimpleReceiverUiModel(Uuid.random(), "Desk", "Mall:Shop:Desk", shop.id, 2)
    private val cafe = ReceiverUiModel.SimpleReceiverUiModel(Uuid.random(), "Cafe", "Mall:Cafe", mall.id, 1)
    private val receivers = listOf(mall, cafe, shop, desk)

    @Test
    fun newReceiverCanHaveAnyParent() = assertEquals(receivers, receivers.possibleParentsOf(null))

    @Test
    fun receiverAndItsDescendantsCannotBeItsParent() =
        assertEquals(listOf(mall, cafe), receivers.possibleParentsOf(shop.id))
}
