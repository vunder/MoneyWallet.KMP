package ru.alexeystarchikov.moneywallet.helpers

object PreferenceMigration9 {
    suspend fun patchReportXmlList(
        getReferences: suspend (String, List<String>) -> List<String>,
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
            val uuids = getReferences(tableName, items.map { it })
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

    suspend fun patchReportXmlId(
        getId: suspend (String, Int) -> String?,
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
            val uuid = getId(tableName, id.toInt())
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
}
