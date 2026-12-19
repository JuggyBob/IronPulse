/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.ui.components.dialogs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import com.example.R
import com.example.data.model.BodyWeightTimeline
import com.example.data.model.describeCardioSet
import com.example.data.model.ExerciseType
import com.example.data.model.describeLoggedSetEffort
import com.example.data.model.WeightUnit
import com.example.data.model.WeightConversion
import com.example.data.model.EffortDisplay
import com.example.data.model.EffortScale
import com.example.data.model.LocalDateKey
import com.example.data.model.LoggedSet
import com.example.data.model.DropSetRules
import com.example.data.model.WorkoutMetrics
import com.example.data.model.WorkoutSession
import com.example.ui.theme.DarkBg
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.FireRed
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.MintGreen
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.ui.theme.OnAccent
import com.example.ui.theme.OnDanger
import com.example.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import com.example.ui.components.dialogs.IronPulseDialog
import com.example.ui.components.dialogs.IronDialogButton
import com.example.ui.components.dialogs.IronDialogButtonRole

@Composable
fun CalendarPickerDialog(
    initialDateMillis: Long,
    onDateSelected: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val systemToday = remember { Calendar.getInstance() }
    val todayYear = systemToday.get(Calendar.YEAR)
    val todayMonth = systemToday.get(Calendar.MONTH)
    val todayDay = systemToday.get(Calendar.DAY_OF_MONTH)

    // Current selected day, month, year
    var selectedYear by remember(initialDateMillis) {
        val cal = Calendar.getInstance().apply { timeInMillis = initialDateMillis }
        mutableIntStateOf(cal.get(Calendar.YEAR))
    }
    var selectedMonth by remember(initialDateMillis) {
        val cal = Calendar.getInstance().apply { timeInMillis = initialDateMillis }
        mutableIntStateOf(cal.get(Calendar.MONTH))
    }
    var selectedDay by remember(initialDateMillis) {
        val cal = Calendar.getInstance().apply { timeInMillis = initialDateMillis }
        mutableIntStateOf(cal.get(Calendar.DAY_OF_MONTH))
    }

    // Current viewed month & year
    var viewedYear by remember(initialDateMillis) {
        mutableIntStateOf(selectedYear)
    }
    var viewedMonth by remember(initialDateMillis) {
        mutableIntStateOf(selectedMonth)
    }

    // Cannot advance past today's month/year
    val canGoNextMonth = remember(viewedYear, viewedMonth, todayYear, todayMonth) {
        if (viewedYear < todayYear) true
        else viewedMonth < todayMonth
    }

    val monthName = remember(viewedMonth, Locale.getDefault()) {
        val cal = Calendar.getInstance().apply { set(Calendar.MONTH, viewedMonth) }
        SimpleDateFormat("MMMM", Locale.getDefault()).format(cal.time)
    }

    // Calculate calendar grid for the viewed month
    val daysInMonth = remember(viewedYear, viewedMonth) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, viewedYear)
            set(Calendar.MONTH, viewedMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    // Length of the SELECTED month, for clamping at confirm time (28-008). Using the viewed
    // month's length here silently rewrote the picked day after browsing other months.
    val daysInSelectedMonth = remember(selectedYear, selectedMonth) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, selectedYear)
            set(Calendar.MONTH, selectedMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    val firstDayOfWeek = remember(viewedYear, viewedMonth) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, viewedYear)
            set(Calendar.MONTH, viewedMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        cal.get(Calendar.DAY_OF_WEEK) - 1 // 0 = Sunday, 1 = Monday, etc.
    }

    // Grid height for the viewed month's row count (28-009), never below the previous 210dp.
    val calendarGridHeightDp = remember(firstDayOfWeek, daysInMonth) {
        val rows = (firstDayOfWeek + daysInMonth + 6) / 7
        (rows * 32 + (rows - 1) * 4).coerceAtLeast(210)
    }

        IronPulseDialog(
        title = stringResource(R.string.history_select_date),
        subtitle = stringResource(R.string.history_max_today),
        onDismiss = onDismiss,
        leftButton = IronDialogButton(
            text = stringResource(R.string.history_cancel),
            role = IronDialogButtonRole.NEUTRAL,
            onClick = onDismiss
        ),
        rightButton = IronDialogButton(
            text = stringResource(R.string.history_select_date),
            role = IronDialogButtonRole.CONFIRM,
            onClick = {
                val resultCal = Calendar.getInstance().apply {
                    set(Calendar.YEAR, selectedYear)
                    set(Calendar.MONTH, selectedMonth)
                    set(Calendar.DAY_OF_MONTH, selectedDay.coerceIn(1, daysInSelectedMonth))
                    set(Calendar.HOUR_OF_DAY, 12)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                onDateSelected(resultCal.timeInMillis)
            }
        ),
        content = {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Month & Year Selector with Navigation
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (viewedMonth == 0) {
                                viewedMonth = 11
                                viewedYear -= 1
                            } else {
                                viewedMonth -= 1
                            }
                        }
                    ) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = stringResource(R.string.history_previous_month_a11y), tint = TextWhite)
                    }

                    Text(
                        text = stringResource(R.string.history_month_year, monthName, viewedYear),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextWhite
                    )

                    IconButton(
                        onClick = {
                            if (canGoNextMonth) {
                                if (viewedMonth == 11) {
                                    viewedMonth = 0
                                    viewedYear += 1
                                } else {
                                    viewedMonth += 1
                                }
                            }
                        },
                        enabled = canGoNextMonth
                    ) {
                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = stringResource(R.string.history_next_month_a11y),
                            tint = if (canGoNextMonth) TextWhite else TextMuted.copy(alpha = 0.3f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Day of Week Header
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    listOf("S", "M", "T", "W", "T", "F", "S").forEach { dayHeader ->
                        Text(
                            text = dayHeader,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextMuted,
                            modifier = Modifier.width(32.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Days Grid (rows x 7 columns, sized to the viewed month so no row clips)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(7),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(calendarGridHeightDp.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Empty leading slots
                    items(firstDayOfWeek) {
                        Spacer(modifier = Modifier.size(32.dp))
                    }

                    // Days of month
                    items(daysInMonth) { index ->
                        val day = index + 1
                        val isFuture = if (viewedYear > todayYear) {
                            true
                        } else if (viewedYear == todayYear && viewedMonth > todayMonth) {
                            true
                        } else if (viewedYear == todayYear && viewedMonth == todayMonth) {
                            day > todayDay
                        } else {
                            false
                        }

                        val isSelected = (day == selectedDay && viewedMonth == selectedMonth && viewedYear == selectedYear)
                        val isToday = (day == todayDay && viewedMonth == todayMonth && viewedYear == todayYear)

                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isSelected -> ElectricCyan
                                        isToday -> ElectricCyan.copy(alpha = 0.2f)
                                        else -> Color.Transparent
                                    }
                                )
                                .border(
                                    width = if (isToday && !isSelected) 1.dp else 0.dp,
                                    color = if (isToday && !isSelected) ElectricCyan else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable(enabled = !isFuture) {
                                    selectedDay = day
                                    selectedMonth = viewedMonth
                                    selectedYear = viewedYear
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$day",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = when {
                                    isSelected -> OnAccent
                                    isFuture -> TextMuted.copy(alpha = 0.25f)
                                    isToday -> ElectricCyan
                                    else -> TextWhite
                                },
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        },
    )
}
