package app.cinethos.mobile.core.time

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * ISO-8601 UTC helpers. minSdk 23 has no `java.time`, so dates use
 * SimpleDateFormat with an explicit UTC time zone and locale.
 */
object IsoTime {
    private fun formatter(pattern: String): SimpleDateFormat =
        SimpleDateFormat(pattern, Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }

    fun nowIso(): String = format(System.currentTimeMillis())

    fun format(epochMillis: Long): String = formatter("yyyy-MM-dd'T'HH:mm:ss'Z'").format(Date(epochMillis))

    /** `yyyy-MM-dd`, used in exported file names. */
    fun dateStamp(epochMillis: Long = System.currentTimeMillis()): String =
        formatter("yyyy-MM-dd").format(Date(epochMillis))

    /** Returns epoch millis, or null when the value is not a parseable ISO instant. */
    fun parseIso(value: String?): Long? {
        val text = value?.trim().orEmpty()
        if (text.isEmpty()) return null
        val pattern = when {
            text.length >= 19 -> "yyyy-MM-dd'T'HH:mm:ss"
            text.length >= 10 -> "yyyy-MM-dd"
            else -> return null
        }
        return try {
            formatter(pattern).parse(text.substring(0, if (pattern == "yyyy-MM-dd") 10 else 19))?.time
        } catch (_: Exception) {
            null
        }
    }
}
