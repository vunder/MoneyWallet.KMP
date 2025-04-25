//package ru.alexeystarchikov.moneywallet.transaction_edit.application
//
//import dev.icerock.moko.permissions.DeniedAlwaysException
//import dev.icerock.moko.permissions.DeniedException
//import dev.icerock.moko.permissions.Permission
//import dev.icerock.moko.permissions.PermissionState
//import dev.icerock.moko.permissions.PermissionsController
//import dev.icerock.moko.permissions.RequestCanceledException
//import dev.icerock.moko.permissions.location.COARSE_LOCATION
//import dev.icerock.moko.permissions.location.LOCATION
//import dev.mokkery.MockMode
//import dev.mokkery.answering.returns
//import dev.mokkery.answering.throws
//import dev.mokkery.everySuspend
//import dev.mokkery.matcher.any
//import dev.mokkery.mock
//import dev.mokkery.verifySuspend
//import kotlinx.coroutines.test.runTest
//import kotlin.test.BeforeTest
//import kotlin.test.Test
//import kotlin.test.assertEquals
//
//class LocationContactsPermissionsViewModelUnitTest {
//    private lateinit var controllerMock: PermissionsController
//    private lateinit var sut: LocationPermissionsViewModel
//
//    @BeforeTest
//    fun setup() {
//        controllerMock = mock(MockMode.autofill) {
//            everySuspend { getPermissionState(Permission.LOCATION) } returns PermissionState.NotDetermined
//            everySuspend { getPermissionState(Permission.COARSE_LOCATION) } returns PermissionState.NotDetermined
//        }
//
//        sut = LocationPermissionsViewModel(controllerMock)
//    }
//
//    @Test
//    fun `provideOrRequestLocationPermission should call providePermission with LOCATION`() =
//        runTest {
//            sut.provideOrRequestLocationPermission().join()
//
//            verifySuspend { controllerMock.providePermission(Permission.LOCATION) }
//        }
//
//    @Test
//    fun `provideOrRequestLocationPermission should set DeniedAlways when DeniedAlwaysException`() =
//        runTest {
//            everySuspend { controllerMock.providePermission(any<Permission>()) } throws DeniedAlwaysException(
//                Permission.LOCATION
//            )
//
//            sut.provideOrRequestLocationPermission().join()
//
//            assertEquals(PermissionState.DeniedAlways, sut.locationState)
//        }
//
//    @Test
//    fun `provideOrRequestLocationPermission should set Denied when DeniedException`() = runTest {
//        everySuspend { controllerMock.providePermission(any<Permission>()) } throws DeniedException(
//            Permission.LOCATION
//        )
//
//        sut.provideOrRequestLocationPermission().join()
//
//        assertEquals(PermissionState.Denied, sut.locationState)
//    }
//
//    @Test
//    fun `provideOrRequestLocationPermission should not change state when set Denied when RequestCanceledException`() =
//        runTest {
//            everySuspend { controllerMock.providePermission(any<Permission>()) } throws RequestCanceledException(
//                Permission.LOCATION
//            )
//
//            sut.provideOrRequestLocationPermission().join()
//
//            assertEquals(PermissionState.NotDetermined, sut.locationState)
//        }
//
//    @Test
//    fun `provideOrRequestLocationPermission should set Granted when no error`() = runTest {
//        sut.provideOrRequestLocationPermission().join()
//
//        assertEquals(PermissionState.Granted, sut.locationState)
//    }
//
//    @Test
//    fun `provideOrRequestCoarsePermission should call providePermission with COARSE_LOCATION`() =
//        runTest {
//            sut.provideOrRequestCoarsePermission().join()
//
//            verifySuspend { controllerMock.providePermission(Permission.COARSE_LOCATION) }
//        }
//
//    @Test
//    fun `provideOrRequestCoarsePermission should set DeniedAlways when DeniedAlwaysException`() =
//        runTest {
//            everySuspend { controllerMock.providePermission(any<Permission>()) } throws DeniedAlwaysException(
//                Permission.COARSE_LOCATION
//            )
//
//            sut.provideOrRequestCoarsePermission().join()
//
//            assertEquals(PermissionState.DeniedAlways, sut.coarseState)
//        }
//
//    @Test
//    fun `provideOrRequestCoarsePermission should set Denied when DeniedException`() = runTest {
//        everySuspend { controllerMock.providePermission(any<Permission>()) } throws DeniedException(
//            Permission.COARSE_LOCATION
//        )
//
//        sut.provideOrRequestCoarsePermission().join()
//
//        assertEquals(PermissionState.Denied, sut.coarseState)
//    }
//
//    @Test
//    fun `provideOrRequestCoarsePermission should not change state when set Denied when RequestCanceledException`() =
//        runTest {
//            everySuspend { controllerMock.providePermission(any<Permission>()) } throws RequestCanceledException(
//                Permission.COARSE_LOCATION
//            )
//
//            sut.provideOrRequestCoarsePermission().join()
//
//            assertEquals(PermissionState.NotDetermined, sut.coarseState)
//        }
//
//    @Test
//    fun `provideOrRequestCoarsePermission should set Granted when no error`() = runTest {
//        sut.provideOrRequestCoarsePermission().join()
//
//        assertEquals(PermissionState.Granted, sut.coarseState)
//    }
//}