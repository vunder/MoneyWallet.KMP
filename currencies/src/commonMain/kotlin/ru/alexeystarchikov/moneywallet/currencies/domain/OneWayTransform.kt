package ru.alexeystarchikov.moneywallet.currencies.domain

interface OneWayTransform<Value, MappedValue> {
    fun transform(value: Value): MappedValue
}
