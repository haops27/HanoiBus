package com.hanoibus.app.ui.notification

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hanoibus.app.data.local.entity.NotificationEntity
import com.hanoibus.app.ui.theme.BackgroundLight
import com.hanoibus.app.ui.theme.BorderLight
import com.hanoibus.app.ui.theme.DangerRed
import com.hanoibus.app.ui.theme.DangerSurface
import com.hanoibus.app.ui.theme.LightSurfaceTint
import com.hanoibus.app.ui.theme.PrimaryBlue
import com.hanoibus.app.ui.theme.SurfaceWhite
import com.hanoibus.app.ui.theme.TextPrimary
import com.hanoibus.app.ui.theme.TextSecondary
import com.hanoibus.app.ui.theme.WarningSurface
import com.hanoibus.app.util.FormatUtils
import com.hanoibus.app.util.LocalNotificationHelper

@Composable
fun NotificationScreen(
    viewModel: NotificationViewModel,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val notifications by viewModel.notifications.collectAsState()

    LaunchedEffect(viewModel) {
        viewModel.alertTrigger.collect { alert ->
            LocalNotificationHelper.showNotification(
                context = context,
                title = alert.title,
                body = alert.body
            )
            onShowMessage("Đã giả lập cảnh báo: Tuyến 57 đang chậm 5 phút")
        }
    }

    val unreadList = notifications.filter { !it.isRead }
    val readList = notifications.filter { it.isRead }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundLight)
    ) {
        // White Top Bar matching Figma SCR-06
        Surface(
            color = SurfaceWhite,
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Thông báo hành trình",
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                )

                Surface(
                    onClick = viewModel::triggerTrafficSimulation,
                    shape = RoundedCornerShape(8.dp),
                    color = DangerSurface,
                    border = BorderStroke(1.dp, Color(0xFFFFCDD2))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = DangerRed,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Giả lập sự cố",
                            color = DangerRed,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        if (notifications.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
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
                                imageVector = Icons.Default.NotificationsNone,
                                contentDescription = null,
                                tint = PrimaryBlue,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Text(
                            text = "Chưa có thông báo nào",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Thông báo sắp đến điểm xuống, gợi ý chuyển tuyến và cảnh báo giao thông sẽ hiển thị tại đây.",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (unreadList.isNotEmpty()) {
                    item(key = "header_unread") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Mới nhất (${unreadList.size})",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = TextSecondary
                                )
                            )
                            TextButton(onClick = viewModel::markAllAsRead) {
                                Text(
                                    text = "Đọc tất cả",
                                    color = PrimaryBlue,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    items(unreadList, key = { it.notifId }) { notif ->
                        NotificationItemCard(
                            notif = notif,
                            onClick = { viewModel.markAsRead(notif.notifId) }
                        )
                    }
                }

                if (readList.isNotEmpty()) {
                    item(key = "header_read") {
                        Text(
                            text = "Trước đó (Đã đọc)",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF8E9BAE)
                            ),
                            modifier = Modifier.padding(top = if (unreadList.isNotEmpty()) 6.dp else 0.dp)
                        )
                    }

                    items(readList, key = { it.notifId }) { notif ->
                        NotificationItemCard(
                            notif = notif,
                            onClick = { }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationItemCard(
    notif: NotificationEntity,
    onClick: () -> Unit
) {
    val (bgColor, borderColor, iconBg, icon, tint) = when (notif.category) {
        NotificationEntity.CATEGORY_ARRIVING -> NotificationStyle(
            bgColor = if (notif.isRead) SurfaceWhite else WarningSurface,
            borderColor = if (notif.isRead) BorderLight else Color(0xFFFFE082),
            iconBg = Color(0xFFFFE8A3),
            icon = Icons.Default.DirectionsBus,
            tint = Color(0xFFB26A00)
        )
        NotificationEntity.CATEGORY_TRANSFER -> NotificationStyle(
            bgColor = SurfaceWhite,
            borderColor = BorderLight,
            iconBg = LightSurfaceTint,
            icon = Icons.Default.SwapHoriz,
            tint = PrimaryBlue
        )
        else -> NotificationStyle(
            bgColor = if (notif.isRead) SurfaceWhite else Color(0xFFFFF5F5),
            borderColor = if (notif.isRead) BorderLight else Color(0xFFFFCDD2),
            iconBg = DangerSurface,
            icon = Icons.Default.Warning,
            tint = DangerRed
        )
    }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (notif.isRead) 0.dp else 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(iconBg, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = notif.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    if (!notif.isRead) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(PrimaryBlue, CircleShape)
                        )
                    }
                }
                Text(
                    text = notif.body,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.sp,
                        color = Color(0xFF334E68),
                        lineHeight = 18.sp
                    )
                )
                Text(
                    text = FormatUtils.formatRelativeTime(notif.createdAt),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 11.sp,
                        color = Color(0xFF8E9BAE)
                    )
                )
            }
        }
    }
}

private data class NotificationStyle(
    val bgColor: Color,
    val borderColor: Color,
    val iconBg: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val tint: Color
)
