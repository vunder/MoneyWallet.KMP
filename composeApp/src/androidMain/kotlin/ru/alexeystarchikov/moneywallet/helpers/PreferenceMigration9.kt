package ru.alexeystarchikov.moneywallet.helpers

import androidx.sqlite.db.SupportSQLiteDatabase
import kotlin.uuid.ExperimentalUuidApi

@OptIn(ExperimentalUuidApi::class)
object PreferenceMigration9 {
    fun patchReportXmlList(
        database: SupportSQLiteDatabase,
        value: String,
        keyName: String,
        tableName: String
    ): String {
        var result = value
        val nameIndex = result.indexOf("<Name>$keyName</Name>")
        if (nameIndex >= 0) {
            var endIndex = result.indexOf("</ContainerValue>", nameIndex)
            var t1 = result.indexOf("ArrayOfInt", nameIndex)
            if (t1 < 0 || t1 >= endIndex)
                return result
            result = result.substring(0, t1) +
                    "ArrayOfGuid" +
                    result.substring(t1 + 10)
            endIndex = result.indexOf("</ContainerValue>", nameIndex)
            t1 = result.indexOf("ArrayOfInt", nameIndex)
            if (t1 < 0 || t1 >= endIndex)
                return result
            result = result.substring(0, t1) +
                    "ArrayOfGuid" +
                    result.substring(t1 + 10)

            t1 = result.indexOf("&lt;int&gt;", nameIndex)
            if (t1 < 0 || t1 >= endIndex)
                return result
            var t2 = result.indexOf("&lt;/ArrayOfGuid&gt;", t1 + 1)
            if (t2 < 0 || t2 >= endIndex)
                return result
            val itemsString = result.substring(t1, t2)
                .replace("&lt;int&gt;", "")
            val items = itemsString.split("&lt;/int&gt;")
                .map { it.trim() }
                .filter { it.isNotBlank() }
            val with = items.joinToString(", ")
            val sql =
                "SELECT SyncId, Id FROM IdReference WHERE TableName='$tableName' AND Id IN ($with)"
            val uuids = database.query(sql).use { cursor ->
                val table = hashMapOf<Int, String>()
                while (cursor.moveToNext())
                    table[cursor.getInt(1)] = cursor.getString(0)
                items
                    .mapNotNull { it.toIntOrNull() }
                    .mapNotNull { table[it] }
            }
            val newValue = uuids.joinToString("\n") { "  &lt;guid&gt;$it&lt;/guid&gt;" } + "\n"
            result = result.substring(0, t1) +
                    newValue +
                    result.substring(t2)

            endIndex = result.indexOf("</ContainerValue>", nameIndex)
            if (t1 < 0 || t1 >= endIndex)
                return result
            t1 = result.indexOf("<ValueType>", nameIndex)
            if (t2 < 0 || t2 >= endIndex)
                return result
            t2 = result.indexOf("</ValueType>", nameIndex)
            result = result.substring(0, t1) +
                    "<ValueType>System.Guid[]" +
                    result.substring(t2)
        }

        return result
    }

    fun patchReportXmlId(
        database: SupportSQLiteDatabase,
        value: String,
        keyName: String,
        tableName: String
    ): String {
        var result = value
        val nameIndex = result.indexOf("<Name>$keyName</Name>")
        if (nameIndex >= 0) {
            var endIndex = result.indexOf("</ContainerValue>", nameIndex)
            var t1 = result.indexOf("&lt;int&gt;", nameIndex)
            if (t1 < 0 || t1 >= endIndex)
                return result
            var t2 = result.indexOf("</Value>", nameIndex)
            if (t1 < 0 || t2 >= endIndex)
                return result
            val id = result.substring(t1 + 11, t2 - 12)
            val uuid = getSyncId(database, tableName, id)
            result = result.substring(0, t1) +
                    "&lt;guid&gt;$uuid&lt;/guid&gt;" +
                    result.substring(t2)
            endIndex = result.indexOf("</ContainerValue>", nameIndex)
            t1 = result.indexOf("<ValueType>", nameIndex)
            if (t1 < 0 || t1 >= endIndex)
                return result
            t2 = result.indexOf("</ValueType>", t1 + 1)
            if (t1 < 0 || t2 >= endIndex)
                return result
            result = result.substring(0, t1) +
                    "<ValueType>System.Guid" +
                    result.substring(t2)
        }
        return result
    }

    private fun getSyncId(database: SupportSQLiteDatabase, table: String, id: String): String? =
        database.query(
            "SELECT SyncId FROM IdReference WHERE TableName=? AND Id=?",
            arrayOf(table, id)
        )
            .use {
                if (it.moveToNext())
                    it.getUUID(0)?.asString()
                else
                    null
            }

}
