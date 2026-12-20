package ru.alexeystarchikov.moneywallet.domain

import android.app.Activity
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ActivityOpenTrackerUnitTest {
    private class UpdateDialogActivity(private val finishing: Boolean = false) : Activity() {
        override fun isFinishing() = finishing
    }

    private class OtherActivity : Activity() {
        override fun isFinishing() = true
    }

    private val tracker = ActivityOpenTracker(UpdateDialogActivity::class.java)

    @Test
    fun `closed until the activity is created`() = assertFalse(tracker.isOpen.value)

    @Test
    fun `open once the activity is created`() {
        tracker.onActivityCreated(UpdateDialogActivity(), null)

        assertTrue(tracker.isOpen.value)
    }

    @Test
    fun `other activities don't count`() {
        tracker.onActivityCreated(OtherActivity(), null)
        assertFalse(tracker.isOpen.value)

        tracker.onActivityCreated(UpdateDialogActivity(), null)
        tracker.onActivityPaused(OtherActivity())
        tracker.onActivityDestroyed(OtherActivity())
        assertTrue(tracker.isOpen.value)
    }

    @Test
    fun `stays open while AppGallery or another app covers it`() {
        val dialog = UpdateDialogActivity(finishing = false)
        tracker.onActivityCreated(dialog, null)

        tracker.onActivityPaused(dialog)

        assertTrue(tracker.isOpen.value)
    }

    @Test
    fun `closed as soon as the activity finishes`() {
        val dialog = UpdateDialogActivity(finishing = true)
        tracker.onActivityCreated(dialog, null)

        tracker.onActivityPaused(dialog)

        assertFalse(tracker.isOpen.value)
    }

    @Test
    fun `closed when the activity is destroyed without being shown`() {
        val dialog = UpdateDialogActivity()
        tracker.onActivityCreated(dialog, null)

        tracker.onActivityDestroyed(dialog)

        assertFalse(tracker.isOpen.value)
    }

    @Test
    fun `stays open when the activity is recreated`() {
        val old = UpdateDialogActivity()
        tracker.onActivityCreated(old, null)
        tracker.onActivityCreated(UpdateDialogActivity(), null)

        tracker.onActivityDestroyed(old)

        assertTrue(tracker.isOpen.value)
    }
}
