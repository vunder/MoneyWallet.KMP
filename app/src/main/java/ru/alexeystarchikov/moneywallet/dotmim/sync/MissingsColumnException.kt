package ru.alexeystarchikov.moneywallet.dotmim.sync

class MissingsColumnException(sourceTableName: String) : Exception("Table $sourceTableName has no columns.") {
}
