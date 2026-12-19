package com.hanoibus.app.ui.map

import android.Manifest
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.hanoibus.app.data.local.entity.TransitCardEntity
import com.hanoibus.app.ui.theme.BorderLight
import com.hanoibus.app.ui.theme.DangerRed
import com.hanoibus.app.ui.theme.DangerSurface
import com.hanoibus.app.ui.theme.LightSurfaceTint
import com.hanoibus.app.ui.theme.PrimaryBlue
import com.hanoibus.app.ui.theme.SuccessGreen
import com.hanoibus.app.ui.theme.SuccessSurface
import com.hanoibus.app.ui.theme.SurfaceWhite
import com.hanoibus.app.ui.theme.TextPrimary
import com.hanoibus.app.ui.theme.TextSecondary
import com.hanoibus.app.ui.theme.WarningSurface
import com.hanoibus.app.util.FormatUtils
import com.hanoibus.app.util.LocalNotificationHelper
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

@Composable
fun MapScreen(
    viewModel: MapViewModel,
    isDatabaseReady: Boolean,
    onOpenSearch: () -> Unit,
    onOpenDetail: (routeId: String, directionId: Int) -> Unit,
    onOpenTopUp: () -> Unit,
    onOpenTripHistory: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsState()

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { }
    )

    LaunchedEffect(isDatabaseReady) {
        if (isDatabaseReady) {
            viewModel.onDatabaseReady()
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.localNotificationEvents.collect { event ->
            LocalNotificationHelper.showNotification(
                context = context,
                title = event.title,
                body = event.body
            )
        }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (msg != null) {
            onShowMessage(msg)
            viewModel.consumeSnackbar()
        }
    }

    val defaultCenter = remember { GeoPoint(21.0365, 105.7800) }
    val originIcon = remember(context) { createCircleMarker(context, "#2E7D32", 18) }
    val destIcon = remember(context) { createCircleMarker(context, "#D32F2F", 18) }
    val transferIcon = remember(context) { createCircleMarker(context, "#E68A00", 17) }
    val stopIcon = remember(context) { createCircleMarker(context, "#1565C0", 11) }
    val busIcon = remember(context) { createBusMarker(context) }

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

    fun fitToRoute(view: MapView, data: List<LegMapRenderData>) {
        val allGeoPoints = data.flatMap { legData ->
            legData.polylinePoints.map { GeoPoint(it.lat, it.lng) } +
                legData.leg.stopsInLeg.map { GeoPoint(it.lat, it.lng) }
        }
        if (allGeoPoints.size >= 2) {
            val box = BoundingBox.fromGeoPoints(allGeoPoints)
            view.post {
                runCatching {
                    view.zoomToBoundingBox(box, true, 120)
                }.onFailure {
                    view.controller.setCenter(allGeoPoints.first())
                    view.controller.setZoom(13.5)
                }
            }
        } else if (allGeoPoints.size == 1) {
            view.post {
                view.controller.animateTo(allGeoPoints.first())
                view.controller.setZoom(14.0)
            }
        } else {
            view.post {
                view.controller.animateTo(defaultCenter)
                view.controller.setZoom(13.0)
            }
        }
    }

    LaunchedEffect(uiState.legRenderData) {
        if (uiState.legRenderData.isNotEmpty() && !uiState.simulation.isActive) {
            fitToRoute(mapView, uiState.legRenderData)
        }
    }

    // Gently pan map to follow the simulated moving bus
    val activeStep = uiState.simulation.currentStep
    LaunchedEffect(uiState.simulation.currentStepIndex, uiState.simulation.status) {
        if (uiState.simulation.isActive && activeStep != null) {
            mapView.controller.animateTo(GeoPoint(activeStep.stop.lat, activeStep.stop.lng))
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            factory = { mapView },
            update = { view ->
                view.overlays.clear()

                val originId = uiState.originStop?.stopId
                val destId = uiState.destinationStop?.stopId
                val transferId = uiState.transferStop?.stopId

                // Draw polylines (Leg 1: Primary Blue, Leg 2: Amber/Orange)
                uiState.legRenderData.forEach { legData ->
                    val geoPoints = legData.polylinePoints.map { GeoPoint(it.lat, it.lng) }
                    if (geoPoints.size >= 2) {
                        val line = Polyline(view).apply {
                            setPoints(geoPoints)
                            outlinePaint.color = if (legData.legIndex == 0) {
                                AndroidColor.parseColor("#1565C0")
                            } else {
                                AndroidColor.parseColor("#E68A00")
                            }
                            outlinePaint.strokeWidth = 11f
                        }
                        view.overlays.add(line)
                    }
                }

                // Draw unique stop markers
                val addedStopIds = mutableSetOf<String>()
                uiState.legRenderData.forEach { legData ->
                    legData.leg.stopsInLeg.forEach { stop ->
                        if (!addedStopIds.add(stop.stopId)) return@forEach
                        val (markerIcon, roleLabel) = when (stop.stopId) {
                            originId -> originIcon to "Điểm đi"
                            destId -> destIcon to "Điểm đến"
                            transferId -> transferIcon to "Trạm trung chuyển"
                            else -> stopIcon to "Trạm dừng · Tuyến ${legData.leg.route.code}"
                        }
                        val marker = Marker(view).apply {
                            position = GeoPoint(stop.lat, stop.lng)
                            title = stop.name
                            snippet = roleLabel
                            icon = markerIcon
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        }
                        view.overlays.add(marker)
                    }
                }

                // Moving bus marker during active Demo Mode simulation
                val busStop = uiState.simulation.currentStep?.stop
                if (uiState.simulation.isActive && busStop != null) {
                    val busMarker = Marker(view).apply {
                        position = GeoPoint(busStop.lat, busStop.lng)
                        title = "Xe buýt Tuyến ${uiState.simulation.currentStep?.routeCode}"
                        snippet = "Đang qua: ${busStop.name}"
                        icon = busIcon
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    }
                    view.overlays.add(busMarker)
                }

                view.invalidate()
            },
            modifier = Modifier.fillMaxSize()
        )

        // Top Floating Header Pill OR Live Simulation HUD
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!uiState.simulation.isActive) {
                Surface(
                    onClick = onOpenSearch,
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceWhite,
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = PrimaryBlue,
                                modifier = Modifier.size(20.dp)
                            )
                            val label = uiState.routeOption?.let { opt ->
                                val from = opt.legs.first().fromStop.name
                                val to = opt.legs.last().toStop.name
                                "$from → $to"
                            } ?: "Chọn điểm đi, điểm đến..."
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = LightSurfaceTint
                        ) {
                            Text(
                                text = "Đổi tuyến",
                                color = PrimaryBlue,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            } else {
                // Live Demo Mode HUD Card
                val cur = uiState.simulation.currentStep
                val next = uiState.simulation.nextStep
                val isPaused = uiState.simulation.status == SimulationStatus.PAUSED
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceWhite,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.dp, if (isPaused) BorderLight else Color(0xFF90CAF9)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(
                                    if (isPaused) Color(0xFFE2E8F0) else PrimaryBlue,
                                    RoundedCornerShape(10.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.DirectionsBus,
                                contentDescription = null,
                                tint = if (isPaused) TextSecondary else Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = if (isPaused) {
                                    "Tạm dừng · Tuyến ${cur?.routeCode ?: ""}"
                                } else {
                                    "Demo Mode · Tuyến ${cur?.routeCode ?: ""} · Còn ${cur?.remainingStops ?: 0} trạm"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (isPaused) TextSecondary else PrimaryBlue,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = if (next != null) {
                                    "Đang qua: ${cur?.stop?.name} → ${next.stop.name}"
                                } else {
                                    "Đã đến: ${cur?.stop?.name}"
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = SuccessSurface
                        ) {
                            Text(
                                text = "≈ ${cur?.remainingMinutes ?: 0}p",
                                color = SuccessGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // In-App Floating Alert Banner (ARRIVING / TRANSFER)
            val banner = uiState.simulation.alertBanner
            AnimatedVisibility(
                visible = banner != null,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut()
            ) {
                if (banner != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (banner.isWarning) WarningSurface else LightSurfaceTint,
                        shadowElevation = 6.dp,
                        border = BorderStroke(
                            1.dp,
                            if (banner.isWarning) Color(0xFFFFE082) else Color(0xFF90CAF9)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (banner.isWarning) Icons.Default.DirectionsBus else Icons.Default.SwapHoriz,
                                contentDescription = null,
                                tint = if (banner.isWarning) Color(0xFFB26A00) else PrimaryBlue
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = banner.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = if (banner.isWarning) Color(0xFF92400E) else PrimaryBlue
                                    )
                                )
                                Text(
                                    text = banner.body,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = TextPrimary,
                                        fontSize = 11.sp
                                    )
                                )
                            }
                            IconButton(
                                onClick = viewModel::dismissAlertBanner,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Đóng",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Loading indicator
        if (uiState.isLoading) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SurfaceWhite.copy(alpha = 0.94f),
                shadowElevation = 4.dp,
                modifier = Modifier.align(Alignment.Center)
            ) {
                CircularProgressIndicator(
                    color = PrimaryBlue,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        // Re-center FAB
        FloatingActionButton(
            onClick = { fitToRoute(mapView, uiState.legRenderData) },
            containerColor = SurfaceWhite,
            contentColor = PrimaryBlue,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 196.dp)
        ) {
            Icon(imageVector = Icons.Default.MyLocation, contentDescription = "Định vị lại lộ trình")
        }

        // Bottom Summary Sheet (Brief Phụ lục 4 & Figma)
        uiState.routeOption?.let { option ->
            val firstLeg = option.legs.first()
            val isTransfer = !option.isDirect
            val sim = uiState.simulation

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(
                                        if (isTransfer) WarningSurface else LightSurfaceTint,
                                        RoundedCornerShape(12.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isTransfer) Icons.Default.SwapHoriz else Icons.Default.DirectionsBus,
                                    contentDescription = null,
                                    tint = if (isTransfer) Color(0xFFE68A00) else PrimaryBlue,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = option.summaryRouteCodes,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${FormatUtils.formatDuration(option.totalDurationMin, approximate = false)} · ${FormatUtils.formatDistance(option.totalDistanceKm)} · Vé ${FormatUtils.formatVnd(option.totalFareVnd)}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                    color = TextSecondary
                                )
                            }
                        }

                        if (sim.isActive && sim.paidWithCard) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = SuccessSurface
                            ) {
                                Text(
                                    text = "Đã trừ ${FormatUtils.formatVnd(sim.farePaidVnd)}",
                                    color = SuccessGreen,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        } else if (isTransfer && option.transferStop != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = WarningSurface
                            ) {
                                Text(
                                    text = "Đổi tại ${option.transferStop.name.removePrefix("Bến xe ")}",
                                    color = Color(0xFFB26A00),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = SuccessSurface
                            ) {
                                Text(
                                    text = "Đi thẳng",
                                    color = SuccessGreen,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    if (!sim.isActive) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onOpenDetail(firstLeg.route.routeId, firstLeg.directionId) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LightSurfaceTint,
                                    contentColor = PrimaryBlue
                                ),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                            ) {
                                Text(
                                    text = "Xem chi tiết",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Button(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !LocalNotificationHelper.hasNotificationPermission(context)
                                    ) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    viewModel.requestStartJourney()
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PrimaryBlue,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1.15f)
                                    .height(46.dp)
                            ) {
                                Text(
                                    text = "Bắt đầu hành trình",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else {
                        // Active Demo Mode controls: Pause/Resume & End early
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val isPaused = sim.status == SimulationStatus.PAUSED
                            Button(
                                onClick = viewModel::togglePauseSimulation,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LightSurfaceTint,
                                    contentColor = PrimaryBlue
                                ),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isPaused) "Tiếp tục" else "Tạm dừng",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                            }

                            Button(
                                onClick = { viewModel.stopSimulation(silent = false) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DangerSurface,
                                    contentColor = DangerRed
                                ),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Stop,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Kết thúc sớm",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Start Journey Payment Choice Dialog
        if (uiState.showStartDialog && uiState.routeOption != null) {
            val opt = uiState.routeOption!!
            val card = uiState.activeCard
            val cardLocked = card?.status == TransitCardEntity.STATUS_LOCKED

            AlertDialog(
                onDismissRequest = viewModel::dismissStartDialog,
                title = {
                    Text(
                        text = "Bắt đầu hành trình",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "${opt.summaryRouteCodes} · Vé ${FormatUtils.formatVnd(opt.totalFareVnd)}",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = PrimaryBlue
                            )
                        )
                        if (card != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (cardLocked) DangerSurface else LightSurfaceTint,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CreditCard,
                                        contentDescription = null,
                                        tint = if (cardLocked) DangerRed else PrimaryBlue
                                    )
                                    Column {
                                        Text(
                                            text = "Thẻ HANOI · ${card.cardNumber}",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                color = TextPrimary
                                            )
                                        )
                                        Text(
                                            text = if (cardLocked) {
                                                "Thẻ đang bị khóa"
                                            } else {
                                                "Số dư hiện tại: ${FormatUtils.formatVnd(card.balanceVnd)}"
                                            },
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                color = if (cardLocked) DangerRed else SuccessGreen
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        if (uiState.paymentErrorMessage != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = DangerSurface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ErrorOutline,
                                        contentDescription = null,
                                        tint = DangerRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = uiState.paymentErrorMessage!!,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = DangerRed,
                                            fontWeight = FontWeight.Medium
                                        )
                                    )
                                }
                            }
                        }

                        Text(
                            text = "Bạn muốn thanh toán vé bằng thẻ HANOI hay chỉ chạy mô phỏng chỉ đường?",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                },
                confirmButton = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = viewModel::startWithCardPayment,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Thanh toán thẻ (-${FormatUtils.formatVnd(opt.totalFareVnd)})",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (uiState.showInsufficientBalanceAction) {
                            Button(
                                onClick = {
                                    viewModel.dismissStartDialog()
                                    onOpenTopUp()
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Nạp tiền QR ngay",
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = viewModel::startWithoutPayment,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Bỏ qua thanh toán (Chỉ xem)")
                        }
                        TextButton(
                            onClick = viewModel::dismissStartDialog,
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("Đóng")
                        }
                    }
                }
            )
        }

        // Trip Completed Dialog
        if (uiState.showCompletedDialog && uiState.routeOption != null) {
            val opt = uiState.routeOption!!
            AlertDialog(
                onDismissRequest = viewModel::dismissCompletedDialog,
                icon = {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = SuccessGreen,
                        modifier = Modifier.size(40.dp)
                    )
                },
                title = {
                    Text(
                        text = "Hoàn tất hành trình!",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                text = {
                    val destName = opt.legs.last().toStop.name
                    val fareText = if (uiState.simulation.farePaidVnd > 0) {
                        FormatUtils.formatVnd(uiState.simulation.farePaidVnd)
                    } else {
                        "0đ (Không thanh toán thẻ)"
                    }
                    Text(
                        text = "Bạn đã đến $destName trên ${opt.summaryRouteCodes}.\nChi phí vé: $fareText.\nChuyến đi đã được lưu vào Lịch sử hành trình.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.dismissCompletedDialog()
                            onOpenTripHistory()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Xem lịch sử", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(onClick = viewModel::dismissCompletedDialog) {
                        Text("Đóng")
                    }
                }
            )
        }

        // Error card if route failed to load
        uiState.errorMessage?.let { msg ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SurfaceWhite,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}

private fun createCircleMarker(context: Context, hexColor: String, sizeDp: Int): BitmapDrawable {
    val density = context.resources.displayMetrics.density
    val sizePx = (sizeDp * density).toInt().coerceAtLeast(16)
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f
    val radius = sizePx / 2f - 2f * density

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor(hexColor)
        style = Paint.Style.FILL
    }
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 2.5f * density
    }
    canvas.drawCircle(cx, cy, radius, fillPaint)
    canvas.drawCircle(cx, cy, radius, strokePaint)
    return BitmapDrawable(context.resources, bitmap)
}

private fun createBusMarker(context: Context): BitmapDrawable {
    val density = context.resources.displayMetrics.density
    val sizePx = (36 * density).toInt().coerceAtLeast(48)
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f

    // Outer glow halo
    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(65, 30, 136, 229)
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, cy, sizePx / 2f - 1f, haloPaint)

    // Primary blue circle
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#1565C0")
        style = Paint.Style.FILL
    }
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 2.5f * density
    }
    val innerRadius = sizePx * 0.36f
    canvas.drawCircle(cx, cy, innerRadius, bgPaint)
    canvas.drawCircle(cx, cy, innerRadius, strokePaint)

    // Minimalist white bus glyph inside marker
    val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        style = Paint.Style.FILL
    }
    val bodyW = innerRadius * 1.15f
    val bodyH = innerRadius * 1.05f
    val rect = RectF(cx - bodyW / 2f, cy - bodyH / 2f, cx + bodyW / 2f, cy + bodyH / 2f)
    canvas.drawRoundRect(rect, 3f * density, 3f * density, whitePaint)

    val windowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#1565C0")
        style = Paint.Style.FILL
    }
    val winRect = RectF(
        rect.left + 2f * density,
        rect.top + 2f * density,
        rect.right - 2f * density,
        rect.centerY() + 0.5f * density
    )
    canvas.drawRoundRect(winRect, 1.2f * density, 1.2f * density, windowPaint)

    val wheelY = rect.bottom - 2.3f * density
    canvas.drawCircle(rect.left + 3.2f * density, wheelY, 1.4f * density, windowPaint)
    canvas.drawCircle(rect.right - 3.2f * density, wheelY, 1.4f * density, windowPaint)

    return BitmapDrawable(context.resources, bitmap)
}
