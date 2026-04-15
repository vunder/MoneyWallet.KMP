package ru.alexeystarchikov.moneywallet.application

import ru.alexeystarchikov.moneywallet.domain.TraceSpan

object AppTracker {
    private var _measureStart: () -> Unit = {}
    private var _measureStop: () -> Unit = {}
    private var _measureInit: (analyticReports: Boolean, crashReports: Boolean) -> Unit =
        { _, _ -> }
    private var _trackEventWithMeasure: (name: String, attributes: Map<String, String>) -> Unit =
        { _, _ -> }
    private var _trackErrorWithMeasure: (error: Throwable, attributes: Map<String, String>, description: String) -> Unit =
        { _, _, _ -> }
    private var _trackScreenWithMeasure: (name: String, properties: Map<String, String>) -> Unit =
        { _, _ -> }
    private var _createSpan: (name: String) -> TraceSpan = { _ ->
        object : TraceSpan {
            override fun startNew(name: String): TraceSpan {
                TODO("Not yet implemented")
            }

            override fun checkpoint(name: String) {
                TODO("Not yet implemented")
            }

            override fun end(ok: Boolean) {
                TODO("Not yet implemented")
            }

            override fun close() {
                TODO("Not yet implemented")
            }

            override fun setAttribute(key: String, value: String) {
                TODO("Not yet implemented")
            }
        }
    }


    fun setMeasureStart(
        callback: () -> Unit
    ) {
        _measureStart = callback
    }

    fun setMeasureStop(callback: () -> Unit) {
        _measureStop = callback
    }

    fun setMeasureInit(
        callback: (analyticReports: Boolean, crashReports: Boolean) -> Unit
    ) {
        _measureInit = callback
    }

    fun setTrackEventWithMeasure(callback: (name: String, attributes: Map<String, String>) -> Unit) {
        _trackEventWithMeasure = callback
    }

    fun setTrackErrorWithMeasure(
        callback: (error: Throwable, attributes: Map<String, String>, description: String) -> Unit
    ) {
        _trackErrorWithMeasure = callback
    }

    fun setTrackScreenWithMeasure(callback: (name: String, properties: Map<String, String>) -> Unit) {
        _trackScreenWithMeasure = callback
    }

    fun setCreateSpan(
        callback: (name: String) -> TraceSpan
    ) {
        _createSpan = callback
    }

    fun measureStart() = _measureStart()
    fun measureStop() = _measureStop()
    fun measureInit(analyticReports: Boolean, crashReports: Boolean) =
        _measureInit(analyticReports, crashReports)

    fun trackEventWithMeasure(name: String, attributes: Map<String, String>) =
        _trackEventWithMeasure(name, attributes)

    fun trackErrorWithMeasure(
        error: Throwable,
        attributes: Map<String, String>,
        description: String
    ) =
        _trackErrorWithMeasure(error, attributes, description)

    fun trackScreenWithMeasure(name: String, properties: Map<String, String>) =
        _trackScreenWithMeasure(name, properties)

    fun createSpan(name: String): TraceSpan =
        _createSpan(name)
}
