package ru.alexeystarchikov.moneywallet.services

interface OneWayTransform<Value, MappedValue> {
    fun transform(value: Value): MappedValue
}
