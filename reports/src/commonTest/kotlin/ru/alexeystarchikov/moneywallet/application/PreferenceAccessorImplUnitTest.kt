package ru.alexeystarchikov.moneywallet.application

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import dev.mokkery.answering.calls
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import okio.Path.Companion.toPath
import ru.alexeystarchikov.moneywallet.domain.DataStoreFactory
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.BeforeTest

@OptIn(ExperimentalCoroutinesApi::class)
open class PreferenceAccessorImplUnitTest {
    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher + Job())

    protected lateinit var dataStoreFactoryMock: DataStoreFactory
    protected lateinit var dataStoreMock: DataStore<Preferences>
    protected val dataStories = ArrayList<Triple<String, String, DataStore<Preferences>>>()

    protected fun createDataStore(name: String): DataStore<Preferences> {
        val existingStore = dataStories.find { it.first == name }
        if (existingStore != null)
            return existingStore.third

        val fileName = "PreferenceAccessorUnitTest${Random.nextInt()}.preferences_pb"
        val absoluteFilePath = "/tmp/$fileName"
        val dataStore = PreferenceDataStoreFactory.createWithPath(
            scope = testScope,
            produceFile = { absoluteFilePath.toPath() }
        )
        dataStories.add(Triple(name, absoluteFilePath, dataStore))
        return dataStore
    }

    @BeforeTest
    fun setupBase() {
        Dispatchers.setMain(testDispatcher)

        dataStoreFactoryMock = mock {
            every { create(any()) } calls { (name: String) ->
                dataStoreMock = createDataStore(name)
                dataStoreMock
            }
        }
    }

    @AfterTest
    fun tearDownBase() {
        Dispatchers.resetMain()
        testScope.cancel()
        testDispatcher.cancel()
        dataStories.forEach { (_, fileName, _) ->
            SystemFileSystem.delete(Path(fileName), false)
        }
    }
}
