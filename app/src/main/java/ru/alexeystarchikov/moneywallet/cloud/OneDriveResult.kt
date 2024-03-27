package ru.alexeystarchikov.moneywallet.cloud

sealed class OneDriveResult<T> {
    class Success<T>(val data: T) : OneDriveResult<T>()
    class Error(val error: ru.alexeystarchikov.moneywallet.cloud.onedrive.models.Error) : OneDriveResult<Any>()
}
