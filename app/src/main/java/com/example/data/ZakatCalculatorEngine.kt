package com.example.data

import kotlin.math.max
import kotlin.math.round

enum class NisabStandard(val id: String, val labelAr: String, val labelEn: String, val grams: Double) {
    GOLD_85G("gold_85g", "نصاب الذهب (٨٥ جم)", "Gold Nisab (85g)", 85.0),
    SILVER_595G("silver_595g", "نصاب الفضة (٥٩٥ جم)", "Silver Nisab (595g)", 595.0)
}

enum class CropIrrigationType(val rate: Double, val labelAr: String, val labelEn: String) {
    RAIN_FED(0.10, "بعلي / بماء المطر والعيون (١٠٪)", "Rain / Natural Water (10%)"),
    IRRIGATED(0.05, "سقي بكلفة وآلات (٥٪)", "Artificially Irrigated (5%)")
}

data class ZakatInput(
    val cashAndBank: Double = 0.0,
    val gold24kGrams: Double = 0.0,
    val gold21kGrams: Double = 0.0,
    val gold18kGrams: Double = 0.0,
    val silverGrams: Double = 0.0,
    val tradeGoodsValue: Double = 0.0,
    val investmentsAndStocks: Double = 0.0,
    val shortTermDebts: Double = 0.0,
    val goldPricePerGram24k: Double = 85.0,
    val silverPricePerGram: Double = 1.05,
    val nisabStandard: NisabStandard = NisabStandard.GOLD_85G,
    val cropHarvestKg: Double = 0.0,
    val cropValuePerKg: Double = 0.0,
    val cropIrrigation: CropIrrigationType = CropIrrigationType.RAIN_FED
)

data class ZakatResult(
    val cashNet: Double,
    val goldValue: Double,
    val silverValue: Double,
    val tradeAndInvestmentsValue: Double,
    val grossWealth: Double,
    val netZakatableWealth: Double,
    val nisabThresholdValue: Double,
    val meetsWealthNisab: Boolean,
    val wealthZakatDue: Double,
    val meetsCropNisab: Boolean,
    val cropZakatKg: Double,
    val cropZakatValue: Double,
    val totalFinancialZakatDue: Double
) {
    companion object {
        const val CROP_NISAB_KG = 653.0 // 5 Awsuq ≈ 653 kg
        const val WEALTH_ZAKAT_RATE = 0.025
    }
}

/**
 * Pure deterministic Zakat calculation engine following established Islamic Fiqh thresholds:
 * - Gold Nisab: 85g pure 24k gold
 * - Silver Nisab: 595g pure silver
 * - Monetary/Trade Zakat Rate: 2.5% (1/40) after deducting immediate short-term liabilities
 * - Agricultural Zakat (Ushr): 5 Awsuq (653 kg) threshold, 10% rain-fed / 5% irrigated
 */
object ZakatCalculatorEngine {

    fun calculate(input: ZakatInput): ZakatResult {
        val safeGoldPrice = max(0.0, input.goldPricePerGram24k)
        val safeSilverPrice = max(0.0, input.silverPricePerGram)

        val pureGoldEquivGrams =
            max(0.0, input.gold24kGrams) +
                max(0.0, input.gold21kGrams) * (21.0 / 24.0) +
                max(0.0, input.gold18kGrams) * (18.0 / 24.0)

        val goldValue = round2(pureGoldEquivGrams * safeGoldPrice)
        val silverValue = round2(max(0.0, input.silverGrams) * safeSilverPrice)
        val cash = round2(max(0.0, input.cashAndBank))
        val tradeInv = round2(max(0.0, input.tradeGoodsValue) + max(0.0, input.investmentsAndStocks))
        val debts = round2(max(0.0, input.shortTermDebts))

        val grossWealth = round2(cash + goldValue + silverValue + tradeInv)
        val netWealth = round2(max(0.0, grossWealth - debts))

        val nisabThreshold = round2(
            when (input.nisabStandard) {
                NisabStandard.GOLD_85G -> NisabStandard.GOLD_85G.grams * safeGoldPrice
                NisabStandard.SILVER_595G -> NisabStandard.SILVER_595G.grams * safeSilverPrice
            }
        )

        val meetsWealthNisab = nisabThreshold > 0.0 && netWealth >= nisabThreshold
        val wealthZakatDue = if (meetsWealthNisab) round2(netWealth * ZakatResult.WEALTH_ZAKAT_RATE) else 0.0

        val harvestKg = max(0.0, input.cropHarvestKg)
        val meetsCropNisab = harvestKg >= ZakatResult.CROP_NISAB_KG
        val cropZakatKg = if (meetsCropNisab) round2(harvestKg * input.cropIrrigation.rate) else 0.0
        val cropZakatValue = round2(cropZakatKg * max(0.0, input.cropValuePerKg))

        return ZakatResult(
            cashNet = cash,
            goldValue = goldValue,
            silverValue = silverValue,
            tradeAndInvestmentsValue = tradeInv,
            grossWealth = grossWealth,
            netZakatableWealth = netWealth,
            nisabThresholdValue = nisabThreshold,
            meetsWealthNisab = meetsWealthNisab,
            wealthZakatDue = wealthZakatDue,
            meetsCropNisab = meetsCropNisab,
            cropZakatKg = cropZakatKg,
            cropZakatValue = cropZakatValue,
            totalFinancialZakatDue = round2(wealthZakatDue + cropZakatValue)
        )
    }

    private fun round2(v: Double): Double = round(v * 100.0) / 100.0
}
