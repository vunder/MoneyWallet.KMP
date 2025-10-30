package ru.alexeystarchikov.moneywallet.services

interface TwoWayTransform<Value, MappedValue> : OneWayTransform<Value, MappedValue> {
    fun inverseTransform(mappedValue: MappedValue): Value
}
