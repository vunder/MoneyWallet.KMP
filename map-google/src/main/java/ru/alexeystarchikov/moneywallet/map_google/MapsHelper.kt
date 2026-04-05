package ru.alexeystarchikov.moneywallet.map_google

import android.content.Context
import android.util.Log
import com.google.android.gms.maps.MapsInitializer

internal object MapsHelper {
    fun initialize(applicationContext: Context) {
        MapsInitializer.initialize(
            applicationContext,
            MapsInitializer.Renderer.LATEST
        ) { renderer ->
            when (renderer) {
                MapsInitializer.Renderer.LATEST -> Log.d(
                    "MapsDemo",
                    "The latest version of the renderer is used."
                )

                MapsInitializer.Renderer.LEGACY -> Log.d(
                    "MapsDemo",
                    "The legacy version of the renderer is used."
                )
            }
        }
    }
}
