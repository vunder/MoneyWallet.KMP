package ru.alexeystarchikov.moneywallet.map.presentation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.SwingPanel
import org.jxmapviewer.JXMapKit
import org.jxmapviewer.JXMapViewer
import org.jxmapviewer.OSMTileFactoryInfo
import org.jxmapviewer.cache.FileBasedLocalCache
import org.jxmapviewer.input.CenterMapListener
import org.jxmapviewer.input.PanKeyListener
import org.jxmapviewer.input.PanMouseInputListener
import org.jxmapviewer.input.ZoomMouseWheelListenerCursor
import org.jxmapviewer.viewer.DefaultTileFactory
import org.jxmapviewer.viewer.GeoPosition
import org.jxmapviewer.viewer.TileFactoryInfo
import org.jxmapviewer.viewer.WaypointPainter
import ru.alexeystarchikov.moneywallet.ImmutableList
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.map.domain.GeoBounds
import ru.alexeystarchikov.moneywallet.map.domain.MapMode
import ru.alexeystarchikov.moneywallet.map.domain.TransactionInfo
import java.awt.geom.Point2D
import java.io.File
import kotlin.uuid.Uuid

@Composable
actual fun TransactionsOnMapContent(
    modifier: Modifier,
    myLocationEnabled: Boolean,
    cameraPosition: State<Pair<Double, Double>?>,
    mode: MapMode,
    points: ImmutableList<TransactionInfo>,
    onGeoBounds: (GeoBounds) -> Unit,
    onMarkerClick: (Uuid) -> Unit
) {
    val map = remember {
        JXMapKit().apply {
            val info: TileFactoryInfo = OSMTileFactoryInfo()
            val tileFactory = DefaultTileFactory(info)
            val cacheDir =
                File(System.getProperty("user.home") + File.separator + ".jxmapviewer2")
            tileFactory.setLocalCache(FileBasedLocalCache(cacheDir, false))
            setTileFactory(tileFactory)

            // Use 8 threads in parallel to load the tiles
            tileFactory.setThreadPoolSize(8)


            val mia = PanMouseInputListener(this.mainMap)
            addMouseListener(mia)
            addMouseMotionListener(mia)
            addMouseListener(CenterMapListener(this.mainMap))
            addMouseWheelListener(ZoomMouseWheelListenerCursor(this.mainMap))
            addKeyListener(PanKeyListener(this.mainMap))
        }
    }

    val cameraFlow = snapshotFlow { cameraPosition.value }
    LaunchedEffect(Unit) {
        cameraFlow.collect {
            if (it != null) {
                map.addressLocation = GeoPosition(it.first, it.second)
                map.setZoom(1)
            } else {
                map.setZoom(10)
            }
        }
    }

    val waypointPainter = remember {
        WaypointPainter<LocationSelectWaypoint>().apply {
            setRenderer(LocationSelectWaypointRenderer())
        }
    }

    Surface(modifier = modifier) {
        SwingPanel(
            modifier = Modifier.fillMaxSize(),
            factory = {
                map.apply {
                    mainMap.addPropertyChangeListener("center") {
                        onViewportChange(
                            mainMap,
                            onGeoBounds
                        )
                    }
                    mainMap.addPropertyChangeListener("zoom") {
                        onViewportChange(
                            mainMap,
                            onGeoBounds
                        )
                    }
                    mainMap.setOverlayPainter(waypointPainter)
                }
            },
            update = {
                Log.d("", "update points=${points.size}")
                waypointPainter.waypoints = points
                    .map { x -> LocationSelectWaypoint(false, x.lat, x.lon, true) }
                    .toSet()
            }
        )
    }
}

private fun onViewportChange(
    map: JXMapViewer,
    callback: (GeoBounds) -> Unit
) {
    val vp = map.viewportBounds
    val sw = map.tileFactory.pixelToGeo(
        Point2D.Float(vp.x.toFloat(), vp.y.toFloat() + vp.height),
        map.zoom
    )
    val ne = map.tileFactory.pixelToGeo(
        Point2D.Float(vp.x.toFloat() + vp.width, vp.y.toFloat()),
        map.zoom
    )
    callback(
        GeoBounds(
            sw.latitude,
            sw.longitude,
            ne.latitude,
            ne.longitude
        )
    )
}