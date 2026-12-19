package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.WorldCity
import com.example.ui.ChronosViewModel
import com.example.ui.ClockFaceMode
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
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClockScreen(viewModel: ChronosViewModel) {
    val use24Hour by viewModel.use24HourFormat.collectAsState()
    val clockFaceMode by viewModel.clockFaceMode.collectAsState()
    val worldCities by viewModel.worldCities.collectAsState()

    var currentTimeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var searchQuery by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        while (true) {
            currentTimeMillis = System.currentTimeMillis()
            delay(1000)
        }
    }

    val calendar = remember(currentTimeMillis) {
        Calendar.getInstance().apply { timeInMillis = currentTimeMillis }
    }

    val localTz = remember { TimeZone.getDefault() }
    val hour = calendar.get(Calendar.HOUR_OF_DAY)
    val minute = calendar.get(Calendar.MINUTE)
    val second = calendar.get(Calendar.SECOND)

    val localDateFormat = remember { SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault()) }

    val filteredCities = remember(worldCities, searchQuery) {
        val q = searchQuery.trim().lowercase()
        val list = if (q.isEmpty()) worldCities else worldCities.filter {
            it.name.lowercase().contains(q) || it.country.lowercase().contains(q)
        }
        list.sortedByDescending { it.isPinned }
    }

    Scaffold(
        containerColor = DeepBlack,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = AmberPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Clock",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                },
                actions = {
                    // Quick 12H vs 24H Military Toggle (12, 13, 14... 23, 24)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (use24Hour) AmberPrimary else CharcoalLight,
                        border = androidx.compose.foundation.BorderStroke(1.dp, if (use24Hour) AmberPrimary else CharcoalBorder),
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .clickable { viewModel.toggle24HourFormat() }
                    ) {
                        Text(
                            text = if (use24Hour) "24-HOUR (12..24)" else "12-HOUR",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (use24Hour) DeepBlack else TextPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DeepBlack)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Mode Selectors (Analog, Digital, Dual)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    ClockFaceMode.values().forEach { mode ->
                        val isSelected = clockFaceMode == mode
                        FilterChip(
                            selected = isSelected,
                            onClick = { viewModel.setClockFaceMode(mode) },
                            label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AmberPrimary,
                                selectedLabelColor = DeepBlack,
                                containerColor = Charcoal,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                borderColor = if (isSelected) AmberPrimary else CharcoalBorder,
                                enabled = true,
                                selected = isSelected
                            ),
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
            }

            // Analog Clock Face
            if (clockFaceMode == ClockFaceMode.ANALOG || clockFaceMode == ClockFaceMode.DUAL) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AnalogClockView(
                            hour = hour,
                            minute = minute,
                            second = second,
                            show24HourRing = use24Hour
                        )
                    }
                }
            }

            // Digital Clock Face
            if (clockFaceMode == ClockFaceMode.DIGITAL || clockFaceMode == ClockFaceMode.DUAL) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = Charcoal),
                        border = androidx.compose.foundation.BorderStroke(1.dp, CharcoalBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val digitalTimeStr = if (use24Hour) {
                                String.format("%02d:%02d:%02d", hour, minute, second)
                            } else {
                                val displayHour = if (hour % 12 == 0) 12 else hour % 12
                                val amPm = if (hour < 12) "AM" else "PM"
                                String.format("%d:%02d:%02d %s", displayHour, minute, second, amPm)
                            }

                            Text(
                                text = digitalTimeStr,
                                fontSize = 46.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                letterSpacing = 1.sp
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = localDateFormat.format(Date(currentTimeMillis)),
                                style = MaterialTheme.typography.bodyMedium,
                                color = AmberPrimary,
                                fontWeight = FontWeight.Medium
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "Timezone: ${localTz.id.replace('_', ' ')} (${localTz.getDisplayName(false, TimeZone.SHORT)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            // World Cities Section Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Public, contentDescription = null, tint = AmberPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "World Clock",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }

                    Text(
                        text = "${filteredCities.size} cities",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }

            // Search Bar for Cities
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search international cities...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("clock_search_cities"),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AmberPrimary,
                        unfocusedBorderColor = CharcoalBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = Charcoal,
                        unfocusedContainerColor = Charcoal
                    )
                )
            }

            // World City Cards
            items(filteredCities, key = { it.id }) { city ->
                WorldCityRow(
                    city = city,
                    currentTimeMillis = currentTimeMillis,
                    localTz = localTz,
                    use24Hour = use24Hour,
                    onTogglePin = { viewModel.togglePinWorldCity(city.id) }
                )
            }

            item {
                Spacer(modifier = Modifier.height(48.dp))
            }
        }
    }
}

@Composable
fun AnalogClockView(
    hour: Int,
    minute: Int,
    second: Int,
    show24HourRing: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .size(240.dp)
            .testTag("analog_clock_canvas")
    ) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f - 12f

        // Outer Dark Ring
        drawCircle(
            color = Color(0xFF16181F),
            radius = radius,
            center = center
        )

        // Bezel Stroke
        drawCircle(
            color = Color(0xFF323647),
            radius = radius,
            center = center,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f)
        )

        // Hour Ticks and Numbers
        val paint12 = android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = 32f
            textAlign = android.graphics.Paint.Align.CENTER
            isAntiAlias = true
            isFakeBoldText = true
        }

        val paint24 = android.graphics.Paint().apply {
            color = android.graphics.Color.parseColor("#F59E0B")
            textSize = 20f
            textAlign = android.graphics.Paint.Align.CENTER
            isAntiAlias = true
        }

        for (i in 1..12) {
            val angleDeg = i * 30.0 - 90.0
            val angleRad = Math.toRadians(angleDeg)

            // Outer tick mark
            val tickStart = Offset(
                center.x + (radius - 12f) * cos(angleRad).toFloat(),
                center.y + (radius - 12f) * sin(angleRad).toFloat()
            )
            val tickEnd = Offset(
                center.x + radius * cos(angleRad).toFloat(),
                center.y + radius * sin(angleRad).toFloat()
            )
            drawLine(
                color = if (i % 3 == 0) Color(0xFFF59E0B) else Color(0xFF9CA3AF),
                start = tickStart,
                end = tickEnd,
                strokeWidth = if (i % 3 == 0) 4f else 2f
            )

            // Hour numbers 1 to 12
            val textRadius = radius - 30f
            val textX = center.x + textRadius * cos(angleRad).toFloat()
            val textY = center.y + textRadius * sin(angleRad).toFloat() + 10f
            drawContext.canvas.nativeCanvas.drawText(i.toString(), textX, textY, paint12)

            // Inner 24-Hour Military Numbers (13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24)
            if (show24HourRing) {
                val milHour = i + 12
                val milRadius = radius - 54f
                val milX = center.x + milRadius * cos(angleRad).toFloat()
                val milY = center.y + milRadius * sin(angleRad).toFloat() + 7f
                val milStr = milHour.toString() // 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24
                drawContext.canvas.nativeCanvas.drawText(milStr, milX, milY, paint24)
            }
        }

        // Hour Hand
        val hourAngle = ((hour % 12) + minute / 60f) * 30.0 - 90.0
        val hourRad = Math.toRadians(hourAngle)
        val hourLen = radius * 0.50f
        drawLine(
            color = Color(0xFFF3F4F6),
            start = center,
            end = Offset(
                center.x + hourLen * cos(hourRad).toFloat(),
                center.y + hourLen * sin(hourRad).toFloat()
            ),
            strokeWidth = 6f,
            cap = StrokeCap.Round
        )

        // Minute Hand
        val minAngle = (minute + second / 60f) * 6.0 - 90.0
        val minRad = Math.toRadians(minAngle)
        val minLen = radius * 0.72f
        drawLine(
            color = Color(0xFFE5E7EB),
            start = center,
            end = Offset(
                center.x + minLen * cos(minRad).toFloat(),
                center.y + minLen * sin(minRad).toFloat()
            ),
            strokeWidth = 4f,
            cap = StrokeCap.Round
        )

        // Sweeping Amber Second Hand
        val secAngle = second * 6.0 - 90.0
        val secRad = Math.toRadians(secAngle)
        val secLen = radius * 0.85f
        val secTail = radius * 0.18f

        // Tail
        drawLine(
            color = Color(0xFFF59E0B),
            start = Offset(
                center.x - secTail * cos(secRad).toFloat(),
                center.y - secTail * sin(secRad).toFloat()
            ),
            end = center,
            strokeWidth = 2.5f,
            cap = StrokeCap.Round
        )

        // Hand
        drawLine(
            color = Color(0xFFF59E0B),
            start = center,
            end = Offset(
                center.x + secLen * cos(secRad).toFloat(),
                center.y + secLen * sin(secRad).toFloat()
            ),
            strokeWidth = 2.5f,
            cap = StrokeCap.Round
        )

        // Center Pivot Cap
        drawCircle(
            color = Color(0xFFF59E0B),
            radius = 6f,
            center = center
        )
        drawCircle(
            color = Color(0xFF0D0E12),
            radius = 2.5f,
            center = center
        )
    }
}

@Composable
fun WorldCityRow(
    city: WorldCity,
    currentTimeMillis: Long,
    localTz: TimeZone,
    use24Hour: Boolean,
    onTogglePin: () -> Unit
) {
    val cityTz = remember(city.timeZoneId) { TimeZone.getTimeZone(city.timeZoneId) }
    val timeFormat = remember(city.timeZoneId, use24Hour) {
        val pattern = if (use24Hour) "HH:mm" else "h:mm a"
        SimpleDateFormat(pattern, Locale.getDefault()).apply {
            timeZone = cityTz
        }
    }

    val offsetHours = remember(city.timeZoneId, currentTimeMillis) {
        val diffMillis = cityTz.getOffset(currentTimeMillis) - localTz.getOffset(currentTimeMillis)
        diffMillis / (1000 * 60 * 60)
    }

    val offsetText = when {
        offsetHours == 0 -> "Same time"
        offsetHours > 0 -> "+${offsetHours} hrs"
        else -> "${offsetHours} hrs"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Charcoal),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (city.isPinned) AmberPrimary.copy(alpha = 0.5f) else CharcoalBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = city.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "• $offsetText",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberPrimary,
                        fontWeight = FontWeight.Medium
                    )
                }
                Text(
                    text = city.country,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = timeFormat.format(Date(currentTimeMillis)),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )

                IconButton(onClick = onTogglePin) {
                    Icon(
                        imageVector = if (city.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                        contentDescription = if (city.isPinned) "Unpin" else "Pin",
                        tint = if (city.isPinned) AmberPrimary else TextDisabled,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
