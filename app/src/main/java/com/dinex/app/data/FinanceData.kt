package com.dinex.app.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow
import java.util.UUID

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val institution: String = "",
    val type: String = "Conta corrente",
    val initialBalanceCents: Long = 0,
    val color: Long = 0xFFE34850,
    val creditLimitCents: Long = 0,
    val closingDay: Int = 1,
    val dueDay: Int = 10,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "categories", indices = [Index(value = ["name", "kind"], unique = true)])
data class CategoryEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val kind: String,
    val color: Long = 0xFFE34850,
    val isCustom: Boolean = false
)

@Entity(tableName = "transactions", indices = [Index("dateEpochDay"), Index("accountId"), Index("categoryId")])
data class TransactionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val amountCents: Long,
    val description: String,
    val categoryId: String,
    val categoryName: String,
    val accountId: String,
    val accountName: String,
    val kind: String,
    val dateEpochDay: Long,
    val time: String,
    val notes: String = "",
    val recurring: Boolean = false,
    val isCreditPurchase: Boolean = false,
    val installmentGroupId: String? = null,
    val installmentNumber: Int = 1,
    val installmentCount: Int = 1,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "budgets", indices = [Index(value = ["monthKey", "categoryId"], unique = true)])
data class BudgetEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val monthKey: String,
    val categoryId: String?,
    val categoryName: String,
    val limitCents: Long
)

@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val targetCents: Long,
    val savedCents: Long = 0,
    val targetDateEpochDay: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "goal_entries", indices = [Index("goalId")])
data class GoalEntryEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val goalId: String,
    val amountCents: Long,
    val note: String,
    val dateEpochDay: Long
)

@Entity(tableName = "card_payments")
data class CardPaymentEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val cardAccountId: String,
    val monthKey: String,
    val amountCents: Long,
    val paidAt: Long = System.currentTimeMillis()
)

@Dao
interface FinanceDao {
    @Query("SELECT * FROM accounts ORDER BY createdAt") fun accounts(): Flow<List<AccountEntity>>
    @Query("SELECT * FROM categories ORDER BY kind, name") fun categories(): Flow<List<CategoryEntity>>
    @Query("SELECT * FROM categories") suspend fun getCategories(): List<CategoryEntity>
    @Query("SELECT * FROM categories WHERE name = :name AND kind = :kind LIMIT 1") suspend fun categoryByName(name: String, kind: String): CategoryEntity?
    @Query("SELECT * FROM transactions ORDER BY dateEpochDay DESC, createdAt DESC") fun transactions(): Flow<List<TransactionEntity>>
    @Query("SELECT * FROM budgets WHERE monthKey = :month") fun budgets(month: String): Flow<List<BudgetEntity>>
    @Query("SELECT * FROM goals ORDER BY createdAt DESC") fun goals(): Flow<List<GoalEntity>>
    @Query("DELETE FROM budgets WHERE monthKey = :month AND categoryId IS :categoryId") suspend fun deleteBudgetForMonthCategory(month: String, categoryId: String?)
    @Query("SELECT * FROM goal_entries WHERE goalId = :goalId ORDER BY dateEpochDay DESC") fun goalEntries(goalId: String): Flow<List<GoalEntryEntity>>
    @Query("SELECT * FROM card_payments WHERE cardAccountId = :cardId AND monthKey = :month LIMIT 1") suspend fun payment(cardId: String, month: String): CardPaymentEntity?
    @Query("SELECT * FROM accounts WHERE id = :id LIMIT 1") suspend fun account(id: String): AccountEntity?
    @Query("SELECT * FROM categories WHERE id = :id LIMIT 1") suspend fun category(id: String): CategoryEntity?
    @Query("SELECT * FROM goals WHERE id = :id LIMIT 1") suspend fun goal(id: String): GoalEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putAccount(item: AccountEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putCategory(item: CategoryEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putTransaction(item: TransactionEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putBudget(item: BudgetEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putGoal(item: GoalEntity)
    @Insert suspend fun putGoalEntry(item: GoalEntryEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putPayment(item: CardPaymentEntity)
    @Delete suspend fun deleteTransaction(item: TransactionEntity)
    @Delete suspend fun deleteAccount(item: AccountEntity)
    @Delete suspend fun deleteCategory(item: CategoryEntity)
    @Delete suspend fun deleteBudget(item: BudgetEntity)
    @Delete suspend fun deleteGoal(item: GoalEntity)
    @Query("DELETE FROM transactions WHERE accountId = :id") suspend fun deleteTransactionsForAccount(id: String)
    @Query("DELETE FROM goal_entries WHERE goalId = :id") suspend fun deleteGoalEntries(id: String)
    @Query("DELETE FROM card_payments WHERE cardAccountId = :id") suspend fun deletePaymentsForCard(id: String)
    @Query("DELETE FROM transactions") suspend fun clearTransactions()
    @Query("DELETE FROM accounts") suspend fun clearAccounts()
    @Query("DELETE FROM categories") suspend fun clearCategories()
    @Query("DELETE FROM budgets") suspend fun clearBudgets()
    @Query("DELETE FROM goals") suspend fun clearGoals()
    @Query("DELETE FROM goal_entries") suspend fun clearGoalEntries()
    @Query("DELETE FROM card_payments") suspend fun clearPayments()
}

@Database(
    entities = [AccountEntity::class, CategoryEntity::class, TransactionEntity::class, BudgetEntity::class, GoalEntity::class, GoalEntryEntity::class, CardPaymentEntity::class],
    version = 1,
    exportSchema = false
)
abstract class FinanceDatabase : RoomDatabase() {
    abstract fun dao(): FinanceDao
    companion object {
        @Volatile private var INSTANCE: FinanceDatabase? = null
        fun get(context: Context): FinanceDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(context.applicationContext, FinanceDatabase::class.java, "dinex-finance.db")
                .fallbackToDestructiveMigration().build().also { INSTANCE = it }
        }
    }
}
