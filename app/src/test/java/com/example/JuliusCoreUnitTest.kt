package com.example

import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.BudgetEntity
import com.example.data.model.CardBrand
import com.example.data.model.CategoryEntity
import com.example.data.model.LaunchNature
import com.example.data.model.MerchantRuleEntity
import com.example.data.model.TransactionDisplay
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.notifications.BrazilianNotificationParser
import com.example.notifications.NotificationSourceRegistry
import com.example.ui.FireflyViewModel
import com.example.util.BrazilianFormatters
import com.example.util.DataPortabilityManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class JuliusCoreUnitTest {

    @Test
    fun splitInstallments_preservesExactCentTotal() {
        val parts3 = BrazilianFormatters.splitInstallments(10_000L, 3)
        assertEquals(listOf(3334L, 3333L, 3333L), parts3)
        assertEquals(10_000L, parts3.sum())

        val parts12 = BrazilianFormatters.splitInstallments(100_000L, 12)
        assertEquals(12, parts12.size)
        assertEquals(100_000L, parts12.sum())
        assertEquals(8337L, parts12.first())
        assertEquals(8333L, parts12.last())

        val parts1 = BrazilianFormatters.splitInstallments(5_550L, 1)
        assertEquals(listOf(5_550L), parts1)
    }

    @Test
    fun calculateCardDueEpochDay_handlesBeforeAndAfterClosingAndFebClamping() {
        // Fecha dia 1, vence dia 8 -> compra em 15/01 entra na fatura que fecha 01/02 e vence 08/02
        val p1 = LocalDate.of(2026, 1, 15).toEpochDay()
        val due1 = LocalDate.ofEpochDay(BrazilianFormatters.calculateCardDueEpochDay(p1, closingDay = 1, dueDay = 8))
        assertEquals(LocalDate.of(2026, 2, 8), due1)

        // Fecha dia 25, vence dia 5 -> compra em 20/01 (antes do fechamento 25/01) vence em 05/02
        val p2 = LocalDate.of(2026, 1, 20).toEpochDay()
        val due2 = LocalDate.ofEpochDay(BrazilianFormatters.calculateCardDueEpochDay(p2, closingDay = 25, dueDay = 5))
        assertEquals(LocalDate.of(2026, 2, 5), due2)

        // Fecha dia 25, vence dia 5 -> compra em 26/01 (após fechamento) fecha 25/02 e vence em 05/03
        val p3 = LocalDate.of(2026, 1, 26).toEpochDay()
        val due3 = LocalDate.ofEpochDay(BrazilianFormatters.calculateCardDueEpochDay(p3, closingDay = 25, dueDay = 5))
        assertEquals(LocalDate.of(2026, 3, 5), due3)

        // Vencimento dia 31 em fevereiro deve ser ajustado para 28/02 (ano não bissexto)
        val p4 = LocalDate.of(2026, 2, 5).toEpochDay()
        val due4 = LocalDate.ofEpochDay(BrazilianFormatters.calculateCardDueEpochDay(p4, closingDay = 10, dueDay = 31))
        assertEquals(LocalDate.of(2026, 2, 28), due4)
    }

    @Test
    fun formatRelativeDayHeaderBr_formatsTodayYesterdayTomorrow() {
        val today = LocalDate.of(2026, 12, 22).toEpochDay()
        assertTrue(BrazilianFormatters.formatRelativeDayHeaderBr(today, today).startsWith("Hoje"))
        assertTrue(BrazilianFormatters.formatRelativeDayHeaderBr(today - 1, today).startsWith("Ontem"))
        assertTrue(BrazilianFormatters.formatRelativeDayHeaderBr(today + 1, today).startsWith("Amanhã"))
    }

    @Test
    fun notificationParser_appliesLearnedMerchantRuleOverHeuristics() {
        val nubank = NotificationSourceRegistry.findByKey("nubank")!!
        val accounts = listOf(
            AccountEntity(id = 1L, name = "Conta Pix", type = AccountType.CHECKING_PIX),
            AccountEntity(id = 2L, name = "Nubank", type = AccountType.CREDIT_CARD, cardBrand = CardBrand.NUBANK)
        )
        val categories = listOf(
            CategoryEntity(id = 10L, name = "Alimentação"),
            CategoryEntity(id = 20L, name = "Lazer")
        )
        val rules = listOf(
            MerchantRuleEntity(
                id = 1L,
                normalizedPattern = "padaria central",
                displayPattern = "Padaria Central",
                categoryId = 20L,
                accountId = 1L
            )
        )

        val captured = BrazilianNotificationParser.buildCapturedEntity(
            source = nubank,
            sourcePackage = "com.nu.production",
            rawTitle = "Compra aprovada",
            rawBody = "Compra de R$ 42,50 aprovada em Padaria Central com o cartão de crédito.",
            accounts = accounts,
            categories = categories,
            preferredAccountId = 2L,
            learnedRules = rules
        )

        assertNotNull(captured)
        assertEquals("Padaria Central", captured!!.parsedDescription)
        assertEquals(4250L, captured.parsedAmountCents)
        assertEquals(20L, captured.suggestedCategoryId) // learned rule wins over heuristic Alimentação
        assertEquals(1L, captured.suggestedAccountId)   // learned rule wins over preferredAccountId
    }

    @Test
    fun notificationParser_ignoresOtpAndParsesInstallments() {
        val sms = NotificationSourceRegistry.findByKey("sms")!!
        val otp = BrazilianNotificationParser.parse(sms, "Itaú", "Seu código de verificação é 123456 para R$ 10,00")
        assertNull(otp)

        val parsed = BrazilianNotificationParser.parse(
            sms,
            "Itaú SMS",
            "Compra aprovada no cartao em Loja Teste de R$ 300,00 em 3x."
        )
        assertNotNull(parsed)
        assertEquals(30_000L, parsed!!.amountCents)
        assertEquals(3, parsed.installments)
        assertEquals(TransactionType.EXPENSE, parsed.type)
    }

    @Test
    fun dataPortability_csvExportJsonBackupAndOfxCsvImport() {
        val acc = AccountEntity(id = 1L, name = "Nubank", type = AccountType.CREDIT_CARD, cardBrand = CardBrand.NUBANK)
        val cat = CategoryEntity(id = 5L, name = "Alimentação")
        val budget = BudgetEntity(id = 9L, name = "Alimentação", monthlyLimitCents = 150_000L, categoryId = 5L)
        val tx = TransactionEntity(
            id = 100L,
            description = "Padaria; Especial",
            amountCents = 2590L,
            type = TransactionType.EXPENSE,
            epochDay = LocalDate.of(2026, 12, 22).toEpochDay(),
            sourceAccountId = 1L,
            categoryId = 5L,
            tagsCsv = "pix"
        )

        // 1. CSV export
        val csv = DataPortabilityManager.exportTransactionsCsv(
            listOf(
                TransactionDisplay(
                    transaction = tx,
                    sourceAccountName = acc.name,
                    destinationAccountName = null,
                    categoryName = cat.name,
                    subcategoryName = null,
                    categoryColorHex = cat.colorHex,
                    categoryIconKey = cat.iconKey,
                    budgetName = budget.name,
                    tags = listOf("pix")
                )
            )
        )
        assertTrue(csv.startsWith("\uFEFFData;Vencimento;"))
        assertTrue(csv.contains("\"Padaria; Especial\""))
        assertTrue(csv.contains("-25,90"))

        // 2. JSON backup round-trip
        val json = DataPortabilityManager.serializeBackup(
            accounts = listOf(acc),
            categories = listOf(cat),
            subcategories = emptyList(),
            budgets = listOf(budget),
            transactions = listOf(tx),
            piggyBanks = emptyList(),
            piggyEvents = emptyList(),
            bills = emptyList(),
            recurrences = emptyList(),
            tags = emptyList()
        )
        val restored = DataPortabilityManager.backupToEntities(DataPortabilityManager.deserializeBackup(json))
        assertEquals(1, restored.budgets.size)
        assertEquals(5L, restored.budgets.first().categoryId)
        assertEquals(1, restored.transactions.size)
        assertEquals(2590L, restored.transactions.first().amountCents)

        // 3. Nubank CSV import
        val nubankCsv = """
            date,title,amount
            2026-12-20,Supermercado Extra,149.90
            2026-12-21,Estorno Loja,-50.00
        """.trimIndent()
        val csvRows = DataPortabilityManager.parseStatementFile(nubankCsv, isCreditCardTarget = true)
        assertEquals(2, csvRows.size)
        assertEquals(TransactionType.EXPENSE, csvRows[0].type)
        assertEquals(14990L, csvRows[0].amountCents)
        assertEquals(TransactionType.INCOME, csvRows[1].type)
        assertEquals(5000L, csvRows[1].amountCents)

        // 4. OFX import
        val ofx = """
            OFXHEADER:100
            <OFX><BANKMSGSRSV1><STMTTRNRS><STMTRS><BANKTRANLIST>
            <STMTTRN>
            <TRNTYPE>DEBIT
            <DTPOSTED>20261218120000[-3:BRT]
            <TRNAMT>-89.50
            <MEMO>Posto Ipiranga
            </STMTTRN>
            <STMTTRN>
            <TRNTYPE>CREDIT
            <DTPOSTED>20261219120000[-3:BRT]
            <TRNAMT>1200.00
            <MEMO>Pix Recebido Cliente
            </STMTTRN>
            </BANKTRANLIST></STMTRS></STMTTRNRS></BANKMSGSRSV1></OFX>
        """.trimIndent()
        val ofxRows = DataPortabilityManager.parseStatementFile(ofx, isCreditCardTarget = false)
        assertEquals(2, ofxRows.size)
        assertEquals("Posto Ipiranga", ofxRows[0].description)
        assertEquals(TransactionType.EXPENSE, ofxRows[0].type)
        assertEquals(8950L, ofxRows[0].amountCents)
        assertEquals(TransactionType.INCOME, ofxRows[1].type)
        assertEquals(120000L, ofxRows[1].amountCents)
    }

    @Test
    fun computeAccountsWithBalance_startsZeroInFirstMonthAndExcludesFutureMonths() {
        val checking = AccountEntity(id = 1L, name = "Conta Corrente", type = AccountType.CHECKING_PIX, initialBalanceCents = 0L)
        val wallet = AccountEntity(id = 2L, name = "Carteira", type = AccountType.CASH, initialBalanceCents = 0L)
        val card = AccountEntity(
            id = 3L,
            name = "Nubank",
            type = AccountType.CREDIT_CARD,
            initialBalanceCents = 0L,
            creditLimitCents = 500_000L,
            cardBrand = CardBrand.NUBANK
        )
        val accounts = listOf(checking, wallet, card)

        val janStart = LocalDate.of(2026, 1, 1).toEpochDay()
        val janEnd = LocalDate.of(2026, 1, 31).toEpochDay()
        val febStart = LocalDate.of(2026, 2, 1).toEpochDay()
        val febEnd = LocalDate.of(2026, 2, 28).toEpochDay()

        val futureCardInstallment = TransactionEntity(
            id = 10L,
            description = "Notebook 1/2",
            amountCents = 150_000L,
            type = TransactionType.EXPENSE,
            epochDay = LocalDate.of(2026, 1, 20).toEpochDay(),
            dueEpochDay = LocalDate.of(2026, 2, 8).toEpochDay(),
            isSettled = false,
            sourceAccountId = 3L
        )
        val febSalary = TransactionEntity(
            id = 11L,
            description = "Salário",
            amountCents = 500_000L,
            type = TransactionType.INCOME,
            epochDay = LocalDate.of(2026, 2, 5).toEpochDay(),
            dueEpochDay = LocalDate.of(2026, 2, 5).toEpochDay(),
            isSettled = true,
            sourceAccountId = 1L
        )
        val febCashExpense = TransactionEntity(
            id = 12L,
            description = "Padaria",
            amountCents = 5_000L,
            type = TransactionType.EXPENSE,
            epochDay = LocalDate.of(2026, 2, 6).toEpochDay(),
            dueEpochDay = LocalDate.of(2026, 2, 6).toEpochDay(),
            isSettled = true,
            sourceAccountId = 2L
        )

        // Em Janeiro (primeiro mês), nenhum lançamento vence/ocorre em Janeiro -> tudo deve iniciar zerado
        val janAccounts = com.example.ui.FireflyViewModel.computeAccountsWithBalance(
            accounts = accounts,
            transactions = listOf(futureCardInstallment, febSalary, febCashExpense),
            monthStart = janStart,
            monthEnd = janEnd
        )
        assertEquals(0L, janAccounts.first { it.account.id == 1L }.currentBalanceCents)
        assertEquals(0L, janAccounts.first { it.account.id == 2L }.currentBalanceCents)
        assertEquals(0L, janAccounts.first { it.account.id == 3L }.currentBalanceCents)
        assertEquals(0L, janAccounts.first { it.account.id == 3L }.currentInvoiceCents)
        // Limite usado ainda considera parcelas em aberto no cartão
        assertEquals(150_000L, janAccounts.first { it.account.id == 3L }.usedCreditCents)

        // Em Fevereiro: Receitas = 5000, Despesas = 1550 (1500 cartão + 50 carteira) -> Economia Mensal = 3450
        val febAccounts = com.example.ui.FireflyViewModel.computeAccountsWithBalance(
            accounts = accounts,
            transactions = listOf(futureCardInstallment, febSalary, febCashExpense),
            monthStart = febStart,
            monthEnd = febEnd
        )
        val febIncome = febAccounts.sumOf { it.monthIncomeCents }
        val febExpense = febAccounts.sumOf { it.monthExpenseCents }
        assertEquals(345_000L, febIncome - febExpense)
        // Saldo líquido (Conta Corrente + Carteira) = 5000 - 50 = 4950 (separado da fatura do cartão)
        val febLiquid = febAccounts
            .filter { it.account.type == AccountType.CHECKING_PIX || it.account.type == AccountType.CASH }
            .sumOf { it.currentBalanceCents }
        assertEquals(495_000L, febLiquid)
    }

    @Test
    fun seriesProjectionEngine_projectsFutureMonthsWithoutDriftOrRetroactivity() {
        val checking = AccountEntity(id = 1L, name = "Conta Corrente", type = AccountType.CHECKING_PIX)
        val accountsById = mapOf(1L to checking)

        val jan31 = LocalDate.of(2026, 1, 31).toEpochDay()
        val series = com.example.data.model.RecurrenceEntity(
            id = 500L,
            title = "Aluguel",
            type = TransactionType.EXPENSE,
            amountCents = 200_000L,
            sourceAccountId = 1L,
            frequency = com.example.data.model.RecurrenceFrequency.MONTHLY,
            nextRunEpochDay = jan31,
            endEpochDay = LocalDate.of(2026, 5, 31).toEpochDay(),
            skippedDaysCsv = "2026-04",
            active = true
        )
        // Janeiro já materializado
        val janMaterialized = TransactionEntity(
            id = 1001L,
            description = "Aluguel",
            amountCents = 200_000L,
            type = TransactionType.EXPENSE,
            epochDay = jan31,
            dueEpochDay = jan31,
            isSettled = true,
            launchNature = com.example.data.model.LaunchNature.FIXED,
            sourceAccountId = 1L,
            recurrenceId = 500L
        )

        // Nunca retroage para Dezembro/2025
        val decProjections = com.example.util.SeriesProjectionEngine.projectSeriesForRange(
            seriesList = listOf(series),
            realTransactions = listOf(janMaterialized),
            accountsById = accountsById,
            rangeStartEpochDay = LocalDate.of(2025, 12, 1).toEpochDay(),
            rangeEndEpochDay = LocalDate.of(2025, 12, 31).toEpochDay()
        )
        assertTrue(decProjections.isEmpty())

        // De Jan a Jun/2026: Jan já materializado, Abr pulado, Jun após endEpochDay -> projeta Fev 28, Mar 31 e Mai 31
        val projected = com.example.util.SeriesProjectionEngine.projectSeriesForRange(
            seriesList = listOf(series),
            realTransactions = listOf(janMaterialized),
            accountsById = accountsById,
            rangeStartEpochDay = LocalDate.of(2026, 1, 1).toEpochDay(),
            rangeEndEpochDay = LocalDate.of(2026, 6, 30).toEpochDay()
        )
        assertEquals(3, projected.size)
        assertEquals(LocalDate.of(2026, 2, 28), LocalDate.ofEpochDay(projected[0].epochDay))
        assertEquals(LocalDate.of(2026, 3, 31), LocalDate.ofEpochDay(projected[1].epochDay))
        assertEquals(LocalDate.of(2026, 5, 31), LocalDate.ofEpochDay(projected[2].epochDay))
        assertTrue(projected.all { it.isVirtualProjection && !it.isSettled && it.recurrenceId == 500L })
    }

    @Test
    fun liquidBalance_countsOnlySettledWhileMonthlySavingsIncludesPendingFixed() {
        val checking = AccountEntity(id = 1L, name = "Conta Corrente", type = AccountType.CHECKING_PIX)
        val marStart = LocalDate.of(2026, 3, 1).toEpochDay()
        val marEnd = LocalDate.of(2026, 3, 31).toEpochDay()

        val salarySettled = TransactionEntity(
            id = 10L,
            description = "Salário",
            amountCents = 500_000L,
            type = TransactionType.INCOME,
            epochDay = LocalDate.of(2026, 3, 5).toEpochDay(),
            dueEpochDay = LocalDate.of(2026, 3, 5).toEpochDay(),
            isSettled = true,
            launchNature = com.example.data.model.LaunchNature.FIXED,
            sourceAccountId = 1L
        )
        val rentPendingProjected = TransactionEntity(
            id = -999L,
            description = "Aluguel",
            amountCents = 200_000L,
            type = TransactionType.EXPENSE,
            epochDay = LocalDate.of(2026, 3, 10).toEpochDay(),
            dueEpochDay = LocalDate.of(2026, 3, 10).toEpochDay(),
            isSettled = false,
            launchNature = com.example.data.model.LaunchNature.FIXED,
            sourceAccountId = 1L,
            recurrenceId = 500L
        )

        val accounts = com.example.ui.FireflyViewModel.computeAccountsWithBalance(
            accounts = listOf(checking),
            transactions = listOf(salarySettled, rentPendingProjected),
            monthStart = marStart,
            monthEnd = marEnd
        )
        val acc = accounts.first()
        // Conta Corrente só contabiliza efetivados (Salário = 5000)
        assertEquals(500_000L, acc.currentBalanceCents)
        // Economia Mensal inclui estimativas pendentes (5000 - 2000 = 3000)
        assertEquals(300_000L, acc.monthIncomeCents - acc.monthExpenseCents)
    }

    @Test
    fun aiContextBuilder_respectsPrivacyLevelsAndSerializesJson() {
        val tx = TransactionEntity(
            id = 1L,
            description = "Aluguel Apartamento",
            amountCents = 200_000L,
            type = TransactionType.EXPENSE,
            epochDay = LocalDate.of(2026, 3, 10).toEpochDay(),
            isSettled = false,
            launchNature = com.example.data.model.LaunchNature.FIXED,
            sourceAccountId = 1L
        )
        val disp = TransactionDisplay(
            transaction = tx,
            sourceAccountName = "Conta Corrente",
            destinationAccountName = null,
            categoryName = "Moradia",
            subcategoryName = "Aluguel",
            categoryColorHex = 0xFF7C3AED,
            categoryIconKey = "home",
            budgetName = null,
            tags = emptyList()
        )
        val state = com.example.ui.FireflyUiState(
            selectedYearMonth = java.time.YearMonth.of(2026, 3),
            monthTransactions = listOf(disp),
            monthIncomeCents = 500_000L,
            monthExpenseCents = 200_000L,
            monthNetCents = 300_000L,
            liquidBalanceCents = 500_000L
        )

        val agg = com.example.ai.FinancialContextBuilder.buildSnapshot(
            uiState = state,
            privacyLevel = com.example.ai.AiPrivacyLevel.AGGREGATED_ONLY
        )
        assertTrue(agg.transactions.isEmpty())
        assertEquals(200_000L, agg.fixedExpenseCents)
        assertEquals("Moradia", agg.topExpenseCategories.first().categoryName)
        assertTrue(com.example.ai.FinancialContextBuilder.toJson(agg).contains("\"fixedExpenseCents\":200000"))

        val detailed = com.example.ai.FinancialContextBuilder.buildSnapshot(
            uiState = state,
            privacyLevel = com.example.ai.AiPrivacyLevel.DETAILED_TRANSACTIONS
        )
        assertEquals(1, detailed.transactions.size)
        assertEquals("Aluguel Apartamento", detailed.transactions.first().description)
    }

    @Test
    fun notificationParser_extractsCleanMerchantAndCardLast4FromRealNubankAndOtherBanks() {
        val nubank = NotificationSourceRegistry.findByKey("nubank")!!

        // Exemplos reais do print do Nubank
        val uber1340 = BrazilianNotificationParser.parse(
            source = nubank,
            rawTitle = "Compra no crédito aprovada",
            rawBody = "Compra de R$ 7,94 APROVADA em Uber UBER * PENDING para o cartão com final 1340."
        )!!
        assertEquals("Uber", uber1340.description)
        assertEquals(794L, uber1340.amountCents)
        assertEquals("1340", uber1340.cardLast4)

        val uber4001 = BrazilianNotificationParser.parse(
            source = nubank,
            rawTitle = "Compra no crédito aprovada",
            rawBody = "Compra de R$ 7,94 APROVADA em Uber UBER * PENDING para o cartão com final 4001."
        )!!
        assertEquals("Uber", uber4001.description)
        assertEquals("4001", uber4001.cardLast4)
        // Compras do mesmo valor em cartões diferentes não colidem no dedupHash
        assertTrue(uber1340.dedupHash != uber4001.dedupHash)

        val restaurante = BrazilianNotificationParser.parse(
            source = nubank,
            rawTitle = "Compra no crédito aprovada",
            rawBody = "Compra de R$ 44,00 APROVADA em RESTAURANTE BOM GOSTO para o cartão com final 4406."
        )!!
        assertEquals("Restaurante Bom Gosto", restaurante.description)
        assertEquals(4400L, restaurante.amountCents)
        assertEquals("4406", restaurante.cardLast4)

        val drogasil = BrazilianNotificationParser.parse(
            source = nubank,
            rawTitle = "Compra no crédito aprovada",
            rawBody = "Compra de R$ 60,73 APROVADA em RAIA DROGASIL SA para o cartão com final 4001."
        )!!
        assertEquals("Raia Drogasil", drogasil.description)
        assertEquals(6073L, drogasil.amountCents)
        assertEquals("4001", drogasil.cardLast4)

        // Auto-tags incluem #final4001
        val tags = BrazilianNotificationParser.buildAutoTags(
            rawTitle = "Compra no crédito aprovada",
            rawBody = "Compra de R$ 60,73 APROVADA em RAIA DROGASIL SA para o cartão com final 4001.",
            installments = 1
        )
        assertTrue(tags.contains("final4001"))

        // Outros bancos + ruídos de maquininha + Pix
        val inter = NotificationSourceRegistry.findByKey("inter")!!
        val interPag = BrazilianNotificationParser.parse(
            source = inter,
            rawTitle = "Compra aprovada",
            rawBody = "Você gastou R$ 35,90 em PAG*PADARIA DO JOAO LTDA no cartão final 8899."
        )!!
        assertEquals("Padaria do Joao", interPag.description)
        assertEquals("8899", interPag.cardLast4)

        val pix = BrazilianNotificationParser.parse(
            source = inter,
            rawTitle = "Pix enviado",
            rawBody = "Você enviou um Pix de R$ 120,00 para MARIA SILVA."
        )!!
        assertEquals("Maria Silva", pix.description)
        assertEquals(TransactionType.EXPENSE, pix.type)
    }

    @Test
    fun pixBrCodeGenerator_buildsValidEmvPayloadWithDeterministicCrc16() {
        val payload = com.example.util.PixBrCodeGenerator.generatePayload(
            pixKey = "willmedina87@gmail.com",
            beneficiaryName = "Willian Medina",
            amountCents = 15240L,
            city = "BRASIL",
            txId = "FAT202612"
        )!!
        assertTrue(payload.startsWith("000201"))
        assertTrue(payload.contains("br.gov.bcb.pix"))
        assertTrue(payload.contains("willmedina87@gmail.com"))
        assertTrue(payload.contains("5303986"))
        assertTrue(payload.contains("5406152.40"))
        assertTrue(payload.contains("5802BR"))
        assertTrue(payload.contains("5914WILLIAN MEDINA"))
        assertTrue(payload.contains("6006BRASIL"))
        assertTrue(payload.contains("6304"))
        // Verify CRC16-CCITT matches the trailing 4 hex chars
        val bodyWithoutCrc = payload.dropLast(4)
        val expectedCrc = com.example.util.PixBrCodeGenerator.computeCrc16Ccitt(bodyWithoutCrc)
        assertEquals(expectedCrc, payload.takeLast(4))

        // Blank Pix key returns null
        assertEquals(
            null,
            com.example.util.PixBrCodeGenerator.generatePayload(
                pixKey = "   ",
                beneficiaryName = "Willian",
                amountCents = 1000L
            )
        )
    }

    @Test
    fun notificationParser_routesByCardLast4BeforePreferredAndRules() {
        val nubank = NotificationSourceRegistry.findByKey("nubank")!!
        val mainCard = AccountEntity(
            id = 10L,
            name = "Nubank Principal",
            type = AccountType.CREDIT_CARD,
            cardBrand = CardBrand.NUBANK,
            cardLast4 = "4001",
            excludeFromBudget = false
        )
        val thirdPartyCard = AccountEntity(
            id = 20L,
            name = "Nubank Adicional Mãe",
            type = AccountType.CREDIT_CARD,
            cardBrand = CardBrand.NUBANK,
            cardLast4 = "4406",
            excludeFromBudget = true,
            billingPixKey = "12345678901",
            billingHolderName = "Maria"
        )
        val learnedRule = com.example.data.model.MerchantRuleEntity(
            id = 1L,
            normalizedPattern = "restaurante bom gosto",
            displayPattern = "Restaurante Bom Gosto",
            categoryId = 5L,
            accountId = mainCard.id
        )

        val captured = BrazilianNotificationParser.buildCapturedEntity(
            source = nubank,
            sourcePackage = "com.nu.production",
            rawTitle = "Compra no crédito aprovada",
            rawBody = "Compra de R$ 44,00 APROVADA em RESTAURANTE BOM GOSTO para o cartão com final 4406.",
            accounts = listOf(mainCard, thirdPartyCard),
            categories = emptyList(),
            preferredAccountId = mainCard.id,
            learnedRules = listOf(learnedRule)
        )!!

        // Mesmo com preferredAccountId e regra aprendida apontando para mainCard, final 4406 roteia para thirdPartyCard
        assertEquals(thirdPartyCard.id, captured.suggestedAccountId)
        assertEquals("Restaurante Bom Gosto", captured.parsedDescription)
        assertEquals(4400L, captured.parsedAmountCents)
    }

    @Test
    fun installmentEditing_splitsTotalAndRenumberSuffixCleanly() {
        // Valor total R$ 100,00 em 3x -> 33,34 + 33,33 + 33,33
        val totalSplit = BrazilianFormatters.splitInstallments(10_000L, 3)
        assertEquals(listOf(3_334L, 3_333L, 3_333L), totalSplit)
        assertEquals(10_000L, totalSplit.sum())

        // Renumerar sufixo ao redimensionar 3x -> 6x sem duplicar "1/3 1/6"
        val base = com.example.util.SeriesProjectionEngine.stripInstallmentSuffix("Notebook Dell 2/3")
        assertEquals("Notebook Dell", base)
        assertEquals("Notebook Dell 1/6", "$base 1/6")

        // Começar na parcela 4 de 10 (7 parcelas restantes) + frequência bimestral
        val parts10 = BrazilianFormatters.splitInstallments(100_000L, 10)
        val remaining = parts10.subList(4 - 1, 10)
        assertEquals(7, remaining.size)
        assertEquals(70_000L, remaining.sum())

        val anchor = LocalDate.of(2027, 1, 10)
        val step2Bimonthly = com.example.util.SeriesProjectionEngine.stepDate(
            anchor,
            com.example.data.model.RecurrenceFrequency.BIMONTHLY,
            2L
        )
        assertEquals(LocalDate.of(2027, 5, 10), step2Bimonthly)
    }

    @Test
    fun ofxParser_extractsFitIdAndBuildsDeterministicFingerprint() {
        val sampleOfx = """
            OFXHEADER:100
            <OFX>
            <STMTTRN>
            <TRNTYPE>DEBIT
            <DTPOSTED>20261220120000[-3:BRT]
            <TRNAMT>-89.90
            <FITID>TXN-ABC-001
            <MEMO>  Supermercado   Central  
            </STMTTRN>
            </OFX>
        """.trimIndent()

        val rows = com.example.util.DataPortabilityManager.parseStatementFile(sampleOfx)
        assertEquals(1, rows.size)
        val row = rows.first()
        assertEquals("TXN-ABC-001", row.fitId)
        assertEquals(8_990L, row.amountCents)
        assertEquals(TransactionType.EXPENSE, row.type)
        assertEquals("TXN-ABC-001", com.example.util.DataPortabilityManager.extractFitIdFromNotes(row.notes))

        val fp1 = com.example.util.DataPortabilityManager.buildStatementFingerprint(
            accountId = 1L,
            epochDay = row.epochDay,
            amountCents = row.amountCents,
            type = row.type,
            description = row.description
        )
        val fp2 = com.example.util.DataPortabilityManager.buildStatementFingerprint(
            accountId = 1L,
            epochDay = row.epochDay,
            amountCents = row.amountCents,
            type = row.type,
            description = "supermercado central"
        )
        assertEquals(fp1, fp2)
    }

    @Test
    fun duplicateDetection_groupsTripleImportedTransactionsAndKeepsBestCopy() {
        val acc = AccountEntity(id = 1L, name = "Nubank", type = AccountType.CHECKING_PIX)
        val day = LocalDate.of(2026, 12, 18).toEpochDay()
        val txs = listOf(
            TransactionEntity(
                id = 10L, description = "Padaria Pão Quente", amountCents = 2_500L,
                type = TransactionType.EXPENSE, epochDay = day, dueEpochDay = day,
                isSettled = true, sourceAccountId = 1L, categoryId = null
            ),
            TransactionEntity(
                id = 11L, description = "padaria pão quente", amountCents = 2_500L,
                type = TransactionType.EXPENSE, epochDay = day, dueEpochDay = day,
                isSettled = true, sourceAccountId = 1L, categoryId = 5L
            ),
            TransactionEntity(
                id = 12L, description = "Padaria Pão Quente", amountCents = 2_500L,
                type = TransactionType.EXPENSE, epochDay = day, dueEpochDay = day,
                isSettled = true, sourceAccountId = 1L, categoryId = null
            ),
            // Parcelas distintas no mesmo dia não devem ser agrupadas como duplicadas
            TransactionEntity(
                id = 20L, description = "Loja X", amountCents = 5_000L,
                type = TransactionType.EXPENSE, epochDay = day, dueEpochDay = day,
                isSettled = false, launchNature = LaunchNature.INSTALLMENT,
                installmentIndex = 1, installmentTotal = 2, sourceAccountId = 1L
            ),
            TransactionEntity(
                id = 21L, description = "Loja X", amountCents = 5_000L,
                type = TransactionType.EXPENSE, epochDay = day, dueEpochDay = day,
                isSettled = false, launchNature = LaunchNature.INSTALLMENT,
                installmentIndex = 2, installmentTotal = 2, sourceAccountId = 1L
            )
        )

        val groups = com.example.data.repository.FireflyRepository.detectDuplicateTransactionGroups(
            transactions = txs,
            accountsById = mapOf(1L to acc)
        )
        assertEquals(1, groups.size)
        val group = groups.first()
        // Mantém o registro categorizado (id 11) e marca 10 e 12 como duplicados
        assertEquals(11L, group.keep.id)
        assertEquals(listOf(10L, 12L), group.duplicates.map { it.id })
    }

    @Test
    fun reportCardsOrderCsv_persistsCustomOrderAndAppendsMissingCards() {
        val customCsv = "CATEGORY_DONUT,CASH_FLOW_CHART,UNKNOWN_CARD,CATEGORY_DONUT"
        val parsed = com.example.data.local.AppPreferences.parseReportCardsOrderCsv(customCsv)
        assertEquals(com.example.data.local.ReportCardId.entries.size, parsed.size)
        assertEquals(com.example.data.local.ReportCardId.CATEGORY_DONUT, parsed[0])
        assertEquals(com.example.data.local.ReportCardId.CASH_FLOW_CHART, parsed[1])
        assertEquals(com.example.data.local.ReportCardId.entries.toSet(), parsed.toSet())
    }

    @Test
    fun partitionVariableAndRecurring_ordersNewestFirstWithRecurringBlockAfter() {
        val d10 = LocalDate.of(2026, 12, 10).toEpochDay()
        val d20 = LocalDate.of(2026, 12, 20).toEpochDay()
        val d25 = LocalDate.of(2026, 12, 25).toEpochDay()

        fun makeDisplay(id: Long, day: Long, nature: LaunchNature) = com.example.data.model.TransactionDisplay(
            transaction = TransactionEntity(
                id = id, description = "Tx $id", amountCents = 1_000L,
                type = TransactionType.EXPENSE, epochDay = day, dueEpochDay = day,
                isSettled = false, launchNature = nature, sourceAccountId = 1L
            ),
            sourceAccountName = "Conta",
            destinationAccountName = null,
            categoryName = null,
            subcategoryName = null,
            categoryColorHex = null,
            categoryIconKey = null,
            budgetName = null,
            tags = emptyList(),
            isCreditCard = false
        )

        val input = listOf(
            makeDisplay(1L, d10, LaunchNature.VARIABLE),
            makeDisplay(2L, d25, LaunchNature.FIXED),
            makeDisplay(3L, d20, LaunchNature.VARIABLE),
            makeDisplay(4L, d10, LaunchNature.INSTALLMENT)
        )

        val (variable, recurring) = FireflyViewModel.partitionVariableAndRecurring(input)
        assertEquals(listOf(3L, 1L), variable.map { it.transaction.id })
        assertEquals(listOf(2L, 4L), recurring.map { it.transaction.id })
    }

    @Test
    fun guidedTourScript_coversAllSixStepsAndTransitionsCleanly() {
        val script = com.example.ui.components.JuliusGuidedTourScript
        assertEquals(6, script.totalSteps)
        assertEquals(6, script.steps.map { it.id }.distinct().size)
        assertEquals(listOf(1, 2, 3, 4, 5, 6), script.steps.map { it.stepNumber })
        assertTrue(script.steps.all { it.title.isNotBlank() && it.description.isNotBlank() })

        assertEquals(com.example.ui.components.JuliusTourStepId.APP_MENU_ICON, script.stepAt(0).id)
        assertEquals(com.example.ui.components.JuliusTourStepId.MORE_TAB, script.stepAt(5).id)

        assertEquals(1, script.nextIndex(0))
        assertEquals(5, script.nextIndex(4))
        assertNull(script.nextIndex(5))
        assertTrue(script.isLastStep(5))
        assertEquals(0, script.previousIndex(0))
        assertEquals(3, script.previousIndex(4))

        // Clamping seguro em índices fora do limite
        assertEquals(1, script.stepAt(-5).stepNumber)
        assertEquals(6, script.stepAt(99).stepNumber)
    }

    @Test
    fun aiContextAndPromptFormatter_excludeThirdPartyCardsAndRespectPrivacy() {
        val day = LocalDate.of(2026, 12, 15).toEpochDay()
        val ownExpense = TransactionDisplay(
            transaction = TransactionEntity(
                id = 1L, description = "Mercado Central", amountCents = 45_000L,
                type = TransactionType.EXPENSE, epochDay = day, dueEpochDay = day,
                isSettled = true, launchNature = LaunchNature.VARIABLE, sourceAccountId = 1L
            ),
            sourceAccountName = "Nubank",
            destinationAccountName = null,
            categoryName = "Alimentação",
            subcategoryName = null,
            categoryColorHex = null,
            categoryIconKey = null,
            budgetName = null,
            tags = emptyList(),
            isCreditCard = false,
            isExcludedFromBudget = false
        )
        val thirdPartyExpense = ownExpense.copy(
            transaction = ownExpense.transaction.copy(id = 2L, description = "Compra Terceiro", amountCents = 99_900L),
            isExcludedFromBudget = true
        )
        val income = ownExpense.copy(
            transaction = ownExpense.transaction.copy(
                id = 3L, description = "Salário", amountCents = 500_000L,
                type = TransactionType.INCOME, launchNature = LaunchNature.FIXED
            ),
            categoryName = "Salário"
        )

        val state = com.example.ui.FireflyUiState(
            reportTransactions = listOf(ownExpense, thirdPartyExpense, income)
        )

        val aggSnap = com.example.ai.FinancialContextBuilder.buildSnapshot(
            uiState = state,
            privacyLevel = com.example.ai.AiPrivacyLevel.AGGREGATED_ONLY
        )
        assertEquals(500_000L, aggSnap.monthlyIncomeCents)
        assertEquals(45_000L, aggSnap.monthlyExpenseCents) // excluiu 99_900 do cartão de terceiro
        assertEquals(2, aggSnap.transactionCount)
        assertTrue(aggSnap.transactions.isEmpty())

        val aggPrompt = com.example.ai.FinancialPromptFormatter.buildPrompt(
            snapshot = aggSnap,
            capability = com.example.ai.AiCapability.MONTHLY_HEALTH_CHECK
        )
        assertTrue(aggPrompt.contains("R$"))
        assertTrue(!aggPrompt.contains("Mercado Central"))
        assertTrue(!aggPrompt.contains("Compra Terceiro"))

        val detSnap = com.example.ai.FinancialContextBuilder.buildSnapshot(
            uiState = state,
            privacyLevel = com.example.ai.AiPrivacyLevel.DETAILED_TRANSACTIONS
        )
        assertEquals(2, detSnap.transactions.size)
        val detPrompt = com.example.ai.FinancialPromptFormatter.buildPrompt(
            snapshot = detSnap,
            capability = com.example.ai.AiCapability.FREEFORM_QA,
            customQuestion = "Quanto gastei em alimentação?"
        )
        assertTrue(detPrompt.contains("Mercado Central"))
        assertTrue(detPrompt.contains("Quanto gastei em alimentação?"))
        assertTrue(!detPrompt.contains("Compra Terceiro"))
    }

    @Test
    fun localFinancialAnalyzer_detectsDeficitCommitmentAndOutliers() = kotlinx.coroutines.runBlocking {
        val snapshot = com.example.ai.FinancialContextSnapshot(
            selectedMonth = "2026-12",
            periodLabel = "dezembro de 2026",
            transactionCount = 6,
            privacyLevel = com.example.ai.AiPrivacyLevel.DETAILED_TRANSACTIONS,
            monthlyIncomeCents = 400_000L,
            monthlyExpenseCents = 450_000L,
            monthlySavingsCents = -50_000L,
            monthlySettledSavingsCents = -20_000L,
            previousMonthIncomeCents = 400_000L,
            previousMonthExpenseCents = 300_000L,
            liquidBalanceCents = 100_000L,
            reserveBalanceCents = 0L,
            fixedIncomeCents = 400_000L,
            fixedExpenseCents = 200_000L,
            installmentExpenseCents = 100_000L,
            variableExpenseCents = 150_000L,
            topExpenseCategories = listOf(
                com.example.ai.AiCategoryBreakdown("Moradia", 200_000L, 44),
                com.example.ai.AiCategoryBreakdown("Lazer", 150_000L, 33)
            ),
            budgets = listOf(
                com.example.ai.AiBudgetStatus("Lazer", 100_000L, 150_000L, 150)
            ),
            cashFlowTrend = listOf(
                com.example.ai.AiMonthlyTrendPoint("2026-11", 400_000L, 300_000L, 100_000L),
                com.example.ai.AiMonthlyTrendPoint("2026-12", 400_000L, 450_000L, -50_000L)
            ),
            transactions = listOf(
                com.example.ai.AiTransactionItem("01/12/2026", "Café", "EXPENSE", "VARIABLE", 1_500L, true, "Alimentação", "Nubank"),
                com.example.ai.AiTransactionItem("05/12/2026", "Padaria", "EXPENSE", "VARIABLE", 2_000L, true, "Alimentação", "Nubank"),
                com.example.ai.AiTransactionItem("10/12/2026", "Farmácia", "EXPENSE", "VARIABLE", 3_000L, true, "Saúde", "Nubank"),
                com.example.ai.AiTransactionItem("15/12/2026", "Show VIP", "EXPENSE", "VARIABLE", 80_000L, true, "Lazer", "Nubank")
            )
        )

        val analyzer = com.example.ai.LocalFinancialAnalyzer()
        val health = analyzer.analyze(snapshot, com.example.ai.AiCapability.MONTHLY_HEALTH_CHECK).getOrThrow()
        assertTrue(health.insights.any { it.id == "savings_deficit" && it.severity == com.example.ai.AiInsightSeverity.CRITICAL })
        assertTrue(health.insights.any { it.id == "high_commitment" })
        assertTrue(health.insights.any { it.id == "budget_risk" })

        val anomalies = analyzer.analyze(snapshot, com.example.ai.AiCapability.ANOMALY_DETECTION).getOrThrow()
        assertTrue(anomalies.insights.any { it.id == "mom_spike" })
        assertTrue(anomalies.insights.any { it.id == "variable_outlier" && it.title.contains("Show VIP") })

        val qa = analyzer.ask(snapshot, "Qual minha maior categoria?").getOrThrow()
        assertTrue(qa.contains("Moradia"))
    }

    @Test
    fun directApiAiProvider_buildsPayloadsAndParsesGeminiAndOpenAiResponses() {
        val geminiReq = com.example.ai.DirectApiAiProvider.buildGeminiRequestBody("Analise meu mês")
        assertTrue(geminiReq.contains("Analise meu mês"))
        val geminiResp = """{"candidates":[{"content":{"parts":[{"text":"Resumo Gemini ok"}]}}]}"""
        assertEquals("Resumo Gemini ok", com.example.ai.DirectApiAiProvider.parseGeminiResponseText(geminiResp))

        val openAiReq = com.example.ai.DirectApiAiProvider.buildOpenAiCompatibleRequestBody("llama-3.3-70b-versatile", "Analise meu mês")
        assertTrue(openAiReq.contains("llama-3.3-70b-versatile"))
        val openAiResp = """{"choices":[{"message":{"content":"Resumo OpenAI/Groq ok"}}]}"""
        assertEquals("Resumo OpenAI/Groq ok", com.example.ai.DirectApiAiProvider.parseOpenAiCompatibleResponseText(openAiResp))
    }
}



