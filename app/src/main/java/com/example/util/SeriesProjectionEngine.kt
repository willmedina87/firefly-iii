package com.example.util

import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.LaunchNature
import com.example.data.model.RecurrenceEntity
import com.example.data.model.RecurrenceFrequency
import com.example.data.model.TransactionEntity
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/**
 * Motor puro de projeção sob demanda para séries Fixas (despesas e receitas)
 * e utilitários de manipulação em 3 escopos (Somente neste mês / Neste e próximos / Todos).
 */
object SeriesProjectionEngine {

    private val installmentSuffixRegex = Regex("""\s+\d+/\d+$""")

    fun isMonthGranularity(frequency: RecurrenceFrequency): Boolean = when (frequency) {
        RecurrenceFrequency.MONTHLY,
        RecurrenceFrequency.BIMONTHLY,
        RecurrenceFrequency.QUARTERLY,
        RecurrenceFrequency.YEARLY -> true
        RecurrenceFrequency.DAILY,
        RecurrenceFrequency.WEEKLY -> false
    }

    fun occurrenceKey(frequency: RecurrenceFrequency, effectiveEpochDay: Long): String {
        return if (isMonthGranularity(frequency)) {
            val ym = YearMonth.from(LocalDate.ofEpochDay(effectiveEpochDay))
            "${ym.year}-${ym.monthValue.toString().padStart(2, '0')}"
        } else {
            "D:$effectiveEpochDay"
        }
    }

    fun parseSkippedKeys(csv: String): Set<String> {
        if (csv.isBlank()) return emptySet()
        return csv.split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
    }

    fun addSkippedKey(existingCsv: String, key: String): String {
        val updated = parseSkippedKeys(existingCsv).toMutableSet()
        updated.add(key)
        return updated.sorted().joinToString(",")
    }

    fun filterSkippedKeysFrom(existingCsv: String, frequency: RecurrenceFrequency, fromEffectiveEpochDay: Long): String {
        val keys = parseSkippedKeys(existingCsv)
        if (keys.isEmpty()) return ""
        val thresholdYm = YearMonth.from(LocalDate.ofEpochDay(fromEffectiveEpochDay))
        return keys.filter { key ->
            if (key.startsWith("D:")) {
                val day = key.removePrefix("D:").toLongOrNull() ?: return@filter false
                day >= fromEffectiveEpochDay
            } else {
                val parts = key.split('-')
                if (parts.size == 2) {
                    val y = parts[0].toIntOrNull()
                    val m = parts[1].toIntOrNull()
                    if (y != null && m != null && m in 1..12) {
                        !YearMonth.of(y, m).isBefore(thresholdYm)
                    } else false
                } else false
            }
        }.sorted().joinToString(",")
    }

    fun stepDate(anchor: LocalDate, frequency: RecurrenceFrequency, stepIndex: Long): LocalDate {
        return when (frequency) {
            RecurrenceFrequency.DAILY -> anchor.plusDays(stepIndex)
            RecurrenceFrequency.WEEKLY -> anchor.plusWeeks(stepIndex)
            RecurrenceFrequency.MONTHLY -> anchor.plusMonths(stepIndex)
            RecurrenceFrequency.BIMONTHLY -> anchor.plusMonths(stepIndex * 2L)
            RecurrenceFrequency.QUARTERLY -> anchor.plusMonths(stepIndex * 3L)
            RecurrenceFrequency.YEARLY -> anchor.plusYears(stepIndex)
        }
    }

    private fun estimateStartStep(anchor: LocalDate, rangeStart: LocalDate, frequency: RecurrenceFrequency): Long {
        if (!rangeStart.isAfter(anchor)) return 0L
        val raw = when (frequency) {
            RecurrenceFrequency.DAILY -> ChronoUnit.DAYS.between(anchor, rangeStart)
            RecurrenceFrequency.WEEKLY -> ChronoUnit.WEEKS.between(anchor, rangeStart)
            RecurrenceFrequency.MONTHLY -> ChronoUnit.MONTHS.between(YearMonth.from(anchor), YearMonth.from(rangeStart))
            RecurrenceFrequency.BIMONTHLY -> ChronoUnit.MONTHS.between(YearMonth.from(anchor), YearMonth.from(rangeStart)) / 2L
            RecurrenceFrequency.QUARTERLY -> ChronoUnit.MONTHS.between(YearMonth.from(anchor), YearMonth.from(rangeStart)) / 3L
            RecurrenceFrequency.YEARLY -> ChronoUnit.YEARS.between(anchor, rangeStart)
        }
        return (raw - 2L).coerceAtLeast(0L)
    }

    fun deterministicVirtualId(seriesId: Long, occurrenceEpochDay: Long): Long {
        var h = seriesId * 1_000_003L + occurrenceEpochDay * 9_176L + 7_919L
        h = h xor (h ushr 33)
        h *= -0xae502812aa7333L
        h = h xor (h ushr 33)
        val positive = (h and Long.MAX_VALUE).coerceAtLeast(1L)
        return -positive
    }

    /**
     * Projeta ocorrências virtuais (id < 0, isSettled = false) para todas as séries Fixas ativas
     * dentro do intervalo [rangeStartEpochDay..rangeEndEpochDay], ignorando meses já materializados
     * em [realTransactions] ou pulados em [RecurrenceEntity.skippedDaysCsv].
     */
    fun projectSeriesForRange(
        seriesList: List<RecurrenceEntity>,
        realTransactions: List<TransactionEntity>,
        accountsById: Map<Long, AccountEntity>,
        rangeStartEpochDay: Long,
        rangeEndEpochDay: Long
    ): List<TransactionEntity> {
        if (seriesList.isEmpty() || rangeEndEpochDay < rangeStartEpochDay) return emptyList()

        val materializedBySeries = realTransactions
            .filter { it.recurrenceId != null && it.launchNature == LaunchNature.FIXED }
            .groupBy { it.recurrenceId!! }

        val rangeStartDate = LocalDate.ofEpochDay(rangeStartEpochDay)
        val result = mutableListOf<TransactionEntity>()

        for (series in seriesList) {
            if (!series.active) continue
            val endLimit = series.endEpochDay
            if (endLimit != null && endLimit < rangeStartEpochDay) continue

            val effectiveUpperBound = if (endLimit != null) minOf(rangeEndEpochDay, endLimit) else rangeEndEpochDay
            val anchorDate = LocalDate.ofEpochDay(series.nextRunEpochDay)
            val sourceAcc = accountsById[series.sourceAccountId]
            val isCard = sourceAcc?.type == AccountType.CREDIT_CARD

            val materializedKeys = materializedBySeries[series.id]
                .orEmpty()
                .map { tx ->
                    val eff = if (isCard) tx.dueEpochDay else tx.epochDay
                    occurrenceKey(series.frequency, eff)
                }
                .toSet()
            val skippedKeys = parseSkippedKeys(series.skippedDaysCsv)

            var step = estimateStartStep(anchorDate, rangeStartDate, series.frequency)
            var guard = 0
            val maxIterations = 4000

            while (guard < maxIterations) {
                val occDate = stepDate(anchorDate, series.frequency, step)
                val occEpochDay = occDate.toEpochDay()
                val occDueEpochDay = if (isCard && sourceAcc.dueDay != null) {
                    BrazilianFormatters.calculateCardDueEpochDay(occEpochDay, sourceAcc.closingDay, sourceAcc.dueDay)
                } else {
                    occEpochDay
                }
                val effectiveDate = if (isCard) occDueEpochDay else occEpochDay

                if (effectiveDate > effectiveUpperBound) {
                    break
                }

                if (effectiveDate >= rangeStartEpochDay) {
                    val key = occurrenceKey(series.frequency, effectiveDate)
                    if (key !in materializedKeys && key !in skippedKeys) {
                        result.add(
                            TransactionEntity(
                                id = deterministicVirtualId(series.id, occEpochDay),
                                description = series.title,
                                amountCents = series.amountCents,
                                type = series.type,
                                epochDay = occEpochDay,
                                dueEpochDay = occDueEpochDay,
                                isSettled = false,
                                settledEpochDay = null,
                                launchNature = LaunchNature.FIXED,
                                sourceAccountId = series.sourceAccountId,
                                destinationAccountId = series.destinationAccountId,
                                categoryId = series.categoryId,
                                subcategoryId = series.subcategoryId,
                                budgetId = series.budgetId,
                                recurrenceId = series.id,
                                tagsCsv = series.tagsCsv,
                                notes = series.notes,
                                createdAtMillis = 0L
                            )
                        )
                    }
                }
                step++
                guard++
            }
        }
        return result
    }

    fun stripInstallmentSuffix(description: String): String {
        return description.trim().replace(installmentSuffixRegex, "").trim()
    }

    fun replaceDayOfMonthKeepingMonth(targetEpochDay: Long, desiredDayOfMonth: Int): Long {
        val date = LocalDate.ofEpochDay(targetEpochDay)
        val clampedDay = desiredDayOfMonth.coerceIn(1, date.lengthOfMonth())
        return date.withDayOfMonth(clampedDay).toEpochDay()
    }
}
