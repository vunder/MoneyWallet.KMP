package ru.alexeystarchikov.moneywallet.helpers

lateinit var trackErrorWithAppCenter: (
    exceptionType: String,
    exceptionMessage: String,
    stackTrace: List<String>,
    properties: Map<String, String>,
    attachments: Map<String, String>?
) -> Unit
lateinit var trackEventWithAppCenter: (eventName: String, properties: Map<String, String>) -> Unit
