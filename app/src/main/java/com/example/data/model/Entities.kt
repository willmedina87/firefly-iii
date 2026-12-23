package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: AccountType,
    val initialBalanceCents: Long = 0L,
    val colorHex: Long = 0xFF0B6E53,
    val iconKey: String = "account_balance",
    val institution: String = "",
    val active: Boolean = true,
    val sortOrder: Int = 0,
    val creditLimitCents: Long = 0L,
    val closingDay: Int? = null,
    val dueDay: Int? = null,
    val cardBrand: CardBrand = CardBrand.NONE,
    val excludeFromBudget: Boolean = false,
    val cardLast4: String = "",
    val billingPixKey: String = "",
    val billingBeneficiaryName: String = "",
    val billingHolderName: String = ""
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val scope: CategoryScope = CategoryScope.EXPENSE,
    val colorHex: Long = 0xFF059669,
    val iconKey: String = "category"
)

@Entity(tableName = "subcategories")
data class SubcategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: Long,
    val name: String
)

@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val monthlyLimitCents: Long,
    val colorHex: Long = 0xFF0B6E53,
    val active: Boolean = true,
    val categoryId: Long? = null
)

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val description: String,
    val amountCents: Long,
    val type: TransactionType,
    val epochDay: Long,
    val sourceAccountId: Long,
    val destinationAccountId: Long? = null,
    val categoryId: Long? = null,
    val subcategoryId: Long? = null,
    val budgetId: Long? = null,
    val billId: Long? = null,
    val recurrenceId: Long? = null,
    val tagsCsv: String = "",
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val dueEpochDay: Long = epochDay,
    val isSettled: Boolean = true,
    val settledEpochDay: Long? = if (isSettled) epochDay else null,
    val launchNature: LaunchNature = LaunchNature.VARIABLE,
    val installmentIndex: Int? = null,
    val installmentTotal: Int? = null
) {
    val isVirtualProjection: Boolean get() = id < 0L
}

@Entity(tableName = "piggy_banks")
data class PiggyBankEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val targetAmountCents: Long,
    val currentAmountCents: Long = 0L,
    val accountId: Long? = null,
    val targetEpochDay: Long? = null,
    val colorHex: Long = 0xFF0B6E53,
    val notes: String = "",
    val active: Boolean = true
)

@Entity(tableName = "piggy_bank_events")
data class PiggyBankEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val piggyBankId: Long,
    val deltaCents: Long,
    val epochDay: Long,
    val note: String = ""
)

@Entity(tableName = "bills")
data class BillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val minAmountCents: Long,
    val maxAmountCents: Long,
    val nextDueEpochDay: Long,
    val frequency: RecurrenceFrequency = RecurrenceFrequency.MONTHLY,
    val categoryId: Long? = null,
    val defaultAccountId: Long? = null,
    val active: Boolean = true,
    val lastPaidEpochDay: Long? = null,
    val notes: String = ""
)

@Entity(tableName = "recurrences")
data class RecurrenceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val type: TransactionType,
    val amountCents: Long,
    val sourceAccountId: Long,
    val destinationAccountId: Long? = null,
    val categoryId: Long? = null,
    val subcategoryId: Long? = null,
    val budgetId: Long? = null,
    val tagsCsv: String = "",
    val frequency: RecurrenceFrequency = RecurrenceFrequency.MONTHLY,
    val nextRunEpochDay: Long,
    val endEpochDay: Long? = null,
    val skippedDaysCsv: String = "",
    val active: Boolean = true,
    val notes: String = ""
)

@Entity(tableName = "tags")
data class TagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorHex: Long = 0xFF0B6E53
)

@Entity(tableName = "captured_notifications")
data class CapturedNotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourcePackage: String,
    val sourceName: String,
    val rawTitle: String,
    val rawBody: String,
    val parsedDescription: String,
    val parsedAmountCents: Long,
    val parsedType: TransactionType,
    val parsedEpochDay: Long,
    val suggestedAccountId: Long? = null,
    val suggestedCategoryId: Long? = null,
    val suggestedInstallments: Int = 1,
    val status: CapturedNotificationStatus = CapturedNotificationStatus.PENDING,
    val dedupHash: String,
    val receivedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "merchant_rules")
data class MerchantRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val normalizedPattern: String,
    val displayPattern: String,
    val categoryId: Long? = null,
    val accountId: Long? = null,
    val updatedAtMillis: Long = System.currentTimeMillis()
)


