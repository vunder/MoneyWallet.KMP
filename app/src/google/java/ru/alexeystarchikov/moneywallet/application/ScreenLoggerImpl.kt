package ru.alexeystarchikov.moneywallet.application

import android.content.Context
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.ktx.analytics
import com.google.firebase.analytics.logEvent
import com.google.firebase.ktx.Firebase
import sh.measure.android.Measure

class ScreenLoggerImpl(context: Context) : ScreenLogger {
    private val firebaseAnalytics by lazy {
        Firebase.analytics
    }

    override fun pageStart(pageName: String, pageClass: String) {
        firebaseAnalytics.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW) {
            param("PageName", pageName)
            param("PageClass", pageClass)
        }
        Measure.trackScreenView(pageName)
    }

    override fun pageEnd(pageName: String) {
        firebaseAnalytics.logEvent("PageEnd") {
            param("PageName", pageName)
        }
    }
}
