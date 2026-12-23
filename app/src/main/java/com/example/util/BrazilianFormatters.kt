package com.example.util

import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

object BrazilianFormatters {
    private val ptBrLocale: Locale = Locale.Builder().setLanguage("pt").setRegion("BR").build()
    private val brDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", ptBrLocale)
    private val brShortYearDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yy", ptBrLocale)
    private val brShortDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM", ptBrLocale)
    private val brTimestampFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", ptBrLocale)
    private val fileTimestampFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd-HHmm", ptBrLocale)

    private val monthNamesPt = listOf(
        "Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho",
        "Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro"
    )

    private val monthShortNamesPt = listOf(
        "Jan", "Fev", "Mar", "Abr", "Mai", "Jun",
        "Jul", "Ago", "Set", "Out", "Nov", "Dez"
    )

    fun formatBrl(cents: Long, showPlusSign: Boolean = false): String {
        val numberFormat = NumberFormat.getNumberInstance(ptBrLocale).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        val formattedNumber = numberFormat.format(abs(cents) / 100.0)
        return when {
            cents < 0 -> "-R$ $formattedNumber"
            cents > 0 && showPlusSign -> "+R$ $formattedNumber"
            else -> "R$ $formattedNumber"
        }
    }

    fun formatBrlCompact(cents: Long): String {
        val absValue = abs(cents) / 100.0
        val sign = if (cents < 0) "-" else ""
        return when {
            absValue >= 1_000_000.0 -> "${sign}R$ ${String.format(ptBrLocale, "%.1fM", absValue / 1_000_000.0)}"
            absValue >= 1_000.0 -> "${sign}R$ ${String.format(ptBrLocale, "%.1fk", absValue / 1_000.0)}"
            else -> "${sign}R$ ${String.format(ptBrLocale, "%.0f", absValue)}"
        }
    }

    fun centsToInputText(cents: Long): String {
        if (cents == 0L) return ""
        val sign = if (cents < 0) "-" else ""
        val absCents = abs(cents)
        val reais = absCents / 100
        val centavos = absCents % 100
        return "$sign$reais,${centavos.toString().padStart(2, '0')}"
    }

    fun parseBrlToCents(rawInput: String): Long? {
        val cleaned = rawInput
            .replace("R$", "", ignoreCase = true)
            .replace(" ", "")
            .trim()
        if (cleaned.isEmpty()) return null

        val isNegative = cleaned.startsWith("-")
        val unsigned = cleaned.removePrefix("-").removePrefix("+")
        if (unsigned.isEmpty()) return null

        val normalized = when {
            unsigned.contains(',') && unsigned.contains('.') -> {
                unsigned.replace(".", "").replace(',', '.')
            }
            unsigned.contains(',') -> {
                unsigned.replace(',', '.')
            }
            unsigned.count { it == '.' } > 1 -> {
                unsigned.replace(".", "")
            }
            unsigned.contains('.') -> {
                val parts = unsigned.split('.')
                if (parts.size == 2 && parts[1].length == 3 && parts[0].isNotEmpty()) {
                    parts[0] + parts[1]
                } else {
                    unsigned
                }
            }
            else -> unsigned
        }

        val value = normalized.toBigDecimalOrNull() ?: return null
        val cents = value.movePointRight(2).setScale(0, java.math.RoundingMode.HALF_UP).toLong()
        return if (isNegative) -cents else cents
    }

    fun currentEpochDay(): Long = LocalDate.now().toEpochDay()

    fun currentYearMonth(): YearMonth = YearMonth.now()

    fun formatDateBr(epochDay: Long): String {
        return LocalDate.ofEpochDay(epochDay).format(brDateFormatter)
    }

    fun formatDateShortYearBr(epochDay: Long): String {
        return LocalDate.ofEpochDay(epochDay).format(brShortYearDateFormatter)
    }

    fun formatDateShortBr(epochDay: Long): String {
        return LocalDate.ofEpochDay(epochDay).format(brShortDateFormatter)
    }

    fun formatDateWithWeekdayBr(epochDay: Long): String {
        val date = LocalDate.ofEpochDay(epochDay)
        val weekday = when (date.dayOfWeek) {
            DayOfWeek.MONDAY -> "segunda-feira"
            DayOfWeek.TUESDAY -> "terça-feira"
            DayOfWeek.WEDNESDAY -> "quarta-feira"
            DayOfWeek.THURSDAY -> "quinta-feira"
            DayOfWeek.FRIDAY -> "sexta-feira"
            DayOfWeek.SATURDAY -> "sábado"
            DayOfWeek.SUNDAY -> "domingo"
        }
        return "${date.format(brDateFormatter)} • $weekday"
    }

    fun formatNowTimestampBr(): String {
        return LocalDateTime.now().format(brTimestampFormatter)
    }

    fun formatNowFileStamp(): String {
        return LocalDateTime.now().format(fileTimestampFormatter)
    }

    fun parseDateBrToEpochDay(input: String): Long? {
        val trimmed = input.trim()
        return runCatching {
            LocalDate.parse(trimmed, brDateFormatter).toEpochDay()
        }.getOrNull()
    }

    fun formatMonthYearBr(yearMonth: YearMonth): String {
        val monthName = monthNamesPt.getOrElse(yearMonth.monthValue - 1) { "" }
        return "$monthName ${yearMonth.year}"
    }

    fun formatMonthShortBr(yearMonth: YearMonth): String {
        val shortName = monthShortNamesPt.getOrElse(yearMonth.monthValue - 1) { "" }
        val shortYear = (yearMonth.year % 100).toString().padStart(2, '0')
        return "$shortName/$shortYear"
    }

    fun yearMonthBounds(yearMonth: YearMonth): Pair<Long, Long> {
        val start = yearMonth.atDay(1).toEpochDay()
        val end = yearMonth.atEndOfMonth().toEpochDay()
        return start to end
    }

    fun formatRelativeDayHeaderBr(epochDay: Long, todayEpochDay: Long = currentEpochDay()): String {
        val date = LocalDate.ofEpochDay(epochDay)
        val shortDate = date.format(brShortDateFormatter)
        return when (epochDay) {
            todayEpochDay -> "Hoje • $shortDate"
            todayEpochDay - 1 -> "Ontem • $shortDate"
            todayEpochDay + 1 -> "Amanhã • $shortDate"
            else -> {
                val weekday = when (date.dayOfWeek) {
                    DayOfWeek.MONDAY -> "Segunda"
                    DayOfWeek.TUESDAY -> "Terça"
                    DayOfWeek.WEDNESDAY -> "Quarta"
                    DayOfWeek.THURSDAY -> "Quinta"
                    DayOfWeek.FRIDAY -> "Sexta"
                    DayOfWeek.SATURDAY -> "Sábado"
                    DayOfWeek.SUNDAY -> "Domingo"
                }
                "$weekday • ${date.format(brDateFormatter)}"
            }
        }
    }

    /**
     * Divide um valor total em centavos em [count] parcelas inteiras sem perder centavos.
     * O centavo residual (resto da divisão) é somado na 1ª parcela.
     */
    fun splitInstallments(totalCents: Long, count: Int): List<Long> {
        val safeCount = count.coerceAtLeast(1)
        val safeTotal = totalCents.coerceAtLeast(0L)
        if (safeCount == 1) return listOf(safeTotal)
        val base = safeTotal / safeCount
        val remainder = safeTotal % safeCount
        return List(safeCount) { idx ->
            if (idx == 0) base + remainder else base
        }
    }

    fun calculateCardDueEpochDay(purchaseEpochDay: Long, closingDay: Int?, dueDay: Int?): Long {
        if (dueDay == null) return purchaseEpochDay
        val purchaseDate = LocalDate.ofEpochDay(purchaseEpochDay)
        val close = (closingDay ?: 1).coerceIn(1, 28)
        val due = dueDay.coerceIn(1, 31)

        var closingYm = YearMonth.from(purchaseDate)
        // Compras no dia do fechamento ou depois entram na fatura que fecha no mês seguinte
        if (purchaseDate.dayOfMonth >= close) {
            closingYm = closingYm.plusMonths(1)
        }
        // Se o dia de vencimento é menor ou igual ao de fechamento (ex.: fecha dia 25, vence dia 5),
        // o vencimento ocorre no mês seguinte ao do fechamento.
        val dueYm = if (due <= close) closingYm.plusMonths(1) else closingYm
        val clampedDue = due.coerceAtMost(dueYm.lengthOfMonth())
        return dueYm.atDay(clampedDue).toEpochDay()
    }

    fun addMonthsEpochDay(epochDay: Long, monthsToAdd: Int): Long {
        return LocalDate.ofEpochDay(epochDay).plusMonths(monthsToAdd.toLong()).toEpochDay()
    }

    fun parseTagsCsv(csv: String): List<String> {
        if (csv.isBlank()) return emptyList()
        return csv.split(',')
            .map { it.trim().removePrefix("#").lowercase(ptBrLocale) }
            .filter { it.isNotEmpty() }
            .distinct()
    }

    fun encodeTagsCsv(tags: List<String>): String {
        return tags
            .map { it.trim().removePrefix("#").lowercase(ptBrLocale) }
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString(",")
    }
}
