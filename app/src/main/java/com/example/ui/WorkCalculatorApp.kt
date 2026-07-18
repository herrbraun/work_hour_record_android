package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.WorkRecord
import com.example.ui.theme.AfternoonSunset
import com.example.ui.theme.MorningAmber
import com.example.ui.theme.SlatePrimary
import com.example.ui.theme.SlateSecondary
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkCalculatorApp(
    viewModel: WorkViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    
    // UI Local state
    var showConfirmSheet by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var confirmRecordType by remember { mutableStateOf("morning") }
    var confirmRecordHours by remember { mutableStateOf(4.0) }
    var confirmRecordNote by remember { mutableStateOf("") }
    
    // Track selected item to delete
    var recordToDelete by remember { mutableStateOf<WorkRecord?>(null) }

    // Check time periodically when composition starts
    LaunchedEffect(Unit) {
        viewModel.checkTimeAndSuggest()
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        "工时计算器",
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        modifier = Modifier.testTag("app_title")
                    )
                },
                actions = {
                    IconButton(
                        onClick = { showSettingsDialog = true },
                        modifier = Modifier.testTag("settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "设置"
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Core Card Display Total Hours
                TotalHoursHeroCard(
                    totalHours = uiState.totalHours,
                    cycle = uiState.refreshCycle
                )

                // 2. Action Suggestion Button
                RecordPromptButton(
                    suggestedType = uiState.suggestedType,
                    defaultMorningHours = uiState.defaultMorningHours,
                    defaultAfternoonHours = uiState.defaultAfternoonHours,
                    onClick = {
                        // Populate initial dialog fields
                        confirmRecordType = uiState.suggestedType
                        confirmRecordHours = if (uiState.suggestedType == "morning") {
                            uiState.defaultMorningHours
                        } else {
                            uiState.defaultAfternoonHours
                        }
                        confirmRecordNote = ""
                        showConfirmSheet = true
                    }
                )

                // Section header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "本期记录明细",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    val cycleLabel = when (uiState.refreshCycle) {
                        "weekly" -> "本周"
                        "monthly" -> "本月"
                        else -> "全部"
                    }
                    Text(
                        text = "${cycleLabel}共 ${uiState.records.size} 笔",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // 3. Record log list
                if (uiState.records.isEmpty()) {
                    EmptyRecordsState(modifier = Modifier.weight(1f))
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("records_list"),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(
                            items = uiState.records,
                            key = { it.id }
                        ) { record ->
                            RecordListItem(
                                record = record,
                                onDeleteClick = { recordToDelete = record }
                            )
                        }
                    }
                }
            }

            // --- Secondary Confirmation Page / Dialog Overlay (弹出二级页面确认工时) ---
            AnimatedVisibility(
                visible = showConfirmSheet,
                enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
                exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 2 })
            ) {
                ConfirmationOverlayPage(
                    type = confirmRecordType,
                    hours = confirmRecordHours,
                    note = confirmRecordNote,
                    onTypeChange = {
                        confirmRecordType = it
                        confirmRecordHours = if (it == "morning") {
                            uiState.defaultMorningHours
                        } else {
                            uiState.defaultAfternoonHours
                        }
                    },
                    onHoursChange = { confirmRecordHours = it },
                    onNoteChange = { confirmRecordNote = it },
                    onCancel = { showConfirmSheet = false },
                    onConfirm = {
                        viewModel.addRecord(
                            type = confirmRecordType,
                            hours = confirmRecordHours,
                            note = confirmRecordNote.trim().ifEmpty { null }
                        )
                        showConfirmSheet = false
                    }
                )
            }

            // --- Settings Dialog Panel ---
            if (showSettingsDialog) {
                SettingsPanelDialog(
                    defaultMorning = uiState.defaultMorningHours,
                    defaultAfternoon = uiState.defaultAfternoonHours,
                    cycle = uiState.refreshCycle,
                    onSaveMorning = { viewModel.updateDefaultMorningHours(it) },
                    onSaveAfternoon = { viewModel.updateDefaultAfternoonHours(it) },
                    onSaveCycle = { viewModel.updateRefreshCycle(it) },
                    onClearAll = {
                        viewModel.clearAllRecords()
                        showSettingsDialog = false
                    },
                    onDismiss = { showSettingsDialog = false }
                )
            }

            // --- Delete Confirmation Dialog ---
            if (recordToDelete != null) {
                AlertDialog(
                    onDismissRequest = { recordToDelete = null },
                    title = { Text("删除记录") },
                    text = { Text("确定要删除这笔 ${recordToDelete!!.hours} 小时的工时记录吗？") },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                viewModel.deleteRecord(recordToDelete!!.id)
                                recordToDelete = null
                            },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Text("确定删除")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { recordToDelete = null }) {
                            Text("取消")
                        }
                    }
                )
            }
        }
    }
}

/**
 * 1. Big Hero Card displaying current cycle total hours
 */
@Composable
fun TotalHoursHeroCard(
    totalHours: Double,
    cycle: String,
    modifier: Modifier = Modifier
) {
    val totalStr = if (totalHours % 1.0 == 0.0) {
        totalHours.toInt().toString()
    } else {
        String.format("%.1f", totalHours)
    }

    val cycleTitle = when (cycle) {
        "weekly" -> "本周累计工时"
        "monthly" -> "本月累计工时"
        else -> "累计总工时"
    }

    val cycleDesc = when (cycle) {
        "weekly" -> "周一零点自动刷新"
        "monthly" -> "每月首日零点自动刷新"
        else -> "手动清空重置刷新"
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(24.dp))
            .testTag("total_hours_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                        )
                    )
                )
                .padding(24.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = cycleTitle,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                    letterSpacing = 0.5.sp
                )
                
                Spacer(modifier = Modifier.height(10.dp))
                
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = totalStr,
                        fontSize = 58.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("total_hours_value")
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "小时",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                    modifier = Modifier.clip(RoundedCornerShape(12.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = cycleDesc,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

/**
 * 2. Suggestion Banner Action Button based on time detection
 */
@Composable
fun RecordPromptButton(
    suggestedType: String,
    defaultMorningHours: Double,
    defaultAfternoonHours: Double,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isMorning = suggestedType == "morning"
    val cardColor = if (isMorning) MorningAmber.copy(alpha = 0.08f) else AfternoonSunset.copy(alpha = 0.08f)
    val iconColor = if (isMorning) MorningAmber else AfternoonSunset
    val icon = if (isMorning) Icons.Default.WbSunny else Icons.Default.NightsStay
    
    val buttonText = if (isMorning) "记录上午工时" else "记录下午工时"
    val defaultVal = if (isMorning) defaultMorningHours else defaultAfternoonHours
    
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("quick_record_button"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor),
        border = CardStroke(1.5.dp, iconColor.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(iconColor.copy(alpha = 0.15f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(28.dp)
                )
            }
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = buttonText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "根据当前时间推荐 · 默认 $defaultVal 小时",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

/**
 * 3. Custom Card Stroke helper for beautiful styling
 */
@Composable
fun CardStroke(width: androidx.compose.ui.unit.Dp, color: Color) = 
    androidx.compose.foundation.BorderStroke(width, color)

/**
 * Empty records placeholder state
 */
@Composable
fun EmptyRecordsState(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.HistoryToggleOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "暂无工时打卡记录",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "点击上方卡片一键记录，随时调整确认时长",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Row Item in work history list
 */
@Composable
fun RecordListItem(
    record: WorkRecord,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isMorning = record.type == "morning"
    val badgeColor = if (isMorning) MorningAmber else AfternoonSunset
    val badgeIcon = if (isMorning) Icons.Default.WbSunny else Icons.Default.NightsStay
    val typeLabel = if (isMorning) "上午" else "下午"

    val calendar = Calendar.getInstance().apply { timeInMillis = record.timestamp }
    val monthDayFormat = SimpleDateFormat("MM月dd日", Locale.CHINA)
    val weekFormat = SimpleDateFormat("EEEE", Locale.CHINA)
    val timeFormat = SimpleDateFormat("HH:mm", Locale.CHINA)

    val dateStr = monthDayFormat.format(calendar.time)
    val weekStr = weekFormat.format(calendar.time)
    val timeStr = timeFormat.format(calendar.time)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("record_item_${record.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = CardStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Visual Badge
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(badgeColor.copy(alpha = 0.12f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = badgeIcon,
                    contentDescription = null,
                    tint = badgeColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Text info
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = dateStr,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = weekStr,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = badgeColor.copy(alpha = 0.1f),
                    ) {
                        Text(
                            text = typeLabel,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                    Text(
                        text = "打卡时间 $timeStr",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }
                
                if (!record.note.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "💬 ${record.note}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = SlateSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Right numerical display
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center
            ) {
                val hrStr = if (record.hours % 1.0 == 0.0) {
                    record.hours.toInt().toString()
                } else {
                    record.hours.toString()
                }
                Text(
                    text = "+${hrStr}h",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
                
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier
                        .size(28.dp)
                        .testTag("delete_record_${record.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "删除记录",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * --- 4. Secondary Confirmation Overlay Page (弹出二级页面确认工时) ---
 */
@Composable
fun ConfirmationOverlayPage(
    type: String,
    hours: Double,
    note: String,
    onTypeChange: (String) -> Unit,
    onHoursChange: (Double) -> Unit,
    onNoteChange: (String) -> Unit,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isMorning = type == "morning"
    val accentColor = if (isMorning) MorningAmber else AfternoonSunset
    
    Dialog(onDismissRequest = onCancel) {
        Card(
            modifier = modifier
                .fillMaxWidth()
                .padding(4.dp)
                .shadow(16.dp, RoundedCornerShape(28.dp))
                .testTag("confirmation_page"),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Text(
                    text = "确认工时时长",
                    fontWeight = FontWeight.Black,
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                
                // 1. Shift Selector (Morning vs Afternoon)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val morningSelectedColor = if (isMorning) MorningAmber.copy(alpha = 0.15f) else Color.Transparent
                    val morningSelectedTextColor = if (isMorning) MorningAmber else MaterialTheme.colorScheme.onSurfaceVariant
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(morningSelectedColor)
                            .clickable { onTypeChange("morning") }
                            .padding(vertical = 10.dp)
                            .testTag("select_morning"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WbSunny,
                                contentDescription = null,
                                tint = morningSelectedTextColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text("上午", fontWeight = FontWeight.Bold, color = morningSelectedTextColor)
                        }
                    }

                    val afternoonSelectedColor = if (!isMorning) AfternoonSunset.copy(alpha = 0.15f) else Color.Transparent
                    val afternoonSelectedTextColor = if (!isMorning) AfternoonSunset else MaterialTheme.colorScheme.onSurfaceVariant
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(afternoonSelectedColor)
                            .clickable { onTypeChange("afternoon") }
                            .padding(vertical = 10.dp)
                            .testTag("select_afternoon"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.NightsStay,
                                contentDescription = null,
                                tint = afternoonSelectedTextColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text("下午", fontWeight = FontWeight.Bold, color = afternoonSelectedTextColor)
                        }
                    }
                }

                // 2. Large Interactive Hour Display
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val formattedHours = if (hours % 1.0 == 0.0) {
                        hours.toInt().toString()
                    } else {
                        String.format("%.1f", hours)
                    }
                    
                    Text(
                        text = formattedHours,
                        fontSize = 64.sp,
                        fontWeight = FontWeight.Black,
                        color = accentColor,
                        modifier = Modifier.testTag("confirm_hours_value")
                    )
                    Text(
                        text = "本次记录工时 (小时)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }

                // 3. Quick adjustments preset keys (-1, -0.5, +0.5, +1)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val presets = listOf(-1.0, -0.5, 0.5, 1.0)
                    presets.forEach { preset ->
                        val label = if (preset > 0) "+$preset" else "$preset"
                        OutlinedButton(
                            onClick = {
                                val newVal = (hours + preset).coerceIn(0.0, 12.0)
                                onHoursChange((newVal * 10.0).roundToInt() / 10.0)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("preset_${preset.toString().replace(".", "_")}"),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(label, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }

                // 4. Slider
                Slider(
                    value = hours.toFloat(),
                    onValueChange = { 
                        val roundedVal = (it * 2f).roundToInt() / 2f
                        onHoursChange(roundedVal.toDouble())
                    },
                    valueRange = 0f..12f,
                    steps = 23,
                    colors = SliderDefaults.colors(
                        thumbColor = accentColor,
                        activeTrackColor = accentColor,
                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hours_slider")
                )

                // 5. Notes TextField
                OutlinedTextField(
                    value = note,
                    onValueChange = onNoteChange,
                    label = { Text("添加备注 (选填)") },
                    placeholder = { Text("例：写代码 / 研发讨论 / 加班") },
                    singleLine = true,
                    maxLines = 1,
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Done
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirm_note_input")
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Actions buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onCancel,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("cancel_confirm"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("取消", fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = onConfirm,
                        modifier = Modifier
                            .weight(1.2f)
                            .height(50.dp)
                            .testTag("confirm_and_record"),
                        colors = ButtonDefaults.buttonColors(containerColor = SlatePrimary),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("确认记录", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}

/**
 * --- 5. Settings Panel Dialog ---
 */
@Composable
fun SettingsPanelDialog(
    defaultMorning: Double,
    defaultAfternoon: Double,
    cycle: String,
    onSaveMorning: (Double) -> Unit,
    onSaveAfternoon: (Double) -> Unit,
    onSaveCycle: (String) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var localMorning by remember { mutableStateOf(defaultMorning) }
    var localAfternoon by remember { mutableStateOf(defaultAfternoon) }
    var localCycle by remember { mutableStateOf(cycle) }
    var showClearConfirmation by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = modifier
                .fillMaxWidth()
                .padding(4.dp)
                .shadow(16.dp, RoundedCornerShape(24.dp))
                .testTag("settings_dialog"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Title
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text("工时偏好设置", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }

                Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

                // 1. Morning Shift Settings
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("默认上午工时", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IconButton(
                            onClick = { localMorning = (localMorning - 0.5).coerceAtLeast(0.0) },
                            modifier = Modifier
                                .size(36.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "减少", modifier = Modifier.size(16.dp))
                        }
                        
                        Text(
                            text = "${localMorning} 小时",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_morning_text")
                        )
                        
                        IconButton(
                            onClick = { localMorning = (localMorning + 0.5).coerceAtMost(12.0) },
                            modifier = Modifier
                                .size(36.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "增加", modifier = Modifier.size(16.dp))
                        }
                    }
                }

                // 2. Afternoon Shift Settings
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("默认下午工时", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IconButton(
                            onClick = { localAfternoon = (localAfternoon - 0.5).coerceAtLeast(0.0) },
                            modifier = Modifier
                                .size(36.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "减少", modifier = Modifier.size(16.dp))
                        }
                        
                        Text(
                            text = "${localAfternoon} 小时",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_afternoon_text")
                        )
                        
                        IconButton(
                            onClick = { localAfternoon = (localAfternoon + 0.5).coerceAtMost(12.0) },
                            modifier = Modifier
                                .size(36.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "增加", modifier = Modifier.size(16.dp))
                        }
                    }
                }

                // 3. Refresh Cycle Settings (segmented control)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("累计与重置刷新周期", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(4.dp)
                    ) {
                        val cycles = listOf(
                            Triple("weekly", "按周累计", "每周一零点自动重置"),
                            Triple("monthly", "按月累计", "每月1号零点自动重置"),
                            Triple("manual", "不自动刷新", "手动清空重置")
                        )
                        
                        cycles.forEach { (key, label, desc) ->
                            val isSelected = localCycle == key
                            val activeBg = if (isSelected) SlatePrimary.copy(alpha = 0.12f) else Color.Transparent
                            val activeText = if (isSelected) SlatePrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(activeBg)
                                    .clickable { localCycle = key }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("cycle_$key"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { localCycle = key },
                                    colors = RadioButtonDefaults.colors(selectedColor = SlatePrimary)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text(label, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = activeText)
                                    Text(desc, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Safety Dangerous Area: Clear Database
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.05f)),
                    border = CardStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.2f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showClearConfirmation = true }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteForever,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("清空所有工时记录", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.error)
                            Text("不可逆！将永久清空本地所有历史数据。", fontSize = 10.sp, color = MaterialTheme.colorScheme.error.copy(alpha = 0.7f))
                        }
                    }
                }

                // Action buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("取消")
                    }

                    Button(
                        onClick = {
                            onSaveMorning(localMorning)
                            onSaveAfternoon(localAfternoon)
                            onSaveCycle(localCycle)
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1.2f)
                            .height(44.dp)
                            .testTag("save_settings_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = SlatePrimary),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("保存设置", color = Color.White)
                    }
                }
            }
        }
    }

    if (showClearConfirmation) {
        AlertDialog(
            onDismissRequest = { showClearConfirmation = false },
            title = { Text("确认清空数据？") },
            text = { Text("此操作将永久清空本地存储的所有工时打卡历史，不可恢复！是否确认清空？") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearAll()
                        showClearConfirmation = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("永久清空")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmation = false }) {
                    Text("取消")
                }
            }
        )
    }
}
