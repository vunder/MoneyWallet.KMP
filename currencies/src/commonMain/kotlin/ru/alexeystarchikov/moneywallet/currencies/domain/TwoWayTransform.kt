package ru.alexeystarchikov.moneywallet.currencies.domain

interface TwoWayTransform<Value, MappedValue> : OneWayTransform<Value, MappedValue> {
    fun inverseTransform(mappedValue: MappedValue): Value
}
