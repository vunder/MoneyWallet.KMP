//package ru.alexeystarchikov.moneywallet.preferences.shortcuts.application
//
//import dev.icerock.moko.permissions.DeniedAlwaysException
//import dev.icerock.moko.permissions.DeniedException
//import dev.icerock.moko.permissions.Permission
//import dev.icerock.moko.permissions.PermissionState
//import dev.icerock.moko.permissions.PermissionsController
//import dev.icerock.moko.permissions.RequestCanceledException
//import dev.icerock.moko.permissions.contacts.CONTACTS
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
//class ContactsPermissionsViewModelUnitTest {
//    private lateinit var controllerMock: PermissionsController
//    private lateinit var sut: ContactsPermissionsViewModel
//
//    @BeforeTest
//    fun setup() {
//        controllerMock = mock {
//            everySuspend { getPermissionState(Permission.CONTACTS) } returns PermissionState.NotDetermined
//        }
//
//        sut = ContactsPermissionsViewModel(controllerMock)
//    }
//
//    @Test
//    fun `provideOrRequestContactsPermission should call providePermission with CONTACTS`() =
//        runTest {
//            sut.provideOrRequestContactsPermission().join()
//
//            verifySuspend { controllerMock.providePermission(Permission.CONTACTS) }
//        }
//
//    @Test
//    fun `provideOrRequestContactsPermission should set DeniedAlways when DeniedAlwaysException`() =
//        runTest {
//            everySuspend { controllerMock.providePermission(any<Permission>()) } throws DeniedAlwaysException(
//                Permission.CONTACTS
//            )
//
//            sut.provideOrRequestContactsPermission().join()
//
//            assertEquals(PermissionState.DeniedAlways, sut.state)
//        }
//
//    @Test
//    fun `provideOrRequestContactsPermission should set Denied when DeniedException`() = runTest {
//        everySuspend { controllerMock.providePermission(any<Permission>()) } throws DeniedException(
//            Permission.CONTACTS
//        )
//
//        sut.provideOrRequestContactsPermission().join()
//
//        assertEquals(PermissionState.Denied, sut.state)
//    }
//
//    @Test
//    fun `provideOrRequestContactsPermission should not change state when set Denied when RequestCanceledException`() =
//        runTest {
//            everySuspend { controllerMock.providePermission(any<Permission>()) } throws RequestCanceledException(
//                Permission.CONTACTS
//            )
//
//            sut.provideOrRequestContactsPermission().join()
//
//            assertEquals(PermissionState.NotDetermined, sut.state)
//        }
//
//    @Test
//    fun `provideOrRequestContactsPermission should set Granted when no error`() = runTest {
//        sut.provideOrRequestContactsPermission().join()
//
//        assertEquals(PermissionState.Granted, sut.state)
//    }
//}