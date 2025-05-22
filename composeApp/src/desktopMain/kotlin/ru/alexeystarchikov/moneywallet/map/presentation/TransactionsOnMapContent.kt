package ru.alexeystarchikov.moneywallet.map.presentation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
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
//                map.setZoom(10)
                map.addressLocation = GeoPosition(48.308888618124726, 15.719890594482422)
                map.setZoom(14)
            }
        }
    }

    val waypointPainter = remember {
        WaypointPainter<MapItem>().apply {
            setRenderer(MapItemRenderer())
        }
    }

    var zoomState by remember { mutableStateOf(map.mainMap.zoom) }

    LaunchedEffect(mode, points, zoomState) {
        waypointPainter.waypoints = emptySet()
        if (mode == MapMode.Markers && points.isNotEmpty()) {
            // calculating clusters
            Log.d("", "clustering points=${points.size} zoom=${zoomState}")
            val tmpPoints = points.toMutableList()
            val waypoints = mutableSetOf<MapItem>()
            while (tmpPoints.isNotEmpty()) {
                val basePoint = tmpPoints.first()
                var clusterCounter = 1
                tmpPoints.remove(basePoint)
                val basePointXY = map.mainMap.tileFactory.geoToPixel(
                    GeoPosition(basePoint.lat, basePoint.lon),
                    zoomState
                )
                val iterator = tmpPoints.iterator()
                while (iterator.hasNext()) {
                    val pointNeighbour = iterator.next()
//                    val distanceInMeters = getDistanceInMeters(
//                        basePoint.lat,
//                        basePoint.lon,
//                        pointNeighbour.lat,
//                        pointNeighbour.lon
//                    )
//                    if (distanceInMeters < 100 && zm > 1) {
//                        waypoint.isTemp = true
//                        iterator.remove()
//                    }
                    val pointNeighbourXY = map.mainMap.tileFactory.geoToPixel(
                        GeoPosition(pointNeighbour.lat, pointNeighbour.lon),
                        zoomState
                    )
                    val distanceInPixels = basePointXY.distance(pointNeighbourXY)
                    if (distanceInPixels < 10 && zoomState > 1) {
                        ++clusterCounter
                        iterator.remove()
                    }
                }

                if (clusterCounter > 1) {
                    val cluster = MapItem.Cluster(
                        basePoint.lat,
                        basePoint.lon,
                        clusterCounter
                    )
                    waypoints.add(cluster)
                } else {
                    val waypoint = MapItem.LocationSelect(basePoint.lat, basePoint.lon)
                    waypoints.add(waypoint)
                }
            }
            val pCount = waypoints.count { it is MapItem.LocationSelect }
            val cCount = waypoints.count { it is MapItem.Cluster }
            Log.d("", "points after clustering: $pCount, clusters: $cCount")
            waypointPainter.waypoints = waypoints
            map.mainMap.updateUI()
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
                        zoomState = mainMap.zoom
                    }
                    mainMap.setOverlayPainter(waypointPainter)
                }
            },
            update = {
                Log.d("", "update points=${points.size}")
//                waypointPainter.waypoints = points
//                    .map { x -> LocationSelectWaypoint(false, x.lat, x.lon, true) }
//                    .toSet()
            }
        )
    }
}

private fun onViewportChange(
    map: JXMapViewer,
    callback: (GeoBounds) -> Unit
) {
    Log.d("Map Viewport", "center=${map.centerPosition} zoom=${map.zoom}")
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

private fun getDistanceInMeters(
    lat1: Double,
    lon1: Double,
    lat2: Double,
    lon2: Double
): Double {
    val r = 6371e3 // metres
    val f1 = lat1 * PI / 180.0 // φ, λ in radians
    val f2 = lat2 * PI / 180.0
    val df = (lat2 - lat1) * PI / 180.0
    val dl = (lon2 - lon1) * PI / 180.0
    val a = sin(df / 2) * sin(df / 2) +
            cos(f1) * cos(f2) *
            sin(dl / 2) * sin(dl / 2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return r * c // in metres
}
