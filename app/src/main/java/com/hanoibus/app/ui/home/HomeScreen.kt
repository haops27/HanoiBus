package com.hanoibus.app.ui.home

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.History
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hanoibus.app.ui.theme.AccentBlue
import com.hanoibus.app.ui.theme.BackgroundLight
import com.hanoibus.app.ui.theme.LightSurfaceTint
import com.hanoibus.app.ui.theme.PrimaryBlue
import com.hanoibus.app.ui.theme.SuccessGreen
import com.hanoibus.app.ui.theme.SurfaceWhite
import com.hanoibus.app.ui.theme.TextPrimary
import com.hanoibus.app.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    routeCount: Int,
    onOpenMapTab: () -> Unit,
    onOpenNotificationsTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(PrimaryBlue, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.DirectionsBus,
                        contentDescription = "HanoiBus",
                        tint = Color.White
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "HanoiBus",
                        style = MaterialTheme.typography.titleLarge,
                        color = PrimaryBlue
                    )
                    Text(
                        text = "Di chuyển thông minh",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
            Surface(
                onClick = onOpenNotificationsTab,
                shape = RoundedCornerShape(12.dp),
                color = SurfaceWhite,
                tonalElevation = 1.dp
            ) {
                Icon(
                    imageVector = Icons.Default.Notifications,
                    contentDescription = "Thông báo",
                    tint = PrimaryBlue,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        // Banner
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = PrimaryBlue),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Kết nối mọi hành trình Hà Nội",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Đã nạp sẵn $routeCount tuyến buýt chuẩn (32, 29, 21, 57, 01, 34) vào cơ sở dữ liệu SQLite.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.9f)
                )
            }
        }

        // Quick search bar placeholder
        Surface(
            onClick = onOpenMapTab,
            shape = RoundedCornerShape(14.dp),
            color = SurfaceWhite,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = PrimaryBlue
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Tìm điểm đi, điểm đến...",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary
                )
            }
        }

        // 4 shortcut tiles matching Brief image
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ShortcutTile(
                    title = "Tra cứu\ntuyến xe",
                    icon = Icons.Default.DirectionsBus,
                    tint = PrimaryBlue,
                    bgTint = LightSurfaceTint,
                    onClick = onOpenMapTab,
                    modifier = Modifier.weight(1f)
                )
                ShortcutTile(
                    title = "Thẻ giao\nthông",
                    icon = Icons.Default.CreditCard,
                    tint = SuccessGreen,
                    bgTint = Color(0xFFE8F5E9),
                    onClick = {},
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ShortcutTile(
                    title = "Nạp tiền\nQR",
                    icon = Icons.Default.QrCode2,
                    tint = AccentBlue,
                    bgTint = Color(0xFFFFF8E1),
                    onClick = {},
                    modifier = Modifier.weight(1f)
                )
                ShortcutTile(
                    title = "Lịch sử\nhành trình",
                    icon = Icons.Default.History,
                    tint = Color(0xFF5E35B1),
                    bgTint = Color(0xFFEDE7F6),
                    onClick = {},
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Phase 1 readiness badge
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Giai đoạn 1 — Thiết kế & Dữ liệu",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Khung Bottom Navigation 4 tab, Theme HanoiBus, 8+1 bảng SQLite Room và bộ dữ liệu 6 tuyến Hà Nội đã sẵn sàng. Chọn tab Bản đồ để xem thử Tuyến 32 (Nhổn – Mỹ Đình – Giáp Bát).",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
private fun ShortcutTile(
    title: String,
    icon: ImageVector,
    tint: Color,
    bgTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(bgTint, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = tint)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                ),
                minLines = 2
            )
        }
    }
}
