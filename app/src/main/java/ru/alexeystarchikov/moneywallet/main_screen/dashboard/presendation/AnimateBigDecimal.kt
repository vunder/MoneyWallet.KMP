package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presendation

import android.util.Log
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.TwoWayConverter
import androidx.compose.animation.core.animateValueAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.History
import java.math.BigDecimal

@Composable
fun animateBigDecimal(value: History): State<BigDecimal> {
    Log.d("", "animateBigDecimal from ${value.previous} to ${value.current}")
    return animateValueAsState(
        targetValue = value.current,
        typeConverter = object : TwoWayConverter<BigDecimal, AnimationVector1D> {
            override val convertFromVector: (AnimationVector1D) -> BigDecimal
                get() = { v ->
                    Log.d("", "convertFromVector ${v.value}")
                    BigDecimal(v.value.toDouble())
                }
            override val convertToVector: (BigDecimal) -> AnimationVector1D
                get() = { v ->
                    Log.d("", "convertToVector $v")
                    AnimationVector1D(v.toFloat())
                }
        },
        visibilityThreshold = if (value.init) value.previous else value.current,
        animationSpec = tween(durationMillis = 700, delayMillis = if (value.init) 0 else 800)
    )
}
