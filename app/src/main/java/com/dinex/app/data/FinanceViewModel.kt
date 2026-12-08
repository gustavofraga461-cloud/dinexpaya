package com.dinex.app.data

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

class FinanceViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = FinanceDatabase.get(app).dao()
    val accounts = dao.accounts().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val categories = dao.categories().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val transactions = dao.transactions().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val goals = dao.goals().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val monthKey: String get() = YearMonth.now().toString()
    val monthTransactions: StateFlow<List<TransactionEntity>> = transactions.map { list ->
        val now = YearMonth.now()
        list.filter { runCatching { LocalDate.ofEpochDay(it.dateEpochDay) }.getOrNull()?.let { d -> YearMonth.from(d) == now } == true }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val monthlyBudgets = dao.budgets(monthKey).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val totalBalance: StateFlow<Long> = combine(accounts, transactions) { accs, txs ->
        accs.sumOf { a -> a.initialBalanceCents + txs.filter { it.accountId == a.id && !it.isCreditPurchase }.sumOf { if (it.kind == "RECEITA") it.amountCents else -it.amountCents } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    init { viewModelScope.launch { seedCategories() } }

    private suspend fun seedCategories() {
        val existing = dao.getCategories()
        if (existing.isNotEmpty()) return
        val defaults = listOf(
            "Alimentação" to "DESPESA", "Transporte" to "DESPESA", "Moradia" to "DESPESA", "Saúde" to "DESPESA", "Educação" to "DESPESA", "Lazer" to "DESPESA", "Compras" to "DESPESA", "Assinaturas" to "DESPESA", "Contas domésticas" to "DESPESA", "Outros" to "DESPESA",
            "Salário" to "RECEITA", "Freelance" to "RECEITA", "Investimentos" to "RECEITA", "Vendas" to "RECEITA", "Outros" to "RECEITA"
        )
        defaults.forEach { (name, kind) -> dao.putCategory(CategoryEntity(name = name, kind = kind)) }
    }

    fun saveAccount(name: String, institution: String, type: String, initial: Long, limit: Long = 0, closing: Int = 1, due: Int = 10, id: String? = null) = viewModelScope.launch {
        require(name.isNotBlank() && initial >= 0 && limit >= 0)
        dao.putAccount(AccountEntity(id = id ?: UUID.randomUUID().toString(), name = name.trim(), institution = institution.trim(), type = type, initialBalanceCents = initial, creditLimitCents = limit, closingDay = closing.coerceIn(1, 28), dueDay = due.coerceIn(1, 28)))
    }
    fun saveTransaction(amount: Long, description: String, categoryId: String, accountId: String, kind: String, date: LocalDate, time: String, notes: String, recurring: Boolean, id: String? = null) = viewModelScope.launch {
        require(amount > 0 && description.isNotBlank())
        val category = dao.category(categoryId) ?: error("Categoria não encontrada")
        val account = dao.account(accountId) ?: error("Conta não encontrada")
        val old = id?.let { transactions.value.firstOrNull { t -> t.id == it } }
        dao.putTransaction(TransactionEntity(id = id ?: UUID.randomUUID().toString(), amountCents = amount, description = description.trim(), categoryId = category.id, categoryName = category.name, accountId = account.id, accountName = account.name, kind = kind, dateEpochDay = date.toEpochDay(), time = time, notes = notes.trim(), recurring = recurring, isCreditPurchase = account.type == "Cartão de crédito", installmentGroupId = old?.installmentGroupId, installmentNumber = old?.installmentNumber ?: 1, installmentCount = old?.installmentCount ?: 1, createdAt = old?.createdAt ?: System.currentTimeMillis()))
    }
    fun deleteTransaction(item: TransactionEntity) = viewModelScope.launch { dao.deleteTransaction(item) }
    fun deleteAccount(item: AccountEntity) = viewModelScope.launch { dao.deleteTransactionsForAccount(item.id); dao.deletePaymentsForCard(item.id); dao.deleteAccount(item) }
    fun saveCategory(name: String, kind: String) = viewModelScope.launch { if (name.isNotBlank() && dao.categoryByName(name.trim(), kind) == null) dao.putCategory(CategoryEntity(name = name.trim(), kind = kind, isCustom = true)) }
    fun deleteCategory(item: CategoryEntity) = viewModelScope.launch { if (item.isCustom) dao.deleteCategory(item) }
    fun saveBudget(categoryId: String?, categoryName: String, limit: Long) = viewModelScope.launch {
        require(limit > 0)
        dao.deleteBudgetForMonthCategory(monthKey, categoryId)
        dao.putBudget(BudgetEntity(monthKey = monthKey, categoryId = categoryId, categoryName = categoryName, limitCents = limit))
    }
    fun saveGoal(name: String, target: Long, date: LocalDate?) = viewModelScope.launch { require(name.isNotBlank() && target > 0); dao.putGoal(GoalEntity(name = name.trim(), targetCents = target, targetDateEpochDay = date?.toEpochDay())) }
    fun contribute(goal: GoalEntity, amount: Long, note: String, withdraw: Boolean = false) = viewModelScope.launch {
        require(amount > 0)
        val current = dao.goal(goal.id) ?: return@launch
        val next = if (withdraw) (current.savedCents - amount).coerceAtLeast(0) else current.savedCents + amount
        dao.putGoal(current.copy(savedCents = next))
        dao.putGoalEntry(GoalEntryEntity(goalId = goal.id, amountCents = if (withdraw) -amount else amount, note = note, dateEpochDay = LocalDate.now().toEpochDay()))
    }
    fun deleteGoal(goal: GoalEntity) = viewModelScope.launch { dao.deleteGoalEntries(goal.id); dao.deleteGoal(goal) }
    fun payCardInvoice(cardId: String, month: String, amount: Long) = viewModelScope.launch {
        require(amount > 0)
        dao.putPayment(CardPaymentEntity(cardAccountId = cardId, monthKey = month, amountCents = amount))
    }
    fun exportJson(onReady: (String) -> Unit) = viewModelScope.launch {
        val acc = accounts.value.joinToString(",") { "{\"id\":\"${it.id}\",\"name\":\"${it.name.replace("\"", "\\\"")}\",\"type\":\"${it.type}\",\"initialBalanceCents\":${it.initialBalanceCents}}" }
        val tx = transactions.value.joinToString(",") { "{\"id\":\"${it.id}\",\"amountCents\":${it.amountCents},\"description\":\"${it.description.replace("\"", "\\\"")}\",\"kind\":\"${it.kind}\",\"dateEpochDay\":${it.dateEpochDay}}" }
        onReady("{\"format\":\"DINEX_BACKUP_V1\",\"accounts\":[$acc],\"transactions\":[$tx]}")
    }
}
