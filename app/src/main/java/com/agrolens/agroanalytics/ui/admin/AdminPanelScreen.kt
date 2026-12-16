package com.agrolens.agroanalytics.ui.admin

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agrolens.agroanalytics.data.DemoAccountStore
import com.agrolens.agroanalytics.data.DemoUser
import com.agrolens.agroanalytics.data.ProductCategories
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AdminTab(val title: String) { OVERVIEW("Обзор"), USERS("Пользователи"), ANALYSES("Анализы"), PURCHASES("Операции"), LOGS("Журнал") }

@Composable
fun AdminPanelScreen(
    modifier: Modifier = Modifier,
    store: DemoAccountStore,
    analysisCount: Int,
    onBack: () -> Unit,
    onRefresh: () -> Unit
) {
    var tab by remember { mutableStateOf(AdminTab.OVERVIEW) }
    var userQuery by remember { mutableStateOf("") }
    var analysisQuery by remember { mutableStateOf("") }
    var revision by remember { mutableStateOf(0) }
    val users = remember(revision) { store.users() }
    val analyses = remember(revision) { store.analyses() }
    val purchases = remember(revision) { store.purchases() }
    val logs = remember(revision) { store.logs() }
    val active = users.count { it.active }
    val premium = users.count { it.plan == "premium" }
    val enterprise = users.count { it.plan == "enterprise" }

    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Назад"); Text("Назад") }
            Spacer(Modifier.weight(1f))
            Text("ADMIN • DEMO", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 11.sp)
        }
        Text("Административная панель", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Данные локального учебного режима на этом устройстве", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AdminTab.values().forEach { item ->
                if (tab == item) Button(onClick = { tab = item }) { Text(item.title, fontSize = 11.sp) }
                else OutlinedButton(onClick = { tab = item }) { Text(item.title, fontSize = 11.sp) }
            }
        }
        when (tab) {
            AdminTab.OVERVIEW -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminMetric("${users.size}", "Пользователей", Modifier.weight(1f))
                    AdminMetric("$active", "Активных", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminMetric("${premium + enterprise}", "Платные тарифы", Modifier.weight(1f))
                    AdminMetric("$analysisCount", "Анализов пользователей", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminMetric("$premium", "Premium", Modifier.weight(1f))
                    AdminMetric("$enterprise", "Enterprise", Modifier.weight(1f))
                }
                AdminMetric("${store.totalSimulatedAmount()} ₸", "Условная сумма демо-операций — не выручка", Modifier.fillMaxWidth())
                Divider()
                Text("Последние пользователи", fontWeight = FontWeight.Bold)
                users.take(5).forEach { Text("${it.email} • ${DemoAccountStore.planLabel(it.plan)}", fontSize = 12.sp) }
            }
            AdminTab.USERS -> {
                Text("${users.size} локальных аккаунтов", fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = userQuery,
                    onValueChange = { userQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Поиск по email") }
                )
                val filteredUsers = users.filter { it.email.contains(userQuery.trim(), ignoreCase = true) }
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filteredUsers, key = { it.email }) { user ->
                        AdminUserCard(
                            user = user,
                            isCurrentAdmin = user.email == store.currentEmail(),
                            onToggleActive = { store.setUserActive(user.email, !user.active); revision++ ; onRefresh() },
                            onPlan = { plan -> store.changePlanAsAdmin(user.email, plan); revision++; onRefresh() },
                            onDelete = { store.deleteUser(user.email); revision++; onRefresh() }
                        )
                    }
                }
            }
            AdminTab.ANALYSES -> {
                Text("${analyses.size} записей анализов в локальном журнале", fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = analysisQuery,
                    onValueChange = { analysisQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Поиск по email или продукту") }
                )
                val filteredAnalyses = analyses.filter {
                    it.email.contains(analysisQuery.trim(), ignoreCase = true) ||
                        ProductCategories.displayName(it.item).contains(analysisQuery.trim(), ignoreCase = true)
                }
                if (filteredAnalyses.isEmpty()) {
                    Text("Подходящих записей нет.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                } else {
                    LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filteredAnalyses, key = { it.id }) { record ->
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(ProductCategories.displayName(record.item), fontWeight = FontWeight.SemiBold)
                                            Text(record.email, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        TextButton(onClick = { store.deleteAnalysis(record.id); revision++; onRefresh() }) {
                                            Text("Удалить", color = MaterialTheme.colorScheme.error, fontSize = 10.sp)
                                        }
                                    }
                                    Text("${record.startYear}–${record.endYear} • ${record.observations} наблюдений", fontSize = 11.sp)
                                    Text("MSE ${formatMetric(record.mse)} • R² ${formatMetric(record.r2)} • ${formatTimestamp(record.createdAt)}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
            AdminTab.PURCHASES -> {
                if (purchases.isEmpty()) Text("Демонстрационных операций пока нет.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(purchases, key = { it.id }) { purchase ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("${purchase.email} • ${DemoAccountStore.planLabel(purchase.plan)}", fontWeight = FontWeight.SemiBold)
                                Text("${purchase.amount} ₸ • ${purchase.cycle} • ${purchase.status}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            AdminTab.LOGS -> {
                if (logs.isEmpty()) Text("Журнал пока пуст.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(logs, key = { "${it.createdAt}_${it.action}_${it.target}" }) { log ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(log.action, fontWeight = FontWeight.SemiBold)
                                Text(log.target, fontSize = 11.sp)
                                Text(log.details, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatTimestamp(log.createdAt), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun AdminMetric(value: String, title: String, modifier: Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(title, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AdminUserCard(
    user: DemoUser,
    isCurrentAdmin: Boolean,
    onToggleActive: () -> Unit,
    onPlan: (String) -> Unit,
    onDelete: () -> Unit
) {
    var planMenu by remember { mutableStateOf(false) }
    var deleteDialog by remember { mutableStateOf(false) }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(user.email, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    Text("${if (user.isAdmin) "ADMIN" else "USER"} • ${if (user.active) "Активен" else "Заблокирован"}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(DemoAccountStore.planLabel(user.plan), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
            if (!user.isAdmin && !isCurrentAdmin) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = onToggleActive) { Text(if (user.active) "Заблокировать" else "Разблокировать", fontSize = 10.sp) }
                    Box {
                        OutlinedButton(onClick = { planMenu = true }) { Text("Тариф", fontSize = 10.sp) }
                        DropdownMenu(expanded = planMenu, onDismissRequest = { planMenu = false }) {
                            listOf("free", "premium", "enterprise").forEach { plan ->
                                DropdownMenuItem(text = { Text(DemoAccountStore.planLabel(plan)) }, onClick = { onPlan(plan); planMenu = false })
                            }
                        }
                    }
                    TextButton(onClick = { deleteDialog = true }) { Text("Удалить", color = MaterialTheme.colorScheme.error, fontSize = 10.sp) }
                }
            }
            Text("Регистрация: ${formatTimestamp(user.createdAt)} • Анализы за месяц: ${user.analysesThisMonth}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (deleteDialog) {
        AlertDialog(
            onDismissRequest = { deleteDialog = false },
            title = { Text("Удалить аккаунт?") },
            text = { Text("Будет удалена локальная учебная запись ${user.email}.") },
            confirmButton = { TextButton(onClick = { onDelete(); deleteDialog = false }) { Text("Удалить") } },
            dismissButton = { TextButton(onClick = { deleteDialog = false }) { Text("Отмена") } }
        )
    }
}

private fun formatMetric(value: Double): String = String.format(Locale.US, "%.3f", value)

private fun formatTimestamp(timestamp: Long): String =
    SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(timestamp))
