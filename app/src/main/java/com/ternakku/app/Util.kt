package com.ternakku.app

import java.time.LocalDate
import java.time.Period
import java.time.format.DateTimeFormatter
import java.util.Locale

object Fmt {
    fun today(): String = LocalDate.now().toString()

    fun tanggalIndo(s: String?): String {
        if (s.isNullOrBlank()) return "-"
        return try {
            LocalDate.parse(s).format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale("id", "ID")))
        } catch (e: Exception) {
            s
        }
    }

    fun umur(tanggalLahir: String): String {
        return try {
            val p = Period.between(LocalDate.parse(tanggalLahir), LocalDate.now())
            if (p.years > 0) "${p.years} th ${p.months} bln" else "${p.months} bln ${p.days} hr"
        } catch (e: Exception) {
            "-"
        }
    }

    fun tambahHari(tanggal: String, hari: Long): String =
        LocalDate.parse(tanggal).plusDays(hari).toString()
}
