package com.hanoibus.app.ui.home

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hanoibus.app.data.local.entity.TransitCardEntity
import com.hanoibus.app.ui.theme.AccentBlue
import com.hanoibus.app.ui.theme.BackgroundLight
import com.hanoibus.app.ui.theme.BorderLight
import com.hanoibus.app.ui.theme.DangerRed
import com.hanoibus.app.ui.theme.LightSurfaceTint
import com.hanoibus.app.ui.theme.PrimaryBlue
import com.hanoibus.app.ui.theme.SuccessGreen
import com.hanoibus.app.ui.theme.SurfaceWhite
import com.hanoibus.app.ui.theme.TextPrimary
import com.hanoibus.app.ui.theme.TextSecondary
import com.hanoibus.app.ui.theme.WarningSurface
import com.hanoibus.app.util.FormatUtils

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onOpenSearch: () -> Unit,
    onOpenRecentTrip: () -> Unit,
    onOpenNotificationsTab: () -> Unit,
    onOpenCard: () -> Unit,
    onOpenTopUp: () -> Unit,
    onOpenTripHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val balanceText = uiState.card?.let { FormatUtils.formatVnd(it.balanceVnd) } ?: "85.000đ"
    val isCardLocked = uiState.card?.status == TransitCardEntity.STATUS_LOCKED
    val greetingName = uiState.user?.fullName?.substringAfterLast(" ")?.takeIf { it.isNotBlank() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .verticalScroll(rememberScrollState())
    ) {
        // White Top Header matching Figma SCR-02
        Surface(
            color = SurfaceWhite,
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(PrimaryBlue, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.DirectionsBus,
                            contentDescription = "HanoiBus",
                            tint = Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "HanoiBus",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = PrimaryBlue,
                                fontSize = 20.sp
                            )
                        )
                        if (greetingName != null) {
                            Text(
                                text = "Xin chào, $greetingName",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }

                // Notification bell with red badge
                Surface(
                    onClick = onOpenNotificationsTab,
                    shape = CircleShape,
                    color = Color(0xFFF0F5FF),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "Thông báo",
                            tint = PrimaryBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        if (uiState.unreadNotificationsCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-6).dp, y = 6.dp)
                                    .size(16.dp)
                                    .background(DangerRed, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (uiState.unreadNotificationsCount > 9) "9+" else uiState.unreadNotificationsCount.toString(),
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Banner (Gradient Blue)
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(PrimaryBlue, Color(0xFF42A5F5))
                            )
                        )
                        .padding(horizontal = 18.dp, vertical = 18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White.copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = "Hà Nội · ${if (uiState.routeCount > 0) uiState.routeCount else 6} tuyến trọng điểm",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = "Di chuyển thông minh\nmọi hành trình",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 23.sp
                                )
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isCardLocked) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = Color(0xFFFFCDD2),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Text(
                                    text = if (isCardLocked) {
                                        "Thẻ HANOI đang tạm khóa · $balanceText"
                                    } else {
                                        "Số dư thẻ HANOI: $balanceText"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = LightSurfaceTint,
                                        fontSize = 12.sp
                                    )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .background(Color.White.copy(alpha = 0.18f), RoundedCornerShape(18.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.DirectionsBus,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                    }
                }
            }

            // Quick Search Bar -> SCR-03
            Surface(
                onClick = onOpenSearch,
                shape = RoundedCornerShape(14.dp),
                color = SurfaceWhite,
                shadowElevation = 2.dp,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = PrimaryBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Tìm điểm đi, điểm đến...",
                            style = MaterialTheme.typography.bodyLarge.copy(color = TextSecondary)
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = Color(0xFF90A4AE),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // 2x2 Feature Shortcuts Grid (Brief Phụ lục 2 & Figma)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HomeShortcutTile(
                        title = "Tra cứu tuyến xe",
                        subtitle = "Đi thẳng & chuyển tuyến",
                        icon = Icons.Default.DirectionsBus,
                        iconBg = PrimaryBlue,
                        cardTint = Color(0xFFEBF4FF),
                        onClick = onOpenSearch,
                        modifier = Modifier.weight(1f)
                    )
                    HomeShortcutTile(
                        title = "Thẻ giao thông",
                        subtitle = if (isCardLocked) "Đang tạm khóa" else "Số dư $balanceText",
                        icon = Icons.Default.CreditCard,
                        iconBg = SuccessGreen,
                        cardTint = Color(0xFFE8F7EE),
                        onClick = onOpenCard,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HomeShortcutTile(
                        title = "Nạp tiền",
                        subtitle = "Qua mã QR nhanh",
                        icon = Icons.Default.QrCode2,
                        iconBg = Color(0xFFE68A00),
                        cardTint = WarningSurface,
                        onClick = onOpenTopUp,
                        modifier = Modifier.weight(1f)
                    )
                    HomeShortcutTile(
                        title = "Lịch sử hành trình",
                        subtitle = if (uiState.tripCount > 0) "${uiState.tripCount} chuyến đã đi" else "Chưa có chuyến đi",
                        icon = Icons.Default.History,
                        iconBg = Color(0xFF5E35B1),
                        cardTint = Color(0xFFF2ECFF),
                        onClick = onOpenTripHistory,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Recent / Suggested Trip Quick Card
            uiState.recentTrip?.let { recent ->
                Surface(
                    onClick = onOpenRecentTrip,
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceWhite,
                    border = BorderStroke(1.dp, BorderLight),
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .background(LightSurfaceTint, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = recent.routeCode,
                                    color = PrimaryBlue,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (recent.isFromHistory) {
                                        "Chuyến gần đây · ${FormatUtils.formatRouteCode(recent.routeCode)}"
                                    } else {
                                        "Gợi ý nhanh · ${FormatUtils.formatRouteCode(recent.routeCode)}"
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextPrimary
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${recent.originName} → ${recent.destName} · ${FormatUtils.formatDuration(recent.durationMin)} · ${FormatUtils.formatVnd(recent.fareVnd)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Xem trên bản đồ",
                            tint = AccentBlue
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeShortcutTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBg: Color,
    cardTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardTint),
        border = BorderStroke(1.5.dp, Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(iconBg, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                ),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = TextSecondary,
                    fontSize = 11.sp
                ),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
