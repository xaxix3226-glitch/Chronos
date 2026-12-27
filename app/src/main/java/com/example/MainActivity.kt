package com.example

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Alarm
import com.example.ui.ChronosViewModel
import com.example.ui.components.LoadingScreen
import com.example.ui.screens.AlarmGroupsScreen
import com.example.ui.screens.AlarmsScreen
import com.example.ui.screens.CreateEditAlarmScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TimersScreen
import com.example.ui.theme.ChronosTheme

enum class ChronosNavigationTab(val label: String, val icon: ImageVector) {
    ALARMS("Alarms", Icons.Outlined.Alarm),
    GROUPS("Groups", Icons.Outlined.Folder),
    TIMER("Timer", Icons.Outlined.HourglassTop),
    SETTINGS("Settings", Icons.Outlined.Settings)
}

enum class AppearanceMode(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light")
}

sealed class CurrentScreen {
    object Main : CurrentScreen()
    data class CreateEditAlarm(val alarm: Alarm?, val defaultGroupId: Long?) : CurrentScreen()
}

class MainActivity : ComponentActivity() {
    private val viewModel: ChronosViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val prefs = remember { context.getSharedPreferences("chronos_user_prefs", Context.MODE_PRIVATE) }
            var appearanceMode by remember {
                val saved = prefs.getString("key_appearance_mode", AppearanceMode.SYSTEM.name)
                mutableStateOf(
                    AppearanceMode.values().firstOrNull { it.name == saved } ?: AppearanceMode.SYSTEM
                )
            }
            val darkTheme = when (appearanceMode) {
                AppearanceMode.SYSTEM -> isSystemInDarkTheme()
                AppearanceMode.DARK -> true
                AppearanceMode.LIGHT -> false
            }

            ChronosTheme(darkTheme = darkTheme) {
                val hasLoadedAlarms by viewModel.hasLoadedAlarms.collectAsState()
                var currentTab by remember { mutableStateOf(ChronosNavigationTab.ALARMS) }
                var currentScreen by remember { mutableStateOf<CurrentScreen>(CurrentScreen.Main) }

                Box(modifier = Modifier.fillMaxSize()) {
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
                        is CurrentScreen.Main -> {
                            Scaffold(
                                containerColor = MaterialTheme.colorScheme.background,
                                bottomBar = {
                                    Column {
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                            thickness = 1.dp
                                        )
                                        NavigationBar(
                                            containerColor = MaterialTheme.colorScheme.surface,
                                            tonalElevation = 0.dp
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
                                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                                        )
                                                    },
                                                    colors = NavigationBarItemDefaults.colors(
                                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                                    ),
                                                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                                )
                                            }
                                        }
                                    }
                                }
                            ) { innerPadding ->
                                Box(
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
                                                    currentTab = ChronosNavigationTab.SETTINGS
                                                }
                                            )
                                        }
                                        ChronosNavigationTab.GROUPS -> {
                                            AlarmGroupsScreen(
                                                viewModel = viewModel,
                                                onNavigateBack = {
                                                    currentTab = ChronosNavigationTab.ALARMS
                                                },
                                                onAddAlarm = { groupId ->
                                                    currentScreen = CurrentScreen.CreateEditAlarm(null, groupId)
                                                },
                                                onSelectGroupAndShowAlarms = { groupId ->
                                                    viewModel.selectGroupFilter(groupId)
                                                    currentTab = ChronosNavigationTab.ALARMS
                                                }
                                            )
                                        }
                                        ChronosNavigationTab.TIMER -> {
                                            TimersScreen(viewModel = viewModel)
                                        }
                                        ChronosNavigationTab.SETTINGS -> {
                                            SettingsScreen(
                                                appearanceMode = appearanceMode,
                                                onAppearanceChange = { mode ->
                                                    appearanceMode = mode
                                                    prefs.edit().putString("key_appearance_mode", mode.name).apply()
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = !hasLoadedAlarms,
                        exit = fadeOut(animationSpec = tween(durationMillis = 320))
                    ) {
                        LoadingScreen()
                    }
                }
            }
        }
    }
}
