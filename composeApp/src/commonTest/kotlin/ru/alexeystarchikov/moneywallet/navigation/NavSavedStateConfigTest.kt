package ru.alexeystarchikov.moneywallet.navigation

import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.decodeFromSavedState
import androidx.savedstate.serialization.encodeToSavedState
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.PolymorphicSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.modules.SerializersModuleCollector
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountDetailsRoutes
import ru.alexeystarchikov.moneywallet.accounts.domain.AccountRoutes
import ru.alexeystarchikov.moneywallet.main_screen.budgets.domain.BudgetRoutes
import ru.alexeystarchikov.moneywallet.main_screen.domain.AuthRoutes
import ru.alexeystarchikov.moneywallet.main_screen.domain.MainRoutes
import ru.alexeystarchikov.moneywallet.main_screen.domain.RootRoutes
import ru.alexeystarchikov.moneywallet.models.ReviewType
import ru.alexeystarchikov.moneywallet.preferences.domain.PrefsRoutes
import ru.alexeystarchikov.moneywallet.reports.domain.ReportRoutes
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.TransactionEditRoutes
import ru.alexeystarchikov.moneywallet.transactions.domain.TransactionsRoutes
import kotlin.reflect.KClass
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalSerializationApi::class)
class NavSavedStateConfigTest {
    private val publicRoots: List<KSerializer<*>> = listOf(
        AccountRoutes.serializer(),
        AccountDetailsRoutes.serializer(),
        AuthRoutes.serializer(),
        BudgetRoutes.serializer(),
        MainRoutes.serializer(),
        RootRoutes.serializer(),
        PrefsRoutes.serializer(),
        TransactionEditRoutes.serializer(),
        TransactionsRoutes.serializer(),
        ReportRoutes.serializer(),
    )

    // Route types that are internal to their modules, by serial name
    private val internalRoutes = listOf(
        "ru.alexeystarchikov.moneywallet.currencies.domain.CurrencyRoutes.Root",
        "ru.alexeystarchikov.moneywallet.currencies.domain.CurrencyRoutes.List",
        "ru.alexeystarchikov.moneywallet.currencies.domain.CurrencyRoutes.Details",
        "ru.alexeystarchikov.moneywallet.loanCalculator.Routes.LoanCalculator",
        "ru.alexeystarchikov.moneywallet.projection.Routes.Projection",
        "ru.alexeystarchikov.moneywallet.projection.Routes.AccountProjection",
    )

    // A sealed descriptor's second element ("value") lists every subclass by serial name
    private fun subclassNames(sealed: SerialDescriptor): List<String> {
        val subclasses = sealed.getElementDescriptor(1)
        return (0 until subclasses.elementsCount).map { subclasses.getElementName(it) }
    }

    private fun registeredNavKeys(): Set<String> {
        val names = mutableSetOf<String>()
        navSavedStateConfig.serializersModule.dumpTo(object : SerializersModuleCollector {
            override fun <T : Any> contextual(
                kClass: KClass<T>,
                provider: (typeArgumentsSerializers: List<KSerializer<*>>) -> KSerializer<*>
            ) = Unit

            override fun <Base : Any, Sub : Base> polymorphic(
                baseClass: KClass<Base>,
                actualClass: KClass<Sub>,
                actualSerializer: KSerializer<Sub>
            ) {
                if (baseClass == NavKey::class) names += actualSerializer.descriptor.serialName
            }

            override fun <Base : Any> polymorphicDefaultSerializer(
                baseClass: KClass<Base>,
                defaultSerializerProvider: (value: Base) -> kotlinx.serialization.SerializationStrategy<Base>?
            ) = Unit

            override fun <Base : Any> polymorphicDefaultDeserializer(
                baseClass: KClass<Base>,
                defaultDeserializerProvider: (className: String?) -> kotlinx.serialization.DeserializationStrategy<Base>?
            ) = Unit
        })
        return names
    }

    @Test
    fun `every route is registered as a NavKey`() {
        val registered = registeredNavKeys()
        val expected = publicRoots.flatMap { subclassNames(it.descriptor) } + internalRoutes

        val missing = expected.filterNot { it in registered }
        assertTrue(missing.isEmpty(), "Not registered: $missing")
    }

    @Test
    fun `back stack round-trips through the saved state configuration`() {
        val backStack: List<NavKey> = listOf(
            RootRoutes.Main,
            MainRoutes.Main(tab = "schedule"),
            AccountRoutes.Edit("account-id"),
            AccountDetailsRoutes.InterestSetup("account-id", day = 5, hour = 9, minute = 30),
            BudgetRoutes.List,
            TransactionsRoutes.List(ReviewType.Total),
            TransactionEditRoutes.Editor(transaction = "transaction-id", date = "2026-01-01T00:00"),
            TransactionEditRoutes.TransactionLocation(latitude = 1.5, longitude = 2.5),
            PrefsRoutes.Database(scrollTo = "backup", notificationId = "7"),
            PrefsRoutes.PlatformSection("shortcuts"),
            ReportRoutes.ReportScreen("Receivers", "config"),
            AuthRoutes.EnterPin,
        )
        val serializer = ListSerializer(PolymorphicSerializer(NavKey::class))

        val saved = encodeToSavedState(serializer, backStack, navSavedStateConfig)
        val restored = decodeFromSavedState(serializer, saved, navSavedStateConfig)

        assertEquals(backStack, restored)
    }
}
