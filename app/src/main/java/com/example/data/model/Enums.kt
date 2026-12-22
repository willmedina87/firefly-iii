package com.example.data.model

import java.time.LocalDate

enum class AccountType(val labelPt: String, val isLiability: Boolean) {
    CHECKING_PIX("Conta Corrente / Pix", false),
    CREDIT_CARD("Cartão de Crédito", true),
    CASH("Carteira / Dinheiro", false),
    SAVINGS("Poupança / Reserva", false),
    INVESTMENT("Investimentos", false)
}

enum class CardBrand(val labelPt: String, val brandColorHex: Long) {
    NONE("Padrão", 0xFF0B6E53),
    NUBANK("Nubank", 0xFF820AD1),
    INTER("Inter", 0xFFFF7A00),
    GENERIC("Outro Cartão", 0xFF475569)
}

enum class TransactionType(val labelPt: String) {
    EXPENSE("Despesa"),
    INCOME("Receita"),
    TRANSFER("Transferência")
}

enum class LaunchNature(val labelPt: String) {
    VARIABLE("Variável"),
    FIXED("Fixa"),
    INSTALLMENT("Parcelada")
}

enum class SettlementFilter(val labelPt: String) {
    ALL("Todas"),
    SETTLED("Efetivadas"),
    PENDING("Não efetivadas")
}

enum class PdfReportTemplate(val labelPt: String, val filePrefix: String) {
    EXPENSES("Despesas", "Despesas"),
    INCOMES("Receitas", "Receitas"),
    STATEMENT("Extrato / Cartão", "Extrato")
}

enum class CategoryScope(val labelPt: String) {
    EXPENSE("Despesa"),
    INCOME("Receita"),
    BOTH("Ambos")
}

enum class RecurrenceFrequency(val labelPt: String) {
    DAILY("Diária"),
    WEEKLY("Semanal"),
    MONTHLY("Mensal"),
    BIMONTHLY("Bimestral"),
    QUARTERLY("Trimestral"),
    YEARLY("Anual");

    fun nextDate(from: LocalDate): LocalDate = when (this) {
        DAILY -> from.plusDays(1)
        WEEKLY -> from.plusWeeks(1)
        MONTHLY -> from.plusMonths(1)
        BIMONTHLY -> from.plusMonths(2)
        QUARTERLY -> from.plusMonths(3)
        YEARLY -> from.plusYears(1)
    }

    fun nextEpochDay(fromEpochDay: Long): Long {
        return nextDate(LocalDate.ofEpochDay(fromEpochDay)).toEpochDay()
    }
}

enum class BillStatus(val labelPt: String) {
    PAID_THIS_CYCLE("Paga"),
    OVERDUE("Atrasada"),
    DUE_SOON("Vence em breve"),
    UPCOMING("Prevista")
}

enum class ReportRange(val labelPt: String, val months: Int) {
    MONTH("Mês atual", 1),
    QUARTER("3 meses", 3),
    HALF_YEAR("6 meses", 6),
    YEAR("12 meses", 12),
    CUSTOM("Personalizado", 0)
}

enum class CapturedNotificationStatus(val labelPt: String) {
    PENDING("Pendente"),
    APPROVED("Confirmada"),
    DISMISSED("Ignorada")
}

