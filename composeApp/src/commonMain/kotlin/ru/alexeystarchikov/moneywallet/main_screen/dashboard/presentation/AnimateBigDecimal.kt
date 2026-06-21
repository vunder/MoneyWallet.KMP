package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.TwoWayConverter
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
    // Survives navigation back stack — records the last value we finished animating to.
    // Lets us distinguish "navigate back after new transaction" (not yet animated)
    // from "navigate away and back with no change" (already animated).
    var lastAnimatedTarget by rememberSaveable { mutableStateOf(Double.NaN) }

    val alreadyAnimated = !lastAnimatedTarget.isNaN() &&
            (lastAnimatedTarget - value.current.toDouble()).let { d -> d * d } < 1e-12

    val needsAnimation = !value.init
            && !alreadyAnimated
            && value.previous != value.current
            && value.previous.minus(value.current).abs().toDouble() >= 1e-6
            && !value.current.toFloat().isNaN()

    val animatable = remember {
        Animatable(
            if (needsAnimation) value.previous else value.current,
            BigDecimalVectorConverter
        )
    }

    LaunchedEffect(value.current) {
        if (needsAnimation) {
            animatable.animateTo(value.current, tween(durationMillis = 700, delayMillis = 800))
        } else {
            animatable.snapTo(value.current)
        }
        lastAnimatedTarget = value.current.toDouble()
    }

    return animatable.asState()
}
