package com.sethu.vehicleservice.util

import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object Formats {
    private val indiaLocale: Locale = Locale.forLanguageTag("en-IN")
    private val dateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy")
    private val dateTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy hh:mm a", Locale.ENGLISH)

    fun date(date: LocalDate?): String = date?.format(dateFormatter) ?: "-"

    fun number(value: Int): String = NumberFormat.getIntegerInstance(indiaLocale).format(value)

    fun km(value: Int): String = "${number(value)} km"

    fun money(value: Double): String {
        val nf = NumberFormat.getNumberInstance(indiaLocale)
        val whole = value % 1.0 == 0.0
        nf.minimumFractionDigits = if (whole) 0 else 2
        nf.maximumFractionDigits = if (whole) 0 else 2
        return "₹" + nf.format(value)
    }

    fun plainAmount(value: Double): String =
        if (value % 1.0 == 0.0) value.toLong().toString() else String.format(Locale.US, "%.2f", value)

    fun dateTime(millis: Long): String =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(dateTimeFormatter)
}
