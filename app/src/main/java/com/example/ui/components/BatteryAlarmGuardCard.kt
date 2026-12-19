package com.example.ui.components

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.battery.BatteryGuardManager
import com.example.data.model.Alarm
import com.example.ui.theme.AmberMuted
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.Charcoal
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalLight
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextDisabled
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun BatteryAlarmGuardCard(
    alarms: List<Alarm>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var batteryInfo by remember { mutableStateOf(BatteryGuardManager.getBatteryInfo(context)) }
    val inWindow = remember { BatteryGuardManager.isWithinGuardTimeWindow() }
    val morningAlarmPair = remember(alarms) { BatteryGuardManager.findUpcomingMorningAlarm(alarms) }

    // Periodically refresh real battery status from system
    LaunchedEffect(Unit) {
        while (true) {
            delay(5000)
            batteryInfo = BatteryGuardManager.getBatteryInfo(context)
        }
    }

    val batteryPct = batteryInfo.percentage
    val isCharging = batteryInfo.isCharging
    val targetAlarm = morningAlarmPair?.first
    val targetAlarmTime = targetAlarm?.getFormattedTime() ?: "07:00 AM"

    val isCritical = !isCharging && batteryPct <= 20 && targetAlarm != null
    val batteryColor = when {
        isCharging -> SuccessGreen
        batteryPct > 40 -> SuccessGreen
        batteryPct > 20 -> AmberPrimary
        else -> Color(0xFFEF5350)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .border(
                width = 1.dp,
                color = if (isCritical) Color(0xFFEF5350) else CharcoalBorder,
                shape = RoundedCornerShape(20.dp)
            ),
        colors = CardDefaults.cardColors(containerColor = Charcoal)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header: Guard Title & Real Active Window Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (isCritical) Color(0x33EF5350) else AmberMuted),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryAlert,
                            contentDescription = null,
                            tint = if (isCritical) Color(0xFFEF5350) else AmberPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Morning Battery Guard",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = if (isCritical) "Action recommended before sleep" else "Monitors overnight battery",
                            fontSize = 11.sp,
                            color = if (isCritical) Color(0xFFEF5350) else TextSecondary
                        )
                    }
                }

                // Window Status Pill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (inWindow) Color(0x334CAF50) else CharcoalLight)
                        .border(1.dp, if (inWindow) SuccessGreen.copy(alpha = 0.5f) else CharcoalBorder, RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (inWindow) "ACTIVE • 6PM–10AM" else "MONITORED",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (inWindow) SuccessGreen else TextSecondary,
                        letterSpacing = 0.5.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Battery Real Status (No simulated drain bar)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "$batteryPct%",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = batteryColor
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    if (isCharging) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0x334CAF50))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Bolt, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(12.dp))
                                Text("Charging", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = SuccessGreen)
                            }
                        }
                    } else {
                        Text(
                            text = "On Battery",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                }

                // Morning Alarm Status
                if (targetAlarm != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = AmberPrimary, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Alarm: $targetAlarmTime",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AmberPrimary
                        )
                    }
                } else {
                    Text(
                        text = "No morning alarm set",
                        fontSize = 11.sp,
                        color = TextDisabled
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Real Device Guard Diagnostic Message
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isCritical) Color(0x22EF5350) else CharcoalLight)
                    .border(1.dp, if (isCritical) Color(0x66EF5350) else CharcoalBorder, RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isCritical) Icons.Default.BatteryAlert else Icons.Default.Shield,
                        contentDescription = null,
                        tint = if (isCritical) Color(0xFFEF5350) else AmberPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (isCritical) {
                            "⚠️ Phone is at $batteryPct% and unplugged. Connect your charger so your $targetAlarmTime alarm rings reliably without running out of power."
                        } else if (isCharging) {
                            "Phone is charging. Your morning alarm ($targetAlarmTime) is guarded and ready to ring."
                        } else {
                            "Battery level ($batteryPct%) is healthy for upcoming alarms. Chronos alerts you automatically if level drops below 20% before wake time."
                        },
                        fontSize = 11.sp,
                        color = if (isCritical) Color(0xFFFF8A80) else TextSecondary,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}
