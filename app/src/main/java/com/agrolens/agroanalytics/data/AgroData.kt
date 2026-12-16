package com.agrolens.agroanalytics.data

import android.content.Context
import kotlin.math.pow
import kotlin.math.sqrt

/** A single FAOSTAT producer-price observation. Values are reported in USD per tonne. */
data class PriceRecord(val item: String, val year: Int, val value: Double)
data class DataPoint(val year: Int, val value: Double)
data class DescriptiveStats(
    val count: Int,
    val mean: Double,
    val median: Double,
    val min: Double,
    val max: Double,
    val standardDeviation: Double
)
data class ForecastPoint(val year: Int, val value: Double)
data class AnalysisResult(
    val item: String,
    val startYear: Int,
    val endYear: Int,
    val futureYears: Int,
    val movingAverageWindow: Int,
    val actual: List<DataPoint>,
    val movingAverage: List<DataPoint>,
    val trend: List<DataPoint>,
    val forecast: List<ForecastPoint>,
    val stats: DescriptiveStats,
    val mse: Double,
    val r2: Double,
    val correlations: Map<String, Double>
)

object AgroDataRepository {
    fun load(context: Context): List<PriceRecord> {
        val records = mutableListOf<PriceRecord>()
        context.assets.open("faostat_prices_kazakhstan.csv").bufferedReader(Charsets.UTF_8).use { reader ->
            val header = reader.readLine() ?: return emptyList()
            val columns = parseCsvLine(header).withIndex().associate { it.value to it.index }
            val itemIndex = columns["Item"] ?: return emptyList()
            val yearIndex = columns["Year"] ?: return emptyList()
            val valueIndex = columns["Value"] ?: return emptyList()
            reader.forEachLine { line ->
                if (line.isBlank()) return@forEachLine
                val values = parseCsvLine(line)
                try {
                    val item = values.getOrNull(itemIndex)?.trim().orEmpty()
                    val year = values.getOrNull(yearIndex)?.trim()?.toIntOrNull()
                    val price = values.getOrNull(valueIndex)?.trim()?.replace(',', '.')?.toDoubleOrNull()
                    if (item.isNotEmpty() && year != null && price != null && price.isFinite()) {
                        records += PriceRecord(item, year, price)
                    }
                } catch (_: Exception) {
                    // Ignore malformed source rows and continue loading the remaining observations.
                }
            }
        }
        return records.sortedWith(compareBy<PriceRecord> { it.item }.thenBy { it.year })
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val cell = StringBuilder()
        var quoted = false
        var index = 0
        while (index < line.length) {
            val char = line[index]
            when {
                char == '"' && quoted && index + 1 < line.length && line[index + 1] == '"' -> {
                    cell.append('"'); index++
                }
                char == '"' -> quoted = !quoted
                char == ',' && !quoted -> {
                    result += cell.toString(); cell.clear()
                }
                else -> cell.append(char)
            }
            index++
        }
        result += cell.toString()
        return result
    }

    fun availableItems(records: List<PriceRecord>): List<String> = records.map { it.item }.distinct().sorted()

    /** Only years with an actual observation for the selected item are exposed to the UI. */
    fun availableYears(records: List<PriceRecord>, item: String): List<Int> =
        records.asSequence().filter { it.item == item }.map { it.year }.distinct().sorted().toList()

    fun itemYearRange(records: List<PriceRecord>, item: String): IntRange? {
        val years = availableYears(records, item)
        return if (years.isEmpty()) null else years.first()..years.last()
    }

    fun minYear(records: List<PriceRecord>): Int = records.minOfOrNull { it.year } ?: 1994
    fun maxYear(records: List<PriceRecord>): Int = records.maxOfOrNull { it.year } ?: 2022

    fun analyze(
        records: List<PriceRecord>,
        item: String,
        startYear: Int,
        endYear: Int,
        futureYears: Int,
        window: Int,
        comparisonItems: List<String>
    ): AnalysisResult {
        require(startYear < endYear) { "Начальный год должен быть меньше конечного." }
        require(futureYears in 1..10) { "Период прогноза должен составлять от 1 до 10 лет." }
        require(window in 2..10) { "Окно скользящей средней должно быть от 2 до 10 лет." }

        val series = records.asSequence()
            .filter { it.item == item && it.year in startYear..endYear }
            .map { DataPoint(it.year, it.value) }
            .sortedBy { it.year }
            .toList()
        require(series.size >= 3) { "Для выбранного товара и периода найдено меньше трёх наблюдений. Измените диапазон лет." }

        val allFit = linearFit(series)
        val train = series.filterIndexed { index, _ -> index % 5 != 0 }.ifEmpty { series.dropLast(1) }
        val test = series.filterIndexed { index, _ -> index % 5 == 0 }.ifEmpty { listOf(series.last()) }
        val evaluationFit = linearFit(train)
        val testPredictions = test.map { evaluationFit.first * it.year + evaluationFit.second }
        val mse = test.indices.map { (test[it].value - testPredictions[it]).pow(2) }.average()
        val testMean = test.map { it.value }.average()
        val totalSquares = test.sumOf { (it.value - testMean).pow(2) }
        val residualSquares = test.indices.sumOf { (test[it].value - testPredictions[it]).pow(2) }
        val r2 = if (totalSquares == 0.0) 0.0 else 1.0 - residualSquares / totalSquares

        val forecast = (1..futureYears).map { offset ->
            val year = endYear + offset
            ForecastPoint(year, (allFit.first * year + allFit.second).coerceAtLeast(0.0))
        }
        val trend = series.map { DataPoint(it.year, allFit.first * it.year + allFit.second) }
        val movingAverage = series.mapIndexedNotNull { index, point ->
            if (index + 1 < window) null else {
                val average = series.subList(index - window + 1, index + 1).map { it.value }.average()
                DataPoint(point.year, average)
            }
        }

        val values = series.map { it.value }.sorted()
        val median = if (values.size % 2 == 0) {
            (values[values.size / 2 - 1] + values[values.size / 2]) / 2.0
        } else values[values.size / 2]
        val mean = values.average()
        val variance = if (values.size > 1) values.sumOf { (it - mean).pow(2) } / (values.size - 1) else 0.0
        val stats = DescriptiveStats(
            count = values.size,
            mean = mean,
            median = median,
            min = values.first(),
            max = values.last(),
            standardDeviation = sqrt(variance)
        )

        val correlations = comparisonItems.filter { it != item }.distinct().mapNotNull { other ->
            val otherByYear = records.filter { it.item == other && it.year in startYear..endYear }.associate { it.year to it.value }
            val paired = series.mapNotNull { point -> otherByYear[point.year]?.let { point.value to it } }
            if (paired.size < 3) null else other to pearson(paired.map { it.first }, paired.map { it.second })
        }.toMap()

        return AnalysisResult(
            item, startYear, endYear, futureYears, window, series, movingAverage, trend,
            forecast, stats, mse, r2, correlations
        )
    }

    private fun linearFit(points: List<DataPoint>): Pair<Double, Double> {
        require(points.size >= 2) { "Недостаточно данных для построения линейной модели." }
        val meanX = points.map { it.year.toDouble() }.average()
        val meanY = points.map { it.value }.average()
        val denominator = points.sumOf { (it.year - meanX).pow(2) }
        val slope = if (denominator == 0.0) 0.0 else points.sumOf { (it.year - meanX) * (it.value - meanY) } / denominator
        return slope to (meanY - slope * meanX)
    }

    private fun pearson(x: List<Double>, y: List<Double>): Double {
        val mx = x.average(); val my = y.average()
        val numerator = x.indices.sumOf { (x[it] - mx) * (y[it] - my) }
        val dx = sqrt(x.sumOf { (it - mx).pow(2) })
        val dy = sqrt(y.sumOf { (it - my).pow(2) })
        return if (dx == 0.0 || dy == 0.0) 0.0 else numerator / (dx * dy)
    }
}
