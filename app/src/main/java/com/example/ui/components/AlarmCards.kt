package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Alarm
import com.example.data.model.AlarmGroup
import com.example.data.model.ChallengeType
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.Charcoal
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalLight
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.TextDisabled
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AlarmCard(
    alarm: Alarm,
    group: AlarmGroup? = null,
    use24Hour: Boolean = false,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onDuplicate: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showMenu by remember { mutableStateOf(false) }

    val isGroupSnoozed = group?.isSnoozedForToday == true
    val isGroupDisabled = group != null && !group.isEnabled
    val isEffectivelySilenced = isGroupSnoozed || isGroupDisabled

    val timeFormatted = if (use24Hour) {
        String.format("%02d:%02d", alarm.hour, alarm.minute)
    } else {
        val hour12 = if (alarm.hour % 12 == 0) 12 else alarm.hour % 12
        String.format("%d:%02d", hour12, alarm.minute)
    }
    val amPm = if (!use24Hour) {
        if (alarm.hour < 12) "AM" else "PM"
    } else ""

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("alarm_card_${alarm.id}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (alarm.isEnabled && !isEffectivelySilenced) Charcoal else CharcoalLight.copy(alpha = 0.5f)
        ),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = androidx.compose.ui.graphics.SolidColor(
                if (isGroupSnoozed) CyanAccent.copy(alpha = 0.6f)
                else if (alarm.isEnabled) CharcoalBorder
                else CharcoalBorder.copy(alpha = 0.3f)
            )
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            // Group Day Off Snoozed Notice Banner
            if (isGroupSnoozed) {
                Surface(
                    color = CyanAccent.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(10.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, CyanAccent.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bedtime,
                            contentDescription = "Day Off",
                            tint = CyanAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "💤 Silenced for Today — '${group?.name}' Day Off active",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanAccent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            } else if (isGroupDisabled) {
                Surface(
                    color = TextDisabled.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsOff,
                            contentDescription = "Group Disabled",
                            tint = TextDisabled,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Group '${group?.name}' is currently turned off",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            // Time & Toggle & Direct Delete Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = timeFormatted,
                        fontSize = 42.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (alarm.isEnabled && !isEffectivelySilenced) TextPrimary else TextDisabled
                    )
                    if (amPm.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = amPm,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (alarm.isEnabled && !isEffectivelySilenced) AmberPrimary else TextDisabled,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // DIRECT DELETE BUTTON (1-tap to delete alarm)
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("alarm_delete_btn_${alarm.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete Alarm",
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Switch(
                        checked = alarm.isEnabled,
                        onCheckedChange = onToggle,
                        modifier = Modifier.testTag("alarm_switch_${alarm.id}"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = DeepBlack,
                            checkedTrackColor = AmberPrimary,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = CharcoalLight
                        )
                    )

                    Box {
                        IconButton(
                            onClick = { showMenu = true },
                            modifier = Modifier.testTag("alarm_menu_${alarm.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "More Options",
                                tint = TextSecondary
                            )
                        }

                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Edit Alarm") },
                                onClick = {
                                    showMenu = false
                                    onClick()
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Edit, contentDescription = null)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Duplicate") },
                                onClick = {
                                    showMenu = false
                                    onDuplicate()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    showMenu = false
                                    onDelete()
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // Alarm Name / Label
            if (alarm.name.isNotBlank()) {
                Text(
                    text = alarm.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = if (alarm.isEnabled && !isEffectivelySilenced) TextSecondary else TextDisabled
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Badges row: Days of week, Group, Sunrise, Vibration, Challenge, Music
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Group badge
                if (group != null) {
                    val groupColor = try {
                        Color(android.graphics.Color.parseColor(group.colorHex))
                    } catch (_: Exception) {
                        AmberPrimary
                    }
                    Surface(
                        color = groupColor.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, groupColor.copy(alpha = 0.4f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(groupColor)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = group.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = groupColor,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Days summary badge
                val daysText = formatDaysSummary(alarm.daysOfWeek)
                Surface(
                    color = CharcoalLight,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = daysText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (alarm.isEnabled && !isEffectivelySilenced) TextPrimary else TextDisabled,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                // Gentle Sunrise Awakening badge
                if (alarm.sunriseEnabled) {
                    Surface(
                        color = Color(0x33FF9800),
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x66FF9800))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WbSunny,
                                contentDescription = null,
                                tint = Color(0xFFFFB74D),
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Sunrise (${alarm.sunriseDurationMinutes}m)",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFFB74D),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // Vibration badge
                if (alarm.vibrate) {
                    Surface(
                        color = CharcoalLight,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Vibration,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = alarm.vibrationPattern.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }

                // Gradual volume ramp duration badge (e.g. 10m Garden, 20m Garden)
                if (alarm.gradualVolume && alarm.gradualDurationSeconds >= 60) {
                    val rampMinutes = alarm.gradualDurationSeconds / 60
                    val gardenTag = if (rampMinutes == 10 || rampMinutes == 20) " in the Garden" else " Gentle Volume"
                    Surface(
                        color = Color(0x2210B981),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "🌱 ${rampMinutes}m$gardenTag",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF34D399),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // Challenge badge
                if (alarm.challengeType != ChallengeType.NONE) {
                    Surface(
                        color = AmberGlow.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Extension,
                                contentDescription = null,
                                tint = AmberGlow,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${alarm.challengeType.displayName} (${alarm.challengeDifficulty.displayName})",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberGlow,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // Music badge
                Surface(
                    color = CharcoalLight,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = alarm.soundTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AlarmGroupCard(
    group: AlarmGroup,
    alarmCount: Int,
    activeAlarmCount: Int,
    onToggle: (Boolean) -> Unit,
    onSnoozeToday: (Boolean) -> Unit,
    onEditSettings: () -> Unit,
    onDelete: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val groupColor = try {
        Color(android.graphics.Color.parseColor(group.colorHex))
    } catch (_: Exception) {
        AmberPrimary
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("group_card_${group.id}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = Charcoal
        ),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = androidx.compose.ui.graphics.SolidColor(
                if (group.isSnoozedForToday) CyanAccent.copy(alpha = 0.7f) else CharcoalBorder
            )
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            // Top Row: Group Icon, Name & Actions (Settings, Delete, Enable Switch)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(groupColor.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Folder,
                            contentDescription = null,
                            tint = groupColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = group.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "$activeAlarmCount of $alarmCount alarms active",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // DIRECT DELETE GROUP BUTTON (user requested: "There is no delete icon for groups")
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("group_delete_btn_${group.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete Group",
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = onEditSettings,
                        modifier = Modifier.testTag("group_settings_btn_${group.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Group Settings",
                            tint = AmberPrimary
                        )
                    }

                    Switch(
                        checked = group.isEnabled,
                        onCheckedChange = onToggle,
                        modifier = Modifier.testTag("group_switch_${group.id}"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = DeepBlack,
                            checkedTrackColor = groupColor,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = CharcoalLight
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Badges for group settings: Default Tone & Group Challenge
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Group default tone badge
                val soundName = group.defaultSoundTitle ?: "Default Chime"
                Surface(
                    color = CharcoalLight,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = AmberPrimary,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Group Tone: $soundName",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }

                // Group default challenge badge
                if (group.groupChallengeType != ChallengeType.NONE) {
                    Surface(
                        color = AmberGlow.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Extension,
                                contentDescription = null,
                                tint = AmberGlow,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Group Challenge: ${group.groupChallengeType.displayName} (${group.groupChallengeDifficulty.displayName})",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberGlow,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Prominent ONE-TAP SNOOZE / DAY OFF BUTTON
            FilledTonalButton(
                onClick = { onSnoozeToday(!group.isSnoozedForToday) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("group_snooze_today_btn_${group.id}"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = if (group.isSnoozedForToday) CyanAccent.copy(alpha = 0.25f) else CharcoalLight,
                    contentColor = if (group.isSnoozedForToday) CyanAccent else TextPrimary
                ),
                border = if (group.isSnoozedForToday) androidx.compose.foundation.BorderStroke(1.dp, CyanAccent) else null
            ) {
                Icon(
                    imageVector = if (group.isSnoozedForToday) Icons.Default.Bedtime else Icons.Default.NotificationsOff,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (group.isSnoozedForToday) "😴 Snoozed Today (Tap to Resume)" else "🏖️ Take Day Off (Silence Today)",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
            }
        }
    }
}

private fun formatDaysSummary(days: List<Int>): String {
    if (days.isEmpty()) return "Once"
    if (days.size == 7) return "Every day"
    val weekdays = listOf(Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY, Calendar.THURSDAY, Calendar.FRIDAY)
    val weekends = listOf(Calendar.SATURDAY, Calendar.SUNDAY)
    if (days.size == 5 && days.containsAll(weekdays)) return "Weekdays"
    if (days.size == 2 && days.containsAll(weekends)) return "Weekends"

    val dayNames = mapOf(
        Calendar.SUNDAY to "Sun",
        Calendar.MONDAY to "Mon",
        Calendar.TUESDAY to "Tue",
        Calendar.WEDNESDAY to "Wed",
        Calendar.THURSDAY to "Thu",
        Calendar.FRIDAY to "Fri",
        Calendar.SATURDAY to "Sat"
    )
    return days.sorted().mapNotNull { dayNames[it] }.joinToString(", ")
}
