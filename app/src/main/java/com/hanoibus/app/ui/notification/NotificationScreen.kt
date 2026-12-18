package com.hanoibus.app.ui.notification

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hanoibus.app.data.local.entity.NotificationEntity
import com.hanoibus.app.ui.theme.BackgroundLight
import com.hanoibus.app.ui.theme.DangerRed
import com.hanoibus.app.ui.theme.PrimaryBlue
import com.hanoibus.app.ui.theme.SurfaceWhite
import com.hanoibus.app.ui.theme.WarningAccent
import com.hanoibus.app.ui.theme.WarningSurface

@Composable
fun NotificationScreen(
    notifications: List<NotificationEntity>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .padding(16.dp)
    ) {
        Text(
            text = "Thông báo hành trình",
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(modifier = Modifier.height(12.dp))

        if (notifications.isEmpty()) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Chưa có thông báo nào.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(20.dp)
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(notifications, key = { it.notifId }) { notif ->
                    val (bgColor, icon, tint) = when (notif.category) {
                        NotificationEntity.CATEGORY_ARRIVING -> Triple(
                            WarningSurface,
                            Icons.Default.DirectionsBus,
                            WarningAccent
                        )
                        NotificationEntity.CATEGORY_TRANSFER -> Triple(
                            SurfaceWhite,
                            Icons.Default.SwapHoriz,
                            PrimaryBlue
                        )
                        else -> Triple(
                            SurfaceWhite,
                            Icons.Default.Warning,
                            DangerRed
                        )
                    }
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = bgColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(imageVector = icon, contentDescription = null, tint = tint)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = notif.title,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = notif.body,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
