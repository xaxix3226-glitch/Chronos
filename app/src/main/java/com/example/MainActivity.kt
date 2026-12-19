package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Alarm
import com.example.ui.ChronosViewModel
import com.example.ui.screens.AlarmGroupsScreen
import com.example.ui.screens.AlarmsScreen
import com.example.ui.screens.BedtimeScreen
import com.example.ui.screens.ClockScreen
import com.example.ui.screens.CreateEditAlarmScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TimersScreen
import com.example.ui.screens.WorldClockScreen
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.Charcoal
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.ChronosTheme
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Calendar

enum class ChronosNavigationTab(val label: String, val icon: ImageVector) {
    ALARMS("Alarms", Icons.Default.Alarm),
    CLOCK("Clock", Icons.Default.Schedule),
    TIMERS("Timers", Icons.Default.HourglassTop),
    BEDTIME("Bedtime", Icons.Default.Bedtime),
    GROUPS("Groups", Icons.Default.Folder)
}

sealed class CurrentScreen {
    object Main : CurrentScreen()
    data class CreateEditAlarm(val alarm: Alarm?, val defaultGroupId: Long?) : CurrentScreen()
    object Settings : CurrentScreen()
}

class MainActivity : ComponentActivity() {
    private val viewModel: ChronosViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            ChronosTheme {
                var currentTab by remember { mutableStateOf(ChronosNavigationTab.ALARMS) }
                var currentScreen by remember { mutableStateOf<CurrentScreen>(CurrentScreen.Main) }

                when (val screen = currentScreen) {
                    is CurrentScreen.CreateEditAlarm -> {
                        BackHandler {
                            currentScreen = CurrentScreen.Main
                        }
                        CreateEditAlarmScreen(
                            viewModel = viewModel,
                            initialAlarm = screen.alarm,
                            defaultGroupId = screen.defaultGroupId,
                            onNavigateBack = { currentScreen = CurrentScreen.Main }
                        )
                    }
                    is CurrentScreen.Settings -> {
                        BackHandler {
                            currentScreen = CurrentScreen.Main
                        }
                        SettingsScreen()
                    }
                    is CurrentScreen.Main -> {
                        Scaffold(
                            containerColor = DeepBlack,
                            bottomBar = {
                                NavigationBar(
                                    containerColor = Charcoal,
                                    tonalElevation = 4.dp
                                ) {
                                    ChronosNavigationTab.values().forEach { tab ->
                                        val isSelected = currentTab == tab
                                        NavigationBarItem(
                                            selected = isSelected,
                                            onClick = { currentTab = tab },
                                            icon = {
                                                Icon(
                                                    imageVector = tab.icon,
                                                    contentDescription = tab.label
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = tab.label,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                )
                                            },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = DeepBlack,
                                                selectedTextColor = AmberPrimary,
                                                indicatorColor = AmberPrimary,
                                                unselectedIconColor = TextSecondary,
                                                unselectedTextColor = TextSecondary
                                            ),
                                            modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        ) { innerPadding ->
                            androidx.compose.foundation.layout.Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                when (currentTab) {
                                    ChronosNavigationTab.ALARMS -> {
                                        AlarmsScreen(
                                            viewModel = viewModel,
                                            onCreateAlarm = { groupId ->
                                                currentScreen = CurrentScreen.CreateEditAlarm(null, groupId)
                                            },
                                            onEditAlarm = { alarm ->
                                                currentScreen = CurrentScreen.CreateEditAlarm(alarm, alarm.groupId)
                                            },
                                            onManageGroups = {
                                                currentTab = ChronosNavigationTab.GROUPS
                                            },
                                            onOpenSettings = {
                                                currentScreen = CurrentScreen.Settings
                                            }
                                        )
                                    }
                                    ChronosNavigationTab.CLOCK -> {
                                        ClockScreen(viewModel = viewModel)
                                    }
                                    ChronosNavigationTab.TIMERS -> {
                                        TimersScreen(viewModel = viewModel)
                                    }
                                    ChronosNavigationTab.BEDTIME -> {
                                        BedtimeScreen(viewModel = viewModel)
                                    }
                                    ChronosNavigationTab.GROUPS -> {
                                        AlarmGroupsScreen(
                                            viewModel = viewModel,
                                            onNavigateBack = {
                                                currentTab = ChronosNavigationTab.ALARMS
                                            },
                                            onSelectGroupAndShowAlarms = { groupId ->
                                                viewModel.selectGroupFilter(groupId)
                                                currentTab = ChronosNavigationTab.ALARMS
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
