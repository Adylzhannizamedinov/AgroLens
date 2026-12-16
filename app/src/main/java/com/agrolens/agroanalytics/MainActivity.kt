package com.agrolens.agroanalytics

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agrolens.agroanalytics.data.AgroDataRepository
import com.agrolens.agroanalytics.data.DemoAccountStore
import com.agrolens.agroanalytics.data.ProductCategories
import com.agrolens.agroanalytics.data.AnalysisResult
import com.agrolens.agroanalytics.data.DataPoint
import com.agrolens.agroanalytics.data.ForecastPoint
import com.agrolens.agroanalytics.data.HistoryEntry
import com.agrolens.agroanalytics.data.LocalStore
import com.agrolens.agroanalytics.ui.AgroLensTheme
import com.agrolens.agroanalytics.ui.admin.AdminPanelScreen
import com.agrolens.agroanalytics.ui.subscription.SubscriptionScreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AgroLensTheme { AgroLensApp() } }
    }
}

private enum class AppSection(val label: String) {
    OVERVIEW("Обзор"), ANALYSIS("Анализ"), HISTORY("История"), PROFILE("Профиль"), SUBSCRIPTIONS("Подписка"), ADMIN("Админ")
}

@Composable
private fun AgroLensApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val records = remember { AgroDataRepository.load(context) }
    val itemsList = remember(records) { AgroDataRepository.availableItems(records) }
    val accountStore = remember { DemoAccountStore(context) }
    var refresh by remember { mutableStateOf(0) }
    val accountScope = remember(refresh) { accountStore.currentEmail() ?: "guest" }
    val store = remember(accountScope) { LocalStore(context, accountScope) }
    var section by remember { mutableStateOf(AppSection.OVERVIEW) }
    var selectedItem by remember { mutableStateOf(itemsList.firstOrNull() ?: "Apples") }
    var search by remember { mutableStateOf("") }
    var onlyFavorites by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf(ProductCategories.ALL) }
    var startYear by remember { mutableStateOf("2000") }
    var endYear by remember { mutableStateOf(AgroDataRepository.maxYear(records).toString()) }
    var futureYears by remember { mutableStateOf("3") }
    var window by remember { mutableStateOf("5") }
    var comparisonItems by remember { mutableStateOf(emptySet<String>()) }
    var result by remember { mutableStateOf<AnalysisResult?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var itemDialog by remember { mutableStateOf(false) }
    var comparisonDialog by remember { mutableStateOf(false) }
    val favorites = remember(refresh) { store.favorites() }
    val history = remember(refresh) { store.history() }

    fun runAnalysis() {
        try {
            val signedInEmail = accountStore.currentEmail()
            if (signedInEmail != null && !accountStore.canRunAnalysis(signedInEmail)) {
                errorMessage = "Лимит анализов для вашего тарифа исчерпан. Откройте профиль → Подписка."
                return
            }
            val start = startYear.toInt()
            val end = endYear.toInt()
            val future = futureYears.toInt()
            val maWindow = window.toInt()
            val analysed = AgroDataRepository.analyze(
                records, selectedItem, start, end, future, maWindow, comparisonItems.toList()
            )
            result = analysed
            errorMessage = null
            store.addHistory(HistoryEntry(selectedItem, start, end, future, maWindow, System.currentTimeMillis()))
            signedInEmail?.let { email ->
                accountStore.incrementAnalysis(email)
                accountStore.recordAnalysis(email, analysed)
            }
            refresh++
        } catch (exception: Exception) {
            errorMessage = exception.message ?: "Не удалось выполнить анализ. Проверьте параметры."
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.navigationBars,
        bottomBar = {
            if (section == AppSection.OVERVIEW || section == AppSection.ANALYSIS || section == AppSection.HISTORY || section == AppSection.PROFILE) {
                NavigationBar(containerColor = Color.White) {
                    listOf(AppSection.OVERVIEW, AppSection.ANALYSIS, AppSection.HISTORY, AppSection.PROFILE).forEach { destination ->
                        val icon = when (destination) {
                            AppSection.OVERVIEW -> Icons.Filled.Home
                            AppSection.ANALYSIS -> Icons.Filled.Analytics
                            AppSection.HISTORY -> Icons.Filled.History
                            else -> Icons.Filled.Person
                        }
                        NavigationBarItem(
                            selected = section == destination,
                            onClick = { section = destination },
                            icon = { Icon(icon, contentDescription = destination.label) },
                            label = { Text(destination.label, fontSize = 11.sp) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        when (section) {
            AppSection.OVERVIEW -> OverviewScreen(
                modifier = Modifier.padding(padding),
                records = records,
                recordsCount = records.size,
                items = itemsList,
                categories = ProductCategories.categoriesFor(itemsList),
                selectedCategory = selectedCategory,
                onCategoryChange = { selectedCategory = it },
                search = search,
                onSearchChange = { search = it },
                favorites = favorites,
                onlyFavorites = onlyFavorites,
                onToggleFavorites = { onlyFavorites = !onlyFavorites },
                onFavorite = { store.toggleFavorite(it); refresh++ },
                onSelect = {
                    selectedItem = it
                    AgroDataRepository.availableYears(records, it).takeIf { years -> years.isNotEmpty() }?.let { years ->
                        startYear = years.first().toString(); endYear = years.last().toString()
                    }
                    result = null; section = AppSection.ANALYSIS
                },
                recentHistory = history.take(3)
            )
            AppSection.ANALYSIS -> AnalysisScreen(
                modifier = Modifier.padding(padding), records = records, items = itemsList, availableYears = AgroDataRepository.availableYears(records, selectedItem),
                selectedItem = selectedItem, onItemClick = { itemDialog = true },
                startYear = startYear, onStartChange = {
                    startYear = it
                    val selected = it.toIntOrNull()
                    if (selected != null && endYear.toIntOrNull()?.let { end -> selected >= end } == true) {
                        endYear = AgroDataRepository.availableYears(records, selectedItem).lastOrNull()?.toString() ?: it
                    }
                },
                endYear = endYear, onEndChange = {
                    endYear = it
                    val selected = it.toIntOrNull()
                    if (selected != null && startYear.toIntOrNull()?.let { start -> selected <= start } == true) {
                        startYear = AgroDataRepository.availableYears(records, selectedItem).firstOrNull()?.toString() ?: it
                    }
                },
                futureYears = futureYears, onFutureChange = { futureYears = it.filter(Char::isDigit).take(2) },
                window = window, onWindowChange = { window = it.filter(Char::isDigit).take(2) },
                comparisonItems = comparisonItems, onCompareClick = { comparisonDialog = true },
                onRun = { runAnalysis() }, result = result, errorMessage = errorMessage
            )
            AppSection.HISTORY -> HistoryScreen(
                modifier = Modifier.padding(padding), history = history,
                onOpen = { entry ->
                    selectedItem = entry.item; startYear = entry.startYear.toString(); endYear = entry.endYear.toString()
                    futureYears = entry.futureYears.toString(); window = entry.window.toString()
                    section = AppSection.ANALYSIS; result = null
                }
            )
            AppSection.PROFILE -> ProfileScreen(
                modifier = Modifier.padding(padding), accountStore = accountStore,
                email = accountStore.currentEmail(), onAccountChanged = { refresh++ },
                onOpenSubscription = { section = AppSection.SUBSCRIPTIONS },
                onOpenAdmin = { section = AppSection.ADMIN }
            )
            AppSection.SUBSCRIPTIONS -> SubscriptionScreen(
                modifier = Modifier.padding(padding), store = accountStore, email = accountStore.currentEmail(),
                onBack = { section = AppSection.PROFILE }, onChanged = { refresh++ }
            )
            AppSection.ADMIN -> {
                if (accountStore.currentUser()?.isAdmin == true) {
                    AdminPanelScreen(
                        modifier = Modifier.padding(padding), store = accountStore,
                        analysisCount = accountStore.analyses().size, onBack = { section = AppSection.PROFILE }, onRefresh = { refresh++ }
                    )
                } else {
                    ProfileScreen(modifier = Modifier.padding(padding), accountStore = accountStore,
                        email = accountStore.currentEmail(), onAccountChanged = { refresh++ },
                        onOpenSubscription = { section = AppSection.SUBSCRIPTIONS }, onOpenAdmin = { section = AppSection.PROFILE })
                }
            }
        }
    }

    if (itemDialog) {
        ItemPickerDialog(items = itemsList, selected = selectedItem, onDismiss = { itemDialog = false }, onSelect = {
            selectedItem = it
            AgroDataRepository.availableYears(records, it).takeIf { years -> years.isNotEmpty() }?.let { years ->
                startYear = years.first().toString(); endYear = years.last().toString()
            }
            result = null; itemDialog = false
        })
    }
    if (comparisonDialog) {
        ComparisonPickerDialog(
            items = itemsList.filter { it != selectedItem }, selected = comparisonItems,
            onDismiss = { comparisonDialog = false },
            onApply = { comparisonItems = it; comparisonDialog = false }
        )
    }
}

@Composable
private fun OverviewScreen(
    modifier: Modifier,
    records: List<com.agrolens.agroanalytics.data.PriceRecord>,
    recordsCount: Int,
    items: List<String>,
    categories: List<String>,
    selectedCategory: String,
    onCategoryChange: (String) -> Unit,
    search: String,
    onSearchChange: (String) -> Unit,
    favorites: Set<String>,
    onlyFavorites: Boolean,
    onToggleFavorites: () -> Unit,
    onFavorite: (String) -> Unit,
    onSelect: (String) -> Unit,
    recentHistory: List<HistoryEntry>
) {
    val normalizedQuery = search.trim()
    val filtered = items.filter { item ->
        val matchesSearch = normalizedQuery.isBlank() ||
            item.contains(normalizedQuery, ignoreCase = true) ||
            ProductCategories.displayName(item).contains(normalizedQuery, ignoreCase = true)
        matchesSearch && (!onlyFavorites || item in favorites) &&
            (selectedCategory == ProductCategories.ALL || ProductCategories.categoryOf(item) == selectedCategory)
    }
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        BrandHeader()
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("Аналитика агрорынка", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("Цены производителей в Казахстане на основе набора данных FAOSTAT", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard(items.size.toString(), "продуктов", Modifier.weight(1f))
            MetricCard("${AgroDataRepository.minYear(records)}–${AgroDataRepository.maxYear(records)}", "период данных", Modifier.weight(1.2f))
            MetricCard(recordsCount.toString(), "наблюдений", Modifier.weight(1f))
        }
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF173F2B)), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("Понимайте рынок глубже", color = Color(0xFFC8E4C7), fontWeight = FontWeight.SemiBold)
                Text("Исследуйте динамику цен, сравнивайте культуры и стройте прогнозы на несколько лет вперёд.", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.ShowChart, contentDescription = null, tint = Color(0xFFA8D18F))
                    Spacer(Modifier.width(7.dp))
                    Text("Тренды • прогнозы • статистика", color = Color(0xFFD8EAD7), fontSize = 12.sp)
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            categories.forEach { category ->
                FilterChip(
                    selected = selectedCategory == category,
                    onClick = { onCategoryChange(category) },
                    label = { Text(category, fontSize = 11.sp) }
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = search, onValueChange = onSearchChange, modifier = Modifier.weight(1f),
                placeholder = { Text("Найти продукт") }, leadingIcon = { Icon(Icons.Filled.Search, null) },
                singleLine = true, shape = RoundedCornerShape(15.dp)
            )
            OutlinedButton(onClick = onToggleFavorites, shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.Filled.Favorite, null, tint = if (onlyFavorites) Color(0xFFC65E50) else MaterialTheme.colorScheme.primary)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (onlyFavorites) "Избранное" else "Каталог продуктов", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text("${filtered.size} позиций", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        }
        if (filtered.isEmpty()) {
            EmptyState(if (onlyFavorites) "В избранном пока нет продуктов" else "Ничего не найдено", "Измените поисковый запрос или добавьте продукт в избранное.")
        } else {
            filtered.forEach { item ->
                val years = AgroDataRepository.availableYears(records, item)
                val period = if (years.isEmpty()) "Нет данных" else "${years.first()}–${years.last()} • ${years.size} лет с данными"
                ProductRow(
                    item = ProductCategories.displayName(item),
                    subtitle = "${ProductCategories.categoryOf(item)} • $period",
                    isFavorite = item in favorites,
                    onFavorite = { onFavorite(item) },
                    onClick = { onSelect(item) }
                )
            }
        }
        if (recentHistory.isNotEmpty()) {
            Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            Text("Недавние исследования", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            recentHistory.forEach { entry ->
                Text("${ProductCategories.displayName(entry.item)}  •  ${entry.startYear}–${entry.endYear}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text("Источник данных: FAOSTAT, Producer Prices. Срез в комплекте проекта охватывает 1994–2022 годы.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun AnalysisScreen(
    modifier: Modifier,
    records: List<com.agrolens.agroanalytics.data.PriceRecord>,
    items: List<String>,
    availableYears: List<Int>,
    selectedItem: String,
    onItemClick: () -> Unit,
    startYear: String,
    onStartChange: (String) -> Unit,
    endYear: String,
    onEndChange: (String) -> Unit,
    futureYears: String,
    onFutureChange: (String) -> Unit,
    window: String,
    onWindowChange: (String) -> Unit,
    comparisonItems: Set<String>,
    onCompareClick: () -> Unit,
    onRun: () -> Unit,
    result: AnalysisResult?,
    errorMessage: String?
) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ScreenHeading("Новое исследование", "Настройте параметры и запустите анализ")
        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                Text("Параметры анализа", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Продукт", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                OutlinedButton(onClick = onItemClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(13.dp)) {
                    Text(ProductCategories.displayName(selectedItem), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("Изменить")
                }
                Text("Доступный период: ${availableYears.firstOrNull() ?: "—"}–${availableYears.lastOrNull() ?: "—"} • ${availableYears.size} лет с наблюдениями", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    YearPicker("С года", startYear, availableYears, Modifier.weight(1f), onStartChange)
                    YearPicker("По год", endYear, availableYears, Modifier.weight(1f), onEndChange)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(futureYears, onFutureChange, modifier = Modifier.weight(1f), label = { Text("Прогноз, лет") }, singleLine = true)
                    OutlinedTextField(window, onWindowChange, modifier = Modifier.weight(1f), label = { Text("Окно средней") }, singleLine = true)
                }
                OutlinedButton(onClick = onCompareClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(13.dp)) {
                    Icon(Icons.Filled.ShowChart, null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (comparisonItems.isEmpty()) "Добавить продукты для корреляции" else "Сравнение: ${comparisonItems.size} продуктов")
                }
                Button(onClick = onRun, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Filled.Analytics, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Выполнить анализ", fontWeight = FontWeight.SemiBold)
                }
                if (errorMessage != null) {
                    Text(errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Text("Прогноз рассчитывается линейной регрессией по историческим наблюдениям. Это оценочная модель, а не гарантия будущей цены.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (result != null) AnalysisResults(result)
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun AnalysisResults(result: AnalysisResult) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ScreenHeading("Результаты", "${ProductCategories.displayName(result.item)} • ${result.startYear}–${result.endYear}")
        Card(shape = RoundedCornerShape(19.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Динамика цены", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("USD за тонну", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                AgroLineChart(result.actual.map { it.year to it.value }, accent = Color(0xFF286B46))
            }
        }
        Card(shape = RoundedCornerShape(19.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Фактическая цена и тренд", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                DualLineChart(result.actual, result.trend)
                LegendDot(Color(0xFF286B46), "Фактическая цена")
                LegendDot(Color(0xFFB17A3D), "Линия тренда")
            }
        }
        Card(shape = RoundedCornerShape(19.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Прогноз цены", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                ForecastChart(result.actual, result.forecast)
                result.forecast.forEach { forecast ->
                    Row {
                        Text(forecast.year.toString(), fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.weight(1f))
                        Text("${formatNumber(forecast.value)} USD/т", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        Card(shape = RoundedCornerShape(19.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Скользящая средняя", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Период усреднения: ${result.movingAverageWindow} года", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (result.movingAverage.isNotEmpty()) AgroLineChart(result.movingAverage.map { it.year to it.value }, accent = Color(0xFFB17A3D))
                else Text("Недостаточно точек для отображения скользящей средней.")
            }
        }
        Text("Статистические показатели", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        val stats = result.stats
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            MetricCard(formatNumber(stats.mean), "среднее", Modifier.weight(1f))
            MetricCard(formatNumber(stats.median), "медиана", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            MetricCard(formatNumber(stats.min), "минимум", Modifier.weight(1f))
            MetricCard(formatNumber(stats.max), "максимум", Modifier.weight(1f))
            MetricCard(stats.count.toString(), "лет", Modifier.weight(1f))
        }
        Card(shape = RoundedCornerShape(19.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Оценка модели", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                InfoValue("Среднеквадратичная ошибка (MSE)", formatNumber(result.mse))
                InfoValue("Коэффициент детерминации (R²)", formatNumber(result.r2))
                InfoValue("Стандартное отклонение", formatNumber(stats.standardDeviation))
                Text("Метрики рассчитаны на отложенной части исторических наблюдений; отрицательный R² означает, что прогноз модели на тестовой выборке уступил прогнозу средним значением.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (result.correlations.isNotEmpty()) {
            Card(shape = RoundedCornerShape(19.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("Корреляционный анализ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    result.correlations.forEach { (item, value) ->
                        InfoValue(ProductCategories.displayName(item), formatNumber(value))
                    }
                    Text("Коэффициент Пирсона: значения ближе к 1 указывают на положительную линейную связь, ближе к −1 — на отрицательную.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}


@Composable
private fun YearPicker(label: String, selected: String, years: List<Int>, modifier: Modifier, onSelected: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Column(horizontalAlignment = Alignment.Start) {
                Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(selected.ifBlank { "Выбрать" }, fontWeight = FontWeight.SemiBold)
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            years.forEach { year ->
                DropdownMenuItem(text = { Text(year.toString()) }, onClick = { onSelected(year.toString()); expanded = false })
            }
        }
    }
}

@Composable
private fun HistoryScreen(modifier: Modifier, history: List<HistoryEntry>, onOpen: (HistoryEntry) -> Unit) {
    Column(modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ScreenHeading("История анализов", "Ваши последние исследования на этом устройстве")
        if (history.isEmpty()) {
            EmptyState("История пока пуста", "Проведите первый анализ, и его параметры появятся здесь.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(history, key = { "${it.timestamp}_${it.item}" }) { entry ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { onOpen(entry) },
                        shape = RoundedCornerShape(17.dp), colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(42.dp).clip(CircleShape).background(Color(0xFFE4F0E3)), contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.ShowChart, null, tint = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(ProductCategories.displayName(entry.item), fontWeight = FontWeight.SemiBold)
                                Text("${entry.startYear}–${entry.endYear} • прогноз ${entry.futureYears} лет", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                                Text(formatDate(entry.timestamp), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                            }
                            Text("Открыть", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileScreen(
    modifier: Modifier,
    accountStore: DemoAccountStore,
    email: String?,
    onAccountChanged: () -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenAdmin: () -> Unit
) {
    var inputEmail by remember(email) { mutableStateOf(email ?: "") }
    var password by remember { mutableStateOf("") }
    var registerMode by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf<String?>(null) }
    val user = accountStore.currentUser()
    val usage = email?.let(accountStore::usage) ?: (0 to 3)
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
        ScreenHeading("Профиль и приложение", "Локальный учебный аккаунт и параметры сервиса")
        Card(shape = RoundedCornerShape(19.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Аккаунт", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                if (email == null) {
                    Text("Создайте учебный профиль или войдите в сохранённый аккаунт. Данные хранятся только на этом устройстве.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { registerMode = true; message = null }) { Text("Регистрация") }
                        TextButton(onClick = { registerMode = false; message = null }) { Text("Вход") }
                    }
                    OutlinedTextField(inputEmail, { inputEmail = it; message = null }, modifier = Modifier.fillMaxWidth(), label = { Text("Электронная почта") }, singleLine = true)
                    OutlinedTextField(password, { password = it; message = null }, modifier = Modifier.fillMaxWidth(), label = { Text("Пароль (от 6 символов)") }, singleLine = true, visualTransformation = PasswordVisualTransformation())
                    Button(onClick = {
                        val success = if (registerMode) accountStore.register(inputEmail, password) else accountStore.signIn(inputEmail, password)
                        message = if (success) "Аккаунт сохранён на устройстве." else "Не удалось выполнить действие. Проверьте email, пароль или статус аккаунта."
                        if (success) { password = ""; onAccountChanged() }
                    }, modifier = Modifier.fillMaxWidth()) { Text(if (registerMode) "Создать профиль" else "Войти") }
                    message?.let { Text(it, fontSize = 12.sp, color = if (it.startsWith("Аккаунт")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error) }
                    Divider()
                    Text("Демо-доступ администратора", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    Text("admin@agrolens.demo • AgroLensAdmin2026!", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                } else {
                    Text(email, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    InfoValue("Роль", if (user?.isAdmin == true) "Администратор (DEMO)" else "Пользователь")
                    InfoValue("Тариф", DemoAccountStore.planLabel(user?.plan ?: "free"))
                    InfoValue("Анализы за месяц", if (usage.second < 0) "${usage.first} / без лимита" else "${usage.first} / ${usage.second}")
                    Text("Учётная запись хранится локально и не синхронизируется между телефонами.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    Button(onClick = onOpenSubscription, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.WorkspacePremium, contentDescription = null); Spacer(Modifier.width(8.dp)); Text("Управление подпиской")
                    }
                    if (user?.isAdmin == true) {
                        OutlinedButton(onClick = onOpenAdmin, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null); Spacer(Modifier.width(8.dp)); Text("Открыть админ-панель")
                        }
                    }
                    OutlinedButton(onClick = { accountStore.signOut(); onAccountChanged() }) { Text("Выйти") }
                }
            }
        }
        Card(shape = RoundedCornerShape(19.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("Тарифы и возможности", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                PlanLine("Free", "3 анализа в месяц, базовые графики и статистика.")
                Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                PlanLine("Premium", "До 50 анализов в месяц, расширенная аналитика и история операций.")
                Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                PlanLine("Enterprise", "Безлимитные анализы в рамках учебной демонстрации.")
                Text("Активация подписок имитируется локально. Денежные средства не списываются.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Card(shape = RoundedCornerShape(19.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Info, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("О приложении", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                Text("AgroLens — аналитика агрорынка", fontWeight = FontWeight.SemiBold)
                Text("Мобильное приложение для изучения динамики цен производителей сельскохозяйственной продукции в Казахстане. Использует исторический набор данных FAOSTAT Producer Prices.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                InfoValue("Версия", "2.0.0")
                InfoValue("Платформа", "Android • Kotlin • Jetpack Compose")
                InfoValue("Источник", "FAOSTAT Producer Prices")
                InfoValue("Автор проекта", "Низамединов Адылжан Хакимжанович")
                InfoValue("Дисциплина", "Разработка мобильных приложений")
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun ItemPickerDialog(items: List<String>, selected: String, onDismiss: () -> Unit, onSelect: (String) -> Unit) {
    var search by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Выберите продукт") },
        text = {
            Column {
                OutlinedTextField(search, { search = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Поиск") }, singleLine = true)
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.height(340.dp)) {
                    items(items.filter { it.contains(search, true) || ProductCategories.displayName(it).contains(search, true) }, key = { it }) { item ->
                        Row(Modifier.fillMaxWidth().clickable { onSelect(item) }.padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected == item, onClick = { onSelect(item) })
                            Text(ProductCategories.displayName(item), fontSize = 13.sp)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Закрыть") } }
    )
}

@Composable
private fun ComparisonPickerDialog(items: List<String>, selected: Set<String>, onDismiss: () -> Unit, onApply: (Set<String>) -> Unit) {
    var working by remember(selected) { mutableStateOf(selected) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Продукты для сравнения") },
        text = {
            Column {
                Text("Отметьте товары, чтобы рассчитать корреляцию с выбранным продуктом.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.height(340.dp)) {
                    items(items, key = { it }) { item ->
                        Row(Modifier.fillMaxWidth().clickable { working = if (item in working) working - item else working + item }.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = item in working, onCheckedChange = { checked -> working = if (checked) working + item else working - item })
                            Text(ProductCategories.displayName(item), fontSize = 12.sp)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onApply(working) }) { Text("Применить") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

@Composable
private fun BrandHeader() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(43.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF173F2B)), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Spa, null, tint = Color(0xFFCDE6BD), modifier = Modifier.size(25.dp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
            Text("AGROLENS", fontWeight = FontWeight.Black, letterSpacing = 2.sp, color = Color(0xFF173F2B))
            Text("AGRICULTURE INSIGHTS", fontSize = 9.sp, letterSpacing = 1.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.weight(1f))
        Box(Modifier.clip(CircleShape).background(Color(0xFFE5EFE3)).padding(horizontal = 11.dp, vertical = 7.dp)) {
            Text("KZ • FAOSTAT", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF245D3A))
        }
    }
}

@Composable
private fun ScreenHeading(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
    }
}

@Composable
private fun MetricCard(value: String, label: String, modifier: Modifier = Modifier) {
    Card(modifier, shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 13.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Color(0xFF245D3A))
            Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
        }
    }
}

@Composable
private fun ProductRow(item: String, subtitle: String, isFavorite: Boolean, onFavorite: () -> Unit, onClick: () -> Unit) {
    Card(shape = RoundedCornerShape(15.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Row(Modifier.fillMaxWidth().clickable { onClick() }.padding(start = 13.dp, end = 7.dp, top = 11.dp, bottom = 11.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(35.dp).clip(RoundedCornerShape(11.dp)).background(Color(0xFFE9F2E7)), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Spa, null, tint = Color(0xFF286B46), modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(item, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(subtitle, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            TextButton(onClick = onFavorite) {
                Icon(Icons.Filled.Favorite, contentDescription = "Избранное", tint = if (isFavorite) Color(0xFFC65E50) else Color(0xFF9AA59A))
            }
        }
    }
}

@Composable
private fun EmptyState(title: String, body: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.fillMaxWidth().padding(23.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Icon(Icons.Filled.Info, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(body, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        }
    }
}

@Composable
private fun InfoValue(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Text(value, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun PlanLine(title: String, description: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
        Text(description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AgroLineChart(points: List<Pair<Int, Double>>, accent: Color) {
    if (points.size < 2) return
    val values = points.map { it.second }
    val minValue = values.minOrNull() ?: 0.0
    val maxValue = values.maxOrNull() ?: 1.0
    val range = (maxValue - minValue).takeIf { it > 0.0 } ?: 1.0
    Canvas(Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFFAFCF9)).padding(8.dp)) {
        val left = 8f; val right = size.width - 8f; val top = 10f; val bottom = size.height - 10f
        for (i in 0..3) {
            val y = top + (bottom - top) * i / 3f
            drawLine(Color(0xFFE5EBE2), Offset(left, y), Offset(right, y), strokeWidth = 1f)
        }
        val path = Path()
        points.forEachIndexed { index, point ->
            val x = left + (right - left) * index / (points.size - 1).coerceAtLeast(1)
            val y = bottom - ((point.second - minValue) / range).toFloat() * (bottom - top)
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color = accent, style = Stroke(width = 4f, cap = StrokeCap.Round))
        points.forEachIndexed { index, point ->
            if (index == 0 || index == points.lastIndex || index % 4 == 0) {
                val x = left + (right - left) * index / (points.size - 1).coerceAtLeast(1)
                val y = bottom - ((point.second - minValue) / range).toFloat() * (bottom - top)
                drawCircle(accent, radius = 4.3f, center = Offset(x, y))
            }
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(points.first().first.toString(), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(points.last().first.toString(), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun DualLineChart(actual: List<DataPoint>, trend: List<DataPoint>) {
    if (actual.size < 2 || trend.size < 2) return
    val combined = actual.map { it.value } + trend.map { it.value }
    val minValue = combined.minOrNull() ?: 0.0
    val maxValue = combined.maxOrNull() ?: 1.0
    val range = (maxValue - minValue).takeIf { it > 0.0 } ?: 1.0
    Canvas(Modifier.fillMaxWidth().height(165.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFFAFCF9)).padding(8.dp)) {
        val left = 8f; val right = size.width - 8f; val top = 10f; val bottom = size.height - 10f
        for (i in 0..3) {
            val y = top + (bottom - top) * i / 3f
            drawLine(Color(0xFFE5EBE2), Offset(left, y), Offset(right, y), strokeWidth = 1f)
        }
        fun line(points: List<DataPoint>, color: Color, width: Float) {
            val path = Path()
            points.forEachIndexed { index, p ->
                val x = left + (right - left) * index / (points.size - 1).coerceAtLeast(1)
                val y = bottom - ((p.value - minValue) / range).toFloat() * (bottom - top)
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, color, style = Stroke(width = width, cap = StrokeCap.Round))
        }
        line(actual, Color(0xFF286B46), 3.5f)
        line(trend, Color(0xFFB17A3D), 3f)
    }
}

@Composable
private fun ForecastChart(actual: List<DataPoint>, forecast: List<ForecastPoint>) {
    if (actual.isEmpty() || forecast.isEmpty()) return
    val values = actual.map { it.value } + forecast.map { it.value }
    val minValue = (values.minOrNull() ?: 0.0).coerceAtMost(0.0)
    val maxValue = values.maxOrNull() ?: 1.0
    val range = (maxValue - minValue).takeIf { it > 0.0 } ?: 1.0
    val actualCount = actual.size
    val totalCount = actual.size + forecast.size
    Canvas(Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFFAFCF9)).padding(8.dp)) {
        val left = 8f; val right = size.width - 8f; val top = 10f; val bottom = size.height - 10f
        for (i in 0..3) {
            val y = top + (bottom - top) * i / 3f
            drawLine(Color(0xFFE5EBE2), Offset(left, y), Offset(right, y), strokeWidth = 1f)
        }
        fun yFor(value: Double) = bottom - ((value - minValue) / range).toFloat() * (bottom - top)
        val actualPath = Path()
        actual.forEachIndexed { index, point ->
            val x = left + (right - left) * index / (totalCount - 1).coerceAtLeast(1)
            if (index == 0) actualPath.moveTo(x, yFor(point.value)) else actualPath.lineTo(x, yFor(point.value))
        }
        drawPath(actualPath, Color(0xFF286B46), style = Stroke(width = 4f, cap = StrokeCap.Round))
        val forecastPath = Path()
        val last = actual.last()
        forecastPath.moveTo(left + (right - left) * (actualCount - 1) / (totalCount - 1).coerceAtLeast(1), yFor(last.value))
        forecast.forEachIndexed { index, point ->
            val x = left + (right - left) * (actualCount + index) / (totalCount - 1).coerceAtLeast(1)
            forecastPath.lineTo(x, yFor(point.value))
        }
        drawPath(forecastPath, Color(0xFFB17A3D), style = Stroke(width = 4f, cap = StrokeCap.Round))
        drawLine(Color(0xFFB17A3D).copy(alpha = 0.4f), Offset(left + (right - left) * (actualCount - 1) / (totalCount - 1).coerceAtLeast(1), top), Offset(left + (right - left) * (actualCount - 1) / (totalCount - 1).coerceAtLeast(1), bottom), strokeWidth = 1.5f)
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(actual.first().year.toString(), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(forecast.last().year.toString(), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun formatNumber(value: Double): String = String.format(Locale.US, "%,.2f", value).replace(',', ' ')
private fun formatDate(timestamp: Long): String = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(timestamp))
