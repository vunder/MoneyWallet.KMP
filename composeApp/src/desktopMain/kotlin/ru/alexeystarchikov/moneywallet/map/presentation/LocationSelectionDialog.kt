package ru.alexeystarchikov.moneywallet.map.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.SwingPanel
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.take
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.dialog_cancel
import moneywallet.composeapp.generated.resources.dialog_ok
import org.jetbrains.compose.resources.stringResource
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
import ru.alexeystarchikov.moneywallet.Log
import ru.alexeystarchikov.moneywallet.map.domain.GeoPos
import java.awt.event.MouseEvent
import java.awt.event.MouseListener
import java.awt.geom.Point2D
import java.io.File

@Composable
actual fun LocationSelectionDialog(
    modifier: Modifier,
    lat: Double?,
    lon: Double?,
    isTempPosition: Boolean,
    locationsFlow: Flow<ru.alexeystarchikov.moneywallet.domain.Location?>,
    onConfirm: (Double, Double) -> Unit,
    onDismiss: () -> Unit
) {
    Icons.Default.LocationOn
    val map = remember {
        JXMapKit().apply {
            val info: TileFactoryInfo =
                OSMTileFactoryInfo("OpenStreetMap", "https://tile.openstreetmap.org")
            val tileFactory = DefaultTileFactory(info)
            val cacheDir =
                File(System.getProperty("user.home") + File.separator + ".jxmapviewer2")
            tileFactory.setLocalCache(FileBasedLocalCache(cacheDir, false))
            setTileFactory(tileFactory)

            // Use 8 threads in parallel to load the tiles
            tileFactory.setThreadPoolSize(8)

            addressLocation = GeoPosition(lat ?: 0.0, lon ?: 0.0)
            setZoom(
                if (lat != null && lon != null)
                    1
                else
                    17
            )

            val mia = PanMouseInputListener(this.mainMap)
            addMouseListener(mia)
            addMouseMotionListener(mia)
            addMouseListener(CenterMapListener(this.mainMap))
            addMouseWheelListener(ZoomMouseWheelListenerCursor(this.mainMap))
            addKeyListener(PanKeyListener(this.mainMap))
        }
    }
    LaunchedEffect(Unit) {
        locationsFlow.filterNotNull().take(1).collect {
            map.addressLocation = GeoPosition(it.latitude, it.longitude)
            map.setZoom(1)
        }
    }

    var markerPosition by remember {
        mutableStateOf(
            if (lat != null && lon != null)
                GeoPos(lat, lon)
            else
                null
        )
    }
    val marker = remember {
        LocationSelectWaypoint(isTempPosition, lat ?: 0.0, lon ?: 0.0, lat != null && lon != null)
    }
    var tempPosition by remember { mutableStateOf(isTempPosition) }

    Surface(modifier = modifier) {
        Column {
            SwingPanel(
                modifier = Modifier.fillMaxWidth().weight(1f),
                factory = {
                    map.apply {
                        mainMap.addMouseListener(object : MouseListener {
                            override fun mouseClicked(e: MouseEvent?) {
                                if (e == null)
                                    return

                                // Getting world's flat coordinates
                                val srcMap = e.source as? JXMapViewer ?: return
                                val viewportBounds = srcMap.viewportBounds
                                val wx = viewportBounds.x + e.x.toDouble()
                                val wy = viewportBounds.y + e.y.toDouble()

                                // Converting flat to geo coordinates
                                val geoPos = srcMap.tileFactory.pixelToGeo(
                                    Point2D.Double(wx, wy),
                                    srcMap.zoom
                                )
                                tempPosition = false
                                markerPosition = GeoPos(geoPos.latitude, geoPos.longitude)
                                Log.d("", "markerPosition=$markerPosition")
                                marker.visible = true
                                marker.isTemp = false
                                marker.position = geoPos

                                map.updateUI()
                            }

                            override fun mousePressed(e: MouseEvent?) {
                            }

                            override fun mouseReleased(e: MouseEvent?) {
                            }

                            override fun mouseEntered(e: MouseEvent?) {
                            }

                            override fun mouseExited(e: MouseEvent?) {
                            }
                        })

                        val waypointPainter = WaypointPainter<LocationSelectWaypoint>().apply {
                            waypoints = setOf(marker)
                            setRenderer(LocationSelectWaypointRenderer())
                        }
                        mainMap.setOverlayPainter(waypointPainter)
                    }
                }
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(Res.string.dialog_cancel))
                }
                TextButton(onClick = {
                    if (tempPosition || markerPosition == null)
                        onDismiss()
                    else
                        onConfirm(markerPosition!!.lat, markerPosition!!.lon)
                }) {
                    Text(stringResource(Res.string.dialog_ok))
                }
            }
        }
    }
}
