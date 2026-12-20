package com.example.core.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

/**
 * Sentralisasi formatter angka, mata uang, dan tanggal berbasis [ThreadLocal].
 * Menghindari alokasi berulang pada setiap rekomposisi Jetpack Compose sekaligus
 * tetap aman dipakai secara konkuren oleh Worker dan coroutine latar belakang.
 */
object AmanahFormatters {

    val localeId: Locale = Locale.forLanguageTag("id-ID")

    private val generalNumberTl = ThreadLocal.withInitial {
        NumberFormat.getNumberInstance(localeId)
    }
    private val integerNumberTl = ThreadLocal.withInitial {
        NumberFormat.getNumberInstance(localeId).apply { maximumFractionDigits = 0 }
    }
    private val currencyTl = ThreadLocal.withInitial {
        NumberFormat.getCurrencyInstance(localeId).apply { maximumFractionDigits = 0 }
    }

    private val dateShortTl = ThreadLocal.withInitial { SimpleDateFormat("dd MMM yyyy", localeId) }
    private val dateCompactTl = ThreadLocal.withInitial { SimpleDateFormat("d MMM yyyy", localeId) }
    private val dateLongTl = ThreadLocal.withInitial { SimpleDateFormat("dd MMMM yyyy", localeId) }
    private val dateFullDayShortMonthTl = ThreadLocal.withInitial { SimpleDateFormat("EEEE, dd MMM yyyy", localeId) }
    private val dateFullDayLongMonthTl = ThreadLocal.withInitial { SimpleDateFormat("EEEE, dd MMMM yyyy", localeId) }
    private val dateTimeShortTl = ThreadLocal.withInitial { SimpleDateFormat("dd MMM yyyy, HH:mm", localeId) }
    private val dateTimeFullTl = ThreadLocal.withInitial { SimpleDateFormat("dd MMMM yyyy HH:mm", localeId) }
    private val dateTimeSimpleTl = ThreadLocal.withInitial { SimpleDateFormat("dd MMM yyyy HH:mm", localeId) }
    private val dateTimeSlashTl = ThreadLocal.withInitial { SimpleDateFormat("dd/MM/yyyy HH:mm:ss", localeId) }
    private val dateSlashTimeTl = ThreadLocal.withInitial { SimpleDateFormat("dd/MM/yyyy HH:mm", localeId) }
    private val dateSlashTl = ThreadLocal.withInitial { SimpleDateFormat("dd/MM/yyyy", localeId) }
    private val dateCompactSlashTl = ThreadLocal.withInitial { SimpleDateFormat("dd/MM/yy", localeId) }
    private val dateCompactSlashTimeTl = ThreadLocal.withInitial { SimpleDateFormat("dd/MM/yy HH:mm", localeId) }
    private val timeHmTl = ThreadLocal.withInitial { SimpleDateFormat("HH:mm", localeId) }
    private val timeHmsTl = ThreadLocal.withInitial { SimpleDateFormat("HH:mm:ss", localeId) }
    private val timeHmsMillisTl = ThreadLocal.withInitial { SimpleDateFormat("HH:mm:ss.SSS", localeId) }
    private val monthShortTl = ThreadLocal.withInitial { SimpleDateFormat("MMM", localeId) }
    private val monthYearTl = ThreadLocal.withInitial { SimpleDateFormat("MMMM yyyy", localeId) }
    private val dayMonthShortTl = ThreadLocal.withInitial { SimpleDateFormat("d MMM", localeId) }
    private val dayMonthZeroPadTl = ThreadLocal.withInitial { SimpleDateFormat("dd MMM", localeId) }
    private val dayNameFullTl = ThreadLocal.withInitial { SimpleDateFormat("EEEE", localeId) }
    private val dayNameShortTl = ThreadLocal.withInitial { SimpleDateFormat("EEE", localeId) }
    private val dayNumberTl = ThreadLocal.withInitial { SimpleDateFormat("d", localeId) }
    private val monthYearNumericTl = ThreadLocal.withInitial { SimpleDateFormat("MM/yyyy", Locale.US) }
    private val yearOnlyTl = ThreadLocal.withInitial { SimpleDateFormat("yyyy", Locale.US) }
    private val isoDateKeyTl = ThreadLocal.withInitial { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    private val compactYmdTl = ThreadLocal.withInitial { SimpleDateFormat("yyyyMMdd", Locale.US) }
    private val fileTimestampTl = ThreadLocal.withInitial { SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US) }
    private val isoTimestampTl = ThreadLocal.withInitial { SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US) }
    private val isoTimestampMillisTl = ThreadLocal.withInitial { SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US) }
    private val isoUtcTimestampTl = ThreadLocal.withInitial { SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US) }

    fun numberFormat(): NumberFormat = generalNumberTl.get()!!
    fun integerFormat(): NumberFormat = integerNumberTl.get()!!
    fun currencyFormat(): NumberFormat = currencyTl.get()!!
    fun dateShortFormat(): SimpleDateFormat = dateShortTl.get()!!
    fun dateSlashFormat(): SimpleDateFormat = dateSlashTl.get()!!
    fun dayKeyFormat(): SimpleDateFormat = isoDateKeyTl.get()!!

    fun formatNumber(value: Number): String = generalNumberTl.get()!!.format(value)
    fun formatInteger(value: Double): String = integerNumberTl.get()!!.format(value.roundToLong())
    fun formatInteger(value: Long): String = integerNumberTl.get()!!.format(value)
    fun formatRupiah(value: Double, prefix: String = "Rp "): String = "$prefix${integerNumberTl.get()!!.format(value.roundToLong())}"
    fun formatRupiah(value: Long, prefix: String = "Rp "): String = "$prefix${integerNumberTl.get()!!.format(value)}"
    fun formatCurrency(value: Number): String = currencyTl.get()!!.format(value)

    fun formatDateShort(date: Date): String = dateShortTl.get()!!.format(date)
    fun formatDateShort(millis: Long): String = dateShortTl.get()!!.format(Date(millis))
    fun formatDateCompact(date: Date): String = dateCompactTl.get()!!.format(date)
    fun formatDateLong(date: Date): String = dateLongTl.get()!!.format(date)
    fun formatDateFullDayShortMonth(date: Date): String = dateFullDayShortMonthTl.get()!!.format(date)
    fun formatDateFullDayLongMonth(date: Date): String = dateFullDayLongMonthTl.get()!!.format(date)
    fun formatDateTimeShort(date: Date): String = dateTimeShortTl.get()!!.format(date)
    fun formatDateTimeShort(millis: Long): String = dateTimeShortTl.get()!!.format(Date(millis))
    fun formatDateTimeFull(date: Date): String = dateTimeFullTl.get()!!.format(date)
    fun formatDateTimeSimple(date: Date): String = dateTimeSimpleTl.get()!!.format(date)
    fun formatDateTimeSlash(date: Date): String = dateTimeSlashTl.get()!!.format(date)
    fun formatDateSlashTime(date: Date): String = dateSlashTimeTl.get()!!.format(date)
    fun formatDateSlash(date: Date): String = dateSlashTl.get()!!.format(date)
    fun formatDateCompactSlash(date: Date): String = dateCompactSlashTl.get()!!.format(date)
    fun parseDateSlash(raw: String): Date? = dateSlashTl.get()!!.parse(raw)
    fun formatCompactSlashTime(date: Date): String = dateCompactSlashTimeTl.get()!!.format(date)
    fun formatTimeHm(date: Date): String = timeHmTl.get()!!.format(date)
    fun formatTimeHms(date: Date): String = timeHmsTl.get()!!.format(date)
    fun formatTimeHmsMillis(date: Date): String = timeHmsMillisTl.get()!!.format(date)
    fun formatMonthShort(date: Date): String = monthShortTl.get()!!.format(date)
    fun formatMonthYear(date: Date): String = monthYearTl.get()!!.format(date)
    fun formatDayMonthShort(date: Date): String = dayMonthShortTl.get()!!.format(date)
    fun formatDayMonthZeroPad(date: Date): String = dayMonthZeroPadTl.get()!!.format(date)
    fun formatDayNameFull(date: Date): String = dayNameFullTl.get()!!.format(date)
    fun formatDayNameShort(date: Date): String = dayNameShortTl.get()!!.format(date)
    fun formatDayNumber(date: Date): String = dayNumberTl.get()!!.format(date)
    fun formatMonthYearNumeric(date: Date): String = monthYearNumericTl.get()!!.format(date)
    fun formatYear(date: Date): String = yearOnlyTl.get()!!.format(date)
    fun formatIsoDateKey(date: Date): String = isoDateKeyTl.get()!!.format(date)
    fun parseIsoDateKey(raw: String): Date? = isoDateKeyTl.get()!!.parse(raw)
    fun formatCompactYmd(date: Date): String = compactYmdTl.get()!!.format(date)
    fun formatFileTimestamp(date: Date): String = fileTimestampTl.get()!!.format(date)
    fun formatIsoTimestamp(date: Date): String = isoTimestampTl.get()!!.format(date)
    fun formatIsoTimestampMillis(date: Date): String = isoTimestampMillisTl.get()!!.format(date)
    fun formatIsoUtcTimestamp(date: Date): String = isoUtcTimestampTl.get()!!.format(date)
}
