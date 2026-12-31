package com.wanderwildwood.kinokocho.ui

import android.content.Context
import android.content.res.Resources
import android.text.format.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * When a find was made, written the way the phone writes dates: its language, its 12- or
 * 24-hour clock. "Nov 26, 2026, 8:10 AM" in US English, the same as the other apps.
 */
object FindDate {

    fun pattern(locale: Locale, twentyFourHour: Boolean): String =
        DateFormat.getBestDateTimePattern(locale, if (twentyFourHour) "yMMMdHm" else "yMMMdhma")

    fun format(millis: Long, locale: Locale, twentyFourHour: Boolean): String =
        SimpleDateFormat(pattern(locale, twentyFourHour), locale).format(Date(millis))

    fun shown(context: Context, millis: Long): String =
        format(millis, locale(context.resources), DateFormat.is24HourFormat(context))

    /** The journal row's date: day and month, with the year only when it is not this one. */
    fun brief(millis: Long, locale: Locale, now: Long): String {
        val year = SimpleDateFormat("yyyy", locale)
        val skeleton = if (year.format(Date(millis)) == year.format(Date(now))) "MMMMd" else "yMMMMd"
        return SimpleDateFormat(DateFormat.getBestDateTimePattern(locale, skeleton), locale).format(Date(millis))
    }

    fun brief(context: Context, millis: Long): String =
        brief(millis, locale(context.resources), System.currentTimeMillis())

    /**
     * The date as a search matches it: the full date, what the row shows, and the month spelled out,
     * so "September" still finds a find shown as "Sep 3".
     */
    fun searchable(millis: Long, locale: Locale, twentyFourHour: Boolean): String =
        format(millis, locale, twentyFourHour) + " " +
            brief(millis, locale, millis) + " " +
            SimpleDateFormat("LLLL yyyy", locale).format(Date(millis))

    fun locale(resources: Resources): Locale = resources.configuration.locales[0]
}
