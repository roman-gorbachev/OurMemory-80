package com.gorman.ourmemoryapp.ui.game.route.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.doOnLayout
import com.gorman.ourmemoryapp.BuildConfig
import com.gorman.ourmemoryapp.R
import com.gorman.ourmemoryapp.domain.game.model.QuestStop
import com.gorman.ourmemoryapp.ui.common.ui.rememberMapViewWithLifecycle
import com.gorman.ourmemoryapp.ui.theme.MemoryRed
import com.yandex.mapkit.Animation
import com.yandex.mapkit.geometry.Geometry
import com.yandex.mapkit.geometry.Point
import com.yandex.mapkit.geometry.Polyline
import com.yandex.mapkit.map.CameraPosition
import com.yandex.mapkit.map.LineStyle
import com.yandex.mapkit.map.MapObjectTapListener
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap

@Composable
fun MemoryRouteMap(
    stops: ImmutableList<QuestStop>,
    stopScores: ImmutableMap<String, Int>,
    selectedStopIndex: Int,
    onStopClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (BuildConfig.MAPKIT_API_KEY.isBlank()) {
        Text(text = stringResource(R.string.map_unavailable), modifier = modifier)
        return
    }
    val context = LocalContext.current
    val mapView = rememberMapViewWithLifecycle()
    val map = mapView.mapWindow.map
    val currentOnStopClick by rememberUpdatedState(onStopClick)
    val collection = remember(map) { map.mapObjects.addCollection() }
    val tapListener = remember {
        MapObjectTapListener { mapObject, _ ->
            (mapObject.userData as? Int)?.let(currentOnStopClick)
            true
        }
    }

    LaunchedEffect(stops, stopScores, selectedStopIndex) {
        collection.clear()
        val points = stops.map { Point(it.latitude, it.longitude) }
        if (points.size > 1) {
            collection.addPolyline(Polyline(points)).apply {
                setStrokeColor(MemoryRed.toArgb())
                style = LineStyle().setStrokeWidth(ROUTE_STROKE_WIDTH)
            }
        }
        points.forEachIndexed { index, point ->
            val stop = stops[index]
            collection.addPlacemark().apply {
                geometry = point
                setIcon(
                    QuestStopImageProvider(
                        context = context,
                        number = index + 1,
                        completed = (stopScores[stop.id] ?: 0) > 0,
                        selected = index == selectedStopIndex
                    )
                )
                userData = index
                addTapListener(tapListener)
            }
        }
    }

    LaunchedEffect(stops) {
        val points = stops.map { Point(it.latitude, it.longitude) }
        if (points.isNotEmpty()) {
            mapView.doOnLayout {
                val camera = if (points.size == 1) {
                    CameraPosition(points.first(), STOP_ZOOM, NO_AZIMUTH, NO_TILT)
                } else {
                    map.cameraPosition(Geometry.fromPolyline(Polyline(points))).let {
                        CameraPosition(it.target, it.zoom - FIT_ZOOM_MARGIN, NO_AZIMUTH, NO_TILT)
                    }
                }
                map.move(camera)
            }
        }
    }

    LaunchedEffect(selectedStopIndex, stops) {
        val stop = stops.getOrNull(selectedStopIndex) ?: return@LaunchedEffect
        map.move(
            CameraPosition(Point(stop.latitude, stop.longitude), STOP_ZOOM, NO_AZIMUTH, NO_TILT),
            Animation(Animation.Type.SMOOTH, CAMERA_ANIMATION_SECONDS),
            null
        )
    }

    AndroidView(factory = { mapView }, modifier = modifier)
}

private const val ROUTE_STROKE_WIDTH = 4f
private const val STOP_ZOOM = 18.5f
private const val FIT_ZOOM_MARGIN = 0.5f
private const val CAMERA_ANIMATION_SECONDS = 0.4f
private const val NO_AZIMUTH = 0f
private const val NO_TILT = 0f
