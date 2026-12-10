package com.strukku.app.receipt

/** Uang disimpan sebagai rupiah utuh. */
object Money {

    /** 403200 menjadi "403.200". */
    fun format(value: Long): String {
        val negative = value < 0
        val digits = Math.abs(value).toString()
        val out = StringBuilder()
        for ((index, ch) in digits.withIndex()) {
            if (index > 0 && (digits.length - index) % 3 == 0) out.append('.')
            out.append(ch)
        }
        return if (negative) "-$out" else out.toString()
    }

    /** "Rp 15.000" atau "15000" menjadi 15000. */
    fun parse(text: String): Long =
        text.filter { it.isDigit() }.take(12).ifEmpty { "0" }.toLong()
}
