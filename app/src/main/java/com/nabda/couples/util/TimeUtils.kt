package com.nabda.couples.util

import com.nabda.couples.data.model.AppLanguage
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object TimeUtils {

    private fun localeFor(lang: AppLanguage): Locale = when (lang) {
        AppLanguage.EN -> Locale.ENGLISH
        AppLanguage.ID -> Locale("id", "ID")
        else -> Locale("ar")
    }

    fun formatDateTime(timestamp: Long, lang: AppLanguage = AppLanguage.AR_GULF): String {
        return SimpleDateFormat("d MMM, hh:mm a", localeFor(lang)).format(Date(timestamp))
    }

    fun formatDate(timestamp: Long, lang: AppLanguage = AppLanguage.AR_GULF): String {
        return SimpleDateFormat("d MMMM yyyy", localeFor(lang)).format(Date(timestamp))
    }

    fun formatShortDate(timestamp: Long, lang: AppLanguage = AppLanguage.AR_GULF): String {
        return SimpleDateFormat("d MMM yyyy", localeFor(lang)).format(Date(timestamp))
    }

    /**
     * Exact human-friendly timestamp requested for notifications & ping cards:
     * - < 1 min: الآن / Just now / Barusan
     * - < 60 min: قبل 5 دقائق / 5 min ago / 5 menit lalu
     * - < 24 hours: قبل 20 ساعة / 20 hours ago / 20 jam lalu
     * - Yesterday (exceeded 24h or previous day): أمس / Yesterday / Kemarin
     * - Day before yesterday: قبل أمس / 2 days ago / Kemarin lusa
     * - Older: Full date (e.g. 28 ديسمبر 2026)
     */
    fun formatRelative(timestamp: Long, lang: AppLanguage = AppLanguage.AR_GULF): String {
        val nowMs = System.currentTimeMillis()
        val diffMs = (nowMs - timestamp).coerceAtLeast(0L)
        val minutes = diffMs / 60_000L
        val hours = minutes / 60L

        if (minutes < 1) {
            return when (lang) {
                AppLanguage.EN -> "Just now"
                AppLanguage.ID -> "Barusan"
                AppLanguage.AR_EGYPT -> "دلوقتي"
                AppLanguage.AR_LEVANT -> "هلق"
                else -> "الآن"
            }
        }
        if (minutes < 60) {
            return when (lang) {
                AppLanguage.EN -> "$minutes min ago"
                AppLanguage.ID -> "$minutes menit lalu"
                else -> if (minutes == 1L) "قبل دقيقة" else if (minutes == 2L) "قبل دقيقتين" else if (minutes in 3..10) "قبل $minutes دقائق" else "قبل $minutes دقيقة"
            }
        }
        if (hours < 24) {
            return when (lang) {
                AppLanguage.EN -> if (hours == 1L) "1 hour ago" else "$hours hours ago"
                AppLanguage.ID -> "$hours jam lalu"
                else -> if (hours == 1L) "قبل ساعة" else if (hours == 2L) "قبل ساعتين" else if (hours in 3..10) "قبل $hours ساعات" else "قبل $hours ساعة"
            }
        }

        // Check calendar day difference for >= 24h
        val calNow = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val calTarget = Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val dayDiff = ((calNow.timeInMillis - calTarget.timeInMillis) / (24L * 3600_000L)).coerceAtLeast(1L)

        return when (dayDiff) {
            1L -> when (lang) {
                AppLanguage.EN -> "Yesterday • ${formatTimeOnly(timestamp, lang)}"
                AppLanguage.ID -> "Kemarin • ${formatTimeOnly(timestamp, lang)}"
                AppLanguage.AR_EGYPT -> "إمبارح • ${formatTimeOnly(timestamp, lang)}"
                AppLanguage.AR_LEVANT -> "مبارح • ${formatTimeOnly(timestamp, lang)}"
                else -> "أمس • ${formatTimeOnly(timestamp, lang)}"
            }
            2L -> when (lang) {
                AppLanguage.EN -> "2 days ago • ${formatTimeOnly(timestamp, lang)}"
                AppLanguage.ID -> "Kemarin lusa • ${formatTimeOnly(timestamp, lang)}"
                AppLanguage.AR_EGYPT -> "أول إمبارح • ${formatTimeOnly(timestamp, lang)}"
                AppLanguage.AR_LEVANT -> "أول مبارح • ${formatTimeOnly(timestamp, lang)}"
                else -> "قبل أمس • ${formatTimeOnly(timestamp, lang)}"
            }
            else -> "${formatShortDate(timestamp, lang)} • ${formatTimeOnly(timestamp, lang)}"
        }
    }

    fun formatTimeOnly(timestamp: Long, lang: AppLanguage = AppLanguage.AR_GULF): String {
        return SimpleDateFormat("hh:mm a", localeFor(lang)).format(Date(timestamp))
    }

    fun formatCountdown(futureTimestamp: Long, lang: AppLanguage = AppLanguage.AR_GULF): String {
        val diffMs = futureTimestamp - System.currentTimeMillis()
        if (diffMs <= 0) {
            return when (lang) {
                AppLanguage.EN -> "Now"
                AppLanguage.ID -> "Sekarang"
                else -> "الآن"
            }
        }
        val minutes = diffMs / 60_000L
        val hours = minutes / 60L
        val remMinutes = minutes % 60L
        val days = hours / 24L
        return when (lang) {
            AppLanguage.EN -> when {
                days > 0 -> "in ${days}d ${hours % 24}h"
                hours > 0 && remMinutes > 0 -> "in ${hours}h ${remMinutes}m"
                hours > 0 -> "in ${hours}h"
                minutes > 0 -> "in ${minutes}m"
                else -> "Soon"
            }
            AppLanguage.ID -> when {
                days > 0 -> "$days hari ${hours % 24} jam lagi"
                hours > 0 && remMinutes > 0 -> "$hours jam $remMinutes mnt lagi"
                hours > 0 -> "$hours jam lagi"
                minutes > 0 -> "$minutes mnt lagi"
                else -> "Sebentar lagi"
            }
            else -> when {
                days > 0 -> "بعد $days يوم"
                hours > 0 && remMinutes > 0 -> "بعد $hours س و $remMinutes د"
                hours > 0 -> "بعد $hours ساعة"
                minutes > 0 -> "بعد $minutes دقيقة"
                else -> "خلال لحظات"
            }
        }
    }

    fun formatHourMinute(hour: Int, minute: Int, lang: AppLanguage = AppLanguage.AR_GULF): String {
        val period = when {
            lang == AppLanguage.EN -> if (hour < 12) "AM" else "PM"
            lang == AppLanguage.ID -> if (hour < 12) "pagi" else if (hour < 18) "sore" else "malam"
            else -> if (hour < 12) "ص" else "م"
        }
        val displayHour = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        return String.format(Locale.US, "%02d:%02d %s", displayHour, minute, period)
    }

    fun formatInterval(intervalMinutes: Int, lang: AppLanguage = AppLanguage.AR_GULF): String {
        return when (lang) {
            AppLanguage.EN -> when {
                intervalMinutes < 60 -> "Every $intervalMinutes min"
                intervalMinutes == 60 -> "Every hour"
                intervalMinutes % 60 == 0 -> "Every ${intervalMinutes / 60} hrs"
                else -> "Every ${intervalMinutes / 60}h ${intervalMinutes % 60}m"
            }
            AppLanguage.ID -> when {
                intervalMinutes < 60 -> "Tiap $intervalMinutes mnt"
                intervalMinutes == 60 -> "Tiap 1 jam"
                intervalMinutes % 60 == 0 -> "Tiap ${intervalMinutes / 60} jam"
                else -> "Tiap ${intervalMinutes / 60} jam ${intervalMinutes % 60} mnt"
            }
            else -> when {
                intervalMinutes < 60 -> "كل $intervalMinutes دقيقة"
                intervalMinutes == 60 -> "كل ساعة"
                intervalMinutes % 60 == 0 -> "كل ${intervalMinutes / 60} ساعات"
                else -> "كل ${intervalMinutes / 60} س و ${intervalMinutes % 60} د"
            }
        }
    }

    fun calculateDaysTogether(startDateMs: Long): Long {
        val diff = (System.currentTimeMillis() - startDateMs).coerceAtLeast(0L)
        return diff / (24L * 60L * 60L * 1000L)
    }

    fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadiusKm * c
    }

    fun formatDistance(km: Double, lang: AppLanguage = AppLanguage.AR_GULF): String {
        return if (km < 1.0) {
            val m = (km * 1000).toInt()
            when (lang) {
                AppLanguage.EN, AppLanguage.ID -> "$m m"
                else -> "$m متر"
            }
        } else {
            val formatted = String.format(Locale.US, "%.1f", km)
            when (lang) {
                AppLanguage.EN, AppLanguage.ID -> "$formatted km"
                else -> "$formatted كم"
            }
        }
    }
}
