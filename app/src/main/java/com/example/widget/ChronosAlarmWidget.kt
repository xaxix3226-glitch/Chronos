package com.example.widget

import android.content.Context
import android.util.Log
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.ChronosApp
import com.example.MainActivity
import com.example.data.repository.NextAlarmInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val WidgetBg = Color(0xFF181C33)
private val WidgetAccent = Color(0xFF8B8CFF)
private val WidgetText = Color(0xFFEEF0FF)
private val WidgetSecondary = Color(0xFF9AA0C3)
private val WidgetOnAccent = Color(0xFF0F1224)

private val ALARM_ID_PARAM = ActionParameters.Key<Long>("alarm_id")

class ChronosAlarmWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? ChronosApp
        val nextAlarm = try {
            app?.repository?.findNextActiveAlarm()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load next alarm for widget", e)
            null
        }
        val prefs = context.getSharedPreferences("chronos_user_prefs", Context.MODE_PRIVATE)
        val use24Hour = prefs.getBoolean("key_use_24_hour", false)

        provideContent {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(ColorProvider(WidgetBg))
                    .cornerRadius(20.dp)
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                if (nextAlarm == null) {
                    Box(
                        modifier = GlanceModifier
                            .fillMaxSize()
                            .clickable(actionStartActivity<MainActivity>()),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No alarm",
                            style = TextStyle(
                                color = ColorProvider(WidgetSecondary),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                } else {
                    NextAlarmContent(
                        info = nextAlarm,
                        use24Hour = use24Hour
                    )
                }
            }
        }
    }

    @androidx.compose.runtime.Composable
    private fun NextAlarmContent(
        info: NextAlarmInfo,
        use24Hour: Boolean
    ) {
        val timeText = formatAlarmTime(info.alarm.hour, info.alarm.minute, use24Hour)
        val dayText = formatDayLabel(info.triggerAtMillis)
        val remainingText = formatTimeUntil(info.triggerAtMillis)

        Column(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .clickable(actionStartActivity<MainActivity>()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = timeText,
                    style = TextStyle(
                        color = ColorProvider(WidgetText),
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    text = "$dayText · $remainingText",
                    style = TextStyle(
                        color = ColorProvider(WidgetSecondary),
                        fontSize = 12.sp
                    )
                )
            }

            Spacer(modifier = GlanceModifier.height(10.dp))

            Box(
                modifier = GlanceModifier
                    .background(ColorProvider(WidgetAccent))
                    .cornerRadius(16.dp)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .clickable(
                        actionRunCallback<SkipNextAlarmAction>(
                            parameters = actionParametersOf(ALARM_ID_PARAM to info.alarm.id)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Skip next",
                    style = TextStyle(
                        color = ColorProvider(WidgetOnAccent),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }

    private fun formatAlarmTime(hour: Int, minute: Int, use24Hour: Boolean): String {
        return if (use24Hour) {
            String.format(Locale.getDefault(), "%02d:%02d", hour, minute)
        } else {
            val displayHour = when {
                hour == 0 -> 12
                hour > 12 -> hour - 12
                else -> hour
            }
            val amPm = if (hour < 12) "AM" else "PM"
            String.format(Locale.getDefault(), "%d:%02d %s", displayHour, minute, amPm)
        }
    }

    private fun formatDayLabel(triggerMillis: Long): String {
        val nowCal = Calendar.getInstance()
        val targetCal = Calendar.getInstance().apply { timeInMillis = triggerMillis }
        val sameDay = nowCal.get(Calendar.YEAR) == targetCal.get(Calendar.YEAR) &&
            nowCal.get(Calendar.DAY_OF_YEAR) == targetCal.get(Calendar.DAY_OF_YEAR)
        if (sameDay) return "Today"

        val tomorrowCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
        val isTomorrow = tomorrowCal.get(Calendar.YEAR) == targetCal.get(Calendar.YEAR) &&
            tomorrowCal.get(Calendar.DAY_OF_YEAR) == targetCal.get(Calendar.DAY_OF_YEAR)
        if (isTomorrow) return "Tomorrow"

        return SimpleDateFormat("EEE", Locale.getDefault()).format(Date(triggerMillis))
    }

    private fun formatTimeUntil(triggerMillis: Long): String {
        val diffMillis = (triggerMillis - System.currentTimeMillis()).coerceAtLeast(0L)
        val totalMinutes = (diffMillis / 60_000L).toInt()
        val days = totalMinutes / (24 * 60)
        val hours = (totalMinutes % (24 * 60)) / 60
        val mins = totalMinutes % 60
        return when {
            days > 0 -> "in ${days}d ${hours}h"
            hours > 0 -> "in ${hours}h ${mins}m"
            totalMinutes > 0 -> "in ${mins}m"
            else -> "now"
        }
    }

    companion object {
        private const val TAG = "ChronosAlarmWidget"

        suspend fun updateAllNow(context: Context) {
            try {
                ChronosAlarmWidget().updateAll(context.applicationContext)
            } catch (e: Exception) {
                Log.w(TAG, "Widget updateAll skipped: ${e.message}")
            }
        }

        fun updateAllAsync(context: Context) {
            val appCtx = context.applicationContext
            CoroutineScope(Dispatchers.IO).launch {
                updateAllNow(appCtx)
            }
        }
    }
}

class SkipNextAlarmAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val alarmId = parameters[ALARM_ID_PARAM] ?: return
        val app = context.applicationContext as? ChronosApp ?: return
        app.repository.skipNextAlarm(alarmId)
        ChronosAlarmWidget.updateAllNow(context)
    }
}

class ChronosAlarmWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ChronosAlarmWidget()
}
