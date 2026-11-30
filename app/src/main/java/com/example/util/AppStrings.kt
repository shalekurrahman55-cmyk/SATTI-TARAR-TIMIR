package com.example.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class AppLanguage {
    BN, EN
}

object DhakaTime {
    val zone: TimeZone = TimeZone.getTimeZone("Asia/Dhaka")

    fun nowMillis(): Long = System.currentTimeMillis()

    fun currentCalendar(): Calendar = Calendar.getInstance(zone)

    fun currentMonth(): Int = currentCalendar().get(Calendar.MONTH) + 1 // 1..12

    fun currentYear(): Int = currentCalendar().get(Calendar.YEAR)

    fun daysInMonth(month: Int, year: Int): Int {
        val cal = Calendar.getInstance(zone).apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun isLeapYear(year: Int): Boolean =
        (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

    fun firstDayOfWeekOffset(month: Int, year: Int): Int {
        // Sunday = 0 .. Saturday = 6 (Bangladesh calendar often starts Sun or Sat; Sun-Sat standard grid)
        val cal = Calendar.getInstance(zone).apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.get(Calendar.DAY_OF_WEEK) - 1
    }

    fun formatDate(millis: Long, lang: AppLanguage): String {
        if (millis <= 0L) return "-"
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).apply { timeZone = zone }
        val text = sdf.format(Date(millis))
        return if (lang == AppLanguage.BN) toBanglaDateDigits(text) else text
    }

    fun formatDateTime(millis: Long, lang: AppLanguage): String {
        if (millis <= 0L) return "-"
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH).apply { timeZone = zone }
        val text = sdf.format(Date(millis))
        return if (lang == AppLanguage.BN) toBanglaDateDigits(text) else text
    }

    fun toDayBounds(day: Int, month: Int, year: Int): Pair<Long, Long> {
        val start = Calendar.getInstance(zone).apply {
            clear()
            set(year, month - 1, day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val end = Calendar.getInstance(zone).apply {
            clear()
            set(year, month - 1, day, 23, 59, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
        return start to end
    }

    fun dayOfMonth(millis: Long): Int {
        val cal = Calendar.getInstance(zone).apply { timeInMillis = millis }
        return cal.get(Calendar.DAY_OF_MONTH)
    }

    fun monthOf(millis: Long): Int {
        val cal = Calendar.getInstance(zone).apply { timeInMillis = millis }
        return cal.get(Calendar.MONTH) + 1
    }

    fun yearOf(millis: Long): Int {
        val cal = Calendar.getInstance(zone).apply { timeInMillis = millis }
        return cal.get(Calendar.YEAR)
    }

    fun toBanglaDigits(input: String): String {
        val bn = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') sb.append(bn[ch - '0']) else sb.append(ch)
        }
        return sb.toString()
    }

    private fun toBanglaDateDigits(input: String): String = toBanglaDigits(input)
}

object AppStrings {
    fun t(bn: String, en: String, lang: AppLanguage): String = if (lang == AppLanguage.BN) bn else en

    fun num(value: Int, lang: AppLanguage): String {
        val s = value.toString()
        return if (lang == AppLanguage.BN) DhakaTime.toBanglaDigits(s) else s
    }

    fun num(value: Double, lang: AppLanguage, decimals: Int = 2): String {
        val formatted = if (value % 1.0 == 0.0) {
            value.toLong().toString()
        } else {
            String.format(Locale.ENGLISH, "%.${decimals}f", value)
        }
        return if (lang == AppLanguage.BN) DhakaTime.toBanglaDigits(formatted) else formatted
    }

    fun currency(amount: Double, lang: AppLanguage): String {
        val nf = NumberFormat.getNumberInstance(Locale.ENGLISH).apply {
            maximumFractionDigits = 2
            minimumFractionDigits = 0
        }
        val formatted = "৳ ${nf.format(amount)}"
        return if (lang == AppLanguage.BN) DhakaTime.toBanglaDigits(formatted) else formatted
    }

    fun monthName(month: Int, lang: AppLanguage): String {
        val bnMonths = listOf(
            "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
            "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
        )
        val enMonths = listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )
        val idx = (month - 1).coerceIn(0, 11)
        return if (lang == AppLanguage.BN) bnMonths[idx] else enMonths[idx]
    }

    fun shortMonthName(month: Int, lang: AppLanguage): String {
        val bn = listOf("জানু", "ফেব্রু", "মার্চ", "এপ্রি", "মে", "জুন", "জুলা", "আগ", "সেপ্টে", "অক্টো", "নভে", "ডিসে")
        val en = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val idx = (month - 1).coerceIn(0, 11)
        return if (lang == AppLanguage.BN) bn[idx] else en[idx]
    }

    fun weekDaysShort(lang: AppLanguage): List<String> = if (lang == AppLanguage.BN) {
        listOf("রবি", "সোম", "মঙ্গল", "বুধ", "বৃহ", "শুক্র", "শনি")
    } else {
        listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
    }
}
