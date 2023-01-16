package ru.alexeystarchikov.moneywallet.dataImport

import com.github.doyaaaaaken.kotlincsv.dsl.csvReader
import kotlinx.coroutines.Job
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import java.io.InputStream

class CsvDataImporter {
    fun importData(database: MoneyWalletDatabase, inputStream: InputStream, job: Job) {
        csvReader().open(inputStream) {
            this.readAllWithHeaderAsSequence().forEach {
                //
            }
        }
    }
}
