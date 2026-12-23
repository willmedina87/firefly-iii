package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.AccountEntity
import com.example.data.model.BillEntity
import com.example.data.model.BudgetEntity
import com.example.data.model.CapturedNotificationEntity
import com.example.data.model.CapturedNotificationStatus
import com.example.data.model.CategoryEntity
import com.example.data.model.PiggyBankEntity
import com.example.data.model.PiggyBankEventEntity
import com.example.data.model.RecurrenceEntity
import com.example.data.model.SubcategoryEntity
import com.example.data.model.TagEntity
import com.example.data.model.TransactionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts ORDER BY sortOrder ASC, name ASC")
    fun observeAll(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts ORDER BY sortOrder ASC, name ASC")
    suspend fun getAllOnce(): List<AccountEntity>

    @Query("SELECT COUNT(*) FROM accounts")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(account: AccountEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(accounts: List<AccountEntity>)

    @Update
    suspend fun update(account: AccountEntity)

    @Delete
    suspend fun delete(account: AccountEntity)

    @Query("DELETE FROM accounts WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM accounts")
    suspend fun deleteAll()
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY name ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY name ASC")
    suspend fun getAllOnce(): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun findByName(name: String): CategoryEntity?

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Update
    suspend fun update(category: CategoryEntity)

    @Delete
    suspend fun delete(category: CategoryEntity)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM categories")
    suspend fun deleteAll()
}

@Dao
interface SubcategoryDao {
    @Query("SELECT * FROM subcategories ORDER BY name ASC")
    fun observeAll(): Flow<List<SubcategoryEntity>>

    @Query("SELECT * FROM subcategories ORDER BY name ASC")
    suspend fun getAllOnce(): List<SubcategoryEntity>

    @Query("SELECT * FROM subcategories WHERE categoryId = :categoryId ORDER BY name ASC")
    suspend fun getByCategoryOnce(categoryId: Long): List<SubcategoryEntity>

    @Query("SELECT COUNT(*) FROM subcategories")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(subcategory: SubcategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(subcategories: List<SubcategoryEntity>)

    @Update
    suspend fun update(subcategory: SubcategoryEntity)

    @Delete
    suspend fun delete(subcategory: SubcategoryEntity)

    @Query("DELETE FROM subcategories WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM subcategories WHERE categoryId = :categoryId")
    suspend fun deleteByCategoryId(categoryId: Long)

    @Query("DELETE FROM subcategories")
    suspend fun deleteAll()
}

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets ORDER BY name ASC")
    fun observeAll(): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets ORDER BY name ASC")
    suspend fun getAllOnce(): List<BudgetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(budget: BudgetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(budgets: List<BudgetEntity>)

    @Update
    suspend fun update(budget: BudgetEntity)

    @Delete
    suspend fun delete(budget: BudgetEntity)

    @Query("DELETE FROM budgets WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM budgets")
    suspend fun deleteAll()
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY dueEpochDay DESC, epochDay DESC, createdAtMillis DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY dueEpochDay DESC, epochDay DESC, createdAtMillis DESC")
    suspend fun getAllOnce(): List<TransactionEntity>

    @Query("SELECT COUNT(*) FROM transactions")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(transaction: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(transactions: List<TransactionEntity>)

    @Update
    suspend fun update(transaction: TransactionEntity)

    @Delete
    suspend fun delete(transaction: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()
}

@Dao
interface PiggyBankDao {
    @Query("SELECT * FROM piggy_banks ORDER BY active DESC, name ASC")
    fun observeAll(): Flow<List<PiggyBankEntity>>

    @Query("SELECT * FROM piggy_banks ORDER BY active DESC, name ASC")
    suspend fun getAllOnce(): List<PiggyBankEntity>

    @Query("SELECT * FROM piggy_bank_events ORDER BY epochDay DESC, id DESC")
    fun observeAllEvents(): Flow<List<PiggyBankEventEntity>>

    @Query("SELECT * FROM piggy_bank_events ORDER BY epochDay DESC, id DESC")
    suspend fun getAllEventsOnce(): List<PiggyBankEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(piggyBank: PiggyBankEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(piggyBanks: List<PiggyBankEntity>)

    @Update
    suspend fun update(piggyBank: PiggyBankEntity)

    @Delete
    suspend fun delete(piggyBank: PiggyBankEntity)

    @Query("DELETE FROM piggy_banks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM piggy_banks")
    suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: PiggyBankEventEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllEvents(events: List<PiggyBankEventEntity>)

    @Query("DELETE FROM piggy_bank_events WHERE piggyBankId = :piggyBankId")
    suspend fun deleteEventsForPiggyBank(piggyBankId: Long)

    @Query("DELETE FROM piggy_bank_events")
    suspend fun deleteAllEvents()
}

@Dao
interface BillDao {
    @Query("SELECT * FROM bills ORDER BY active DESC, nextDueEpochDay ASC")
    fun observeAll(): Flow<List<BillEntity>>

    @Query("SELECT * FROM bills ORDER BY active DESC, nextDueEpochDay ASC")
    suspend fun getAllOnce(): List<BillEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bill: BillEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(bills: List<BillEntity>)

    @Update
    suspend fun update(bill: BillEntity)

    @Delete
    suspend fun delete(bill: BillEntity)

    @Query("DELETE FROM bills WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM bills")
    suspend fun deleteAll()
}

@Dao
interface RecurrenceDao {
    @Query("SELECT * FROM recurrences ORDER BY active DESC, nextRunEpochDay ASC")
    fun observeAll(): Flow<List<RecurrenceEntity>>

    @Query("SELECT * FROM recurrences ORDER BY active DESC, nextRunEpochDay ASC")
    suspend fun getAllOnce(): List<RecurrenceEntity>

    @Query("SELECT * FROM recurrences WHERE active = 1 AND nextRunEpochDay <= :todayEpochDay")
    suspend fun getDueRecurrences(todayEpochDay: Long): List<RecurrenceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(recurrence: RecurrenceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(recurrences: List<RecurrenceEntity>)

    @Update
    suspend fun update(recurrence: RecurrenceEntity)

    @Delete
    suspend fun delete(recurrence: RecurrenceEntity)

    @Query("DELETE FROM recurrences WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM recurrences")
    suspend fun deleteAll()
}

@Dao
interface TagDao {
    @Query("SELECT * FROM tags ORDER BY name ASC")
    fun observeAll(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags ORDER BY name ASC")
    suspend fun getAllOnce(): List<TagEntity>

    @Query("SELECT * FROM tags WHERE LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun findByName(name: String): TagEntity?

    @Query("SELECT COUNT(*) FROM tags")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(tag: TagEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tags: List<TagEntity>)

    @Update
    suspend fun update(tag: TagEntity)

    @Delete
    suspend fun delete(tag: TagEntity)

    @Query("DELETE FROM tags WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM tags")
    suspend fun deleteAll()
}

@Dao
interface CapturedNotificationDao {
    @Query("SELECT * FROM captured_notifications WHERE status = :status ORDER BY receivedAtMillis DESC")
    fun observeByStatus(status: CapturedNotificationStatus = CapturedNotificationStatus.PENDING): Flow<List<CapturedNotificationEntity>>

    @Query("SELECT * FROM captured_notifications ORDER BY receivedAtMillis DESC LIMIT 120")
    fun observeAllRecent(): Flow<List<CapturedNotificationEntity>>

    @Query("SELECT * FROM captured_notifications WHERE status = :status ORDER BY receivedAtMillis DESC")
    suspend fun getByStatusOnce(status: CapturedNotificationStatus = CapturedNotificationStatus.PENDING): List<CapturedNotificationEntity>

    @Query("SELECT COUNT(*) FROM captured_notifications WHERE dedupHash = :hash AND receivedAtMillis >= :sinceMillis")
    suspend fun countRecentByHash(hash: String, sinceMillis: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: CapturedNotificationEntity): Long

    @Query("UPDATE captured_notifications SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: CapturedNotificationStatus)

    @Query("UPDATE captured_notifications SET status = :status WHERE status = 'PENDING'")
    suspend fun updateAllPendingStatus(status: CapturedNotificationStatus)

    @Query("DELETE FROM captured_notifications WHERE status != 'PENDING'")
    suspend fun clearProcessed()
}

@Dao
interface MerchantRuleDao {
    @Query("SELECT * FROM merchant_rules ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<com.example.data.model.MerchantRuleEntity>>

    @Query("SELECT * FROM merchant_rules ORDER BY updatedAtMillis DESC")
    suspend fun getAllOnce(): List<com.example.data.model.MerchantRuleEntity>

    @Query("SELECT * FROM merchant_rules WHERE normalizedPattern = :pattern LIMIT 1")
    suspend fun findByPattern(pattern: String): com.example.data.model.MerchantRuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: com.example.data.model.MerchantRuleEntity): Long

    @Delete
    suspend fun delete(rule: com.example.data.model.MerchantRuleEntity)

    @Query("DELETE FROM merchant_rules")
    suspend fun deleteAll()
}
