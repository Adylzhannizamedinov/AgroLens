package com.agrolens.agroanalytics.ui.subscription

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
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
import com.agrolens.agroanalytics.data.SubscriptionPolicy
import java.text.NumberFormat
import java.util.Locale

/** Checkout-style confirmation dialog for the coursework demo. It never asks for bank details. */
@Composable
fun SubscriptionCheckoutDialog(
    plan: String,
    onDismiss: () -> Unit,
    onConfirm: (cycle: String) -> Unit
) {
    var yearly by remember(plan) { mutableStateOf(false) }
    var accepted by remember(plan) { mutableStateOf(false) }

    val planName = if (plan == "enterprise") "Enterprise" else "Premium"
    val monthlyAmount = SubscriptionPolicy.priceAmount(plan, "monthly") ?: 0
    val yearlyAmount = SubscriptionPolicy.priceAmount(plan, "yearly") ?: 0
    val amount = if (yearly) yearlyAmount else monthlyAmount
    val period = if (yearly) "12 месяцев" else "30 дней"
    val numberFormat = NumberFormat.getIntegerInstance(Locale("ru", "KZ"))
    val amountText = "${numberFormat.format(amount)} ₸"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Оформление подписки", fontWeight = FontWeight.Bold)
                Text("Проверьте параметры перед активацией", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("Тариф $planName", fontWeight = FontWeight.Bold)
                        }
                        Text(amountText, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text("за ${if (yearly) "год" else "месяц"} • срок действия: $period", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Text("Период подписки", fontWeight = FontWeight.SemiBold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = !yearly, onClick = { yearly = false; accepted = false })
                    Column(Modifier.weight(1f)) {
                        Text("Ежемесячно", fontWeight = FontWeight.Medium)
                        Text("${numberFormat.format(monthlyAmount)} ₸ / месяц", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = yearly, onClick = { yearly = true; accepted = false })
                    Column(Modifier.weight(1f)) {
                        Text("Ежегодно", fontWeight = FontWeight.Medium)
                        Text("${numberFormat.format(yearlyAmount)} ₸ / год", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Divider()
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Итого", fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.weight(1f))
                    Text(amountText, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }

                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(6.dp))
                            Text("Учебная демонстрация", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                        Text(
                            "Это имитация оформления для курсовой работы. Банковские карты, CVV и платёжные реквизиты не запрашиваются. Денежные средства не списываются.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = accepted, onCheckedChange = { accepted = it })
                    Spacer(Modifier.width(5.dp))
                    Text("Подтверждаю учебную активацию без реальной оплаты", fontSize = 11.sp)
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(if (yearly) "yearly" else "monthly") }, enabled = accepted) {
                Text("Подтвердить активацию")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}
