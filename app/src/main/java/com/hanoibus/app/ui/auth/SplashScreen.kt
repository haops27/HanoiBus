package com.hanoibus.app.ui.auth

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hanoibus.app.data.local.SessionManager
import com.hanoibus.app.data.repository.AuthRepository
import com.hanoibus.app.ui.theme.AccentBlue
import com.hanoibus.app.ui.theme.LightSurfaceTint
import com.hanoibus.app.ui.theme.PrimaryBlue
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    isDatabaseReady: Boolean,
    sessionManager: SessionManager,
    authRepository: AuthRepository,
    onNavigateToHome: () -> Unit,
    onNavigateToAuth: () -> Unit,
    modifier: Modifier = Modifier
) {
    var visible by remember { mutableStateOf(false) }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 550),
        label = "splash_alpha"
    )

    var minDelayDone by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        visible = true
        delay(1500)
        minDelayDone = true
    }

    LaunchedEffect(isDatabaseReady, minDelayDone) {
        if (!isDatabaseReady || !minDelayDone) return@LaunchedEffect
        val savedUserId = sessionManager.currentUserId.value
        val validUser = if (!savedUserId.isNullOrBlank()) {
            authRepository.getUserById(savedUserId)
        } else {
            null
        }
        if (validUser != null) {
            onNavigateToHome()
        } else {
            if (!savedUserId.isNullOrBlank()) {
                sessionManager.clearSession()
            }
            onNavigateToAuth()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFE8F4FF),
                        Color(0xFFFAFCFF),
                        Color(0xFFD9ECFF)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .alpha(alpha)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(64.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(132.dp)
                        .shadow(
                            elevation = 16.dp,
                            shape = RoundedCornerShape(30.dp),
                            ambientColor = PrimaryBlue,
                            spotColor = PrimaryBlue
                        )
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(AccentBlue, Color(0xFF0D47A1))
                            ),
                            shape = RoundedCornerShape(30.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DirectionsBus,
                            contentDescription = "HanoiBus Logo",
                            tint = Color.White,
                            modifier = Modifier.size(60.dp)
                        )
                        Text(
                            text = "HanoiBus",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "HanoiBus",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 36.sp,
                        lineHeight = 42.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = PrimaryBlue
                    )
                )

                Text(
                    text = "Di chuyển thông minh\nKết nối mọi hành trình",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = Color(0xFF334E68),
                        fontWeight = FontWeight.Medium,
                        lineHeight = 24.sp
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = PrimaryBlue,
                    strokeWidth = 2.5.dp
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = 36.dp)
            ) {
                HanoiSkylineIllustration(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(86.dp)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.border(
                        width = 1.dp,
                        color = LightSurfaceTint,
                        shape = RoundedCornerShape(999.dp)
                    )
                ) {
                    Text(
                        text = "Phiên bản MVP · Hà Nội Bus Network",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = PrimaryBlue,
                            fontWeight = FontWeight.Medium
                        ),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HanoiSkylineIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val baseY = h - 6f

        // Background buildings
        drawRoundRect(
            color = Color(0xFFBBDEFB),
            topLeft = Offset(w * 0.04f, baseY - h * 0.48f),
            size = Size(w * 0.08f, h * 0.48f),
            cornerRadius = CornerRadius(6f, 6f)
        )
        drawRoundRect(
            color = Color(0xFF90CAF9),
            topLeft = Offset(w * 0.14f, baseY - h * 0.68f),
            size = Size(w * 0.10f, h * 0.68f),
            cornerRadius = CornerRadius(6f, 6f)
        )
        drawRoundRect(
            color = Color(0xFFBBDEFB),
            topLeft = Offset(w * 0.26f, baseY - h * 0.38f),
            size = Size(w * 0.08f, h * 0.38f),
            cornerRadius = CornerRadius(6f, 6f)
        )

        // Stylized Turtle Tower (Tháp Rùa) centerpiece
        val cx = w * 0.50f
        drawRect(
            color = Color(0xFF64B5F6),
            topLeft = Offset(cx - w * 0.07f, baseY - h * 0.40f),
            size = Size(w * 0.14f, h * 0.40f)
        )
        val lowerRoof = Path().apply {
            moveTo(cx - w * 0.09f, baseY - h * 0.40f)
            lineTo(cx, baseY - h * 0.60f)
            lineTo(cx + w * 0.09f, baseY - h * 0.40f)
            close()
        }
        drawPath(lowerRoof, color = AccentBlue)

        val topRoof = Path().apply {
            moveTo(cx - w * 0.055f, baseY - h * 0.55f)
            lineTo(cx, baseY - h * 0.74f)
            lineTo(cx + w * 0.055f, baseY - h * 0.55f)
            close()
        }
        drawPath(topRoof, color = PrimaryBlue)

        drawRoundRect(
            color = Color(0xFFE3F2FD),
            topLeft = Offset(cx - w * 0.018f, baseY - h * 0.22f),
            size = Size(w * 0.036f, h * 0.22f),
            cornerRadius = CornerRadius(12f, 12f)
        )

        // Right buildings
        drawRoundRect(
            color = Color(0xFF90CAF9),
            topLeft = Offset(w * 0.66f, baseY - h * 0.58f),
            size = Size(w * 0.10f, h * 0.58f),
            cornerRadius = CornerRadius(6f, 6f)
        )
        drawRoundRect(
            color = Color(0xFF64B5F6),
            topLeft = Offset(w * 0.78f, baseY - h * 0.76f),
            size = Size(w * 0.085f, h * 0.76f),
            cornerRadius = CornerRadius(6f, 6f)
        )
        drawRoundRect(
            color = Color(0xFFBBDEFB),
            topLeft = Offset(w * 0.885f, baseY - h * 0.42f),
            size = Size(w * 0.075f, h * 0.42f),
            cornerRadius = CornerRadius(6f, 6f)
        )

        // Waterline
        drawRoundRect(
            color = AccentBlue.copy(alpha = 0.35f),
            topLeft = Offset(0f, baseY),
            size = Size(w, 6f),
            cornerRadius = CornerRadius(4f, 4f)
        )
    }
}
