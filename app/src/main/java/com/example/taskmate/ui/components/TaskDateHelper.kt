package com.example.taskmate.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.taskmate.ui.theme.AppThemeColors
import com.example.taskmate.ui.theme.BlueNormal
import com.example.taskmate.ui.theme.White
import com.example.taskmate.ui.theme.strings
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.MonthDay
import java.time.Year
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs

object TaskDateHelper {
    /**
     * Memformat epoch millis (UTC) menjadi string tanggal e.g. "Friday, Oct 16"
     */
    fun formatDate(millis: Long?, pattern: String = "EEEE, MMM d"): String {
        if (millis == null) return ""
        return try {
            val localDate = Instant.ofEpochMilli(millis).atZone(ZoneId.of("UTC")).toLocalDate()
            val formatter = DateTimeFormatter.ofPattern(pattern, Locale.US)
            localDate.format(formatter)
        } catch (_: Exception) {
            ""
        }
    }

    /**
     * Memisahkan string dueDate lengkap (misal "Due Friday, Oct 16\n11:59 PM")
     * menjadi Pair(datePart, timePart), e.g. ("Friday, Oct 16", "11:59 PM").
     */
    fun parseDueDate(rawDueDate: String): Pair<String, String> {
        val cleaned = rawDueDate.replace(Regex("(?i)^due\\s*"), "").trim()
        return if (cleaned.contains("\n")) {
            val date = cleaned.substringBefore("\n").trim()
            val time = cleaned.substringAfter("\n").trim()
            Pair(date, time)
        } else if (cleaned.contains(" - ")) {
            val date = cleaned.substringBefore(" - ").trim()
            val time = cleaned.substringAfter(" - ").trim()
            Pair(date, time)
        } else if (cleaned.contains(",")) {
            val lastComma = cleaned.lastIndexOf(",")
            val date = cleaned.substring(0, lastComma).trim()
            val time = cleaned.substring(lastComma + 1).trim()
            Pair(date, time)
        } else {
            Pair(cleaned, "11:59 PM")
        }
    }

    /**
     * Menggabungkan tanggal dan waktu menjadi format dueDate standar Taskmate:
     * "Due Friday, Oct 16\n11:59 PM"
     */
    fun buildDueDate(datePart: String, timePart: String): String {
        val d = datePart.replace(Regex("(?i)^due\\s*"), "").trim()
        val t = timePart.trim()
        return if (t.isNotBlank()) {
            "Due $d\n$t"
        } else {
            "Due $d"
        }
    }

    /**
     * Menghitung sisa hari secara dinamis dari string dueDate dan status tugas.
     * Konsisten berkurang setiap hari mengikuti tanggal saat ini.
     */
    fun calculateDaysLeft(
        dueDate: String,
        status: String = "In Progress",
        today: LocalDate = LocalDate.now(),
        fallback: String = "7 Days left"
    ): String {
        if (status.equals("Finished", ignoreCase = true) ||
            status.equals("Completed", ignoreCase = true)
        ) {
            return "Completed"
        }

        val targetDate = parseDueLocalDate(dueDate, today) ?: return fallback.ifBlank { "7 Days left" }
        val diff = ChronoUnit.DAYS.between(today, targetDate)
        return when {
            diff > 1L -> "$diff Days left"
            diff == 1L -> "1 Day left"
            diff == 0L -> "Due Today"
            diff == -1L -> "1 Day overdue"
            else -> "${-diff} Days overdue"
        }
    }

    /**
     * Mengurai bagian tanggal dari dueDate (misal "Due Sunday, Nov 1\n11:59 PM")
     * menjadi LocalDate yang sesuai.
     */
    fun parseDueLocalDate(rawDueDate: String, today: LocalDate = LocalDate.now()): LocalDate? {
        val datePart = parseDueDate(rawDueDate).first.trim()
        if (datePart.isBlank()) return null

        if (datePart.equals("Today", ignoreCase = true)) return today
        if (datePart.equals("Tomorrow", ignoreCase = true)) return today.plusDays(1)

        val explicitYearFormatters = listOf(
            DateTimeFormatter.ISO_LOCAL_DATE,
            DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy", Locale.US),
            DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy", Locale.US),
            DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US),
            DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.US),
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US)
        )
        for (formatter in explicitYearFormatters) {
            try {
                return LocalDate.parse(datePart, formatter)
            } catch (_: Exception) {
            }
        }

        val expectedDayOfWeek: DayOfWeek?
        val monthDayStr: String
        if (datePart.contains(",")) {
            val dayName = datePart.substringBefore(",").trim()
            expectedDayOfWeek = DayOfWeek.entries.firstOrNull {
                it.getDisplayName(TextStyle.FULL, Locale.US).equals(dayName, ignoreCase = true) ||
                    it.getDisplayName(TextStyle.SHORT, Locale.US).equals(dayName, ignoreCase = true)
            }
            monthDayStr = datePart.substringAfter(",").trim()
        } else {
            expectedDayOfWeek = null
            monthDayStr = datePart
        }

        val monthDayFormatters = listOf(
            DateTimeFormatter.ofPattern("MMM d", Locale.US),
            DateTimeFormatter.ofPattern("MMMM d", Locale.US),
            DateTimeFormatter.ofPattern("d MMM", Locale.US),
            DateTimeFormatter.ofPattern("d MMMM", Locale.US)
        )
        val monthDay = monthDayFormatters.firstNotNullOfOrNull { formatter ->
            try {
                MonthDay.parse(monthDayStr, formatter)
            } catch (_: Exception) {
                null
            }
        } ?: return null

        val candidates = listOf(today.year - 1, today.year, today.year + 1)
            .filter { Year.of(it).isValidMonthDay(monthDay) }
            .map { monthDay.atYear(it) }

        if (candidates.isEmpty()) return null

        val matchingDayCandidates = if (expectedDayOfWeek != null) {
            candidates.filter { it.dayOfWeek == expectedDayOfWeek }
        } else {
            emptyList()
        }

        val pool = matchingDayCandidates.ifEmpty { candidates }
        return pool.minByOrNull { abs(ChronoUnit.DAYS.between(today, it)) }
    }
}

/**
 * Dialog Kalender Interaktif (Date Picker Dialog) Material 3.
 * Memudahkan pengguna memilih tanggal tanpa mengetik manual.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDatePickerDialog(
    onDateSelected: (String) -> Unit,
    onDismiss: () -> Unit,
    initialDateMillis: Long? = System.currentTimeMillis()
) {
    val s = strings
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialDateMillis
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val formatted = TaskDateHelper.formatDate(datePickerState.selectedDateMillis)
                    if (formatted.isNotBlank()) {
                        onDateSelected(formatted)
                    }
                    onDismiss()
                }
            ) {
                Text(
                    text = s.dialogOk,
                    fontWeight = FontWeight.Bold,
                    color = BlueNormal,
                    fontSize = 15.sp
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = s.cancelButton,
                    fontWeight = FontWeight.Medium,
                    color = AppThemeColors.textSecondary,
                    fontSize = 15.sp
                )
            }
        },
        shape = RoundedCornerShape(24.dp),
        colors = DatePickerDefaults.colors(
            containerColor = AppThemeColors.cardBackground
        )
    ) {
        DatePicker(
            state = datePickerState,
            colors = DatePickerDefaults.colors(
                containerColor = AppThemeColors.cardBackground,
                titleContentColor = AppThemeColors.textPrimary,
                headlineContentColor = BlueNormal,
                weekdayContentColor = AppThemeColors.textSecondary,
                subheadContentColor = AppThemeColors.textPrimary,
                yearContentColor = AppThemeColors.textPrimary,
                currentYearContentColor = BlueNormal,
                selectedYearContentColor = White,
                selectedYearContainerColor = BlueNormal,
                dayContentColor = AppThemeColors.textPrimary,
                selectedDayContentColor = White,
                selectedDayContainerColor = BlueNormal,
                todayContentColor = BlueNormal,
                todayDateBorderColor = BlueNormal
            )
        )
    }
}

/**
 * Komponen Input Tanggal Tugas (Task Date Input Field).
 * Menampilkan kolom read-only dengan ikon kalender 📅.
 * Ketika diklik, langsung membuka kalender interaktif DatePickerDialog.
 */
@Composable
fun TaskDateInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    errorMessage: String? = null
) {
    val fieldShape = RoundedCornerShape(10.dp)
    var showDatePicker by remember { mutableStateOf(false) }

    if (showDatePicker) {
        AppDatePickerDialog(
            onDateSelected = { newDate ->
                onValueChange(newDate)
            },
            onDismiss = {
                showDatePicker = false
            }
        )
    }

    Column(modifier = modifier) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = AppThemeColors.textPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))

        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = value,
                onValueChange = {},
                readOnly = true,
                isError = isError,
                placeholder = {
                    Text(
                        text = "e.g. Friday, Oct 16",
                        color = AppThemeColors.textSecondary.copy(alpha = 0.5f),
                        fontSize = 12.sp
                    )
                },
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = label,
                        tint = AppThemeColors.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                shape = fieldShape,
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = if (isError) Color(0xFFE53935) else BlueNormal,
                    unfocusedBorderColor = if (isError) Color(0xFFE53935) else AppThemeColors.border,
                    focusedTextColor = AppThemeColors.textPrimary,
                    unfocusedTextColor = AppThemeColors.textPrimary,
                    focusedContainerColor = AppThemeColors.searchBarContainer,
                    unfocusedContainerColor = AppThemeColors.searchBarContainer
                )
            )

            // Transparent overlay agar klik pada input field langsung membuka interactive date picker kalender
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(fieldShape)
                    .clickable { showDatePicker = true }
            )
        }

        if (isError && !errorMessage.isNullOrBlank()) {
            Text(
                text = errorMessage,
                color = Color(0xFFE53935),
                fontSize = 10.sp,
                modifier = Modifier.padding(start = 2.dp, top = 2.dp)
            )
        }
    }
}

