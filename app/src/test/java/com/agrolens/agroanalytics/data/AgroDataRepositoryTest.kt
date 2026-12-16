package com.agrolens.agroanalytics.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AgroDataRepositoryTest {
    private val sample = listOf(
        PriceRecord("Apples", 2018, 100.0),
        PriceRecord("Apples", 2019, 110.0),
        PriceRecord("Apples", 2020, 120.0),
        PriceRecord("Apples", 2022, 140.0),
        PriceRecord("Wheat", 2018, 80.0),
        PriceRecord("Wheat", 2019, 88.0),
        PriceRecord("Wheat", 2020, 96.0),
        PriceRecord("Wheat", 2022, 112.0)
    )

    @Test
    fun availableYearsReturnsOnlyObservedYearsForSelectedProduct() {
        assertEquals(listOf(2018, 2019, 2020, 2022), AgroDataRepository.availableYears(sample, "Apples"))
        assertEquals(listOf(2018, 2019, 2020, 2022), AgroDataRepository.availableYears(sample, "Wheat"))
        assertTrue(AgroDataRepository.availableYears(sample, "Unknown").isEmpty())
    }

    @Test
    fun analysisReturnsTrendForecastMovingAverageAndStatistics() {
        val result = AgroDataRepository.analyze(
            records = sample,
            item = "Apples",
            startYear = 2018,
            endYear = 2022,
            futureYears = 2,
            window = 2,
            comparisonItems = listOf("Wheat")
        )

        assertEquals(4, result.actual.size)
        assertEquals(listOf(2023, 2024), result.forecast.map { it.year })
        assertEquals(3, result.movingAverage.size)
        assertEquals(117.5, result.stats.mean, 0.0001)
        assertTrue((result.correlations["Wheat"] ?: 0.0) > 0.99)
    }
}
