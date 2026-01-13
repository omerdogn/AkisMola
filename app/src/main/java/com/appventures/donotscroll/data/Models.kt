package com.appventures.donotscroll.data

import java.time.DayOfWeek

data class AppTarget(val label: String, val packageName: String)

data class TimeRange(
    val start: String = "22:00", // HH:mm
    val end: String = "07:00"    // HH:mm (geceyi aşabilir)
)

data class WeekSchedule(
    val enabled: Boolean = false,
    // 1=MON … 7=SUN (DayOfWeek.ordinal+1)
    val blocks: Map<Int, List<TimeRange>> = mapOf(
        DayOfWeek.MONDAY.value to listOf(TimeRange()),
        DayOfWeek.TUESDAY.value to listOf(TimeRange()),
        DayOfWeek.WEDNESDAY.value to listOf(TimeRange()),
        DayOfWeek.THURSDAY.value to listOf(TimeRange()),
        DayOfWeek.FRIDAY.value to listOf(TimeRange()),
        DayOfWeek.SATURDAY.value to listOf(TimeRange()),
        DayOfWeek.SUNDAY.value to listOf(TimeRange()),
    )
)

data class LimitSettings(
    val dailyMinutes: Int = 20,
    val sessionMinutes: Int = 10,
    val breakMinutes: Int = 5,
    val enabled: Boolean = true,
    val targets: Set<String> = setOf(
        "com.google.android.youtube",
        "com.instagram.android"
    ),
    // Yeni alanlar
    val schedule: WeekSchedule = WeekSchedule(),
    val lockEnabled: Boolean = false,
    val pinHash: String? = null,           // SHA-256
    val onboardingAccepted: Boolean = false
)

data class UsageState(
    val today: String,                 // yyyy-MM-dd
    val perAppMinutes: Map<String, Int>,
    val currentPkg: String? = null,
    val secondsInCurrent: Int = 0
)