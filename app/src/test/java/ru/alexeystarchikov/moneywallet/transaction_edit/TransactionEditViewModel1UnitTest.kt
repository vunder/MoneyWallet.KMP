package ru.alexeystarchikov.moneywallet.transaction_edit

import android.location.Location
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import ru.alexeystarchikov.moneywallet.data.source.location.LocationObserver
import ru.alexeystarchikov.moneywallet.domain.SystemContactsProvider
import ru.alexeystarchikov.moneywallet.transaction_edit.application.TransactionEditViewModel1
import ru.alexeystarchikov.moneywallet.transaction_edit.domain.LocationData
import java.util.UUID

class TransactionEditViewModel1UnitTest : TransactionEditViewModelBaseUnitTest() {
    private lateinit var locationObserverMock: LocationObserver
    private lateinit var locationsFlow: MutableSharedFlow<Location>

    private val sut: TransactionEditViewModel1 get() = _sut as TransactionEditViewModel1

    @BeforeEach
    override fun setup() {
        super.setup()

        locationsFlow = MutableSharedFlow(1)
        locationObserverMock = mockk<LocationObserver> {
            every { locations } returns locationsFlow
        }

        _sut = TransactionEditViewModel1(
            savedStateHandle,
            databaseMock,
            transactionPreferenceAccessorMock,
            appPreferenceAccessorMock,
            locationObserverMock,
            categoryUiModelFactoryMock,
            splitDataModelFactoryMock,
            mockk<SystemContactsProvider>()
        )
    }

    @Nested
    inner class CanChangeUseLocationUnitTest {
        @Test
        fun `canChangeUseLocation should be false when creating transaction and cannot track location data`() =
            runTest {
                sut.setCanTrackLocation(false)

                val value = sut.canChangeUseLocation.first()

                Assertions.assertFalse(value, "Should not be able to change useLocation")
            }

        @Test
        fun `canChangeUseLocation should be false when editing transaction and cannot track location data`() =
            runTest {
                sut.setId(UUID.randomUUID())
                sut.setCanTrackLocation(false)

                val value = sut.canChangeUseLocation.first()

                Assertions.assertFalse(value, "Should not be able to change useLocation")
            }

        @Test
        fun `canChangeUseLocation should be false when duplicating transaction and cannot track location data`() =
            runTest {
                sut.setId(UUID.randomUUID())
                savedStateHandle["duplicate"] = true
                sut.setCanTrackLocation(false)

                val value = sut.canChangeUseLocation.first()

                Assertions.assertFalse(value, "Should not be able to change useLocation")
            }

        @Test
        fun `canChangeUseLocation should be false when editing transaction and able to track location data`() =
            runTest {
                sut.setId(UUID.randomUUID())
                sut.setCanTrackLocation(true)

                val value = sut.canChangeUseLocation.first()

                Assertions.assertFalse(value, "Should not be able to change useLocation")
            }

        @Test
        fun `canChangeUseLocation should be true when creating transaction and able to track location data`() =
            runTest {
                sut.setCanTrackLocation(true)

                val value = sut.canChangeUseLocation.first()

                Assertions.assertTrue(value, "Should be able to change useLocation")
            }

        @Test
        fun `canChangeUseLocation should be true when duplicating transaction and able to track location data`() =
            runTest {
                sut.setId(UUID.randomUUID())
                savedStateHandle["duplicate"] = true
                sut.setCanTrackLocation(true)

                val value = sut.canChangeUseLocation.first()

                Assertions.assertTrue(value, "Should be able to change useLocation")
            }
    }

    @Nested
    inner class CanChangeLocationUnitTest {
        @Nested
        inner class NewTransaction {
            @Test
            fun `canChangeLocation should be false when creating transaction, cannot track and using location data`() =
                runTest {
                    sut.setCanTrackLocation(false)
                    sut.setUseLocation(true)

                    val value = sut.canChangeLocation.first()

                    Assertions.assertFalse(value, "canChangeLocation should be false")
                }

            @Test
            fun `canChangeLocation should be false when creating transaction, able to track and not using location data`() =
                runTest {
                    sut.setCanTrackLocation(true)
                    sut.setUseLocation(false)

                    val value = sut.canChangeLocation.first()

                    Assertions.assertFalse(value, "canChangeLocation should be false")
                }

            @Test
            fun `canChangeLocation should be false when creating transaction, cannot track and not using location data`() =
                runTest {
                    sut.setCanTrackLocation(false)
                    sut.setUseLocation(false)

                    val value = sut.canChangeLocation.first()

                    Assertions.assertFalse(value, "canChangeLocation should be false")
                }

            @Test
            fun `canChangeLocation should be true when creating transaction, able to track and using location data`() =
                runTest {
                    sut.setCanTrackLocation(true)
                    sut.setUseLocation(true)

                    val value = sut.canChangeLocation.first()

                    Assertions.assertTrue(value, "canChangeLocation should be true")
                }
        }

        @Nested
        inner class DuplicationTransaction {
            @BeforeEach
            fun setup() {
                sut.setId(UUID.randomUUID())
                savedStateHandle["duplicate"] = true
            }

            @Test

            fun `canChangeLocation should be false when duplicating transaction, cannot track and using location data`() =
                runTest {
                    sut.setCanTrackLocation(false)
                    sut.setUseLocation(true)

                    val value = sut.canChangeLocation.first()

                    Assertions.assertFalse(value, "canChangeLocation should be false")
                }

            @Test
            fun `canChangeLocation should be false when duplicating transaction, able to track and not using location data`() =
                runTest {
                    sut.setCanTrackLocation(true)
                    sut.setUseLocation(false)

                    val value = sut.canChangeLocation.first()

                    Assertions.assertFalse(value, "canChangeLocation should be false")
                }

            @Test
            fun `canChangeLocation should be false when duplicating transaction, cannot track and not using location data`() =
                runTest {
                    sut.setCanTrackLocation(false)
                    sut.setUseLocation(false)

                    val value = sut.canChangeLocation.first()

                    Assertions.assertFalse(value, "canChangeLocation should be false")
                }

            @Test
            fun `canChangeLocation should be true when duplicating transaction, able to track and using location data`() =
                runTest {
                    sut.setCanTrackLocation(true)
                    sut.setUseLocation(true)

                    val value = sut.canChangeLocation.first()

                    Assertions.assertTrue(value, "canChangeLocation should be true")
                }
        }

        @Nested
        inner class CanChangeLocationForEditingUnitTest {
            @BeforeEach
            fun setup() {
                sut.setId(UUID.randomUUID())
            }

            @Test
            fun `canChangeLocation should be false when editing transaction, cannot track`() =
                runTest {
                    sut.setCanTrackLocation(false)

                    val value = sut.canChangeLocation.first()

                    Assertions.assertFalse(value, "canChangeLocation should be false")
                }

            @Test
            fun `canChangeLocation should be false when editing transaction, able to track and removed location`() =
                runTest {
                    sut.setCanTrackLocation(true)
                    sut.removeLocation()

                    val value = sut.canChangeLocation.first()

                    Assertions.assertFalse(value, "canChangeLocation should be false")
                }

            @Test
            fun `canChangeLocation should be true when editing transaction, able track and manual location`() =
                runTest {
                    sut.setCanTrackLocation(true)
                    sut.setManualLocation(.0, .0)

                    val value = sut.canChangeLocation.first()

                    Assertions.assertTrue(value, "canChangeLocation should be true")
                }
        }
    }

    @Nested
    inner class ResettingCurrentLocationValue {
        @Test
        fun `setUseLocation should reset location value when setting false value`() {
            savedStateHandle["location-data"] = LocationData.ManualValue(1.0, 1.0)

            sut.setUseLocation(false)

            Assertions.assertEquals(LocationData.NoLocation, savedStateHandle["location-data"])
        }

        @Test
        fun `setUseLocation should not reset location value when setting true value`() {
            savedStateHandle["location-data"] = LocationData.ManualValue(1.0, 1.0)

            sut.setUseLocation(true)

            Assertions.assertNotEquals(LocationData.NoLocation, savedStateHandle["location-data"])
            Assertions.assertEquals(
                LocationData.ManualValue(1.0, 1.0),
                savedStateHandle["location-data"]
            )
        }

        @Test
        fun `setCanTrackLocation should reset location value when setting false value`() {
            savedStateHandle["location-data"] = LocationData.ManualValue(1.0, 1.0)

            sut.setCanTrackLocation(false)

            Assertions.assertEquals(LocationData.NoLocation, savedStateHandle["location-data"])
        }

        @Test
        fun `setCanTrackLocation should not reset location value when setting true value`() {
            savedStateHandle["location-data"] = LocationData.ManualValue(1.0, 1.0)

            sut.setCanTrackLocation(true)

            Assertions.assertNotEquals(LocationData.NoLocation, savedStateHandle["location-data"])
            Assertions.assertEquals(
                LocationData.ManualValue(1.0, 1.0),
                savedStateHandle["location-data"]
            )
        }
    }
}