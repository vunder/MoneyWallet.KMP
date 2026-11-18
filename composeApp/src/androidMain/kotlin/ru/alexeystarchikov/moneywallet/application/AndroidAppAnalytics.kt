package ru.alexeystarchikov.moneywallet.application

import ru.alexeystarchikov.moneywallet.domain.AppAnalytics
import ru.alexeystarchikov.moneywallet.domain.TraceSpan
import sh.measure.android.Measure
import sh.measure.android.attributes.StringAttr
import sh.measure.android.tracing.SpanStatus

class AndroidAppAnalytics : AppAnalytics {
    override fun trackScreen(name: String, properties: Map<String, String>) =
        Measure.trackScreenView(
            screenName = name,
            attributes = properties.map {
                it.key to StringAttr(
                    it.value.substring(
                        0,
                        it.value.length.coerceAtMost(254)
                    )
                )
            }.toMap()
        )

    override fun startSpan(name: String): TraceSpan =
        AndroidSpan(Measure.startSpan(name, Measure.getCurrentTime()))

    override fun trackEvent(name: String, properties: Map<String, String>) =
        Measure.trackEvent(
            name = name,
            attributes = properties.map {
                it.key to StringAttr(
                    it.value.substring(
                        0,
                        it.value.length.coerceAtMost(254)
                    )
                )
            }.toMap()
        )
}

private class AndroidSpan(val s: sh.measure.android.tracing.Span) : TraceSpan {
    override fun startNew(name: String): TraceSpan =
        AndroidSpan(Measure.startSpan(name, Measure.getCurrentTime()).setParent(s))

    override fun checkpoint(name: String) {
        s.setCheckpoint(name)
    }

    override fun end(ok: Boolean) {
        s.setStatus(if (ok) SpanStatus.Ok else SpanStatus.Error).end(Measure.getCurrentTime())
    }

    override fun close() {
        if (!s.hasEnded())
            s.setStatus(SpanStatus.Unset).end(Measure.getCurrentTime())
    }

    override fun setAttribute(key: String, value: String) {
        s.setAttribute(key, value)
    }
}
