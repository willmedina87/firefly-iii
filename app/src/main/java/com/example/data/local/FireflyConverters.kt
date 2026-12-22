package com.example.data.local

import androidx.room.TypeConverter
import com.example.data.model.AccountType
import com.example.data.model.CapturedNotificationStatus
import com.example.data.model.CardBrand
import com.example.data.model.CategoryScope
import com.example.data.model.LaunchNature
import com.example.data.model.RecurrenceFrequency
import com.example.data.model.TransactionType

class FireflyConverters {
    @TypeConverter
    fun fromAccountType(value: AccountType): String = value.name

    @TypeConverter
    fun toAccountType(value: String): AccountType =
        runCatching { AccountType.valueOf(value) }.getOrDefault(AccountType.CHECKING_PIX)

    @TypeConverter
    fun fromCardBrand(value: CardBrand): String = value.name

    @TypeConverter
    fun toCardBrand(value: String): CardBrand =
        runCatching { CardBrand.valueOf(value) }.getOrDefault(CardBrand.NONE)

    @TypeConverter
    fun fromTransactionType(value: TransactionType): String = value.name

    @TypeConverter
    fun toTransactionType(value: String): TransactionType =
        runCatching { TransactionType.valueOf(value) }.getOrDefault(TransactionType.EXPENSE)

    @TypeConverter
    fun fromLaunchNature(value: LaunchNature): String = value.name

    @TypeConverter
    fun toLaunchNature(value: String): LaunchNature =
        runCatching { LaunchNature.valueOf(value) }.getOrDefault(LaunchNature.VARIABLE)

    @TypeConverter
    fun fromCategoryScope(value: CategoryScope): String = value.name

    @TypeConverter
    fun toCategoryScope(value: String): CategoryScope =
        runCatching { CategoryScope.valueOf(value) }.getOrDefault(CategoryScope.EXPENSE)

    @TypeConverter
    fun fromRecurrenceFrequency(value: RecurrenceFrequency): String = value.name

    @TypeConverter
    fun toRecurrenceFrequency(value: String): RecurrenceFrequency =
        runCatching { RecurrenceFrequency.valueOf(value) }.getOrDefault(RecurrenceFrequency.MONTHLY)

    @TypeConverter
    fun fromCapturedNotificationStatus(value: CapturedNotificationStatus): String = value.name

    @TypeConverter
    fun toCapturedNotificationStatus(value: String): CapturedNotificationStatus =
        runCatching { CapturedNotificationStatus.valueOf(value) }.getOrDefault(CapturedNotificationStatus.PENDING)
}
