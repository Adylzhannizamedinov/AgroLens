package com.agrolens.agroanalytics.ui.subscription

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.agrolens.agroanalytics.data.DemoPurchase
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SubscriptionScreen(
    modifier: Modifier = Modifier,
    store: DemoAccountStore,
    email: String?,
    onBack: () -> Unit,
    onChanged: () -> Unit
) {
    var notice by remember { mutableStateOf<String?>(null) }
    var checkoutPlan by remember { mutableStateOf<String?>(null) }
    var showFreeConfirmation by remember { mutableStateOf(false) }
    val current = email?.let(store::getUser)
    val usage = email?.let(store::usage) ?: (0 to 3)
    val isAdmin = current?.isAdmin == true
    val hasPaidPlan = current != null && current.plan != "free" && current.subscriptionExpiresAt > System.currentTimeMillis()

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Назад")
                Text("Назад")
            }
        }
        Text("Подписка AgroLens", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
            "Выберите тариф и период. Оформление в этой версии учебное: банковские данные не вводятся, реальные платежи не выполняются.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp
        )

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Ваш текущий тариф", fontWeight = FontWeight.SemiBold)
                Text(DemoAccountStore.planLabel(current?.plan ?: "free"), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    if (usage.second < 0) "Использовано анализов: ${usage.first} • без месячного лимита"
                    else "Использовано анализов: ${usage.first} из ${usage.second} в месяц",
                    fontSize = 12.sp
                )
                val expiresAt = current?.subscriptionExpiresAt ?: 0L
                Text(
                    if (hasPaidPlan) "Демо-подписка действует до ${formatTimestamp(expiresAt)}"
                    else "Сейчас используется бесплатный тариф",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        PlanCard(
            title = "Free",
            price = "Бесплатно",
            period = "3 анализа в месяц",
            features = listOf("Базовый анализ цен", "Стандартные графики", "История исследований"),
            current = current?.plan == "free",
            actionLabel = if (current?.plan == "free") "Текущий тариф" else "Перейти на Free",
            enabled = current != null && current.plan != "free",
            onAction = { showFreeConfirmation = true }
        )

        PlanCard(
            title = "Premium",
            price = "8 990 ₸ / месяц",
            period = "89 900 ₸ / год",
            features = listOf("До 50 анализов в месяц", "Расширенная аналитика и прогнозы", "История исследований", "Корреляционный анализ"),
            current = current?.plan == "premium",
            actionLabel = if (current?.plan == "premium") "Продлить Premium" else "Выбрать Premium",
            enabled = email != null,
            onAction = { if (email == null) notice = "Сначала создайте аккаунт в профиле." else checkoutPlan = "premium" }
        )

        PlanCard(
            title = "Enterprise",
            price = "25 000 ₸ / месяц",
            period = "250 000 ₸ / год",
            features = listOf("Безлимитные анализы в учебной модели", "Все доступные методы аналитики", "История исследований для текущего профиля"),
            current = current?.plan == "enterprise",
            actionLabel = if (current?.plan == "enterprise") "Продлить Enterprise" else "Выбрать Enterprise",
            enabled = email != null,
            onAction = { if (email == null) notice = "Сначала создайте аккаунт в профиле." else checkoutPlan = "enterprise" }
        )

        if (isAdmin) {
            Text("Демо-режим: администратор может переключать тарифы для демонстрации возможностей системы.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (notice != null) Text(notice!!, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)

        Divider()
        Text("История демонстрационных операций", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        val purchases = store.purchases().filter { it.email.equals(email, ignoreCase = true) }
        if (purchases.isEmpty()) {
            Text("Операций пока нет.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        } else {
            purchases.forEach { purchase -> PurchaseRow(purchase) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(" Демо-режим: статус операции не является подтверждением реальной оплаты.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(12.dp))
    }

    checkoutPlan?.let { plan ->
        SubscriptionCheckoutDialog(
            plan = plan,
            onDismiss = { checkoutPlan = null },
            onConfirm = { cycle ->
                val accountEmail = email
                val success = accountEmail != null && store.activateDemoPlan(accountEmail, plan, cycle)
                notice = if (success) {
                    "${DemoAccountStore.planLabel(plan)} активирован в учебном режиме. Списания не было."
                } else {
                    "Не удалось активировать тариф. Проверьте аккаунт и повторите попытку."
                }
                checkoutPlan = null
                onChanged()
            }
        )
    }

    if (showFreeConfirmation) {
        AlertDialog(
            onDismissRequest = { showFreeConfirmation = false },
            title = { Text("Перейти на Free?") },
            text = { Text("Доступ Premium/Enterprise будет заменён бесплатным тарифом с лимитом 3 анализа в месяц. Это учебное изменение, возврат средств не выполняется.") },
            confirmButton = {
                Button(onClick = {
                    val success = email != null && store.switchOwnPlanToFree(email)
                    notice = if (success) "Вы перешли на Free. Это демонстрационная операция." else "Не удалось изменить тариф."
                    showFreeConfirmation = false
                    onChanged()
                }) { Text("Подтвердить переход") }
            },
            dismissButton = { TextButton(onClick = { showFreeConfirmation = false }) { Text("Отмена") } }
        )
    }
}

@Composable
private fun PlanCard(
    title: String,
    price: String,
    period: String,
    features: List<String>,
    current: Boolean,
    actionLabel: String,
    enabled: Boolean,
    onAction: () -> Unit
) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                if (current) Text("Текущий", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            }
            Text(price, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Text(period, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            features.forEach { feature ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("  $feature", fontSize = 12.sp)
                }
            }
            if (current) {
                OutlinedButton(onClick = onAction, enabled = false, modifier = Modifier.fillMaxWidth()) { Text(actionLabel) }
            } else {
                Button(onClick = onAction, enabled = enabled, modifier = Modifier.fillMaxWidth()) { Text(actionLabel) }
            }
        }
    }
}

@Composable
private fun PurchaseRow(purchase: DemoPurchase) {
    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(DemoAccountStore.planLabel(purchase.plan), fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Text("${NumberFormat.getIntegerInstance(Locale("ru", "KZ")).format(purchase.amount)} ₸", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
        Text("${purchase.id} • ${if (purchase.cycle == "yearly") "годовой период" else "месячный период"}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("${formatTimestamp(purchase.createdAt)} • ${purchase.status}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun formatTimestamp(timestamp: Long): String =
    SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(timestamp))
