package site.resortpro.android.ui

import java.text.NumberFormat
import java.util.Locale

internal fun formatMoney(value: Double, currency: String?, locale: Locale = Locale.getDefault()): String {
    val number = NumberFormat.getNumberInstance(locale).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }.format(value)
    val code = currency?.trim().orEmpty()
    return if (code.isEmpty()) number else "$code $number"
}
