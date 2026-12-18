package com.hanoibus.app.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hanoibus.app.data.local.entity.TransitCardEntity
import com.hanoibus.app.data.local.entity.UserEntity
import com.hanoibus.app.ui.theme.BackgroundLight
import com.hanoibus.app.ui.theme.PrimaryBlue
import com.hanoibus.app.ui.theme.SurfaceWhite
import java.text.NumberFormat
import java.util.Locale

@Composable
fun ProfileScreen(
    demoUser: UserEntity?,
    demoCard: TransitCardEntity?,
    modifier: Modifier = Modifier
) {
    val formatter = NumberFormat.getInstance(Locale.forLanguageTag("vi-VN"))
    val balanceFormatted = demoCard?.let { "${formatter.format(it.balanceVnd)}đ" } ?: "85.000đ"

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Cá nhân & Thẻ giao thông",
            style = MaterialTheme.typography.headlineMedium
        )
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = demoUser?.fullName ?: "Tài khoản mẫu HanoiBus",
                    style = MaterialTheme.typography.titleLarge,
                    color = PrimaryBlue
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = demoUser?.emailOrPhone ?: "demo@hanoibus.vn",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = PrimaryBlue),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Thẻ HANOI · ${demoCard?.cardNumber ?: "HN-2026-0001"}",
                    style = MaterialTheme.typography.titleMedium,
                    color = SurfaceWhite
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Số dư: $balanceFormatted",
                    style = MaterialTheme.typography.headlineMedium,
                    color = SurfaceWhite
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Trạng thái: ${demoCard?.status ?: "ACTIVE"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = SurfaceWhite.copy(alpha = 0.85f)
                )
            }
        }
    }
}
