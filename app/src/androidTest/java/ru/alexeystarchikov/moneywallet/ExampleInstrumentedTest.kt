package ru.alexeystarchikov.moneywallet

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test

/**
 * Instrumentation test, which will execute on an Android device.
 *
 * @see [Testing documentation](http://d.android.com/tools/testing)
 */
class ExampleInstrumentedTest {
    @Test
    fun useAppContext() {
        // Context of the app under test.
        val appContext = InstrumentationRegistry.getInstrumentation()
        Assertions.assertEquals(
            BuildKonfig.APPLICATION_ID + ".test",
            appContext.context.packageName
        )
    }
}
