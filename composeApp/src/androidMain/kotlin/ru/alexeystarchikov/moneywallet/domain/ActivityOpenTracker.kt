package ru.alexeystarchikov.moneywallet.domain

import android.app.Activity
import android.app.Application
import android.os.Bundle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Tells whether an activity of [activityClass] is open.
 *
 * For dialogs that a store SDK shows as its own activity without a reliable close callback.
 */
class ActivityOpenTracker(
    private val activityClass: Class<out Activity>
) : Application.ActivityLifecycleCallbacks {
    private val openActivities = mutableSetOf<Activity>()

    private val _isOpen = MutableStateFlow(false)
    val isOpen: StateFlow<Boolean> = _isOpen.asStateFlow()

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
        if (activityClass.isInstance(activity)) {
            openActivities += activity
            update()
        }
    }

    // onActivityDestroyed can come seconds after the activity has left the screen
    override fun onActivityPaused(activity: Activity) {
        if (activity.isFinishing)
            close(activity)
    }

    override fun onActivityDestroyed(activity: Activity) = close(activity)

    private fun close(activity: Activity) {
        openActivities -= activity
        update()
    }

    private fun update() {
        _isOpen.value = openActivities.isNotEmpty()
    }

    override fun onActivityStarted(activity: Activity) = Unit
    override fun onActivityResumed(activity: Activity) = Unit
    override fun onActivityStopped(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
}
