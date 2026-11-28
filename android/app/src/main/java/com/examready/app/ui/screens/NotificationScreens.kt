package com.examready.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.examready.app.ui.components.DisclaimerBanner
import com.examready.app.ui.components.ExamCard
import com.examready.app.ui.components.ExamReadyTopBar
import com.examready.app.ui.components.SemanticTag
import com.examready.app.ui.theme.ExamReadyColors
import com.examready.app.ui.theme.ExamStrings
import com.examready.app.ui.viewmodel.ExamReadyUiState

// Screen 44: Notifications
@Composable
fun NotificationsScreen(
    state: ExamReadyUiState,
    onBack: () -> Unit,
    onMarkAllRead: () -> Unit,
    onStartRoute: (String?) -> Unit,
    onSnooze: (String) -> Unit,
    onDismiss: (String) -> Unit,
    onOpenReminderSettings: () -> Unit
) {
    var filter by remember { mutableStateOf("All") }
    val filtered = state.notifications.filter {
        when (filter) {
            "Lessons" -> it.category == "lesson" || it.category == "revision"
            "Tests" -> it.category == "test"
            else -> true
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(
            title = ExamStrings.notificationsTitle(state.prefs.language),
            onBack = onBack,
            trailingContent = {
                TextButton(onClick = onMarkAllRead) { Text("Mark all read") }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = filter == "All", onClick = { filter = "All" }, label = { Text("All ${state.notifications.size}") })
                FilterChip(selected = filter == "Lessons", onClick = { filter = "Lessons" }, label = { Text("Lessons") })
                FilterChip(selected = filter == "Tests", onClick = { filter = "Tests" }, label = { Text("Tests") })
            }

            filtered.forEach { n ->
                ExamCard(highlighted = !n.read) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SemanticTag(n.category.uppercase(), ExamReadyColors.PrimaryContainer, ExamReadyColors.Primary)
                        Text(n.createdAtLabel, style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(n.title, style = MaterialTheme.typography.titleMedium)
                    Text(n.body, style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onStartRoute(n.actionRoute) },
                            colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary)
                        ) { Text("Start now") }
                        OutlinedButton(onClick = { onSnooze(n.id) }) { Text("Snooze 1 h") }
                        TextButton(onClick = { onDismiss(n.id) }) { Text("Dismiss") }
                    }
                }
            }

            ExamCard(onClick = onOpenReminderSettings) {
                Text("Quiet hours: 10 PM – 7 AM", style = MaterialTheme.typography.titleSmall)
                Text("Tap to adjust daily reminders & Quick Recall limits", style = MaterialTheme.typography.bodySmall, color = ExamReadyColors.Primary)
            }
        }
    }
}

// Screen 45: Reminders Settings
@Composable
fun RemindersSettingsScreen(
    state: ExamReadyUiState,
    onBack: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onSave: (Boolean, Boolean, String, Boolean, Boolean, Boolean, Boolean, Boolean, Int) -> Unit
) {
    var studyEnabled by remember { mutableStateOf(state.prefs.studyReminderEnabled) }
    var missedDayEnabled by remember { mutableStateOf(state.prefs.missedDayReminderEnabled) }
    var reminderTime by remember { mutableStateOf(state.prefs.studyReminderTime.ifBlank { "18:00" }) }
    var test1Day by remember { mutableStateOf(state.prefs.testReminder1Day) }
    var test1Hour by remember { mutableStateOf(state.prefs.testReminder1Hour) }
    var weeklyEmail by remember { mutableStateOf(state.prefs.weeklySummaryEmail) }
    var quietHours by remember { mutableStateOf(state.prefs.quietHoursEnabled) }
    var quickRecallEnabled by remember { mutableStateOf(state.prefs.quickRecallEnabled) }
    var quickRecallMax by remember { mutableIntStateOf(state.prefs.quickRecallDailyMax) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ExamReadyColors.Background)
    ) {
        ExamReadyTopBar(title = ExamStrings.remindersTitle(state.prefs.language), onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DisclaimerBanner(
                title = "Phone alerts",
                body = "Make sure Android notifications are allowed so scheduled reminders appear on time."
            )
            OutlinedButton(onClick = onRequestNotificationPermission, modifier = Modifier.fillMaxWidth()) {
                Text("Allow phone alerts")
            }

            ExamCard {
                Text("Study lessons", style = MaterialTheme.typography.titleMedium)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Daily study reminder", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = studyEnabled, onCheckedChange = { studyEnabled = it })
                }
                if (studyEnabled) {
                    Text("Preferred reminder time", style = MaterialTheme.typography.labelMedium, color = ExamReadyColors.Primary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "07:00" to "7:00 AM",
                            "16:00" to "4:00 PM",
                            "18:00" to "6:00 PM",
                            "20:00" to "8:00 PM",
                            "21:00" to "9:00 PM"
                        ).forEach { (value, label) ->
                            FilterChip(
                                selected = reminderTime == value,
                                onClick = { reminderTime = value },
                                label = { Text(label) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Remind me if I miss a day", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = missedDayEnabled, onCheckedChange = { missedDayEnabled = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Quiet hours (10 PM – 7 AM)", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = quietHours, onCheckedChange = { quietHours = it })
                }
            }

            ExamCard {
                Text("Tests & weekly progress", style = MaterialTheme.typography.titleMedium)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("1 day before scheduled test", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = test1Day, onCheckedChange = { test1Day = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("1 hour before scheduled test", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = test1Hour, onCheckedChange = { test1Hour = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Weekly progress summary email", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = weeklyEmail, onCheckedChange = { weeklyEmail = it })
                }
            }

            ExamCard {
                Text("Quick Recall checks", style = MaterialTheme.typography.titleMedium)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Surprise retention checks", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = quickRecallEnabled, onCheckedChange = { quickRecallEnabled = it })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 2, 3).forEach { cap ->
                        FilterChip(selected = quickRecallMax == cap, onClick = { quickRecallMax = cap }, label = { Text("$cap / day") })
                    }
                }
            }

            Button(
                onClick = {
                    onSave(
                        studyEnabled,
                        missedDayEnabled,
                        reminderTime,
                        test1Day,
                        test1Hour,
                        weeklyEmail,
                        quietHours,
                        quickRecallEnabled,
                        quickRecallMax
                    )
                    onBack()
                },
                colors = ButtonDefaults.buttonColors(containerColor = ExamReadyColors.Primary),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Save reminders") }
        }
    }
}
