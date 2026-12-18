package com.hanoibus.app.ui.map

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.hanoibus.app.data.local.dao.RouteStopWithInfo
import com.hanoibus.app.data.repository.LatLngPoint
import com.hanoibus.app.data.repository.RouteRepository
import com.hanoibus.app.ui.theme.PrimaryBlue
import com.hanoibus.app.ui.theme.SurfaceWhite
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

@Composable
fun MapScreen(
    routeRepository: RouteRepository,
    isDatabaseReady: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var polylinePoints by remember { mutableStateOf<List<LatLngPoint>>(emptyList()) }
    var stops by remember { mutableStateOf<List<RouteStopWithInfo>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(isDatabaseReady) {
        if (!isDatabaseReady) return@LaunchedEffect
        isLoading = true
        polylinePoints = routeRepository.getPolylinePoints(routeId = "route_32", directionId = 0)
        stops = routeRepository.getRouteStopDetails(routeId = "route_32", directionId = 0)
        isLoading = false
    }

    val defaultCenter = remember { GeoPoint(21.0365, 105.7800) } // Nhổn - Mỹ Đình - Cầu Giấy
    val mapView = remember {
        Configuration.getInstance().userAgentValue = context.packageName
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(13.0)
            controller.setCenter(defaultCenter)
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            factory = { mapView },
            update = { view ->
                view.overlays.clear()

                if (polylinePoints.isNotEmpty()) {
                    val line = Polyline(view).apply {
                        setPoints(polylinePoints.map { GeoPoint(it.lat, it.lng) })
                        outlinePaint.color = AndroidColor.parseColor("#1565C0")
                        outlinePaint.strokeWidth = 10f
                    }
                    view.overlays.add(line)
                }

                stops.forEach { stop ->
                    val marker = Marker(view).apply {
                        position = GeoPoint(stop.lat, stop.lng)
                        title = "${stop.stopSequence}. ${stop.stopName}"
                        snippet = "${stop.estMinutesFromStart} phút · ${stop.estKmFromStart} km"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    }
                    view.overlays.add(marker)
                }
                view.invalidate()
            },
            modifier = Modifier.fillMaxSize()
        )

        if (isLoading) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .background(SurfaceWhite.copy(alpha = 0.9f), RoundedCornerShape(12.dp))
                    .padding(16.dp)
            ) {
                CircularProgressIndicator(color = PrimaryBlue)
            }
        }

        FloatingActionButton(
            onClick = {
                mapView.controller.animateTo(defaultCenter)
                mapView.controller.setZoom(13.0)
            },
            containerColor = SurfaceWhite,
            contentColor = PrimaryBlue,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 112.dp)
        ) {
            Icon(imageVector = Icons.Default.MyLocation, contentDescription = "Định vị lại")
        }

        // Bottom summary card matching Brief Phụ lục 4
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Tuyến 32: Nhổn ↔ Giáp Bát",
                        style = MaterialTheme.typography.titleMedium,
                        color = PrimaryBlue
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Nhổn → Mỹ Đình: ~18 phút · 7.0 km · 7.000đ",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Đang hiển thị ${stops.size} trạm và ${polylinePoints.size} điểm đường phố",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF2E7D32)
                    )
                }
            }
        }
    }
}
