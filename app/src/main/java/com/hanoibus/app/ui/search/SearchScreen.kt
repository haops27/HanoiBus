package com.hanoibus.app.ui.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hanoibus.app.data.local.entity.StopEntity
import com.hanoibus.app.domain.RouteOption
import com.hanoibus.app.ui.theme.BackgroundLight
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

@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    onNavigateBack: () -> Unit,
    onSelectRouteOption: (RouteOption) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val focusManager = LocalFocusManager.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .statusBarsPadding()
    ) {
        // Top App Bar
        Surface(
            color = SurfaceWhite,
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Quay lại",
                        tint = TextPrimary
                    )
                }
                Text(
                    text = "Tra cứu tuyến xe",
                    style = MaterialTheme.typography.titleLarge.copy(color = TextPrimary)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Origin / Destination Input Card with Swap button
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = BorderStroke(1.dp, BorderLight),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StopInputRow(
                            label = "Điểm đi",
                            value = uiState.originQuery,
                            placeholder = "Nhập trạm đi (VD: Nhổn)",
                            dotColor = SuccessGreen,
                            isDestination = false,
                            onValueChange = viewModel::onOriginQueryChange,
                            onFocus = { viewModel.onFieldFocused(SearchFieldFocus.ORIGIN) },
                            onClear = { viewModel.onOriginQueryChange("") },
                            imeAction = ImeAction.Next,
                            onImeAction = { }
                        )
                        HorizontalDivider(color = Color(0xFFEEF2F6))
                        StopInputRow(
                            label = "Điểm đến",
                            value = uiState.destQuery,
                            placeholder = "Nhập trạm đến (VD: Mỹ Đình)",
                            dotColor = DangerRed,
                            isDestination = true,
                            onValueChange = viewModel::onDestQueryChange,
                            onFocus = { viewModel.onFieldFocused(SearchFieldFocus.DESTINATION) },
                            onClear = { viewModel.onDestQueryChange("") },
                            imeAction = ImeAction.Search,
                            onImeAction = {
                                focusManager.clearFocus()
                                viewModel.performSearch()
                            }
                        )
                    }

                    // Swap button ⇅
                    Surface(
                        onClick = {
                            focusManager.clearFocus()
                            viewModel.swapPoints()
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = LightSurfaceTint,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.SwapVert,
                                contentDescription = "Đảo chiều điểm đi và điểm đến",
                                tint = PrimaryBlue,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            // Autocomplete Suggestions Dropdown
            if (uiState.focusedField != SearchFieldFocus.NONE && uiState.suggestions.isNotEmpty()) {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    border = BorderStroke(1.dp, BorderLight),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        uiState.suggestions.forEachIndexed { index, stop ->
                            SuggestionRow(
                                stop = stop,
                                onClick = {
                                    focusManager.clearFocus()
                                    viewModel.selectSuggestion(stop)
                                }
                            )
                            if (index < uiState.suggestions.lastIndex) {
                                HorizontalDivider(color = Color(0xFFF1F5F9))
                            }
                        }
                    }
                }
            }

            // Search CTA Button
            Button(
                onClick = {
                    focusManager.clearFocus()
                    viewModel.performSearch()
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(
                    text = "Tìm kiếm",
                    style = MaterialTheme.typography.titleMedium.copy(color = Color.White)
                )
            }

            // Results Section
            when (val res = uiState.resultsState) {
                SearchResultsState.Idle -> {
                    QuickSearchPresets(
                        onPick = { from, to ->
                            focusManager.clearFocus()
                            viewModel.applyQuickQuery(from, to)
                        }
                    )
                }

                SearchResultsState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(color = PrimaryBlue)
                            Text(
                                text = "Đang tìm tuyến xe phù hợp...",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                is SearchResultsState.ValidationError -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = DangerSurface,
                        border = BorderStroke(1.dp, Color(0xFFFFCDD2)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = DangerRed
                            )
                            Text(
                                text = res.message,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = DangerRed,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                        }
                    }
                    QuickSearchPresets(
                        onPick = { from, to ->
                            focusManager.clearFocus()
                            viewModel.applyQuickQuery(from, to)
                        }
                    )
                }

                is SearchResultsState.Empty -> {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .background(LightSurfaceTint, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SearchOff,
                                    contentDescription = null,
                                    tint = PrimaryBlue,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Text(
                                text = "Không tìm thấy lộ trình",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = res.message,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    QuickSearchPresets(
                        onPick = { from, to ->
                            focusManager.clearFocus()
                            viewModel.applyQuickQuery(from, to)
                        }
                    )
                }

                is SearchResultsState.Success -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Kết quả phù hợp",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "${res.options.size} gợi ý",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        itemsIndexed(res.options) { index, option ->
                            RouteResultCard(
                                option = option,
                                isFastestDirect = index == 0 && option.isDirect,
                                onClick = { onSelectRouteOption(option) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StopInputRow(
    label: String,
    value: String,
    placeholder: String,
    dotColor: Color,
    isDestination: Boolean,
    onValueChange: (String) -> Unit,
    onFocus: () -> Unit,
    onClear: () -> Unit,
    imeAction: ImeAction,
    onImeAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (isDestination) {
            Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = null,
                tint = dotColor,
                modifier = Modifier.size(20.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .background(dotColor.copy(alpha = 0.2f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(dotColor, CircleShape)
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 11.sp,
                    color = TextSecondary
                )
            )
            Box(modifier = Modifier.fillMaxWidth()) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyLarge.copy(color = Color(0xFF94A3B8))
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    ),
                    cursorBrush = SolidColor(PrimaryBlue),
                    keyboardOptions = KeyboardOptions(imeAction = imeAction),
                    keyboardActions = KeyboardActions(
                        onSearch = { onImeAction() },
                        onDone = { onImeAction() }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focusState ->
                            if (focusState.isFocused) onFocus()
                        }
                )
            }
        }

        if (value.isNotEmpty()) {
            IconButton(
                onClick = onClear,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Xóa",
                    tint = Color(0xFF94A3B8),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun SuggestionRow(
    stop: StopEntity,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Default.LocationOn,
            contentDescription = null,
            tint = PrimaryBlue,
            modifier = Modifier.size(18.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stop.name,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stop.address,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RouteResultCard(
    option: RouteOption,
    isFastestDirect: Boolean,
    onClick: () -> Unit
) {
    val isTransfer = !option.isDirect
    val iconBg = if (isTransfer) WarningSurface else LightSurfaceTint
    val iconTint = if (isTransfer) Color(0xFFE68A00) else PrimaryBlue
    val badgeBg = when {
        isTransfer -> WarningSurface
        isFastestDirect -> SuccessSurface
        else -> LightSurfaceTint
    }
    val badgeFg = when {
        isTransfer -> Color(0xFFB26A00)
        isFastestDirect -> SuccessGreen
        else -> PrimaryBlue
    }
    val badgeLabel = when {
        isTransfer -> "Chuyển 1 tuyến"
        isFastestDirect -> "Nhanh nhất"
        else -> "Đi thẳng"
    }

    val routeSummaryPath = if (option.isDirect) {
        val leg = option.legs.first()
        "${leg.fromStop.name} → ${leg.toStop.name}"
    } else {
        val first = option.legs.first()
        val last = option.legs.last()
        val transferName = option.transferStop?.name ?: first.toStop.name
        "${first.fromStop.name} → $transferName → ${last.toStop.name}"
    }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, BorderLight),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(iconBg, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isTransfer) Icons.Default.SwapHoriz else Icons.Default.DirectionsBus,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = option.summaryRouteCodes,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = badgeBg
                    ) {
                        Text(
                            text = badgeLabel,
                            color = badgeFg,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = routeSummaryPath,
                    style = MaterialTheme.typography.bodyMedium.copy(color = Color(0xFF334E68)),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${FormatUtils.formatDuration(option.totalDurationMin)} · ${FormatUtils.formatDistance(option.totalDistanceKm)} · ${FormatUtils.formatVnd(option.totalFareVnd)}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = PrimaryBlue,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Xem bản đồ",
                tint = Color(0xFF94A3B8)
            )
        }
    }
}

@Composable
private fun QuickSearchPresets(
    onPick: (String, String) -> Unit
) {
    val presets = listOf(
        "Nhổn" to "Mỹ Đình",
        "Nhổn" to "Yên Nghĩa",
        "Cầu Giấy" to "Giáp Bát"
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Gợi ý tra cứu nhanh",
            style = MaterialTheme.typography.titleMedium.copy(color = TextPrimary)
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(presets) { (from, to) ->
                Surface(
                    onClick = { onPick(from, to) },
                    shape = RoundedCornerShape(999.dp),
                    color = SurfaceWhite,
                    border = BorderStroke(1.dp, BorderLight)
                ) {
                    Text(
                        text = "$from → $to",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = PrimaryBlue,
                            fontWeight = FontWeight.SemiBold
                        ),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = LightSurfaceTint.copy(alpha = 0.7f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = PrimaryBlue,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Hỗ trợ tìm trạm không dấu tiếng Việt (VD: \"nhon\", \"my dinh\") và tự động gợi ý chuyển 1 tuyến tại điểm trung chuyển.",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = PrimaryBlue,
                        lineHeight = 16.sp
                    )
                )
            }
        }
    }
}
