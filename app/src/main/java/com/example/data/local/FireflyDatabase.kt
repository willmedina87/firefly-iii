package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.AccountEntity
import com.example.data.model.BillEntity
import com.example.data.model.BudgetEntity
import com.example.data.model.CapturedNotificationEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.MerchantRuleEntity
import com.example.data.model.PiggyBankEntity
import com.example.data.model.PiggyBankEventEntity
import com.example.data.model.RecurrenceEntity
import com.example.data.model.SubcategoryEntity
import com.example.data.model.TagEntity
import com.example.data.model.TransactionEntity

@Database(
    entities = [
        AccountEntity::class,
        CategoryEntity::class,
        SubcategoryEntity::class,
        BudgetEntity::class,
        TransactionEntity::class,
        PiggyBankEntity::class,
        PiggyBankEventEntity::class,
        BillEntity::class,
        RecurrenceEntity::class,
        TagEntity::class,
        CapturedNotificationEntity::class,
        MerchantRuleEntity::class
    ],
    version = 6,
    exportSchema = false
)
@TypeConverters(FireflyConverters::class)
abstract class FireflyDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun categoryDao(): CategoryDao
    abstract fun subcategoryDao(): SubcategoryDao
    abstract fun budgetDao(): BudgetDao
    abstract fun transactionDao(): TransactionDao
    abstract fun piggyBankDao(): PiggyBankDao
    abstract fun billDao(): BillDao
    abstract fun recurrenceDao(): RecurrenceDao
    abstract fun tagDao(): TagDao
    abstract fun capturedNotificationDao(): CapturedNotificationDao
    abstract fun merchantRuleDao(): MerchantRuleDao

    companion object {
        @Volatile
        private var instance: FireflyDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE accounts ADD COLUMN creditLimitCents INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE accounts ADD COLUMN closingDay INTEGER")
                db.execSQL("ALTER TABLE accounts ADD COLUMN dueDay INTEGER")
                db.execSQL("ALTER TABLE accounts ADD COLUMN cardBrand TEXT NOT NULL DEFAULT 'NONE'")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS subcategories (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        categoryId INTEGER NOT NULL,
                        name TEXT NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL("ALTER TABLE transactions ADD COLUMN subcategoryId INTEGER")
                db.execSQL("ALTER TABLE transactions ADD COLUMN dueEpochDay INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE transactions SET dueEpochDay = epochDay WHERE dueEpochDay = 0")
                db.execSQL("ALTER TABLE transactions ADD COLUMN isSettled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE transactions ADD COLUMN settledEpochDay INTEGER")
                db.execSQL("UPDATE transactions SET settledEpochDay = epochDay WHERE isSettled = 1")
                db.execSQL("ALTER TABLE transactions ADD COLUMN launchNature TEXT NOT NULL DEFAULT 'VARIABLE'")
                db.execSQL("ALTER TABLE transactions ADD COLUMN installmentIndex INTEGER")
                db.execSQL("ALTER TABLE transactions ADD COLUMN installmentTotal INTEGER")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS captured_notifications (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        sourcePackage TEXT NOT NULL,
                        sourceName TEXT NOT NULL,
                        rawTitle TEXT NOT NULL,
                        rawBody TEXT NOT NULL,
                        parsedDescription TEXT NOT NULL,
                        parsedAmountCents INTEGER NOT NULL,
                        parsedType TEXT NOT NULL,
                        parsedEpochDay INTEGER NOT NULL,
                        suggestedAccountId INTEGER,
                        suggestedCategoryId INTEGER,
                        suggestedInstallments INTEGER NOT NULL DEFAULT 1,
                        status TEXT NOT NULL DEFAULT 'PENDING',
                        dedupHash TEXT NOT NULL,
                        receivedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE budgets ADD COLUMN categoryId INTEGER")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS merchant_rules (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        normalizedPattern TEXT NOT NULL,
                        displayPattern TEXT NOT NULL,
                        categoryId INTEGER,
                        accountId INTEGER,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE recurrences ADD COLUMN subcategoryId INTEGER")
                db.execSQL("ALTER TABLE recurrences ADD COLUMN endEpochDay INTEGER")
                db.execSQL("ALTER TABLE recurrences ADD COLUMN skippedDaysCsv TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE accounts ADD COLUMN excludeFromBudget INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE accounts ADD COLUMN cardLast4 TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE accounts ADD COLUMN billingPixKey TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE accounts ADD COLUMN billingBeneficiaryName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE accounts ADD COLUMN billingHolderName TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): FireflyDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    FireflyDatabase::class.java,
                    "firefly_brasil.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
