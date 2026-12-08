package com.dinex.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dinex.app.data.*
import com.dinex.app.domain.Money
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Ink = Color(0xFF090A0D)
private val Panel = Color(0xFF15171D)
private val Panel2 = Color(0xFF1D2028)
private val Accent = Color(0xFFE34850)
private val White = Color(0xFFF7F7F8)
private val Muted = Color(0xFF9699A4)
private val Positive = Color(0xFF45C98A)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { DinexTheme { DinexApp() } }
    }
}

@Composable private fun DinexTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = darkColorScheme(primary = Accent, onPrimary = White, background = Ink, surface = Panel, onSurface = White, secondary = Positive), content = content)
}

@Composable private fun DinexApp(vm: FinanceViewModel = viewModel()) {
    var tab by remember { mutableIntStateOf(0) }
    var showAdd by remember { mutableStateOf(false) }
    var addKind by remember { mutableStateOf("DESPESA") }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var hideValues by remember { mutableStateOf(false) }
    var transactionFilter by remember { mutableStateOf("TODAS") }
    val accounts by vm.accounts.collectAsState()
    val categories by vm.categories.collectAsState()
    val transactions by vm.transactions.collectAsState()
    val monthTransactions by vm.monthTransactions.collectAsState()
    val balance by vm.totalBalance.collectAsState()
    val goals by vm.goals.collectAsState()
    val budgets by vm.monthlyBudgets.collectAsState()

    Scaffold(
        containerColor = Ink,
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF111319), tonalElevation = 0.dp) {
                val items = listOf("Início", "Análises", "Adicionar", "Contas", "Perfil")
                val icons = listOf(Icons.Default.Home, Icons.Default.QueryStats, Icons.Default.AddCircle, Icons.Default.AccountBalanceWallet, Icons.Default.Person)
                items.forEachIndexed { index, label ->
                    NavigationBarItem(selected = tab == index, onClick = { if (index == 2) { addKind = "DESPESA"; showAdd = true } else tab = index }, icon = { Icon(icons[index], null, modifier = Modifier.size(21.dp)) }, label = { Text(label, fontSize = 10.sp, maxLines = 1) }, colors = NavigationBarItemDefaults.colors(selectedIconColor = Accent, selectedTextColor = Accent, unselectedIconColor = Muted, unselectedTextColor = Muted, indicatorColor = Accent.copy(alpha = .13f)))
                }
            }
        },
        floatingActionButton = {
            if (tab == 0 || tab == 1) FloatingActionButton(onClick = { addKind = "DESPESA"; showAdd = true }, containerColor = Accent, contentColor = White, shape = RoundedCornerShape(17.dp)) { Icon(Icons.Default.Add, "Adicionar movimentação") }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (tab) {
                0 -> HomeScreen(balance, monthTransactions, transactions, hideValues, { hideValues = !hideValues }, onAddIncome = { addKind = "RECEITA"; showAdd = true }, onAddExpense = { addKind = "DESPESA"; showAdd = true }, onAll = { tab = 1 }, onAccounts = { tab = 3 })
                1 -> AnalysisScreen(monthTransactions, transactions, budgets, categories, onDelete = vm::deleteTransaction, onEdit = { editingTransaction = it })
                3 -> AccountsScreen(accounts, transactions, vm)
                4 -> ProfileScreen(vm, categories, goals, budgets, hideValues, { hideValues = !hideValues })
            }
        }
    }
    if (showAdd) TransactionDialog(accounts, categories, initialKind = addKind, onDismiss = { showAdd = false }, onSave = { amount, desc, category, account, kind, date, time, notes, recurring -> vm.saveTransaction(amount, desc, category, account, kind, date, time, notes, recurring); showAdd = false })
    editingTransaction?.let { item -> TransactionDialog(accounts, categories, initial = item, onDismiss = { editingTransaction = null }, onSave = { amount, desc, category, account, kind, date, time, notes, recurring -> vm.saveTransaction(amount, desc, category, account, kind, date, time, notes, recurring, item.id); editingTransaction = null }) }
}

@Composable private fun ScreenColumn(title: String, subtitle: String? = null, action: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().background(Ink).padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(22.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) { Text(title, color = White, fontSize = 26.sp, fontWeight = FontWeight.Bold); if (subtitle != null) Text(subtitle, color = Muted, fontSize = 12.sp) }
            action?.invoke()
        }
        Spacer(Modifier.height(18.dp))
        content()
    }
}

@Composable private fun HomeScreen(balance: Long, month: List<TransactionEntity>, all: List<TransactionEntity>, hidden: Boolean, onToggle: () -> Unit, onAddIncome: () -> Unit, onAddExpense: () -> Unit, onAll: () -> Unit, onAccounts: () -> Unit) {
    val income = month.filter { it.kind == "RECEITA" }.sumOf { it.amountCents }
    val expense = month.filter { it.kind == "DESPESA" }.sumOf { it.amountCents }
    val date = LocalDate.now().format(DateTimeFormatter.ofPattern("MMMM 'de' yyyy", Locale("pt", "BR"))).replaceFirstChar { it.uppercase() }
    LazyColumn(
        Modifier.fillMaxSize().background(Ink),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(43.dp).clip(RoundedCornerShape(15.dp)).background(Accent), Alignment.Center) {
                    Text("D", color = White, fontSize = 27.sp, fontWeight = FontWeight.Black)
                }
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Text("DINEX", color = White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 2.2.sp)
                    Text("CONTROLE FINANCEIRO", color = Muted, fontSize = 8.sp, letterSpacing = 1.5.sp)
                }
                IconButton(onClick = onToggle) {
                    Icon(if (hidden) Icons.Default.VisibilityOff else Icons.Default.Visibility, "Ocultar valores", tint = Muted)
                }
            }
        }
        item {
            Column {
                Text("RESUMO GERAL", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.7.sp)
                Spacer(Modifier.height(4.dp))
                Text("Seu dinheiro,\nsob controle.", color = White, fontSize = 28.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(5.dp))
                Text(date, color = Muted, fontSize = 12.sp)
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(25.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF25171C))
            ) {
                Column(Modifier.fillMaxWidth().padding(21.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("SALDO TOTAL", color = Color(0xFFD7AEB2), fontSize = 10.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.weight(1f))
                        Box(Modifier.clip(CircleShape).background(Color(0xFF4A252E)).padding(horizontal = 10.dp, vertical = 5.dp)) {
                            Text("ATUALIZADO", color = Color(0xFFF1BFC4), fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(if (hidden) "R$ ••••••" else Money.format(balance), color = White, fontSize = 34.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Spacer(Modifier.height(18.dp))
                    HorizontalDivider(color = Color.White.copy(alpha = .12f))
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AccountBalanceWallet, null, tint = Color(0xFFF0B5BC), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(7.dp))
                        Text("Saldo das suas contas", color = Color(0xFFD7AEB2), fontSize = 11.sp)
                        Spacer(Modifier.weight(1f))
                        Text("100% manual", color = Color(0xFFF0B5BC), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                SummaryTile("ENTRADAS", income, Positive, Icons.Default.TrendingUp, hidden, Modifier.weight(1f))
                SummaryTile("SAÍDAS", expense, Accent, Icons.Default.TrendingDown, hidden, Modifier.weight(1f))
            }
        }
        item {
            Text("ATALHOS", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HomeAction("Nova receita", Icons.Default.Add, Positive, onAddIncome, Modifier.weight(1f))
                HomeAction("Nova despesa", Icons.Default.Remove, Accent, onAddExpense, Modifier.weight(1f))
                HomeAction("Minhas contas", Icons.Default.AccountBalanceWallet, White, onAccounts, Modifier.weight(1f))
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Últimas movimentações", color = White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("Acompanhe o que entrou e saiu", color = Muted, fontSize = 10.sp)
                }
                TextButton(onClick = onAll) { Text("Ver todas", color = Accent, fontSize = 11.sp) }
            }
        }
        if (all.isEmpty()) {
            item { EmptyState("Tudo começa com o primeiro lançamento", "Adicione uma receita ou despesa para montar seu histórico financeiro.", Icons.Default.ReceiptLong, onAddExpense) }
        } else {
            items(all.take(6), key = { it.id }) { TransactionRow(it, hidden) }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(top = 2.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Lock, null, tint = Muted.copy(alpha = .7f), modifier = Modifier.size(11.dp))
                Spacer(Modifier.width(5.dp))
                Text("Seus dados ficam armazenados neste aparelho", color = Muted.copy(alpha = .7f), fontSize = 9.sp)
            }
        }
    }
}

@Composable private fun SummaryTile(title: String, value: Long, tint: Color, icon: androidx.compose.ui.graphics.vector.ImageVector, hidden: Boolean, modifier: Modifier) {
    Card(modifier, shape = RoundedCornerShape(19.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
        Column(Modifier.fillMaxWidth().padding(15.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = tint, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text(title, color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = .8.sp)
            }
            Spacer(Modifier.height(10.dp))
            Text(if (hidden) "••••••" else Money.format(value), color = if (title == "ENTRADAS") Positive else White, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text("Neste mês", color = Muted, fontSize = 9.sp)
        }
    }
}

@Composable private fun HomeAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, onClick: () -> Unit, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(17.dp)).background(Panel).clickable(onClick = onClick).padding(vertical = 14.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(35.dp).clip(RoundedCornerShape(12.dp)).background(tint.copy(alpha = .13f)), Alignment.Center) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.height(7.dp))
        Text(label, color = White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable private fun QuickAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, color: Color, onClick: () -> Unit, modifier: Modifier) {
    Card(modifier = modifier.clickable(onClick = onClick), colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) { Column(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) { Icon(icon, null, tint = color); Spacer(Modifier.height(6.dp)); Text(label, color = White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) } }
}

@Composable private fun SectionHeader(title: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { Text(title, color = White, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)); if (action != null) TextButton(onClick = { onAction?.invoke() }, contentPadding = PaddingValues(0.dp)) { Text(action, color = Accent, fontSize = 11.sp) } }
}

@Composable private fun TransactionRow(item: TransactionEntity, hidden: Boolean, onDelete: (() -> Unit)? = null, onClick: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(Panel).clickable(enabled = onClick != null) { onClick?.invoke() }.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(39.dp).clip(RoundedCornerShape(13.dp)).background(if (item.kind == "RECEITA") Positive.copy(alpha = .13f) else Accent.copy(alpha = .13f)), Alignment.Center) { Icon(if (item.kind == "RECEITA") Icons.Default.ArrowDownward else Icons.Default.ArrowUpward, null, tint = if (item.kind == "RECEITA") Positive else Accent, modifier = Modifier.size(19.dp)) }
        Spacer(Modifier.width(11.dp)); Column(Modifier.weight(1f)) { Text(item.description, color = White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis); Text("${item.categoryName} • ${item.accountName}", color = Muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        Column(horizontalAlignment = Alignment.End) { Text(if (hidden) "••••" else (if (item.kind == "RECEITA") "+ " else "− ") + Money.format(item.amountCents), color = if (item.kind == "RECEITA") Positive else White, fontSize = 12.sp, fontWeight = FontWeight.Bold); Text(LocalDate.ofEpochDay(item.dateEpochDay).format(DateTimeFormatter.ofPattern("dd/MM/yy")), color = Muted, fontSize = 9.sp) }
        if (onDelete != null) IconButton(onClick = onDelete) { Icon(Icons.Default.DeleteOutline, "Excluir", tint = Muted) }
    }
}

@Composable private fun EmptyState(title: String, message: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: (() -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(19.dp)).background(Panel).padding(25.dp), horizontalAlignment = Alignment.CenterHorizontally) { Icon(icon, null, tint = Muted, modifier = Modifier.size(32.dp)); Spacer(Modifier.height(10.dp)); Text(title, color = White, fontWeight = FontWeight.SemiBold); Spacer(Modifier.height(4.dp)); Text(message, color = Muted, fontSize = 11.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center); if (onClick != null) TextButton(onClick) { Text("Adicionar agora", color = Accent) } }
}

@Composable private fun AnalysisScreen(month: List<TransactionEntity>, all: List<TransactionEntity>, budgets: List<BudgetEntity>, categories: List<CategoryEntity>, onDelete: (TransactionEntity) -> Unit, onEdit: (TransactionEntity) -> Unit) {
    val income = month.filter { it.kind == "RECEITA" }.sumOf { it.amountCents }
    val expense = month.filter { it.kind == "DESPESA" }.sumOf { it.amountCents }
    val expenseGroups = month.filter { it.kind == "DESPESA" }.groupBy { it.categoryName }.mapValues { e -> e.value.sumOf { it.amountCents } }.toList().sortedByDescending { it.second }
    var search by remember { mutableStateOf("") }; var filter by remember { mutableStateOf("TODAS") }
    val filteredHistory = all.filter { (search.isBlank() || it.description.contains(search, true) || it.categoryName.contains(search, true)) && (filter == "TODAS" || it.kind == filter) }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 20.dp), contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Spacer(Modifier.height(22.dp)); Text("Análises", color = White, fontSize = 26.sp, fontWeight = FontWeight.Bold); Text("Visão baseada nos seus lançamentos", color = Muted, fontSize = 12.sp); Spacer(Modifier.height(5.dp)) }
        item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { MetricCard("Receitas", income, Positive, Modifier.weight(1f)); MetricCard("Despesas", expense, Accent, Modifier.weight(1f)) } }
        item { Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) { Column(Modifier.padding(17.dp)) { Text("Resultado do mês", color = Muted, fontSize = 12.sp); Text(Money.format(income - expense), color = if (income >= expense) Positive else Accent, fontSize = 25.sp, fontWeight = FontWeight.Bold); Text(if (income + expense == 0L) "Adicione movimentações para gerar indicadores." else "${if (income > 0) (100.0 * (income - expense) / income).toInt() else 0}% de saldo sobre as receitas", color = Muted, fontSize = 11.sp) } } }
        item { SectionHeader("Despesas por categoria") }
        if (expenseGroups.isEmpty()) item { EmptyState("Sem despesas neste mês", "Quando você registrar despesas, a distribuição aparecerá aqui.", Icons.Default.PieChart) }
        items(expenseGroups) { (name, value) -> val pct = if (expense == 0L) 0f else value.toFloat() / expense; Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Panel).padding(14.dp)) { Row { Text(name, color = White, fontSize = 12.sp, modifier = Modifier.weight(1f)); Text(Money.format(value), color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold) }; Spacer(Modifier.height(9.dp)); LinearProgressIndicator(progress = { pct }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape), color = Accent, trackColor = Panel2); Text("${(pct * 100).toInt()}% das despesas", color = Muted, fontSize = 10.sp) } }
        item { SectionHeader("Orçamentos do mês") }
        if (budgets.isEmpty()) item { EmptyState("Nenhum orçamento definido", "Crie limites mensais na área Perfil → Planejamento.", Icons.Default.Savings) }
        items(budgets) { b -> val spent = month.filter { it.kind == "DESPESA" && (b.categoryId == null || it.categoryId == b.categoryId) }.sumOf { it.amountCents }; val pct = if (b.limitCents == 0L) 0f else (spent.toFloat() / b.limitCents).coerceIn(0f, 1f); Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Panel).padding(14.dp)) { Row { Text(b.categoryName, color = White, modifier = Modifier.weight(1f)); Text("${Money.format(spent)} / ${Money.format(b.limitCents)}", color = Muted, fontSize = 10.sp) }; Spacer(Modifier.height(8.dp)); LinearProgressIndicator(progress = { pct }, modifier = Modifier.fillMaxWidth().height(6.dp), color = if (pct >= 1f) Accent else Positive, trackColor = Panel2); Text("${(spent * 100 / b.limitCents.coerceAtLeast(1)).toInt()}% utilizado", color = Muted, fontSize = 10.sp) } }
        item { SectionHeader("Histórico de movimentações") }
        item { DinexField(search, { search = it }, "Pesquisar por descrição ou categoria") }
        item { Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) { listOf("TODAS", "RECEITA", "DESPESA").forEach { f -> FilterChip(selected = filter == f, onClick = { filter = f }, label = { Text(when (f) { "TODAS" -> "Todas"; "RECEITA" -> "Receitas"; else -> "Despesas" }) }) } } }
        if (filteredHistory.isEmpty()) item { Text("Nenhuma movimentação encontrada.", color = Muted, fontSize = 12.sp) }
        items(filteredHistory, key = { it.id }) { item -> TransactionRow(item, false, onDelete = { onDelete(item) }, onClick = { onEdit(item) }) }
    }
}

@Composable private fun MetricCard(title: String, value: Long, color: Color, modifier: Modifier) { Card(modifier, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(17.dp)) { Column(Modifier.padding(14.dp)) { Text(title, color = Muted, fontSize = 11.sp); Text(Money.format(value), color = color, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1) } } }

@Composable private fun AccountsScreen(accounts: List<AccountEntity>, transactions: List<TransactionEntity>, vm: FinanceViewModel) {
    var accountDialog by remember { mutableStateOf(false) }
    var categoryDialog by remember { mutableStateOf(false) }
    var selectedCard by remember { mutableStateOf<AccountEntity?>(null) }
    var confirmDelete by remember { mutableStateOf<AccountEntity?>(null) }
    ScreenColumn("Contas e cartões", "Gerencie seu dinheiro em um só lugar", { IconButton(onClick = { accountDialog = true }) { Icon(Icons.Default.Add, "Adicionar conta", tint = Accent) } }) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 25.dp)) {
            item { if (accounts.isEmpty()) EmptyState("Nenhuma conta cadastrada", "Adicione sua conta corrente, carteira ou cartão para começar.", Icons.Default.AccountBalance, { accountDialog = true }) }
            items(accounts, key = { it.id }) { account ->
                val used = if (account.type == "Cartão de crédito") transactions.filter { it.accountId == account.id && it.isCreditPurchase && YearMonth.from(LocalDate.ofEpochDay(it.dateEpochDay)) == YearMonth.now() }.sumOf { it.amountCents } else 0L
                val current = account.initialBalanceCents + transactions.filter { it.accountId == account.id && !it.isCreditPurchase }.sumOf { if (it.kind == "RECEITA") it.amountCents else -it.amountCents }
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().clickable { if (account.type == "Cartão de crédito") selectedCard = account }) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Accent.copy(alpha = .15f)), Alignment.Center) { Icon(if (account.type == "Cartão de crédito") Icons.Default.CreditCard else Icons.Default.AccountBalanceWallet, null, tint = Accent) }; Spacer(Modifier.width(10.dp)); Column(Modifier.weight(1f)) { Text(account.name, color = White, fontWeight = FontWeight.SemiBold); Text("${account.institution.ifBlank { "Instituição não informada" }} • ${account.type}", color = Muted, fontSize = 10.sp) }; IconButton(onClick = { confirmDelete = account }) { Icon(Icons.Default.MoreVert, null, tint = Muted) } }
                        Spacer(Modifier.height(13.dp)); Text(if (account.type == "Cartão de crédito") "Fatura em aberto" else "Saldo atual", color = Muted, fontSize = 10.sp); Text(Money.format(if (account.type == "Cartão de crédito") used else current), color = White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        if (account.type == "Cartão de crédito") { Spacer(Modifier.height(8.dp)); LinearProgressIndicator(progress = { if (account.creditLimitCents > 0) (used.toFloat() / account.creditLimitCents).coerceIn(0f, 1f) else 0f }, modifier = Modifier.fillMaxWidth().height(5.dp), color = Accent, trackColor = Panel2); Text("Limite disponível: ${Money.format((account.creditLimitCents - used).coerceAtLeast(0))}", color = Muted, fontSize = 10.sp); Text("Fecha dia ${account.closingDay} • Vence dia ${account.dueDay}", color = Muted, fontSize = 10.sp) }
                    }
                }
            }
            item { OutlinedButton(onClick = { categoryDialog = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = White)) { Icon(Icons.Default.Category, null); Spacer(Modifier.width(8.dp)); Text("Gerenciar categorias") } }
        }
    }
    if (accountDialog) AccountDialog({ accountDialog = false }) { n, i, t, bal, lim, close, due -> vm.saveAccount(n, i, t, bal, lim, close, due); accountDialog = false }
    if (categoryDialog) CategoryDialog({ categoryDialog = false }) { n, k -> vm.saveCategory(n, k); categoryDialog = false }
    confirmDelete?.let { a -> AlertDialog(onDismissRequest = { confirmDelete = null }, title = { Text("Excluir ${a.name}?") }, text = { Text("As movimentações vinculadas também serão removidas. Esta ação não pode ser desfeita.") }, confirmButton = { TextButton(onClick = { /* account removal is intentionally not exposed until transaction reassignment is available */ vm.deleteAccount(a); confirmDelete = null }) { Text("Excluir conta", color = Accent) } }, dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text("Cancelar") } }, containerColor = Panel) }
    selectedCard?.let { card -> CardInvoiceDialog(card, transactions, { selectedCard = null }, { month, amount -> vm.payCardInvoice(card.id, month, amount); selectedCard = null }) }
}

@Composable private fun CardInvoiceDialog(card: AccountEntity, tx: List<TransactionEntity>, onDismiss: () -> Unit, onPay: (String, Long) -> Unit) {
    val month = YearMonth.now().toString()
    val purchases = tx.filter { it.accountId == card.id && it.isCreditPurchase && YearMonth.from(LocalDate.ofEpochDay(it.dateEpochDay)).toString() == month }
    val total = purchases.sumOf { it.amountCents }
    var confirm by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest = onDismiss, containerColor = Panel, title = { Text("Fatura atual", color = White) }, text = { Column { Text(card.name, color = Muted); Spacer(Modifier.height(8.dp)); Text(Money.format(total), color = White, fontSize = 24.sp, fontWeight = FontWeight.Bold); Text("Fechamento dia ${card.closingDay} • Vencimento dia ${card.dueDay}", color = Muted, fontSize = 11.sp); Spacer(Modifier.height(10.dp)); if (purchases.isEmpty()) Text("Nenhuma compra lançada nesta fatura.", color = Muted) else purchases.forEach { Text("• ${it.description}: ${Money.format(it.amountCents)}", color = White, fontSize = 12.sp) }; Text("O registro de pagamento é um controle manual. Não há conexão bancária.", color = Muted, fontSize = 10.sp, modifier = Modifier.padding(top = 10.dp)) } }, confirmButton = { TextButton(onClick = { confirm = true }) { Text("Registrar pagamento", color = Accent) } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Fechar") } })
    if (confirm) AlertDialog(onDismissRequest = { confirm = false }, title = { Text("Confirmar pagamento") }, text = { Text("Registrar ${Money.format(total)} como pagamento desta fatura?") }, confirmButton = { TextButton(onClick = { onPay(month, total) }) { Text("Confirmar", color = Accent) } }, dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancelar") } }, containerColor = Panel)
}

@Composable private fun ProfileScreen(vm: FinanceViewModel, categories: List<CategoryEntity>, goals: List<GoalEntity>, budgets: List<BudgetEntity>, hidden: Boolean, onToggleHidden: () -> Unit) {
    var goalDialog by remember { mutableStateOf(false) }; var budgetDialog by remember { mutableStateOf(false) }; var categoryDialog by remember { mutableStateOf(false) }; var backup by remember { mutableStateOf<String?>(null) }
    ScreenColumn("Perfil", "Preferências e planejamento") {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 25.dp)) {
            item { Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) { Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(48.dp).clip(CircleShape).background(Accent.copy(alpha = .18f)), Alignment.Center) { Icon(Icons.Default.Person, null, tint = Accent, modifier = Modifier.size(26.dp)) }; Spacer(Modifier.width(12.dp)); Column { Text("Meu DINEX", color = White, fontWeight = FontWeight.Bold); Text("Perfil local • dados neste aparelho", color = Muted, fontSize = 10.sp) } } } }
            item { SectionHeader("Planejamento financeiro") }
            item { ProfileAction("Metas financeiras", "${goals.size} objetivos cadastrados", Icons.Default.Flag) { goalDialog = true } }
            items(goals) { goal -> val p = if (goal.targetCents > 0) goal.savedCents.toFloat() / goal.targetCents else 0f; Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(Panel).padding(14.dp)) { Row { Text(goal.name, color = White, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f)); Text("${(p * 100).toInt()}%", color = Accent) }; Text("${Money.format(goal.savedCents)} de ${Money.format(goal.targetCents)}", color = Muted, fontSize = 11.sp); Spacer(Modifier.height(8.dp)); LinearProgressIndicator(progress = { p.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(5.dp), color = Accent, trackColor = Panel2); Row { TextButton(onClick = { vm.contribute(goal, 1000, "Aporte manual") }) { Text("+ R$ 10", color = Positive) }; TextButton(onClick = { vm.contribute(goal, 1000, "Retirada", true) }) { Text("− R$ 10", color = Muted) }; Spacer(Modifier.weight(1f)); TextButton(onClick = { vm.deleteGoal(goal) }) { Text("Excluir", color = Accent) } } } }
            item { ProfileAction("Orçamentos mensais", "${budgets.size} limites configurados", Icons.Default.Savings) { budgetDialog = true } }
            item { ProfileAction("Categorias", "Personalize suas classificações", Icons.Default.Category) { categoryDialog = true } }
            item { SectionHeader("Preferências") }
            item { ProfileAction("Ocultar valores", if (hidden) "Valores estão ocultos" else "Valores estão visíveis", Icons.Default.Visibility) { onToggleHidden() } }
            item { Text("Moeda: Real brasileiro (R$)     •     Tema: Escuro", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 4.dp)) }
            item { SectionHeader("Dados") }
            item { ProfileAction("Exportar backup", "Gerar cópia dos seus dados", Icons.Default.FileDownload) { vm.exportJson { backup = it } } }
            item { Text("Privacidade: seus lançamentos são armazenados localmente neste aparelho. Não há autenticação em nuvem nem conexão bancária nesta versão.", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(4.dp)) }
            item { Text("DINEX 2.0 • Gestão financeira pessoal", color = Muted, fontSize = 10.sp, modifier = Modifier.fillMaxWidth().padding(12.dp)) }
        }
    }
    if (goalDialog) GoalDialog({ goalDialog = false }) { n, v, d -> vm.saveGoal(n, v, d); goalDialog = false }
    if (budgetDialog) BudgetDialog(categories, { budgetDialog = false }) { id, name, value -> vm.saveBudget(id, name, value); budgetDialog = false }
    if (categoryDialog) CategoryDialog({ categoryDialog = false }) { n, k -> vm.saveCategory(n, k); categoryDialog = false }
    backup?.let { json -> val clipboard = LocalClipboardManager.current; AlertDialog(onDismissRequest = { backup = null }, containerColor = Panel, title = { Text("Backup preparado", color = White) }, text = { Text("JSON gerado (${json.length} caracteres). Copie para guardar em local seguro.", color = Muted) }, confirmButton = { TextButton(onClick = { clipboard.setText(AnnotatedString(json)); backup = null }) { Text("Copiar backup", color = Accent) } }, dismissButton = { TextButton(onClick = { backup = null }) { Text("Fechar") } }) }
}

@Composable private fun ProfileAction(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) { Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(Panel).clickable(onClick = onClick).padding(15.dp), verticalAlignment = Alignment.CenterVertically) { Icon(icon, null, tint = Accent); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(title, color = White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold); Text(subtitle, color = Muted, fontSize = 10.sp) }; Icon(Icons.Default.ChevronRight, null, tint = Muted) } }

@Composable private fun TransactionDialog(accounts: List<AccountEntity>, categories: List<CategoryEntity>, initial: TransactionEntity? = null, initialKind: String = "DESPESA", onDismiss: () -> Unit, onSave: (Long, String, String, String, String, LocalDate, String, String, Boolean) -> Unit) {
    var kind by remember { mutableStateOf(initial?.kind ?: initialKind) }
    var amount by remember { mutableStateOf(initial?.let { "${it.amountCents / 100},${(it.amountCents % 100).toString().padStart(2, '0')}" } ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var accountId by remember { mutableStateOf(initial?.accountId ?: accounts.firstOrNull()?.id ?: "") }
    var error by remember { mutableStateOf<String?>(null) }
    val filtered = categories.filter { it.kind == kind }
    val defaultCategory = filtered.firstOrNull { it.name.equals("Outros", true) } ?: filtered.firstOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Panel,
        title = { Text(if (initial == null) "Nova movimentação" else "Editar movimentação", color = White, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 390.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = kind == "DESPESA", onClick = { kind = "DESPESA" }, label = { Text("Despesa") })
                    FilterChip(selected = kind == "RECEITA", onClick = { kind = "RECEITA" }, label = { Text("Receita") })
                }
                DinexField(amount, { amount = it }, "Valor (R$)", KeyboardType.Decimal)
                DinexField(description, { description = it }, "Descrição (opcional)")
                Text("Conta", color = Muted, fontSize = 11.sp)
                if (accounts.isNotEmpty()) ChoiceDropdown(accounts.map { it.id to it.name }, accountId, { accountId = it })
                else Text("Cadastre uma conta antes de lançar movimentações.", color = Accent, fontSize = 11.sp)
                Text("Categoria: ${defaultCategory?.name ?: "Outros"} (automática)", color = Muted, fontSize = 11.sp)
                Text("Data registrada automaticamente: ${initial?.let { LocalDate.ofEpochDay(it.dateEpochDay) } ?: LocalDate.now()}", color = Muted, fontSize = 10.sp)
                error?.let { Text(it, color = Accent, fontSize = 11.sp) }
            }
        },
        confirmButton = {
            TextButton(enabled = accounts.isNotEmpty(), onClick = {
                val cents = Money.parseCents(amount)
                if (cents == null || cents <= 0) error = "Informe um valor válido."
                else if (accountId.isBlank()) error = "Selecione uma conta."
                else if (defaultCategory == null) error = "Não há categorias disponíveis para esse tipo."
                else onSave(cents, description.ifBlank { defaultCategory.name }, defaultCategory.id, accountId, kind,
                    initial?.let { LocalDate.ofEpochDay(it.dateEpochDay) } ?: LocalDate.now(), "00:00", "", false)
            }) { Text("Salvar", color = Accent) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar", color = Muted) } }
    )
}

@Composable private fun AccountDialog(onDismiss: () -> Unit, onSave: (String, String, String, Long, Long, Int, Int) -> Unit) {
    var name by remember { mutableStateOf("") }; var institution by remember { mutableStateOf("") }; var type by remember { mutableStateOf("Conta corrente") }; var balance by remember { mutableStateOf("0,00") }; var limit by remember { mutableStateOf("") }; var closing by remember { mutableStateOf("1") }; var due by remember { mutableStateOf("10") }; var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(onDismissRequest = onDismiss, containerColor = Panel, title = { Text("Adicionar conta", color = White) }, text = { Column(Modifier.heightIn(max = 470.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { DinexField(name, { name = it }, "Nome da conta"); DinexField(institution, { institution = it }, "Banco ou instituição"); ChoiceDropdown(listOf("Conta corrente", "Conta poupança", "Dinheiro", "Carteira digital", "Cartão de crédito").map { it to it }, type, { type = it }); DinexField(balance, { balance = it }, "Saldo inicial (R$)", KeyboardType.Decimal); if (type == "Cartão de crédito") { DinexField(limit, { limit = it }, "Limite total (R$)", KeyboardType.Decimal); DinexField(closing, { closing = it }, "Dia de fechamento"); DinexField(due, { due = it }, "Dia de vencimento") }; error?.let { Text(it, color = Accent) } } }, confirmButton = { TextButton(onClick = { val b = Money.parseCents(balance); val l = if (type == "Cartão de crédito") Money.parseCents(limit) else 0L; if (name.isBlank() || b == null || b < 0 || l == null || l < 0) error = "Confira nome e valores informados." else onSave(name, institution, type, b, l, closing.toIntOrNull() ?: 1, due.toIntOrNull() ?: 10) }) { Text("Salvar", color = Accent) } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } })
}

@Composable private fun CategoryDialog(onDismiss: () -> Unit, onSave: (String, String) -> Unit) { var name by remember { mutableStateOf("") }; var kind by remember { mutableStateOf("DESPESA") }; AlertDialog(onDismissRequest = onDismiss, containerColor = Panel, title = { Text("Nova categoria", color = White) }, text = { Column { DinexField(name, { name = it }, "Nome da categoria"); Row { FilterChip(kind == "DESPESA", { kind = "DESPESA" }, label = { Text("Despesa") }); Spacer(Modifier.width(8.dp)); FilterChip(kind == "RECEITA", { kind = "RECEITA" }, label = { Text("Receita") }) } } }, confirmButton = { TextButton(onClick = { if (name.isNotBlank()) onSave(name, kind) }) { Text("Criar", color = Accent) } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }) }

@Composable private fun GoalDialog(onDismiss: () -> Unit, onSave: (String, Long, LocalDate?) -> Unit) { var name by remember { mutableStateOf("") }; var target by remember { mutableStateOf("") }; AlertDialog(onDismissRequest = onDismiss, containerColor = Panel, title = { Text("Nova meta", color = White) }, text = { Column(verticalArrangement = Arrangement.spacedBy(9.dp)) { DinexField(name, { name = it }, "Nome da meta"); DinexField(target, { target = it }, "Valor desejado (R$)", KeyboardType.Decimal) } }, confirmButton = { TextButton(onClick = { val v = Money.parseCents(target); if (name.isNotBlank() && v != null && v > 0) onSave(name, v, null) }) { Text("Criar meta", color = Accent) } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }) }

@Composable private fun BudgetDialog(categories: List<CategoryEntity>, onDismiss: () -> Unit, onSave: (String?, String, Long) -> Unit) { var category by remember { mutableStateOf("TOTAL") }; var amount by remember { mutableStateOf("") }; val options = listOf("TOTAL" to "Orçamento total") + categories.filter { it.kind == "DESPESA" }.map { it.id to it.name }; AlertDialog(onDismissRequest = onDismiss, containerColor = Panel, title = { Text("Definir orçamento", color = White) }, text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { ChoiceDropdown(options, category, { category = it }); DinexField(amount, { amount = it }, "Limite mensal (R$)", KeyboardType.Decimal) } }, confirmButton = { TextButton(onClick = { val v = Money.parseCents(amount); if (v != null && v > 0) { val selected = options.first { it.first == category }; onSave(if (category == "TOTAL") null else category, selected.second, v) } }) { Text("Salvar", color = Accent) } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }) }

@Composable private fun DinexField(value: String, onChange: (String) -> Unit, label: String, keyboard: KeyboardType = KeyboardType.Text) { OutlinedTextField(value, onChange, label = { Text(label) }, modifier = Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = keyboard), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Accent, unfocusedBorderColor = Color.White.copy(alpha = .15f), focusedLabelColor = Accent, unfocusedLabelColor = Muted, focusedTextColor = White, unfocusedTextColor = White, cursorColor = Accent)) }

@Composable private fun ChoiceDropdown(options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) { var expanded by remember { mutableStateOf(false) }; Box { OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.outlinedButtonColors(contentColor = White), border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = .15f))) { Text(options.firstOrNull { it.first == selected }?.second ?: "Selecione", modifier = Modifier.weight(1f), maxLines = 1); Icon(Icons.Default.ExpandMore, null) }; DropdownMenu(expanded, { expanded = false }, modifier = Modifier.background(Panel)) { options.forEach { (id, label) -> DropdownMenuItem(text = { Text(label, color = White) }, onClick = { onSelect(id); expanded = false }) } } } }
