package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.TwoWayConverter
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.extensions.toDouble
import ru.alexeystarchikov.moneywallet.extensions.toFloat
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.History

private val BigDecimalVectorConverter = object : TwoWayConverter<BigDecimal, AnimationVector1D> {
    override val convertFromVector: (AnimationVector1D) -> BigDecimal
        get() = { v -> BigDecimal.fromDouble(v.value.toDouble()) }
    override val convertToVector: (BigDecimal) -> AnimationVector1D
        get() = { v -> AnimationVector1D(v.toFloat()) }
}

@Composable
fun animateBigDecimal(value: History): State<BigDecimal> {
    val skipAnimation = value.init
            || value.previous == value.current
            || value.previous.minus(value.current).abs().toDouble() < 1e-6
            || value.current.toFloat().isNaN()

    val animatable = remember {
        Animatable(
            if (skipAnimation) value.current else value.previous,
            BigDecimalVectorConverter
        )
    }

    val skipState by rememberUpdatedState(skipAnimation)
    LaunchedEffect(value.current) {
        if (skipState) {
            animatable.snapTo(value.current)
        } else {
            animatable.animateTo(value.current, tween(durationMillis = 700, delayMillis = 800))
        }
    }

    return animatable.asState()
}
