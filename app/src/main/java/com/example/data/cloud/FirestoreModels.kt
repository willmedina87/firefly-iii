package com.example.data.cloud

import androidx.annotation.Keep
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.BillEntity
import com.example.data.model.BudgetEntity
import com.example.data.model.CardBrand
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryScope
import com.example.data.model.LaunchNature
import com.example.data.model.PiggyBankEntity
import com.example.data.model.PiggyBankEventEntity
import com.example.data.model.RecurrenceEntity
import com.example.data.model.RecurrenceFrequency
import com.example.data.model.SubcategoryEntity
import com.example.data.model.TagEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String? = null,
    val email: String? = null,
    val activeLedgerId: String = "",
    val personalLedgerId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LedgerDoc(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "Finanças Compartilhadas",
    val memberUids: List<String> = emptyList(),
    val memberNames: Map<String, String> = emptyMap(),
    val inviteCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LedgerInviteDoc(
    @DocumentId val id: String = "",
    val ledgerId: String = "",
    val ownerId: String = "",
    val ledgerName: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LedgerTransactionDoc(
    @DocumentId val id: String = "",
    val ledgerId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val localId: Long = 0L,
    val description: String = "",
    val amountCents: Long = 0L,
    val type: String = TransactionType.EXPENSE.name,
    val epochDay: Long = 0L,
    val dueEpochDay: Long = 0L,
    val settled: Boolean = true,
    val settledEpochDay: Long? = null,
    val launchNature: String = LaunchNature.VARIABLE.name,
    val installmentIndex: Long? = null,
    val installmentTotal: Long? = null,
    val sourceAccountId: Long = 0L,
    val destinationAccountId: Long? = null,
    val categoryId: Long? = null,
    val subcategoryId: Long? = null,
    val budgetId: Long? = null,
    val billId: Long? = null,
    val recurrenceId: Long? = null,
    val tagsCsv: String = "",
    val notes: String = "",
    val createdAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LedgerEntityDoc(
    @DocumentId val id: String = "",
    val ledgerId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val localId: Long = 0L,
    val kind: String = "",
    val name: String = "",
    val payload: Map<String, Any?> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class LedgerEntityKind {
    ACCOUNT,
    CATEGORY,
    SUBCATEGORY,
    BUDGET,
    PIGGY_BANK,
    PIGGY_EVENT,
    BILL,
    RECURRENCE,
    TAG
}

object CloudEntityMapper {

    fun txDocId(localId: Long): String = "tx_$localId"
    fun entityDocId(kind: LedgerEntityKind, localId: Long): String = "${kind.name.lowercase()}_$localId"

    fun transactionToCreateMap(
        tx: TransactionEntity,
        ledgerId: String,
        ownerId: String,
        memberUids: List<String>
    ): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "ledgerId" to ledgerId,
            "ownerId" to ownerId,
            "memberUids" to memberUids.distinct().take(6),
            "localId" to tx.id,
            "description" to tx.description.trim().ifBlank { "Lançamento" }.take(200),
            "amountCents" to tx.amountCents.coerceIn(1L, 999_999_999_999L),
            "type" to tx.type.name,
            "epochDay" to tx.epochDay,
            "dueEpochDay" to tx.dueEpochDay,
            "settled" to tx.isSettled,
            "settledEpochDay" to tx.settledEpochDay,
            "launchNature" to tx.launchNature.name,
            "installmentIndex" to tx.installmentIndex?.coerceIn(1, 120)?.toLong(),
            "installmentTotal" to tx.installmentTotal?.coerceIn(1, 120)?.toLong(),
            "sourceAccountId" to tx.sourceAccountId.coerceAtLeast(1L),
            "destinationAccountId" to tx.destinationAccountId,
            "categoryId" to tx.categoryId,
            "subcategoryId" to tx.subcategoryId,
            "budgetId" to tx.budgetId,
            "billId" to tx.billId,
            "recurrenceId" to tx.recurrenceId,
            "tagsCsv" to tx.tagsCsv.take(300),
            "notes" to tx.notes.take(500),
            "createdAtMillis" to tx.createdAtMillis,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    fun transactionToUpdateMap(tx: TransactionEntity): Map<String, Any> {
        return mapOf(
            "description" to tx.description.trim().ifBlank { "Lançamento" }.take(200),
            "amountCents" to tx.amountCents.coerceIn(1L, 999_999_999_999L),
            "type" to tx.type.name,
            "epochDay" to tx.epochDay,
            "dueEpochDay" to tx.dueEpochDay,
            "settled" to tx.isSettled,
            "settledEpochDay" to (tx.settledEpochDay ?: FieldValue.delete()),
            "launchNature" to tx.launchNature.name,
            "installmentIndex" to (tx.installmentIndex?.coerceIn(1, 120)?.toLong() ?: FieldValue.delete()),
            "installmentTotal" to (tx.installmentTotal?.coerceIn(1, 120)?.toLong() ?: FieldValue.delete()),
            "sourceAccountId" to tx.sourceAccountId.coerceAtLeast(1L),
            "destinationAccountId" to (tx.destinationAccountId ?: FieldValue.delete()),
            "categoryId" to (tx.categoryId ?: FieldValue.delete()),
            "subcategoryId" to (tx.subcategoryId ?: FieldValue.delete()),
            "budgetId" to (tx.budgetId ?: FieldValue.delete()),
            "billId" to (tx.billId ?: FieldValue.delete()),
            "recurrenceId" to (tx.recurrenceId ?: FieldValue.delete()),
            "tagsCsv" to tx.tagsCsv.take(300),
            "notes" to tx.notes.take(500),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun docToTransaction(doc: LedgerTransactionDoc): TransactionEntity? {
        if (doc.localId <= 0L || doc.sourceAccountId <= 0L) return null
        val txType = enumValues<TransactionType>().firstOrNull { it.name == doc.type } ?: TransactionType.EXPENSE
        val nature = enumValues<LaunchNature>().firstOrNull { it.name == doc.launchNature } ?: LaunchNature.VARIABLE
        return TransactionEntity(
            id = doc.localId,
            description = doc.description,
            amountCents = doc.amountCents,
            type = txType,
            epochDay = doc.epochDay,
            dueEpochDay = doc.dueEpochDay,
            isSettled = doc.settled,
            settledEpochDay = doc.settledEpochDay,
            launchNature = nature,
            installmentIndex = doc.installmentIndex?.toInt(),
            installmentTotal = doc.installmentTotal?.toInt(),
            sourceAccountId = doc.sourceAccountId,
            destinationAccountId = doc.destinationAccountId,
            categoryId = doc.categoryId,
            subcategoryId = doc.subcategoryId,
            budgetId = doc.budgetId,
            billId = doc.billId,
            recurrenceId = doc.recurrenceId,
            tagsCsv = doc.tagsCsv,
            notes = doc.notes,
            createdAtMillis = doc.createdAtMillis
        )
    }

    fun entityCreateMap(
        ledgerId: String,
        ownerId: String,
        memberUids: List<String>,
        localId: Long,
        kind: LedgerEntityKind,
        name: String,
        payload: Map<String, Any?>
    ): Map<String, Any> {
        val cleanPayload = payload.filterValues { it != null }
        return mapOf(
            "ledgerId" to ledgerId,
            "ownerId" to ownerId,
            "memberUids" to memberUids.distinct().take(6),
            "localId" to localId,
            "kind" to kind.name,
            "name" to name.trim().ifBlank { kind.name }.take(140),
            "payload" to cleanPayload,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun entityUpdateMap(name: String, payload: Map<String, Any?>): Map<String, Any> {
        val cleanPayload = payload.filterValues { it != null }
        return mapOf(
            "name" to name.trim().ifBlank { "Item" }.take(140),
            "payload" to cleanPayload,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    // --- Typed Payload Serializers ---

    fun accountPayload(a: AccountEntity): Map<String, Any?> = mapOf(
        "type" to a.type.name,
        "initialBalanceCents" to a.initialBalanceCents,
        "colorHex" to a.colorHex,
        "iconKey" to a.iconKey,
        "institution" to a.institution,
        "active" to a.active,
        "sortOrder" to a.sortOrder.toLong(),
        "creditLimitCents" to a.creditLimitCents,
        "closingDay" to a.closingDay?.toLong(),
        "dueDay" to a.dueDay?.toLong(),
        "cardBrand" to a.cardBrand.name,
        "excludeFromBudget" to a.excludeFromBudget,
        "cardLast4" to a.cardLast4,
        "billingPixKey" to a.billingPixKey,
        "billingBeneficiaryName" to a.billingBeneficiaryName,
        "billingHolderName" to a.billingHolderName
    )

    fun categoryPayload(c: CategoryEntity): Map<String, Any?> = mapOf(
        "scope" to c.scope.name,
        "colorHex" to c.colorHex,
        "iconKey" to c.iconKey
    )

    fun subcategoryPayload(s: SubcategoryEntity): Map<String, Any?> = mapOf(
        "categoryId" to s.categoryId
    )

    fun budgetPayload(b: BudgetEntity): Map<String, Any?> = mapOf(
        "monthlyLimitCents" to b.monthlyLimitCents,
        "colorHex" to b.colorHex,
        "active" to b.active,
        "categoryId" to b.categoryId
    )

    fun piggyBankPayload(p: PiggyBankEntity): Map<String, Any?> = mapOf(
        "targetAmountCents" to p.targetAmountCents,
        "currentAmountCents" to p.currentAmountCents,
        "accountId" to p.accountId,
        "targetEpochDay" to p.targetEpochDay,
        "colorHex" to p.colorHex,
        "notes" to p.notes,
        "active" to p.active
    )

    fun piggyEventPayload(e: PiggyBankEventEntity): Map<String, Any?> = mapOf(
        "piggyBankId" to e.piggyBankId,
        "deltaCents" to e.deltaCents,
        "epochDay" to e.epochDay,
        "note" to e.note
    )

    fun billPayload(b: BillEntity): Map<String, Any?> = mapOf(
        "minAmountCents" to b.minAmountCents,
        "maxAmountCents" to b.maxAmountCents,
        "nextDueEpochDay" to b.nextDueEpochDay,
        "frequency" to b.frequency.name,
        "categoryId" to b.categoryId,
        "defaultAccountId" to b.defaultAccountId,
        "active" to b.active,
        "lastPaidEpochDay" to b.lastPaidEpochDay,
        "notes" to b.notes
    )

    fun recurrencePayload(r: RecurrenceEntity): Map<String, Any?> = mapOf(
        "type" to r.type.name,
        "amountCents" to r.amountCents,
        "sourceAccountId" to r.sourceAccountId,
        "destinationAccountId" to r.destinationAccountId,
        "categoryId" to r.categoryId,
        "subcategoryId" to r.subcategoryId,
        "budgetId" to r.budgetId,
        "tagsCsv" to r.tagsCsv,
        "frequency" to r.frequency.name,
        "nextRunEpochDay" to r.nextRunEpochDay,
        "endEpochDay" to r.endEpochDay,
        "skippedDaysCsv" to r.skippedDaysCsv,
        "active" to r.active,
        "notes" to r.notes
    )

    fun tagPayload(t: TagEntity): Map<String, Any?> = mapOf(
        "colorHex" to t.colorHex
    )

    // --- Safe Raw Map Deserializers (Number coercion, safe enums) ---

    private fun Map<String, Any?>.long(key: String, default: Long = 0L): Long =
        (this[key] as? Number)?.toLong() ?: default

    private fun Map<String, Any?>.optLong(key: String): Long? =
        (this[key] as? Number)?.toLong()

    private fun Map<String, Any?>.int(key: String, default: Int = 0): Int =
        (this[key] as? Number)?.toInt() ?: default

    private fun Map<String, Any?>.optInt(key: String): Int? =
        (this[key] as? Number)?.toInt()

    private fun Map<String, Any?>.str(key: String, default: String = ""): String =
        (this[key] as? String) ?: default

    private fun Map<String, Any?>.bool(key: String, default: Boolean = true): Boolean =
        (this[key] as? Boolean) ?: default

    fun docToAccount(doc: LedgerEntityDoc): AccountEntity {
        val p = doc.payload
        return AccountEntity(
            id = doc.localId,
            name = doc.name,
            type = enumValues<AccountType>().firstOrNull { it.name == p.str("type") } ?: AccountType.CHECKING_PIX,
            initialBalanceCents = p.long("initialBalanceCents", 0L),
            colorHex = p.long("colorHex", 0xFF0B6E53),
            iconKey = p.str("iconKey", "account_balance"),
            institution = p.str("institution", ""),
            active = p.bool("active", true),
            sortOrder = p.int("sortOrder", 0),
            creditLimitCents = p.long("creditLimitCents", 0L),
            closingDay = p.optInt("closingDay"),
            dueDay = p.optInt("dueDay"),
            cardBrand = enumValues<CardBrand>().firstOrNull { it.name == p.str("cardBrand") } ?: CardBrand.NONE,
            excludeFromBudget = p.bool("excludeFromBudget", false),
            cardLast4 = p.str("cardLast4", ""),
            billingPixKey = p.str("billingPixKey", ""),
            billingBeneficiaryName = p.str("billingBeneficiaryName", ""),
            billingHolderName = p.str("billingHolderName", "")
        )
    }

    fun docToCategory(doc: LedgerEntityDoc): CategoryEntity {
        val p = doc.payload
        return CategoryEntity(
            id = doc.localId,
            name = doc.name,
            scope = enumValues<CategoryScope>().firstOrNull { it.name == p.str("scope") } ?: CategoryScope.EXPENSE,
            colorHex = p.long("colorHex", 0xFF059669),
            iconKey = p.str("iconKey", "category")
        )
    }

    fun docToSubcategory(doc: LedgerEntityDoc): SubcategoryEntity {
        val p = doc.payload
        return SubcategoryEntity(
            id = doc.localId,
            categoryId = p.long("categoryId", 0L),
            name = doc.name
        )
    }

    fun docToBudget(doc: LedgerEntityDoc): BudgetEntity {
        val p = doc.payload
        return BudgetEntity(
            id = doc.localId,
            name = doc.name,
            monthlyLimitCents = p.long("monthlyLimitCents", 0L),
            colorHex = p.long("colorHex", 0xFF0B6E53),
            active = p.bool("active", true),
            categoryId = p.optLong("categoryId")
        )
    }

    fun docToPiggyBank(doc: LedgerEntityDoc): PiggyBankEntity {
        val p = doc.payload
        return PiggyBankEntity(
            id = doc.localId,
            name = doc.name,
            targetAmountCents = p.long("targetAmountCents", 0L),
            currentAmountCents = p.long("currentAmountCents", 0L),
            accountId = p.optLong("accountId"),
            targetEpochDay = p.optLong("targetEpochDay"),
            colorHex = p.long("colorHex", 0xFF0B6E53),
            notes = p.str("notes", ""),
            active = p.bool("active", true)
        )
    }

    fun docToPiggyEvent(doc: LedgerEntityDoc): PiggyBankEventEntity {
        val p = doc.payload
        return PiggyBankEventEntity(
            id = doc.localId,
            piggyBankId = p.long("piggyBankId", 0L),
            deltaCents = p.long("deltaCents", 0L),
            epochDay = p.long("epochDay", 0L),
            note = p.str("note", doc.name)
        )
    }

    fun docToBill(doc: LedgerEntityDoc): BillEntity {
        val p = doc.payload
        return BillEntity(
            id = doc.localId,
            name = doc.name,
            minAmountCents = p.long("minAmountCents", 0L),
            maxAmountCents = p.long("maxAmountCents", 0L),
            nextDueEpochDay = p.long("nextDueEpochDay", 0L),
            frequency = enumValues<RecurrenceFrequency>().firstOrNull { it.name == p.str("frequency") } ?: RecurrenceFrequency.MONTHLY,
            categoryId = p.optLong("categoryId"),
            defaultAccountId = p.optLong("defaultAccountId"),
            active = p.bool("active", true),
            lastPaidEpochDay = p.optLong("lastPaidEpochDay"),
            notes = p.str("notes", "")
        )
    }

    fun docToRecurrence(doc: LedgerEntityDoc): RecurrenceEntity {
        val p = doc.payload
        return RecurrenceEntity(
            id = doc.localId,
            title = doc.name,
            type = enumValues<TransactionType>().firstOrNull { it.name == p.str("type") } ?: TransactionType.EXPENSE,
            amountCents = p.long("amountCents", 0L),
            sourceAccountId = p.long("sourceAccountId", 0L),
            destinationAccountId = p.optLong("destinationAccountId"),
            categoryId = p.optLong("categoryId"),
            subcategoryId = p.optLong("subcategoryId"),
            budgetId = p.optLong("budgetId"),
            tagsCsv = p.str("tagsCsv", ""),
            frequency = enumValues<RecurrenceFrequency>().firstOrNull { it.name == p.str("frequency") } ?: RecurrenceFrequency.MONTHLY,
            nextRunEpochDay = p.long("nextRunEpochDay", 0L),
            endEpochDay = p.optLong("endEpochDay"),
            skippedDaysCsv = p.str("skippedDaysCsv", ""),
            active = p.bool("active", true),
            notes = p.str("notes", "")
        )
    }

    fun docToTag(doc: LedgerEntityDoc): TagEntity {
        val p = doc.payload
        return TagEntity(
            id = doc.localId,
            name = doc.name,
            colorHex = p.long("colorHex", 0xFF0B6E53)
        )
    }
}
