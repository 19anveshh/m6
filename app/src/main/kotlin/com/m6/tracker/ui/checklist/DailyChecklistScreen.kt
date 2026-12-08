package com.m6.tracker.ui.checklist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m6.tracker.domain.LooksMaxingProgram
import com.m6.tracker.ui.components.Checklist3DMasterStage
import com.m6.tracker.ui.components.ObsidianGlassCard
import com.m6.tracker.ui.components.TactilePrimaryButton
import com.m6.tracker.ui.dashboard.DashboardViewModel
import com.m6.tracker.ui.pillars.PillarPageScaffold
import com.m6.tracker.ui.theme.M6Colors
import com.m6.tracker.ui.theme.MonoTabularStyle

@Composable
fun DailyChecklistScreen(
    viewModel: DashboardViewModel,
    onBack: () -> Unit
) {
    val state = viewModel.uiState.collectAsStateWithLifecycle().value
    var newItemText by remember { mutableStateOf("") }

    val templates = state.checklistTemplates
    val customKeys = templates.map { LooksMaxingProgram.customTickKey(it.id) }
    val doneCount = customKeys.count { it in state.completedTickKeysToday }
    val totalCount = templates.size
    val progress = if (totalCount > 0) doneCount.toFloat() / totalCount.toFloat() else 0f

    PillarPageScaffold(
        title = "Daily Checklist",
        subtitle = "Custom daily tick boxes saved offline per day",
        onBack = onBack
    ) {
        item {
            ObsidianGlassCard(contentPadding = 10.dp) {
                Checklist3DMasterStage(
                    progress = progress,
                    accentColor = M6Colors.PureWhite,
                    reduceMotion = state.reduceMotion
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (totalCount == 0) "0 / 0" else "$doneCount / $totalCount",
                            style = MonoTabularStyle.copy(fontSize = 36.sp, fontWeight = FontWeight.Bold),
                            color = if (totalCount > 0 && doneCount == totalCount) M6Colors.EmeraldMint else M6Colors.PureWhite
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Today's tick boxes",
                            style = MaterialTheme.typography.bodyMedium,
                            color = M6Colors.MutedSilver
                        )
                    }
                }
            }
        }

        item {
            ObsidianGlassCard(contentPadding = 16.dp) {
                Text(
                    text = "Add Daily Tick Box",
                    style = MaterialTheme.typography.titleMedium,
                    color = M6Colors.BoneText
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = newItemText,
                    onValueChange = { newItemText = it },
                    label = { Text("Task / habit name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = M6Colors.PureWhite,
                        unfocusedBorderColor = M6Colors.HairlineStrong,
                        focusedTextColor = M6Colors.BoneText,
                        unfocusedTextColor = M6Colors.BoneText
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                TactilePrimaryButton(
                    text = "+ Add Tick Box",
                    onClick = {
                        val cleaned = newItemText.trim()
                        if (cleaned.isNotEmpty()) {
                            viewModel.addChecklistItem(cleaned)
                            newItemText = ""
                        }
                    },
                    reduceMotion = state.reduceMotion,
                    containerColor = if (newItemText.isNotBlank()) M6Colors.EmeraldMint else M6Colors.CardElevated,
                    contentColor = if (newItemText.isNotBlank()) M6Colors.OledBlack else M6Colors.DimSilver,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (templates.isNotEmpty()) {
            item {
                BatchCheckRow(
                    reduceMotion = state.reduceMotion,
                    onCheckAll = { viewModel.setTicksBatch(customKeys, completed = true) },
                    onClearAll = { viewModel.setTicksBatch(customKeys, completed = false) }
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Your list",
                    style = MaterialTheme.typography.titleMedium,
                    color = M6Colors.MutedSilver
                )
                Text(
                    text = "${doneCount}/${totalCount} checked",
                    style = MonoTabularStyle.copy(fontSize = 12.sp),
                    color = M6Colors.MutedSilver
                )
            }
        }

        if (templates.isEmpty()) {
            item {
                ObsidianGlassCard(contentPadding = 16.dp) {
                    Text(
                        text = "No tick boxes added yet. Add any daily task above—your check status saves for each day automatically.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = M6Colors.MutedSilver
                    )
                }
            }
        } else {
            items(templates, key = { it.id }) { item ->
                val tickKey = LooksMaxingProgram.customTickKey(item.id)
                M6TickBoxRow(
                    title = item.title,
                    subtitle = "Repeats daily • Resets 4:00 AM",
                    checked = tickKey in state.completedTickKeysToday,
                    reduceMotion = state.reduceMotion,
                    accentColor = M6Colors.EmeraldMint,
                    onToggle = { viewModel.toggleTick(tickKey) },
                    onDelete = { viewModel.removeChecklistItem(item.id) }
                )
            }
        }
    }
}
