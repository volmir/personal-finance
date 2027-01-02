package com.example

import com.example.data.model.FinancialInputData
import com.example.data.model.FireStatus
import com.example.domain.AuditorAnalysisGenerator
import com.example.domain.FinanceCalculator
import com.example.domain.FinancialAssessmentCalculator
import com.example.domain.FinancialAssessmentInput
import com.example.domain.FinancialAssessmentSummaryGenerator
import com.example.domain.FinancialMetricEvaluator
import com.example.util.Formatters
import com.example.util.localization.AppLanguage
import com.example.util.localization.getAppStrings
import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class LocalizationReleaseTextTest {
    private val today = LocalDate.of(2026, 11, 6)

    @Test
    fun fireHeroTitleUsesShortTextInEveryLanguage() {
        val expected = mapOf(
            AppLanguage.RU to "Финансовая свобода, FIRE",
            AppLanguage.EN to "Financial Independence, FIRE",
            AppLanguage.DE to "Finanzielle Freiheit, FIRE",
            AppLanguage.ES to "Independencia Financiera, FIRE",
            AppLanguage.FR to "Indépendance Financière, FIRE",
            AppLanguage.IT to "Indipendenza Finanziaria, FIRE"
        )
        for (lang in AppLanguage.values()) {
            assertEquals("$lang FIRE hero title", expected.getValue(lang), getAppStrings(lang).fireHeroTitle)
        }
    }

    @Test
    fun russianDisclaimerTitleHasCorrectSpelling() {
        assertEquals("Отказ от ответственности", getAppStrings(AppLanguage.RU).disclaimerTitle)
    }

    @Test
    fun bothExportsUseCurrentAppNameInEveryLanguage() {
        val oldNames = mapOf(
            AppLanguage.RU to "Личные финансы",
            AppLanguage.EN to "Personal Finance",
            AppLanguage.DE to "Persönliche Finanzen",
            AppLanguage.FR to "Finances Personnelles",
            AppLanguage.IT to "Finanza Personale",
            AppLanguage.ES to "Finanzas Personales"
        )
        val input = FinancialInputData.illustrativeData()
        val metrics = FinanceCalculator.calculate(input, today = today)
        for ((lang, oldName) in oldNames) {
            val strings = getAppStrings(lang)
            val export = AuditorAnalysisGenerator.generateExportSummary(input, metrics, lang)
            val share = AuditorAnalysisGenerator.generate(input, metrics, lang)
                .toFormattedShareText(input, metrics, lang)

            assertTrue("$lang export header", export.lineSequence().first().endsWith(" — ${strings.appName.uppercase(Locale.ROOT)}"))
            assertTrue("$lang export icon", export.startsWith("📊 "))
            assertTrue("$lang attribution icon", strings.auditShareGeneratedBy.startsWith("💡 "))
            assertTrue("$lang attribution brand", strings.auditShareGeneratedBy.contains(strings.appName))
            for (text in listOf(export, share)) {
                assertEquals("$lang attribution", 1, text.lineSequence().count { it == strings.auditShareGeneratedBy })
                assertTrue("$lang current brand", text.contains(strings.appName))
                assertFalse("$lang old brand", text.contains(oldName, ignoreCase = true))
            }
        }
    }

    @Test
    fun cashFlowAuditTextsAvoidGrowthAndSpeedClaimsInEveryLanguage() {
        val forbiddenPhrases = mapOf(
            AppLanguage.RU to listOf("быстр", "капитал не растёт", "капитал не растет"),
            AppLanguage.EN to listOf("quick", "rapid", "capital does not grow", "capital doesn't grow"),
            AppLanguage.DE to listOf("schnell", "rasch", "kapital wächst nicht", "kapital nimmt nicht zu"),
            AppLanguage.FR to listOf("rapid", "vite", "le capital ne s'accroît pas", "le capital ne croît pas", "le capital n'augmente pas"),
            AppLanguage.IT to listOf("rapid", "veloc", "il capitale non cresce", "il capitale non aumenta"),
            AppLanguage.ES to listOf("rápid", "veloz", "el capital no crece", "el capital no aumenta")
        )
        for (lang in AppLanguage.values()) {
            val strings = getAppStrings(lang)
            val texts = mapOf(
                "auditSavingsRateNegative" to strings.auditSavingsRateNegative,
                "auditCashFlowNegative" to strings.auditCashFlowNegative,
                "auditCashFlowNeutral" to strings.auditCashFlowNeutral
            )
            for ((name, template) in texts) {
                val text = String.format(Locale.ROOT, template, "0").replace('’', '\'')
                for (phrase in listOf("быстрому", "fast") + forbiddenPhrases.getValue(lang)) {
                    assertFalse("$lang $name contains '$phrase': $text", text.contains(phrase, ignoreCase = true))
                }
            }
        }
    }

    @Test
    fun netWorthCaptionsUseExactlyOneColonInEveryLanguage() {
        for (lang in AppLanguage.values()) {
            val strings = getAppStrings(lang)
            for (currency in listOf("€", "¥")) {
                val amount = Formatters.formatMoney(1_234.5, currency, lang)
                val captions = listOf(
                    strings.metricNetWorthAssetsFormat(strings.metricNetWorthSubPrefix, amount),
                    strings.metricNetWorthNegativeAssetsFormat(strings.metricNetWorthSubPrefix, amount, strings.metricNetWorthNegativeSub)
                )
                assertEquals(strings.metricNetWorthSubPrefix + amount, captions.first())
                for (caption in captions) {
                    assertFalse("$lang: $caption", caption.contains(": :"))
                    assertFalse("$lang: $caption", caption.contains(" : :"))
                    assertEquals("$lang: $caption", 1, caption.count { it == ':' })
                }
                if (lang == AppLanguage.FR) assertTrue(captions.first().startsWith("Patrimoine total : "))
            }
        }
    }

    @Test
    fun assumptionsDescribeFireModelOnScreens() {
        val phrases = mapOf(
            AppLanguage.RU to ("Налог на прирост капитала учитывается упрощённо" to "без учёта налогов"),
            AppLanguage.EN to ("Capital-gains tax is estimated in a simplified way" to "without accounting for taxes"),
            AppLanguage.DE to ("Die Steuer auf Kapitalerträge wird vereinfacht" to "ohne Steuern"),
            AppLanguage.FR to ("L'impôt sur les plus-values est estimé de manière simplifiée" to "sans tenir compte des impôts"),
            AppLanguage.IT to ("L'imposta sulle plusvalenze è stimata in modo semplificato" to "senza considerare imposte"),
            AppLanguage.ES to ("El impuesto sobre las plusvalías se estima de forma simplificada" to "sin contemplar impuestos")
        )
        val input = FinancialInputData.illustrativeData()
        for ((lang, phrasesForLanguage) in phrases) {
            val strings = getAppStrings(lang)
            val body = strings.fireAssumptionsBody(
                Formatters.formatPercent(input.nominalReturnPercent, lang),
                Formatters.formatPercent(input.inflationPercent, lang)
            )
            assertTrue("$lang: $body", body.contains(phrasesForLanguage.first))
            assertFalse("$lang: $body", body.contains(phrasesForLanguage.second, ignoreCase = true))
            val disclaimer = strings.assumptionsDisclaimerBody(
                Formatters.formatPercent(input.nominalReturnPercent, lang),
                Formatters.formatPercent(input.inflationPercent, lang)
            )
            assertTrue("$lang: $disclaimer", disclaimer.contains(phrasesForLanguage.first))
            assertFalse("$lang: $disclaimer", disclaimer.contains(phrasesForLanguage.second, ignoreCase = true))
            assertTrue(body.contains(Formatters.formatPercent(input.nominalReturnPercent, lang)))
            assertTrue(body.contains(Formatters.formatPercent(input.inflationPercent, lang)))
            for (formula in listOf("B0 = L + F − max(0, D0 − P) − U", "g = clamp(1 − V/W, 0%, 95%)", "V / (1 − e)")) {
                assertTrue("$lang: $formula", body.contains(formula))
            }
            assertTrue("$lang: effective rate cap", strings.capitalGainsTaxFormula.contains("0%, 50%"))
            assertTrue("$lang: visible tax explanation", strings.capitalGainsTaxCategories
                .flatMap { it.items }.all(body::contains))
        }
    }

    @Test
    fun cfsMetricIntroIsShortAndStageDescriptionsKeepTheirBounds() {
        val shortIntros = mapOf(
            AppLanguage.RU to "КФС показывает, на сколько лет базовых расходов хватит вашего чистого капитала. Рассчитывается как отношение чистого капитала (стоимости всех активов, включая недвижимость, за вычетом всех долгов) к годовым расходам.",
            AppLanguage.EN to "CFS shows how many years of basic expenses your net worth can cover. It is calculated as net worth (the value of all assets, including property, minus all debts) divided by annual expenses.",
            AppLanguage.DE to "Der CFS zeigt, für wie viele Jahre Grundausgaben Ihr Reinvermögen ausreicht. Er wird berechnet als Reinvermögen (Wert aller Vermögenswerte einschließlich Immobilien abzüglich aller Schulden) geteilt durch die Jahresausgaben.",
            AppLanguage.FR to "Le CFS indique combien d’années de dépenses de base votre patrimoine net peut couvrir. Il est calculé comme le patrimoine net (la valeur de tous les actifs, immobilier compris, moins toutes les dettes) divisé par les dépenses annuelles.",
            AppLanguage.IT to "Il CFS indica per quanti anni di spese di base basta il tuo patrimonio netto. Si calcola come il patrimonio netto (il valore di tutti i beni, immobili inclusi, meno tutti i debiti) diviso per le spese annue.",
            AppLanguage.ES to "El CFS indica cuántos años de gastos básicos puede cubrir tu patrimonio neto. Se calcula como el patrimonio neto (el valor de todos los activos, incluidos los inmuebles, menos todas las deudas) dividido entre los gastos anuales."
        )
        val conjunctions = mapOf(
            AppLanguage.RU to "и", AppLanguage.EN to "and", AppLanguage.DE to "und",
            AppLanguage.FR to "et", AppLanguage.IT to "e", AppLanguage.ES to "y"
        )
        val limits = listOf(
            FinancialMetricEvaluator.CFS_THRESHOLD_DEBT, FinancialMetricEvaluator.CFS_THRESHOLD_BUFFER,
            FinancialMetricEvaluator.CFS_NEUTRAL_THRESHOLD, FinancialMetricEvaluator.CFS_POSITIVE_THRESHOLD,
            FinancialMetricEvaluator.CFS_THRESHOLD_STABILITY, FinancialMetricEvaluator.CFS_THRESHOLD_INDEPENDENCE
        )
        val expensesAtTop = mapOf(
            AppLanguage.RU to "Чистый капитал соответствует расходам за 30 лет или больше",
            AppLanguage.EN to "Net worth equals at least 30 years of expenses",
            AppLanguage.DE to "Das Nettovermögen entspricht den Ausgaben für mindestens 30 Jahre",
            AppLanguage.FR to "Le patrimoine net équivaut à au moins 30 ans de dépenses",
            AppLanguage.IT to "Il patrimonio netto equivale alle spese di almeno 30 anni",
            AppLanguage.ES to "El patrimonio neto equivale a los gastos de 30 años o más"
        )
        for ((lang, conjunction) in conjunctions) {
            val strings = getAppStrings(lang)
            val thresholds = limits.map(strings::formatThreshold)
            val description = strings.metricCfsIntro
            val prefix = if (lang == AppLanguage.RU) "КФС" else "CFS"
            val intervals = buildList {
                add("$prefix < ${thresholds.first()}")
                thresholds.zipWithNext().forEach { (lower, upper) ->
                    add("$prefix >= $lower $conjunction < $upper")
                }
                add("$prefix >= ${thresholds.last()}")
            }
            val stages = (listOf(limits.first() - 1.0) + limits).map { ratio ->
                FinanceCalculator.getCfsStageDescription(ratio, lang)
            }
            assertEquals("$lang short CFS intro", shortIntros.getValue(lang), description)
            assertFalse("$lang: $description", description.lines().any { it.startsWith("• ") })
            assertFalse("$lang: $description", description.contains("FIRE"))
            assertEquals("$lang stage descriptions", intervals, stages.map { it.substringBefore(" — ") })
            assertEquals("$lang highest range", "${intervals.last()} — ${expensesAtTop.getValue(lang)}", stages.last())
            if (lang == AppLanguage.RU) {
                assertEquals(
                    listOf(
                        "Долги превышают стоимость всех активов",
                        "Чистый капитал меньше расходов за полгода",
                        "Чистый капитал соответствует расходам за период от полугода до 2 лет",
                        "Чистый капитал соответствует расходам за 2–5 лет",
                        "Чистый капитал соответствует расходам за 5–15 лет",
                        "Чистый капитал соответствует расходам за 15–30 лет",
                        expensesAtTop.getValue(lang)
                    ),
                    stages.map { it.substringAfter(" — ") }
                )
            }
        }
    }

    @Test
    fun cfsAuditAndExportExplainCoverageAndFireAtBothUpperThresholds() {
        val expectedDurations = mapOf(
            AppLanguage.RU to ("лет" to "7 лет и 3 месяца"),
            AppLanguage.EN to ("years" to "7 years and 3 months"),
            AppLanguage.DE to ("Jahre" to "7 Jahre und 3 Monate"),
            AppLanguage.FR to ("ans" to "7 ans et 3 mois"),
            AppLanguage.IT to ("anni" to "7 anni e 3 mesi"),
            AppLanguage.ES to ("años" to "7 años y 3 meses")
        )
        val coveragePhrases = mapOf(
            AppLanguage.RU to "сколько годовых расходов покрывает чистый капитал с учётом недвижимости",
            AppLanguage.EN to "how many years of expenses net worth, including property, can cover",
            AppLanguage.DE to "für wie viele Jahre das Reinvermögen einschließlich Immobilien die Ausgaben deckt",
            AppLanguage.FR to "combien d’années de dépenses le patrimoine net, immobilier compris, peut couvrir",
            AppLanguage.IT to "per quanti anni il patrimonio netto, immobili compresi, può coprire le spese",
            AppLanguage.ES to "cuántos años de gastos puede cubrir el patrimonio neto, incluidos los inmuebles"
        )
        val firePhrases = mapOf(
            AppLanguage.RU to "Готовность жить на доход от капитала оценивается на вкладке FIRE.",
            AppLanguage.EN to "Readiness to live on capital income is assessed on the FIRE tab.",
            AppLanguage.DE to "Im FIRE-Tab wird geprüft, ob Sie von Kapitalerträgen leben können.",
            AppLanguage.FR to "L’onglet FIRE évalue la possibilité de vivre des revenus du capital.",
            AppLanguage.IT to "La scheda FIRE valuta la possibilità di vivere dei redditi del capitale.",
            AppLanguage.ES to "La pestaña FIRE evalúa si puedes vivir de los ingresos del capital."
        )
        for (cfs in listOf(7.25, 15.0, 30.0)) {
            val input = FinancialInputData.illustrativeData().copy(
                monthlyExpenses = 1_000.0, liquidAssets = 0.0, financialAssets = 0.0,
                propertyAssets = cfs * 12_000.0, liabilities = 0.0
            )
            val metrics = FinanceCalculator.calculate(input, today = today)
            assertEquals(cfs, metrics.financialFreedomRatio, 0.0)
            for ((lang, durations) in expectedDurations) {
                val strings = getAppStrings(lang)
                val opinion = AuditorAnalysisGenerator.generate(input, metrics, lang)
                val cfsText = opinion.positive.single { it.id == "cfs" }.text
                val prefix = when (lang) {
                    AppLanguage.RU -> "• КФС:"
                    AppLanguage.FR -> "• CFS :"
                    else -> "• CFS:"
                }
                val export = AuditorAnalysisGenerator.generateExportSummary(input, metrics, lang)
                val exportLine = export.lineSequence().single { it.startsWith(prefix) }
                val expectedIcon = if (cfs >= 30.0) "🎉 " else "✅ "
                val duration = if (cfs == 7.25) durations.second else "${cfs.toInt()} ${durations.first}"
                assertTrue("$lang: $cfsText", cfsText.startsWith(expectedIcon))
                assertTrue("$lang: $cfsText", cfsText.replace('\u00A0', ' ').contains(duration))
                assertTrue("$lang: $cfsText", cfsText.endsWith(firePhrases.getValue(lang)))
                assertFalse("$lang: $cfsText", cfsText.contains("4%"))
                val stage = FinanceCalculator.getCfsStageDescription(cfs, lang)
                val coverage = strings.auditCfsCoverage
                assertTrue("$lang: $coverage", coverage.contains(coveragePhrases.getValue(lang)))
                val description = "$stage. $coverage ${firePhrases.getValue(lang)}"
                assertEquals("$lang full export", "$prefix ${Formatters.formatRatio(cfs, lang)} ($description)", exportLine)
            }
        }
    }

    @Test
    fun balancedNetWorthTextDescribesBalanceEvenAtZero() {
        val balances = mapOf(
            AppLanguage.RU to "Чистый капитал неотрицателен, но обязательства составляют более 30% активов.",
            AppLanguage.EN to "Net worth is not negative, but liabilities exceed 30% of total assets.",
            AppLanguage.DE to "Das Reinvermögen ist nicht negativ, aber die Verbindlichkeiten machen mehr als 30\u00a0% des Gesamtvermögens aus.",
            AppLanguage.FR to "La valeur nette n'est pas négative, mais les passifs représentent plus de 30\u00a0% du total des actifs.",
            AppLanguage.IT to "Il patrimonio netto non è negativo, ma le passività superano il 30% delle attività totali.",
            AppLanguage.ES to "El patrimonio neto no es negativo, pero las deudas superan el 30\u00a0% del total de activos."
        )
        for ((lang, balance) in balances) {
            // netWorth == 0 (assets = liabilities = 1_000.0)
            val inputZero = FinancialInputData.illustrativeData().copy(liquidAssets = 1_000.0, financialAssets = 0.0, propertyAssets = 0.0, liabilities = 1_000.0)
            val metricsZero = FinanceCalculator.calculate(inputZero, today = today)
            val itemZero = AuditorAnalysisGenerator.generate(inputZero, metricsZero, lang).neutral.single { it.id == "net_worth" }
            assertEquals(String.format(Locale.ROOT, getAppStrings(lang).auditNetWorthBalanced, Formatters.formatMoney(0.0, inputZero.currencySymbol, lang), "30"), itemZero.text)
            assertTrue("$lang: ${itemZero.text}", itemZero.text.endsWith(balance))

            // netWorth = 10% of assets (assets = 1_000.0, liabilities = 900.0 -> netWorth = 100.0)
            val inputTenPercent = FinancialInputData.illustrativeData().copy(liquidAssets = 1_000.0, financialAssets = 0.0, propertyAssets = 0.0, liabilities = 900.0)
            val metricsTenPercent = FinanceCalculator.calculate(inputTenPercent, today = today)
            val itemTenPercent = AuditorAnalysisGenerator.generate(inputTenPercent, metricsTenPercent, lang).neutral.single { it.id == "net_worth" }
            assertEquals(String.format(Locale.ROOT, getAppStrings(lang).auditNetWorthBalanced, Formatters.formatMoney(100.0, inputTenPercent.currencySymbol, lang), "30"), itemTenPercent.text)
            assertTrue("$lang: ${itemTenPercent.text}", itemTenPercent.text.endsWith(balance))

            val inputNoAssets = inputZero.copy(liquidAssets = 0.0, liabilities = 0.0)
            val metricsNoAssets = FinanceCalculator.calculate(inputNoAssets, today = today)
            val itemNoAssets = AuditorAnalysisGenerator.generate(inputNoAssets, metricsNoAssets, lang)
                .neutral.single { it.id == "net_worth" }
            val strings = getAppStrings(lang)
            val zeroAmount = Formatters.formatMoney(0.0, inputNoAssets.currencySymbol, lang)
            assertEquals(5, itemNoAssets.component.score)
            assertEquals(String.format(Locale.ROOT, strings.auditNetWorthNoAssets, zeroAmount), itemNoAssets.text)
            assertFalse(itemNoAssets.text.contains(balance))
        }
    }

    @Test
    fun netWorthStrengthStartsAtSeventyPercentInTheSummaryAndExports() {
        val strengths = mapOf(
            AppLanguage.RU to "чистый капитал составляет не менее 70% активов",
            AppLanguage.EN to "net worth is at least 70% of total assets",
            AppLanguage.DE to "das Reinvermögen beträgt mindestens 70\u00a0% des Gesamtvermögens",
            AppLanguage.FR to "le patrimoine net représente au moins 70\u00a0% de l'actif total",
            AppLanguage.IT to "il patrimonio netto rappresenta almeno il 70% del totale attivo",
            AppLanguage.ES to "el patrimonio neto representa al menos el 70\u00a0% de los activos totales"
        )
        val base = FinancialInputData.illustrativeData().copy(
            currencySymbol = "€", liquidAssets = 0.0,
            financialAssets = 0.0, propertyAssets = 100.0, liabilities = 30.0
        )
        for ((debt, expectedStrength) in listOf(30.0 to true, 30.01 to false)) {
            val input = base.copy(liabilities = debt)
            // С недоступным коэффициентом долга вывод по группе использует чистый капитал.
            val calculated = FinanceCalculator.calculate(input, today = today).copy(debtRatio = Double.NaN)
            val metrics = calculated.copy(scores = FinancialAssessmentCalculator.assess(FinancialAssessmentInput.from(input, calculated)))
            assertEquals(90, metrics.scores.coveragePercent)
            assertTrue(metrics.scores.isAvailable)
            for ((lang, strength) in strengths) {
                val summary = FinancialAssessmentSummaryGenerator.generate(metrics.scores, input, metrics, lang)
                val audit = AuditorAnalysisGenerator.generate(input, metrics, lang)
                assertEquals("$lang $debt summary", expectedStrength, strength in summary.text)
                assertEquals("$lang $debt audit export", expectedStrength, strength in audit.toFormattedShareText(input, metrics, lang))
                assertEquals("$lang $debt score report", expectedStrength, strength in AuditorAnalysisGenerator.generateScoreReport(input, metrics, lang))
                assertEquals("$lang $debt full export", expectedStrength, strength in AuditorAnalysisGenerator.generateExportSummary(input, metrics, lang))
            }
        }
    }

    @Test
    fun russianAgeAndHorizonUseYearFormsInScreensAndExport() {
        val strings = getAppStrings(AppLanguage.RU)
        for ((age, word) in listOf(21 to "год", 22 to "года", 25 to "лет", 11 to "лет", 101 to "год")) {
            assertEquals("$age $word", strings.fireCurrentAgeValue(age))
            assertEquals("$age $word", strings.fireLifeExpectancyValue(age))
            assertEquals("$age $word", strings.horizonValueFormat(age, age))
            assertEquals("Возраст: $age $word | Множитель: 0,50x", strings.metricFidelitySubFormat(age, "0,50"))
            val input = FinancialInputData.illustrativeData().copy(birthDate = today.minusYears(age.toLong()).toString(), lifeExpectancy = age + 1)
            val metrics = FinanceCalculator.calculate(input, today = today)
            val export = AuditorAnalysisGenerator.generateExportSummary(input, metrics, AppLanguage.RU)
            assertTrue(export.contains("• Возраст: $age $word (дожитие: ${age + 1} ${strings.plural(age + 1, strings.yearPluralForms)}, горизонт: 1 год)"))
        }
        val expectedHorizon44 = mapOf(
            AppLanguage.RU to "44 года",
            AppLanguage.EN to "44 years",
            AppLanguage.DE to "44 Jahre",
            AppLanguage.FR to "44 ans",
            AppLanguage.IT to "44 anni",
            AppLanguage.ES to "44 años"
        )
        val expectedHorizon1 = mapOf(
            AppLanguage.RU to "1 год",
            AppLanguage.EN to "1 year",
            AppLanguage.DE to "1 Jahr",
            AppLanguage.FR to "1 an",
            AppLanguage.IT to "1 anno",
            AppLanguage.ES to "1 año"
        )
        for (lang in AppLanguage.values()) {
            val localized = getAppStrings(lang)
            assertTrue("$lang horizonTitle colon", localized.horizonTitle.endsWith(":"))
            assertTrue("$lang horizonFormula parens", localized.horizonFormula.startsWith("(") && localized.horizonFormula.endsWith(")"))
            assertEquals("$lang 44", expectedHorizon44[lang], localized.horizonValueFormat(44, 38))
            assertEquals("$lang 1", expectedHorizon1[lang], localized.horizonValueFormat(1, 38))
        }
    }

    @Test
    fun yearFormsFollowDisplayedOneDecimalValue() {
        val strings = getAppStrings(AppLanguage.RU)
        for ((number, word) in listOf(20.96 to "год", 21.04 to "год", 21.06 to "года", 21.5 to "года", 21.96 to "года", 24.96 to "лет")) {
            val display = Formatters.formatYears(number, AppLanguage.RU)
            assertEquals("$display $word", "$display ${strings.fireYearsSuffix(number)}")
            assertEquals("$display $word", Formatters.formatFireRetirementAge(number, FireStatus.REACHABLE, AppLanguage.RU))
        }
        assertEquals("21,5 года", strings.fireRetirementAgeValue("21,5"))
        for (lang in AppLanguage.values()) {
            val localized = getAppStrings(lang)
            assertEquals("$lang rounded 1", localized.plural(1, localized.yearPluralForms), localized.fireYearsSuffix(1.04))
        }
    }

    @Test
    fun fireHorizonInstructionIsUniqueAndDefinedInAllLanguages() {
        val expected = mapOf(
            AppLanguage.RU to "Укажите дату рождения и ожидаемый возраст дожития, опираясь на ориентиры и рекомендации из списка ниже.",
            AppLanguage.EN to "Enter your date of birth and expected life expectancy, using the benchmarks and recommendations below.",
            AppLanguage.DE to "Geben Sie Ihr Geburtsdatum und die erwartete Lebenserwartung anhand der folgenden Richtwerte und Empfehlungen ein.",
            AppLanguage.FR to "Indiquez votre date de naissance et votre espérance de vie estimée en vous appuyant sur les repères et recommandations ci-dessous.",
            AppLanguage.IT to "Inserisci la data di nascita e l'aspettativa di vita prevista basandoti sui punti di riferimento e sui consigli sottostanti.",
            AppLanguage.ES to "Introduce tu fecha de nacimiento y la esperanza de vida estimada basándote en las referencias y recomendaciones a continuación."
        )
        for (lang in AppLanguage.values()) {
            val strings = getAppStrings(lang)
            assertEquals("$lang instruction", expected[lang], strings.fireHorizonInstruction)
            // Must be distinct from the standard breakdown instruction for other blocks
            org.junit.Assert.assertNotEquals("$lang distinct from breakdownInstruction", strings.breakdownInstruction, strings.fireHorizonInstruction)
        }
    }

    @Test
    fun scenarioInflationTitleHasNoInflationSuffixInAllLanguages() {
        val expected = mapOf(
            AppLanguage.RU to "Рост расходов",
            AppLanguage.EN to "Expense Increase",
            AppLanguage.DE to "Kostensteigerung",
            AppLanguage.FR to "Hausse des coûts",
            AppLanguage.IT to "Aumento dei costi",
            AppLanguage.ES to "Subida de costes"
        )
        for (lang in AppLanguage.values()) {
            val strings = getAppStrings(lang)
            assertEquals("$lang scenarioInflationTitle", expected[lang], strings.scenarioInflationTitle)
            assertFalse("$lang title contains parenthesis", strings.scenarioInflationTitle.contains("("))
        }
    }
}
