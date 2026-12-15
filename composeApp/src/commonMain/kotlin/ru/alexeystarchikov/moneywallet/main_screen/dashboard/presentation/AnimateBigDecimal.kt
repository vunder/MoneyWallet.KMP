package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.TwoWayConverter
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.Saver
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
fun animateBigDecimal(
    value: History,
    key: String,
    animatedTargets: AnimatedTargets,
    series: Any? = null
): State<BigDecimal> {
    // Last value animated to, per key: tells "back after a new transaction" (animate)
    // from "back or rotated with no change" (already animated).
    val lastAnimatedTarget = animatedTargets[key] ?: Double.NaN

    val alreadyAnimated = !lastAnimatedTarget.isNaN() &&
            (lastAnimatedTarget - value.current.toDouble()).let { d -> d * d } < 1e-12

    // Switching series (e.g. dashboard period) shows another series, not a change: snap to it.
    val shownSeries = remember { arrayOf(series) }
    val seriesChanged = shownSeries[0] != series

    val needsAnimation = !value.init
            && !seriesChanged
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

    LaunchedEffect(value.current, series) {
        shownSeries[0] = series
        if (needsAnimation) {
            animatable.animateTo(value.current, tween(durationMillis = 700, delayMillis = 800))
        } else {
            animatable.snapTo(value.current)
        }
        animatedTargets[key] = value.current.toDouble()
    }

    return animatable.asState()
}

typealias AnimatedTargets = MutableMap<String, Double>

/** Saveable so the dashboard survives the navigation back stack and Android recreation. */
@Composable
fun rememberAnimatedTargets(): AnimatedTargets = rememberSaveable(
    saver = Saver(save = { HashMap(it) }, restore = { HashMap(it) })
) { HashMap() }
