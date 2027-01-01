package com.example

import com.example.data.model.FinancialInputData
import com.example.data.model.FireStatus
import com.example.domain.AuditorAnalysisGenerator
import com.example.domain.FinanceCalculator
import com.example.domain.FinancialMetricEvaluator
import com.example.domain.model.AuditIndicatorStatus
import com.example.domain.FinancialAssessmentSummaryGenerator
import com.example.domain.model.FinancialAssessmentGroup
import com.example.domain.model.FinancialAssessmentId
import com.example.util.Formatters
import com.example.util.localization.AppLanguage
import com.example.util.localization.getAppStrings
import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuditorAnalysisTest {

    @Test
    fun `zero cash flow stays negative with a warning and explanation in every language`() {
        val input = FinancialInputData.illustrativeData().copy(monthlyIncome = 4_800.0, monthlyExpenses = 4_800.0)
        val metrics = FinanceCalculator.calculate(input, today = java.time.LocalDate.of(2026, 11, 6))
        val explanations = mapOf(
            AppLanguage.RU to "Свободного ресурса для накоплений нет, поэтому показатель негативный.",
            AppLanguage.EN to "There is no surplus available for savings, so this indicator is negative.",
            AppLanguage.DE to "Es bleibt kein Überschuss zum Sparen, daher wird diese Kennzahl negativ bewertet.",
            AppLanguage.FR to "Aucun excédent n’est disponible pour épargner, cet indicateur est donc négatif.",
            AppLanguage.IT to "Non c’è un avanzo da risparmiare, quindi questo indicatore è negativo.",
            AppLanguage.ES to "No hay excedente para ahorrar, por lo que el indicador es negativo."
        )

        assertEquals(0.0, metrics.cashFlow, 0.0)
        for ((lang, explanation) in explanations) {
            val opinion = AuditorAnalysisGenerator.generate(input, metrics, lang)
            val item = opinion.negative.single { it.id == "cash_flow" }
            assertEquals("$lang", AuditIndicatorStatus.NEGATIVE, item.status)
            assertEquals("$lang", FinancialMetricEvaluator.getCashFlowStatus(metrics.cashFlow, metrics.savingsRate), item.status)
            assertFalse("$lang", opinion.positive.any { it.id == "cash_flow" })
            assertFalse("$lang", opinion.neutral.any { it.id == "cash_flow" })
            assertTrue("$lang", item.text.startsWith("⚠️"))
            assertTrue("$lang", item.text.contains(explanation))
            if (lang == AppLanguage.RU) {
                assertTrue(item.text.contains("доходы равны расходам", ignoreCase = true))
            }
        }
    }

    @Test
    fun `three percent surplus keeps its audit text and is neutral in the export and summary`() {
        val input = FinancialInputData.illustrativeData().copy(monthlyIncome = 6_000.0, monthlyExpenses = 5_820.0)
        val metrics = FinanceCalculator.calculate(input, today = LocalDate.of(2026, 11, 6))
        assertEquals(180.0, metrics.cashFlow, 0.0)
        assertEquals(3.0, metrics.savingsRate, 0.0)
        for (lang in AppLanguage.values()) {
            val strings = getAppStrings(lang)
            val opinion = AuditorAnalysisGenerator.generate(input, metrics, lang)
            val cashFlow = opinion.neutral.single { it.id == "cash_flow" }
            val surplusText = String.format(
                Locale.ROOT, strings.auditCashFlowPositive,
                Formatters.formatMoney(metrics.cashFlow, input.currencySymbol, lang)
            )
            assertEquals("$lang", AuditIndicatorStatus.NEUTRAL, cashFlow.status)
            assertEquals("$lang", 5, cashFlow.component.score)
            assertEquals("$lang", surplusText, cashFlow.text)
            assertTrue("$lang", cashFlow.text.startsWith("✅"))

            val summary = FinancialAssessmentSummaryGenerator.generate(metrics.scores, input, metrics, lang)
            assertTrue("$lang", summary.isAvailable)
            assertFalse("$lang", (summary.risks + summary.strengths).any { it.id.group == FinancialAssessmentGroup.BUDGET })
            val export = opinion.toFormattedShareText(input, metrics, lang)
            val neutralSection = export.substringAfter(
                String.format(Locale.ROOT, strings.auditShareNeutralHeader, opinion.neutral.size),
                missingDelimiterValue = ""
            ).substringBefore(String.format(Locale.ROOT, strings.auditShareNegativeHeader, opinion.negative.size))
            assertTrue("$lang", neutralSection.contains(surplusText))
            assertTrue("$lang", export.contains(summary.text))
        }
    }

    @Test
    fun `net worth audit matches shared screen status and preserves text for all asset shares`() {
        val defaults = FinancialInputData.illustrativeData()
        val base = defaults.copy(liquidAssets = 100.0, financialAssets = 0.0, propertyAssets = 0.0)
        val cases = listOf(
            base.copy(liabilities = 30.0) to AuditIndicatorStatus.POSITIVE,
            base.copy(liabilities = 40.0) to AuditIndicatorStatus.NEUTRAL,
            base.copy(liabilities = 50.0) to AuditIndicatorStatus.NEUTRAL,
            base.copy(liabilities = 70.0) to AuditIndicatorStatus.NEUTRAL,
            defaults to AuditIndicatorStatus.NEUTRAL,
            base.copy(liabilities = 100.0) to AuditIndicatorStatus.NEUTRAL,
            base.copy(liabilities = 101.0) to AuditIndicatorStatus.NEGATIVE,
            base.copy(liquidAssets = 0.0, liabilities = 0.0) to AuditIndicatorStatus.NEUTRAL
        )

        for ((input, expectedStatus) in cases) {
            val metrics = FinanceCalculator.calculate(input, today = java.time.LocalDate.of(2026, 11, 1))
            val screenStatus = FinancialMetricEvaluator.getNetWorthStatus(metrics.netWorth, metrics.totalAssets)
            assertEquals(expectedStatus, screenStatus)
            if (input == defaults) {
                assertEquals(335_000.0, metrics.totalAssets, 0.0)
                assertEquals(155_000.0, metrics.netWorth, 0.0)
            }

            for (lang in AppLanguage.values()) {
                val strings = com.example.util.localization.getAppStrings(lang)
                val opinion = AuditorAnalysisGenerator.generate(input, metrics, lang)
                val item = (opinion.positive + opinion.neutral + opinion.negative).first { it.id == "net_worth" }
                assertEquals("$input $lang", screenStatus, item.status)
                val template = when (expectedStatus) {
                    AuditIndicatorStatus.POSITIVE -> strings.auditNetWorthStrong
                    AuditIndicatorStatus.NEUTRAL -> if (metrics.totalAssets == 0.0) strings.auditNetWorthNoAssets else strings.auditNetWorthBalanced
                    AuditIndicatorStatus.NEGATIVE -> strings.auditNetWorthNegative
                }
                assertEquals(
                    String.format(java.util.Locale.ROOT, template, Formatters.formatMoney(metrics.netWorth, input.currencySymbol, lang), "30"),
                    item.text
                )
                assertTrue(opinion.toFormattedShareText(input, metrics, lang).contains(item.text))
            }
        }
    }

    @Test
    fun `export rounds available FIRE capital and preserves current money precision`() {
        val input = FinancialInputData.illustrativeData().copy(monthlyIncome = 8_000.58)
        val baseMetrics = FinanceCalculator.calculate(input, today = java.time.LocalDate.of(2026, 11, 1))
        val targetCapital = 803_009.58
        assertEquals(FireStatus.REACHABLE, baseMetrics.fireStatus)

        for (lang in AppLanguage.values()) {
            val strings = com.example.util.localization.getAppStrings(lang)
            val expectedIncomeLine = String.format(
                java.util.Locale.ROOT, strings.exportIncomeLine,
                Formatters.formatMoney(input.monthlyIncome, input.currencySymbol, lang)
            )
            for (status in FireStatus.values()) {
                val metrics = baseMetrics.copy(fireStatus = status, retirementTargetCapital = targetCapital)
                val expectedValue = when (status) {
                    FireStatus.REACHED_NOW, FireStatus.REACHABLE ->
                        Formatters.formatMoney(803_010.0, "¥", lang).replace("¥", input.currencySymbol)
                    else -> strings.metricUnavailableValue
                }

                val export = AuditorAnalysisGenerator.generateExportSummary(input, metrics, lang)

                assertTrue("$lang $status", export.lineSequence().any { it == expectedIncomeLine })
                assertTrue(
                    "$lang $status",
                    export.lineSequence().any {
                        it == String.format(java.util.Locale.ROOT, strings.exportFireTargetCapitalLine, expectedValue)
                    }
                )
                if (lang == AppLanguage.RU && status == FireStatus.UNREACHABLE) {
                    val expectedTimeLine = String.format(
                        java.util.Locale.ROOT,
                        strings.exportFireTimeToRetirementLine,
                        "Недостижимо при текущих параметрах"
                    )
                    assertTrue(export.lineSequence().any { it == expectedTimeLine })
                }
                assertEquals(targetCapital, metrics.retirementTargetCapital, 0.0)
            }
        }
    }

    @Test
    fun testSavingsRateAuditBoundaries() {
        fun savingsRateStatus(rate: Double): AuditIndicatorStatus {
            val input = FinancialInputData(
                monthlyIncome = 100_000.0,
                monthlyExpenses = 100_000.0 * (1.0 - rate / 100.0)
            )
            val metrics = FinanceCalculator.calculate(input)
            val opinion = AuditorAnalysisGenerator.generate(input, metrics, AppLanguage.RU)
            return requireNotNull((opinion.positive + opinion.neutral + opinion.negative)
                .first { it.id == "savings_rate" }.status)
        }

        assertEquals(AuditIndicatorStatus.NEGATIVE, savingsRateStatus(0.0))
        assertEquals(AuditIndicatorStatus.NEUTRAL, savingsRateStatus(0.01))
        assertEquals(AuditIndicatorStatus.NEUTRAL, savingsRateStatus(20.0))
        assertEquals(AuditIndicatorStatus.POSITIVE, savingsRateStatus(20.01))
        assertEquals(AuditIndicatorStatus.NEGATIVE, savingsRateStatus(-5.0))
    }

    @Test
    fun testAuditorAnalysisAllMetricsGrouping() {
        val input = FinancialInputData.illustrativeData()
        val today = LocalDate.of(2026, 11, 30)
        val metrics = FinanceCalculator.calculate(input, today = today)

        val opinion = AuditorAnalysisGenerator.generate(input, metrics, AppLanguage.RU)

        // Должны быть проанализированы все 9 показателей из экрана "Показатели"
        assertEquals(9, opinion.totalCount)
        assertEquals(9, opinion.positive.size + opinion.neutral.size + opinion.negative.size)

        // Проверяем наличие всех 9 метрик по id
        val allIds = (opinion.positive + opinion.neutral + opinion.negative).map { it.id }.toSet()
        val expectedIds = setOf(
            "cash_flow",
            "savings_rate",
            "emergency_fund",
            "safety_months",
            "debt_ratio",
            "net_worth",
            "fidelity",
            "cfs",
            "real_return"
        )
        assertEquals(expectedIds, allIds)

        for (lang in AppLanguage.entries) {
            val strings = getAppStrings(lang)
            val localized = AuditorAnalysisGenerator.generate(input, metrics, lang)
            val fund = localized.neutral.single { it.id == "emergency_fund" }
            val months = localized.neutral.single { it.id == "safety_months" }
            val target = strings.formatThreshold(FinancialMetricEvaluator.SAFETY_MONTHS_POSITIVE_THRESHOLD)
            assertEquals(strings.auditEmergencyFundNeutral(Formatters.formatMoney(15_000.0, "$", lang), target), fund.text)
            assertEquals(strings.auditSafetyMonthsNeutral(Formatters.formatRatio(3.125, lang), target), months.text)
        }

        // Проверяем динамическое реагирование при смене вводных данных:
        // Если расходы резко превышают доходы, денежный поток и норма сбережений становятся негативными
        val stressedInput = input.copy(
            monthlyIncome = 50_000.0,
            monthlyExpenses = 100_000.0,
            liabilities = 10_000_000.0 // огромный долг
        )
        val stressedMetrics = FinanceCalculator.calculate(stressedInput, today = today)
        val stressedOpinion = AuditorAnalysisGenerator.generate(stressedInput, stressedMetrics, AppLanguage.RU)

        assertEquals(9, stressedOpinion.totalCount)
        assertTrue(stressedOpinion.negative.any { it.id == "cash_flow" })
        assertTrue(stressedOpinion.negative.any { it.id == "savings_rate" })
        assertTrue(stressedOpinion.negative.any { it.id == "debt_ratio" })
    }

    @Test
    fun `unscored reserve and capital ratios explain zero expenses without displaying fallback values`() {
        val input = FinancialInputData.illustrativeData().copy(monthlyExpenses = 0.0)
        val metrics = FinanceCalculator.calculate(input, today = LocalDate.of(2026, 11, 6))
        val expectedUnavailable = setOf(
            FinancialAssessmentId.EMERGENCY_FUND, FinancialAssessmentId.SAFETY_MONTHS, FinancialAssessmentId.CFS
        )
        for (lang in AppLanguage.values()) {
            val strings = getAppStrings(lang)
            val opinion = AuditorAnalysisGenerator.generate(input, metrics, lang)
            val items = opinion.positive + opinion.neutral + opinion.negative + opinion.unavailable
            assertEquals(9, opinion.totalCount)
            assertEquals(FinancialAssessmentId.values().toSet(), items.map { it.component.id }.toSet())
            items.forEach { assertEquals(metrics.scores.components[it.component.id], it.component) }
            assertEquals(expectedUnavailable, opinion.unavailable.map { it.component.id }.toSet())
            assertTrue(opinion.unavailable.all { it.status == null && it.text.endsWith(strings.auditUnavailableExpenses) })
            assertEquals(strings.auditUnavailableExpenses, opinion.unavailable.single { it.id == "safety_months" }.text)
            val cfs = opinion.unavailable.single { it.id == "cfs" }
            assertEquals(strings.auditUnavailableExpenses, cfs.text)
            assertEquals(null, cfs.displayValue)
            val auditExport = opinion.toFormattedShareText(input, metrics, lang)
            assertTrue(auditExport.contains("${cfs.title}\n${strings.auditUnavailableExpenses}\n"))
            val fullExport = AuditorAnalysisGenerator.generateExportSummary(input, metrics, lang)
            val unavailableLine = String.format(
                Locale.ROOT, strings.exportCfsLine, strings.metricUnavailableValue, strings.auditUnavailableExpenses
            )
            assertTrue(fullExport.lines().contains(unavailableLine))
            val scoreReport = AuditorAnalysisGenerator.generateScoreReport(input, metrics, lang)
            assertTrue(scoreReport.lines().contains("• ${cfs.title} — ${strings.scoreUnavailable} · ${strings.metricUnavailableValue}"))
            for (export in listOf(auditExport, fullExport, scoreReport)) {
                assertFalse(export.contains(strings.auditCfsCoverage))
            }
            val reserve = Formatters.formatMoney(metrics.emergencyFund, input.currencySymbol, lang)
            assertTrue(opinion.unavailable.single { it.id == "emergency_fund" }.text.startsWith(reserve))
            assertTrue(strings.auditAssessmentCoverage(metrics.scores.coveragePercent).contains(metrics.scores.coveragePercent.toString()))
            assertTrue(strings.auditUnavailableSection(3).contains("3"))
            assertTrue(strings.auditNoScore.isNotBlank())
            assertTrue(strings.auditForecastOnly.isNotBlank())
        }

        val noIncome = input.copy(monthlyIncome = 0.0, monthlyExpenses = 1_000.0)
        val noIncomeMetrics = FinanceCalculator.calculate(noIncome, today = LocalDate.of(2026, 11, 6))
        val opinion = AuditorAnalysisGenerator.generate(noIncome, noIncomeMetrics)
        assertTrue(opinion.unavailable.single().text.contains(getAppStrings(AppLanguage.RU).auditUnavailableIncome))
        assertTrue(opinion.negative.any { it.id == "cash_flow" && it.component.score == 0 })
    }

    @Test
    fun `audit language presents all real return signs as projections and deficit as possible drawdown`() {
        val phrases = mapOf(
            AppLanguage.RU to ("При введённых допущениях" to "При плановом расходовании накоплений"),
            AppLanguage.EN to ("Under the assumptions entered" to "If this is a planned drawdown"),
            AppLanguage.DE to ("Unter den eingegebenen Annahmen" to "Bei einer geplanten Entnahme"),
            AppLanguage.FR to ("Selon les hypothèses saisies" to "En cas de prélèvement prévu sur l’épargne"),
            AppLanguage.IT to ("Con le ipotesi inserite" to "Se è previsto un prelievo dai risparmi"),
            AppLanguage.ES to ("Con los supuestos introducidos" to "Si está previsto usar los ahorros")
        )
        val input = FinancialInputData.illustrativeData().copy(monthlyIncome = 1_000.0, monthlyExpenses = 2_000.0, inflationPercent = 3.0)
        for ((status, nominalReturn) in listOf(
            AuditIndicatorStatus.POSITIVE to 6.0,
            AuditIndicatorStatus.NEUTRAL to 3.0,
            AuditIndicatorStatus.NEGATIVE to 1.0
        )) {
            val profile = input.copy(nominalReturnPercent = nominalReturn)
            val metrics = FinanceCalculator.calculate(profile, today = LocalDate.of(2026, 11, 6))
            for ((lang, expected) in phrases) {
                val opinion = AuditorAnalysisGenerator.generate(profile, metrics, lang)
                val forecast = (opinion.positive + opinion.neutral + opinion.negative).single { it.id == "real_return" }
                assertEquals(status, forecast.status)
                assertTrue(forecast.component.isForecastOnly)
                assertTrue("$lang $status: ${forecast.text}", forecast.text.contains(expected.first))
                assertTrue(forecast.text.contains(Formatters.formatPercent(metrics.realReturnPercent, lang)))
                assertTrue(opinion.negative.single { it.id == "cash_flow" }.text.contains(expected.second))
            }
        }
    }

    @Test
    fun testExportSummaryContents() {
        val input = FinancialInputData.illustrativeData()
        val metrics = FinanceCalculator.calculate(input)

        val export = AuditorAnalysisGenerator.generateExportSummary(input, metrics, AppLanguage.RU)

        // 4 обязательных блока
        assertTrue(export.contains("1. Исходные данные:"))
        assertTrue(export.contains("2. Рассчитанные показатели:"))
        assertTrue(export.contains("3. Набранные баллы:"))
        assertTrue(export.contains("4. КФС и FIRE:"))

        // Аудиторское заключение и симуляцию в экспорт НЕ включаем
        assertFalse(export.contains("Аудиторское заключение"))
        assertFalse(export.contains("Симуляция"))
        assertFalse(export.contains("Стресс-тест"))
        assertFalse(export.contains("чекбокс"))
        assertTrue(export.contains("Допущения модели"))
        assertTrue(export.contains("Модель предполагает постоянную номинальную доходность"))
        assertTrue(export.contains("2,50%"))
        assertTrue(export.indexOf("Допущения модели") < export.indexOf("⚠️ Важно"))
        assertFalse(export.contains("лет лет"))
    }

    @Test
    fun `unavailable Fidelity is explained in the audit and included in the qualitative export`() {
        val input = FinancialInputData(birthDate = "invalid-date", monthlyIncome = 100_000.0)
        val metrics = FinanceCalculator.calculate(input)

        assertFalse(metrics.isFidelityAvailable)
        val opinion = AuditorAnalysisGenerator.generate(input, metrics, AppLanguage.RU)
        assertFalse((opinion.positive + opinion.neutral + opinion.negative).any { it.id == "fidelity" })
        val fidelity = opinion.unavailable.single { it.id == "fidelity" }
        assertEquals(null, fidelity.status)
        assertEquals(null, fidelity.component.score)
        assertTrue(fidelity.text.contains("корректная дата рождения"))
        assertEquals(9, opinion.totalCount)
        val audit = opinion.toFormattedShareText(input, metrics, AppLanguage.RU)
        assertTrue(audit.contains(fidelity.text))
        assertFalse(Regex("""\d+\s*/\s*10""").containsMatchIn(audit))

        val export = AuditorAnalysisGenerator.generateExportSummary(input, metrics, AppLanguage.RU)
        assertFalse(export.contains("100%"))
        assertTrue(export.contains(com.example.util.localization.getAppStrings(com.example.util.localization.AppLanguage.RU).metricUnavailableValue))
    }

    @Test
    fun `Fidelity at the age benchmark is described as meeting it in all locales`() {
        val today = LocalDate.of(2026, 11, 6)
        val input = FinancialInputData(
            birthDate = today.minusYears(25).toString(),
            monthlyIncome = 1_000.0,
            liquidAssets = 6_000.0,
            financialAssets = 0.0,
            propertyAssets = 0.0,
            liabilities = 0.0
        )
        val metrics = FinanceCalculator.calculate(input, today = today)
        assertEquals(100.0, metrics.fidelityPercent, 0.0)
        val descriptions = mapOf(
            AppLanguage.RU to "учитываемый капитал достиг возрастного ориентира накоплений",
            AppLanguage.EN to "Eligible capital meets the age-based savings target",
            AppLanguage.DE to "Das berücksichtigte Kapital erreicht das altersbezogene Sparziel",
            AppLanguage.FR to "le capital pris en compte atteint le repère d’épargne lié à l’âge",
            AppLanguage.IT to "il capitale considerato raggiunge l’obiettivo di risparmio per età",
            AppLanguage.ES to "el capital considerado alcanza el objetivo de ahorro por edad"
        )
        for ((lang, description) in descriptions) {
            val item = AuditorAnalysisGenerator.generate(input, metrics, lang).positive.single { it.id == "fidelity" }
            assertTrue("$lang: ${item.text}", item.text.contains(description))
        }
    }

    @Test
    fun `negative Fidelity capital uses insolvent audit message`() {
        val input = FinancialInputData(
            birthDate = "1988-10-31",
            monthlyIncome = 6_000.0,
            monthlyExpenses = 4_800.0,
            liquidAssets = 15_000.0,
            financialAssets = 40_000.0,
            propertyAssets = 280_000.0,
            liabilities = 400_000.0
        )
        val metrics = FinanceCalculator.calculate(input, today = java.time.LocalDate.of(2026, 10, 31))
        val opinion = AuditorAnalysisGenerator.generate(input, metrics, AppLanguage.RU)
        val fidelity = (opinion.positive + opinion.neutral + opinion.negative).first { it.id == "fidelity" }

        assertTrue(metrics.fidelityCapital < 0.0)
        assertEquals(AuditIndicatorStatus.NEGATIVE, fidelity.status)
        assertTrue(fidelity.text.contains("учитываемый капитал после вычета непокрытых долгов отрицателен"))
    }

    @Test
    fun testAnalyticsShareIncludesModelAssumptionsBeforeLegalDisclaimer() {
        val input = FinancialInputData.illustrativeData()
        val metrics = FinanceCalculator.calculate(input)
        val opinion = AuditorAnalysisGenerator.generate(input, metrics, AppLanguage.RU)
        val export = opinion.toFormattedShareText(input, metrics, AppLanguage.RU)

        assertTrue(export.contains("Допущения модели"))
        assertTrue(export.contains("Модель предполагает постоянную номинальную доходность"))
        assertTrue(export.indexOf("Допущения модели") < export.indexOf("⚠️ Важно"))
    }

    @Test
    fun `CFS audit reports a personalized expenses duration`() {
        val expenses = 1_000.0
        val base = FinancialInputData.illustrativeData().copy(
            monthlyExpenses = expenses, liquidAssets = 0.0, financialAssets = 0.0
        )
        val examples = listOf(
            -1_000.0 to "Долги превышают стоимость всех активов, включая недвижимость.",
            0.0 to "Ваш чистый капитал с учётом недвижимости равен нулю.",
            500.0 to "Ваш чистый капитал с учётом недвижимости меньше суммы ваших текущих расходов за месяц.",
            1_000.0 to "Ваш чистый капитал с учётом недвижимости равен сумме ваших текущих расходов за 1 месяц.",
            87_000.0 to "Ваш чистый капитал с учётом недвижимости равен сумме ваших текущих расходов за 7 лет и 3 месяца.",
            359_880.0 to "Ваш чистый капитал с учётом недвижимости равен сумме ваших текущих расходов примерно за 29 лет и 11 месяцев.",
            360_000.0 to "Ваш чистый капитал с учётом недвижимости равен сумме ваших текущих расходов за 30 лет."
        )
        for ((netWorth, expected) in examples) {
            val input = base.copy(propertyAssets = maxOf(netWorth, 0.0), liabilities = maxOf(-netWorth, 0.0))
            val metrics = FinanceCalculator.calculate(input, today = LocalDate.of(2026, 11, 6))
            val opinion = AuditorAnalysisGenerator.generate(input, metrics, AppLanguage.RU)
            val item = (opinion.positive + opinion.neutral + opinion.negative).single { it.id == "cfs" }
            val expectedText = "$expected Готовность жить на доход от капитала оценивается на вкладке FIRE."
            assertEquals(expectedText, item.text.substringAfter(" ").replace('\u00A0', ' '))
            assertTrue(opinion.toFormattedShareText(input, metrics, AppLanguage.RU).replace('\u00A0', ' ').contains(expectedText))
        }
    }

    @Test
    fun `CFS audit and export use the fifteen and thirty thresholds without changing scores`() {
        val cases = listOf(14.0 to 8, 14.99 to 8, 15.0 to 9, 24.0 to 9, 29.99 to 9, 30.0 to 10)
        for ((cfs, score) in cases) {
            val input = FinancialInputData(
                monthlyIncome = 1_000.0,
                monthlyExpenses = 1_000.0,
                liquidAssets = 0.0,
                financialAssets = 0.0,
                propertyAssets = cfs * 12_000.0 + 1_000.0,
                liabilities = 1_000.0
            )
            val metrics = FinanceCalculator.calculate(input, today = LocalDate.of(2026, 11, 6))
            assertEquals(cfs, metrics.financialFreedomRatio, 0.000001)
            for (lang in AppLanguage.values()) {
                val strings = getAppStrings(lang)
                val stage = FinancialMetricEvaluator.getCfsStageDescription(cfs, lang)
                val description = "$stage. ${strings.auditCfsCoverage} ${strings.auditCfsFire}"
                val ratio = Formatters.formatRatio(cfs, lang)
                val opinion = AuditorAnalysisGenerator.generate(input, metrics, lang)
                val item = opinion.positive.single { it.id == "cfs" }
                val icon = if (score == 10) "🎉" else "✅"
                assertEquals("$cfs $lang", score, item.component.score)
                assertTrue("$cfs $lang", item.text.startsWith("$icon "))
                assertTrue("$cfs $lang", item.text.endsWith(strings.auditCfsFire))
                assertEquals(ratio, item.displayValue)
                val auditExport = opinion.toFormattedShareText(input, metrics, lang)
                assertTrue(auditExport.lines().contains("$ratio · ${item.text}"))
                val fullExport = AuditorAnalysisGenerator.generateExportSummary(input, metrics, lang)
                assertTrue(fullExport.lines().contains(String.format(Locale.ROOT, strings.exportCfsLine, ratio, description)))
            }
        }
    }

    @Test
    fun `CFS audit below fifteen preserves status and warns about FIRE`() {
        val cases = listOf(
            -1.0 to AuditIndicatorStatus.NEGATIVE,
            0.3 to AuditIndicatorStatus.NEGATIVE,
            1.0 to AuditIndicatorStatus.NEGATIVE,
            3.0 to AuditIndicatorStatus.NEUTRAL,
            8.0 to AuditIndicatorStatus.POSITIVE
        )

        for ((cfs, expectedStatus) in cases) {
            val input = FinancialInputData(
                monthlyIncome = 1_000.0,
                monthlyExpenses = 1_000.0,
                liquidAssets = maxOf(cfs * 12_000.0, 0.0),
                financialAssets = 0.0,
                propertyAssets = 0.0,
                liabilities = maxOf(-cfs * 12_000.0, 0.0)
            )
            val metrics = FinanceCalculator.calculate(input, today = java.time.LocalDate.of(2026, 11, 1))
            assertEquals(cfs, metrics.financialFreedomRatio, 0.000001)

            for (lang in AppLanguage.values()) {
                val opinion = AuditorAnalysisGenerator.generate(input, metrics, lang)
                val item = (opinion.positive + opinion.neutral + opinion.negative).first { it.id == "cfs" }
                val expectedIcon = when (expectedStatus) {
                    AuditIndicatorStatus.POSITIVE -> if (cfs >= 30.0) "🎉" else "✅"
                    AuditIndicatorStatus.NEUTRAL -> "ℹ️"
                    AuditIndicatorStatus.NEGATIVE -> if (cfs < 0.0) "🚨" else "⚠️"
                }
                assertEquals("$cfs $lang", expectedStatus, item.status)
                assertEquals(FinancialMetricEvaluator.getCfsStatus(cfs), item.status)
                assertTrue("$cfs $lang", item.text.startsWith("$expectedIcon "))
                assertTrue("$cfs $lang", item.text.endsWith(getAppStrings(lang).auditCfsFire))
            }
        }
    }

    @Test
    fun testAnalyticsShareExportsCfsWithIcon() {
        val input = FinancialInputData.illustrativeData()
        val metrics = FinanceCalculator.calculate(input)
        for (lang in AppLanguage.values()) {
            val opinion = AuditorAnalysisGenerator.generate(input, metrics, lang)
            val shareText = opinion.toFormattedShareText(input, metrics, lang)
            val cfsItem = (opinion.positive + opinion.neutral + opinion.negative).first { it.id == "cfs" }
            assertTrue("Share text must contain CFS item with icon", shareText.lines().contains("${cfsItem.displayValue} · ${cfsItem.text}"))
            assertTrue(
                "CFS item in export must start with an icon",
                cfsItem.text.startsWith("✅") || cfsItem.text.startsWith("ℹ️") ||
                        cfsItem.text.startsWith("⚠️") || cfsItem.text.startsWith("🚨") ||
                        cfsItem.text.startsWith("🎉")
            )
        }
    }

    @Test
    fun `export and share texts have model assumptions before disclaimer and no duplicate year units`() {
        val input = FinancialInputData(
            birthDate = "1990-01-01",
            monthlyIncome = 150_000.0,
            monthlyExpenses = 70_000.0,
            liquidAssets = 200_000.0,
            financialAssets = 500_000.0,
            propertyAssets = 0.0,
            liabilities = 0.0
        )
        val metrics = FinanceCalculator.calculate(input)

        for (lang in AppLanguage.values()) {
            val strings = com.example.util.localization.getAppStrings(lang)
            val export = AuditorAnalysisGenerator.generateExportSummary(input, metrics, lang)
            val opinion = AuditorAnalysisGenerator.generate(input, metrics, lang)
            val share = opinion.toFormattedShareText(input, metrics, lang)

            // Block order: assumptions before disclaimer
            assertEquals(1, export.lineSequence().count { it == "📐 ${strings.fireAssumptionsTitle}" })
            assertEquals(1, share.lineSequence().count { it == "📐 ${strings.fireAssumptionsTitle}" })
            assertFalse(export.lineSequence().any { it == strings.fireAssumptionsTitle })
            assertFalse(share.lineSequence().any { it == strings.fireAssumptionsTitle })
            val exportAssumptionsIdx = export.indexOf(strings.fireAssumptionsTitle)
            val exportDisclaimerIdx = export.indexOf(strings.auditShareDisclaimer)
            assertTrue(exportAssumptionsIdx in 0 until exportDisclaimerIdx)

            val shareAssumptionsIdx = share.indexOf(strings.fireAssumptionsTitle)
            val shareDisclaimerIdx = share.indexOf(strings.auditShareDisclaimer)
            assertTrue(shareAssumptionsIdx in 0 until shareDisclaimerIdx)

            // No duplicate year words
            assertFalse(export.contains("лет лет"))
            assertFalse(export.contains("yrs yrs"))
            assertFalse(export.contains("J. J."))
            assertFalse(export.contains("ans ans"))
            assertFalse(export.contains("anni anni"))
            assertFalse(export.contains("años años"))

            val scores = metrics.scores
            val statusDesc = FinancialAssessmentSummaryGenerator.generate(scores, input, metrics, lang).text
            val scoreReport = AuditorAnalysisGenerator.generateScoreReport(input, metrics, lang)
            val reportLines = scoreReport.lines()
            val total = Formatters.formatScore(requireNotNull(scores.totalScore), lang)
            val totalWithScale = strings.scoreSlashOutOfTen(total)
            assertTrue(reportLines[1].endsWith(totalWithScale))
            assertEquals("$lang: status follows total score", statusDesc, reportLines[2])
            val exportLines = export.lines()
            val totalIndex = exportLines.indexOf(strings.exportSection3Title) + 1
            assertTrue(exportLines[totalIndex].endsWith(totalWithScale))
            assertEquals(statusDesc, exportLines[totalIndex + 1])
            assertEquals(statusDesc, share.lines()[2])
            assertFalse(share.contains(totalWithScale))
            assertFalse(share.contains(Regex("""(?:^|\s)\d+\s*/\s*10(?:\s|$)""")))
            assertEquals(
                "$lang: status occurs exactly once", 1,
                scoreReport.windowed(statusDesc.length).count { it == statusDesc }
            )
            assertFalse(scoreReport.contains("лет лет"))
            assertFalse(scoreReport.contains("yrs yrs"))
            assertFalse(scoreReport.contains("Jahren Jahren"))
            assertFalse(scoreReport.contains("ans ans"))
            assertFalse(scoreReport.contains("anni anni"))
            assertFalse(scoreReport.contains("años años"))
        }
    }

    @Test
    fun `exports localize unavailable totals and components without substituting a numeric score`() {
        val input = FinancialInputData(
            monthlyIncome = 0.0,
            monthlyExpenses = 0.0,
            liquidAssets = 0.0,
            financialAssets = 0.0,
            propertyAssets = 0.0,
            liabilities = 0.0
        )
        val metrics = FinanceCalculator.calculate(input, today = java.time.LocalDate.of(2026, 11, 6))
        for (lang in AppLanguage.values()) {
            val strings = com.example.util.localization.getAppStrings(lang)
            val report = AuditorAnalysisGenerator.generateScoreReport(input, metrics, lang)
            val results = AuditorAnalysisGenerator.generateExportSummary(input, metrics, lang)
            val audit = AuditorAnalysisGenerator.generate(input, metrics, lang)
                .toFormattedShareText(input, metrics, lang)
            val unavailable = strings.scoreUnavailable
            val reportScores = report.lines().drop(1).take(11)
            val resultScores = results.lineSequence().dropWhile { it != strings.exportSection3Title }
                .drop(1).take(11).toList()
            for (lines in listOf(reportScores, resultScores)) {
                assertTrue("$lang total", lines[0].endsWith(unavailable))
                assertEquals("$lang brief summary", strings.assessmentSummaryStatusUnavailable, lines[1])
                val unavailableIds = setOf(
                    FinancialAssessmentId.CASH_FLOW, FinancialAssessmentId.SAVINGS_RATE,
                    FinancialAssessmentId.EMERGENCY_FUND, FinancialAssessmentId.SAFETY_MONTHS,
                    FinancialAssessmentId.FIDELITY, FinancialAssessmentId.CFS
                )
                for (id in FinancialAssessmentId.entries) {
                    val line = lines[2 + id.ordinal]
                    assertEquals("$lang ${id.stableId}", id in unavailableIds, line.contains(unavailable))
                }
                assertFalse("$lang raw null", lines.any { it.contains("null") })
            }
            val debtIndex = 2 + FinancialAssessmentId.DEBT_RATIO.ordinal
            assertTrue(reportScores[debtIndex].contains(strings.scoreSlashOutOfTen("10")))
            assertTrue(resultScores[debtIndex].endsWith(strings.scoreSlashOutOfTen("10")))
            assertEquals(strings.assessmentSummaryStatusUnavailable, audit.lines()[2])
            assertFalse(audit.contains(unavailable))
        }
    }

    @Test
    fun testFidelityAuditAndExportIncludesEligibleCapitalOfTarget() {
        val input = FinancialInputData(
            birthDate = "1988-06-15",
            monthlyIncome = 6_000.0,
            monthlyExpenses = 4_800.0,
            liquidAssets = 15_000.0,
            financialAssets = 40_000.0,
            propertyAssets = 280_000.0,
            liabilities = 180_000.0,
            currencySymbol = "$"
        )
        val metrics = FinanceCalculator.calculate(input, today = java.time.LocalDate.of(2026, 11, 1))

        // Russian
        val ruOpinion = AuditorAnalysisGenerator.generate(input, metrics, AppLanguage.RU)
        val ruFidelity = (ruOpinion.positive + ruOpinion.neutral + ruOpinion.negative).first { it.id == "fidelity" }
        val ruCapital = Formatters.formatMoney(metrics.fidelityCapital, "$", AppLanguage.RU)
        val ruTarget = Formatters.formatMoney(metrics.fidelityTarget, "$", AppLanguage.RU)
        val ruExpected = "($ruCapital из $ruTarget)"
        assertTrue(ruFidelity.text.contains(ruExpected))

        val ruExport = AuditorAnalysisGenerator.generateExportSummary(input, metrics, AppLanguage.RU)
        assertTrue(ruExport.contains(ruExpected))

        // English
        val enOpinion = AuditorAnalysisGenerator.generate(input, metrics, AppLanguage.EN)
        val enFidelity = (enOpinion.positive + enOpinion.neutral + enOpinion.negative).first { it.id == "fidelity" }
        val enCapital = Formatters.formatMoney(metrics.fidelityCapital, "$", AppLanguage.EN)
        val enTarget = Formatters.formatMoney(metrics.fidelityTarget, "$", AppLanguage.EN)
        val enExpected = "($enCapital of $enTarget)"
        assertTrue(enFidelity.text.contains(enExpected))

        val enExport = AuditorAnalysisGenerator.generateExportSummary(input, metrics, AppLanguage.EN)
        assertTrue(enExport.contains(enExpected))
    }
}
