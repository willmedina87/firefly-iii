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
import com.example.data.model.CategoryEntity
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
        TagEntity::class
    ],
    version = 2,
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

        fun getInstance(context: Context): FireflyDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    FireflyDatabase::class.java,
                    "firefly_brasil.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
