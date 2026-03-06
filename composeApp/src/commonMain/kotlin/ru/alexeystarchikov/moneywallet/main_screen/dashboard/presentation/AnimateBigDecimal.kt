package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation

import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.TwoWayConverter
import androidx.compose.animation.core.animateValueAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.extensions.toDouble
import ru.alexeystarchikov.moneywallet.extensions.toFloat
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.History

@Composable
fun animateBigDecimal(value: History): State<BigDecimal> =
    if (value.init || value.previous == value.current || value.previous.minus(value.current).abs().toDouble() < 1e-6 || value.current.toFloat().isNaN())
        object : State<BigDecimal> {
            override val value: BigDecimal = value.current
        }
    else
        animateValueAsState(
            targetValue = value.current,
            typeConverter = object : TwoWayConverter<BigDecimal, AnimationVector1D> {
                override val convertFromVector: (AnimationVector1D) -> BigDecimal
                    get() = { v -> BigDecimal.fromDouble(v.value.toDouble()) }
                override val convertToVector: (BigDecimal) -> AnimationVector1D
                    get() = { v -> AnimationVector1D(v.toFloat()) }
            },
            animationSpec = tween(durationMillis = 700, delayMillis = 800)
        )
