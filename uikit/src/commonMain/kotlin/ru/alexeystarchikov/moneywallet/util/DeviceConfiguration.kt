package ru.alexeystarchikov.moneywallet.util

import androidx.window.core.layout.WindowSizeClass

enum class DeviceConfiguration {
    MOBILE_PORTRAIT,
    MOBILE_LANDSCAPE,
    TABLET_PORTRAIT,
    TABLET_LANDSCAPE,
    DESKTOP;

    companion object {
        fun fromWindowSizeClass(windowSizeClass: WindowSizeClass): DeviceConfiguration {
            val isHeightLarge =
                windowSizeClass.isHeightAtLeastBreakpoint(WindowSizeClass.HEIGHT_DP_EXPANDED_LOWER_BOUND)
            val isHeightMedium =
                windowSizeClass.isHeightAtLeastBreakpoint(WindowSizeClass.HEIGHT_DP_MEDIUM_LOWER_BOUND)
            val isWidthLarge =
                windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND)
            val isWidthMedium =
                windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
//            val widthClass = windowSizeClass.windowWidthSizeClass
//            val heightClass = windowSizeClass.windowHeightSizeClass

            return when {
//                widthClass == WindowWidthSizeClass.COMPACT && heightClass == WindowHeightSizeClass.MEDIUM
                !isWidthMedium && !isWidthMedium && isHeightMedium && !isHeightLarge -> MOBILE_PORTRAIT
//                widthClass == WindowWidthSizeClass.COMPACT && heightClass == WindowHeightSizeClass.EXPANDED
                !isWidthMedium && !isWidthLarge && isHeightLarge -> MOBILE_PORTRAIT
//                widthClass == WindowWidthSizeClass.EXPANDED && heightClass == WindowHeightSizeClass.COMPACT
                isWidthLarge && !isHeightMedium && !isHeightLarge -> MOBILE_LANDSCAPE

//                widthClass == WindowWidthSizeClass.MEDIUM && heightClass == WindowHeightSizeClass.EXPANDED
                isWidthMedium && !isWidthLarge && isHeightLarge -> TABLET_PORTRAIT

//                widthClass == WindowWidthSizeClass.EXPANDED && heightClass == WindowHeightSizeClass.MEDIUM
                isWidthLarge && isHeightMedium && !isHeightLarge -> TABLET_LANDSCAPE

                else -> DESKTOP
            }
        }
    }
}
