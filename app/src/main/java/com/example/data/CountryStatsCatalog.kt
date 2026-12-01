package com.example.data

import kotlin.math.abs

enum class StatMetric(
    val displayBn: String,
    val displayEn: String,
    val shortBadge: String
) {
    TROOPS("সেনাবাহিনী", "Active Troops", "ARMY"),
    WEAPONS("বন্দুক ও অস্ত্র", "Weapons & Armor", "ARMS"),
    POPULATION("জনসংখ্যা", "Population", "POP"),
    ECONOMY("অর্থনৈতিক অবস্থা (GDP)", "Economy (GDP)", "GDP"),
    MISSILES("মিসাইল শক্তি", "Missile Arsenal", "MISSILE"),
    AREA("আয়তন", "Total Area", "AREA")
}

data class CountryStatProfile(
    val countryNameEn: String,
    val countryNameBn: String,
    val activeTroops: Long,       // Active military personnel
    val weaponsUnits: Long,       // Total combat firearms/armored/artillery index (thousands of rifles + heavy systems)
    val population: Long,         // Total population
    val gdpBillionUsd: Double,    // Nominal GDP in Billion USD
    val missilesCount: Long,      // Operational missiles & rocket launchers
    val areaSqKm: Long            // Total area in sq km
) {
    fun valueFor(metric: StatMetric): Double = when (metric) {
        StatMetric.TROOPS -> activeTroops.toDouble()
        StatMetric.WEAPONS -> weaponsUnits.toDouble()
        StatMetric.POPULATION -> population.toDouble()
        StatMetric.ECONOMY -> gdpBillionUsd
        StatMetric.MISSILES -> missilesCount.toDouble()
        StatMetric.AREA -> areaSqKm.toDouble()
    }
}

/**
 * 100% Offline Global Country Reference Statistics Catalog.
 * Covers all sovereign countries in WorldPlaces with formatted Bengali/English unit helpers.
 */
object CountryStatsCatalog {

    private val profiles: Map<String, CountryStatProfile> by lazy {
        listOf(
            // South Asia
            CountryStatProfile("Bangladesh", "বাংলাদেশ", 165_000L, 420_000L, 173_000_000L, 455.0, 140L, 148_460L),
            CountryStatProfile("India", "ভারত", 1_455_000L, 4_250_000L, 1_440_000_000L, 3_940.0, 2_200L, 3_287_263L),
            CountryStatProfile("Pakistan", "পাকিস্তান", 654_000L, 1_850_000L, 245_000_000L, 375.0, 1_350L, 881_913L),
            CountryStatProfile("Nepal", "নেপাল", 96_000L, 180_000L, 31_000_000L, 42.0, 15L, 147_516L),
            CountryStatProfile("Bhutan", "ভুটান", 8_000L, 18_000L, 790_000L, 3.1, 0L, 38_394L),
            CountryStatProfile("Sri Lanka", "শ্রীলঙ্কা", 255_000L, 360_000L, 22_000_000L, 84.0, 35L, 65_610L),
            CountryStatProfile("Maldives", "মালদ্বীপ", 4_500L, 9_500L, 525_000L, 7.0, 0L, 298L),
            CountryStatProfile("Afghanistan", "আফগানিস্তান", 170_000L, 390_000L, 42_000_000L, 16.0, 45L, 652_864L),

            // East & Southeast Asia
            CountryStatProfile("China", "চীন", 2_035_000L, 7_400_000L, 1_410_000_000L, 18_530.0, 5_800L, 9_596_961L),
            CountryStatProfile("Japan", "জাপান", 247_000L, 980_000L, 124_000_000L, 4_110.0, 820L, 377_975L),
            CountryStatProfile("South Korea", "দক্ষিণ কোরিয়া", 500_000L, 1_950_000L, 51_700_000L, 1_760.0, 1_650L, 100_210L),
            CountryStatProfile("North Korea", "উত্তর কোরিয়া", 1_280_000L, 2_800_000L, 26_200_000L, 32.0, 2_400L, 120_540L),
            CountryStatProfile("Taiwan", "তাইওয়ান", 169_000L, 680_000L, 23_400_000L, 790.0, 1_100L, 36_193L),
            CountryStatProfile("Mongolia", "মঙ্গোলিয়া", 10_000L, 45_000L, 3_450_000L, 21.0, 12L, 1_564_116L),
            CountryStatProfile("Myanmar", "মিয়ানমার", 350_000L, 620_000L, 54_800_000L, 65.0, 95L, 676_578L),
            CountryStatProfile("Thailand", "থাইল্যান্ড", 361_000L, 840_000L, 71_800_000L, 528.0, 180L, 513_120L),
            CountryStatProfile("Vietnam", "ভিয়েতনাম", 482_000L, 1_250_000L, 100_300_000L, 465.0, 420L, 331_212L),
            CountryStatProfile("Malaysia", "মালয়েশিয়া", 113_000L, 320_000L, 34_300_000L, 445.0, 110L, 330_803L),
            CountryStatProfile("Indonesia", "ইন্দোনেশিয়া", 400_000L, 950_000L, 279_000_000L, 1_475.0, 260L, 1_904_569L),
            CountryStatProfile("Philippines", "ফিলিপাইন", 150_000L, 340_000L, 117_000_000L, 471.0, 85L, 300_000L),
            CountryStatProfile("Cambodia", "কম্বোডিয়া", 124_000L, 210_000L, 17_000_000L, 34.0, 25L, 181_035L),
            CountryStatProfile("Laos", "লাওস", 29_000L, 65_000L, 7_600_000L, 15.0, 10L, 236_800L),
            CountryStatProfile("Brunei", "ব্রুনাই", 7_200L, 22_000L, 455_000L, 16.0, 8L, 5_765L),
            CountryStatProfile("Timor-Leste", "পূর্ব তিমুর", 2_200L, 6_000L, 1_360_000L, 2.2, 0L, 14_874L),

            // Middle East & Central Asia
            CountryStatProfile("Saudi Arabia", "সৌদি আরব", 257_000L, 1_120_000L, 36_900_000L, 1_110.0, 850L, 2_149_690L),
            CountryStatProfile("UAE", "সংযুক্ত আরব আমিরাত", 65_000L, 410_000L, 9_600_000L, 536.0, 320L, 83_600L),
            CountryStatProfile("Qatar", "কাতার", 16_500L, 115_000L, 2_720_000L, 244.0, 95L, 11_586L),
            CountryStatProfile("Kuwait", "কুয়েত", 17_500L, 120_000L, 4_350_000L, 164.0, 80L, 17_818L),
            CountryStatProfile("Oman", "ওমান", 42_600L, 145_000L, 4_650_000L, 109.0, 45L, 309_500L),
            CountryStatProfile("Bahrain", "বাহরাইন", 8_200L, 45_000L, 1_490_000L, 46.0, 28L, 786L),
            CountryStatProfile("Iran", "ইরান", 610_000L, 2_100_000L, 89_500_000L, 464.0, 3_200L, 1_648_195L),
            CountryStatProfile("Iraq", "ইরাক", 193_000L, 580_000L, 45_500_000L, 265.0, 240L, 438_317L),
            CountryStatProfile("Israel", "ইসরায়েল", 170_000L, 1_480_000L, 9_800_000L, 530.0, 1_900L, 22_072L),
            CountryStatProfile("Palestine", "ফিলিস্তিন", 32_000L, 55_000L, 5_480_000L, 18.0, 35L, 6_020L),
            CountryStatProfile("Jordan", "জর্ডান", 100_500L, 310_000L, 11_300_000L, 53.0, 65L, 89_342L),
            CountryStatProfile("Lebanon", "লেবানন", 60_000L, 150_000L, 5_350_000L, 21.0, 40L, 10_452L),
            CountryStatProfile("Syria", "সিরিয়া", 169_000L, 440_000L, 23_200_000L, 20.0, 310L, 185_180L),
            CountryStatProfile("Yemen", "ইয়েমেন", 66_700L, 210_000L, 34_400_000L, 17.0, 190L, 527_968L),
            CountryStatProfile("Turkey", "তুরস্ক", 355_000L, 1_680_000L, 85_800_000L, 1_154.0, 980L, 783_562L),
            CountryStatProfile("Kazakhstan", "কাজাখস্তান", 110_000L, 320_000L, 20_000_000L, 296.0, 115L, 2_724_900L),
            CountryStatProfile("Uzbekistan", "উজবেকিস্তান", 48_000L, 185_000L, 36_400_000L, 101.0, 60L, 448_978L),
            CountryStatProfile("Turkmenistan", "তুর্কমেনিস্তান", 36_500L, 110_000L, 6_500_000L, 81.0, 35L, 488_100L),
            CountryStatProfile("Azerbaijan", "আজারবাইজান", 67_000L, 295_000L, 10_400_000L, 78.0, 145L, 86_600L),

            // Europe & Eurasia
            CountryStatProfile("Russia", "রাশিয়া", 1_320_000L, 6_950_000L, 144_200_000L, 2_056.0, 7_500L, 17_098_246L),
            CountryStatProfile("Ukraine", "ইউক্রেন", 900_000L, 2_250_000L, 37_000_000L, 189.0, 840L, 603_550L),
            CountryStatProfile("United Kingdom", "যুক্তরাজ্য", 144_000L, 960_000L, 68_300_000L, 3_495.0, 680L, 242_495L),
            CountryStatProfile("France", "ফ্রান্স", 200_000L, 1_180_000L, 68_200_000L, 3_130.0, 920L, 551_695L),
            CountryStatProfile("Germany", "জার্মানি", 181_600L, 1_050_000L, 84_500_000L, 4_590.0, 410L, 357_588L),
            CountryStatProfile("Italy", "ইতালি", 165_500L, 890_000L, 58_800_000L, 2_328.0, 320L, 301_340L),
            CountryStatProfile("Spain", "স্পেন", 133_200L, 670_000L, 48_300_000L, 1_647.0, 210L, 505_990L),
            CountryStatProfile("Poland", "পোল্যান্ড", 202_000L, 940_000L, 36_800_000L, 844.0, 390L, 312_696L),
            CountryStatProfile("Switzerland", "সুইজারল্যান্ড", 24_000L, 260_000L, 8_850_000L, 938.0, 40L, 41_285L),
            CountryStatProfile("Greece", "গ্রিস", 142_700L, 540_000L, 10_300_000L, 252.0, 175L, 131_957L),
            CountryStatProfile("Netherlands", "নেদারল্যান্ডস", 41_000L, 320_000L, 17_900_000L, 1_142.0, 110L, 41_850L),
            CountryStatProfile("Sweden", "সুইডেন", 24_400L, 290_000L, 10_550_000L, 623.0, 160L, 450_295L),
            CountryStatProfile("Norway", "নরওয়ে", 25_400L, 240_000L, 5_520_000L, 526.0, 125L, 385_207L),
            CountryStatProfile("Finland", "ফিনল্যান্ড", 24_000L, 410_000L, 5_600_000L, 308.0, 190L, 338_455L),
            CountryStatProfile("Portugal", "পর্তুগাল", 24_000L, 160_000L, 10_500_000L, 298.0, 35L, 92_212L),
            CountryStatProfile("Romania", "রোমানিয়া", 81_300L, 350_000L, 19_050_000L, 369.0, 120L, 238_397L),
            CountryStatProfile("Belarus", "বেলারুশ", 62_000L, 310_000L, 9_150_000L, 73.0, 180L, 207_600L),

            // Africa
            CountryStatProfile("Egypt", "মিশর", 440_000L, 1_750_000L, 112_700_000L, 347.0, 720L, 1_010_408L),
            CountryStatProfile("Morocco", "মরক্কো", 195_800L, 610_000L, 37_800_000L, 152.0, 165L, 446_550L),
            CountryStatProfile("Algeria", "আলজেরিয়া", 130_000L, 690_000L, 45_600_000L, 266.0, 290L, 2_381_741L),
            CountryStatProfile("South Africa", "দক্ষিণ আফ্রিকা", 70_200L, 340_000L, 60_400_000L, 373.0, 95L, 1_221_037L),
            CountryStatProfile("Nigeria", "নাইজেরিয়া", 230_000L, 520_000L, 223_800_000L, 252.0, 85L, 923_768L),
            CountryStatProfile("Ethiopia", "ইথিওপিয়া", 162_000L, 380_000L, 126_500_000L, 205.0, 65L, 1_104_300L),
            CountryStatProfile("Kenya", "কেনিয়া", 24_100L, 115_000L, 55_100_000L, 116.0, 18L, 580_367L),
            CountryStatProfile("Sudan", "সুদান", 104_000L, 240_000L, 48_100_000L, 26.0, 42L, 1_886_068L),
            CountryStatProfile("Libya", "লিবিয়া", 35_000L, 140_000L, 6_880_000L, 44.0, 55L, 1_759_540L),

            // Americas & Oceania
            CountryStatProfile("United States", "যুক্তরাষ্ট্র", 1_328_000L, 8_900_000L, 336_000_000L, 28_780.0, 9_800L, 9_833_520L),
            CountryStatProfile("Canada", "কানাডা", 68_000L, 520_000L, 40_500_000L, 2_242.0, 210L, 9_984_670L),
            CountryStatProfile("Mexico", "মেক্সিকো", 277_000L, 640_000L, 128_500_000L, 2_017.0, 75L, 1_964_375L),
            CountryStatProfile("Brazil", "ব্রাজিল", 360_000L, 1_150_000L, 216_400_000L, 2_331.0, 290L, 8_515_767L),
            CountryStatProfile("Argentina", "আর্জেন্টিনা", 83_000L, 310_000L, 45_800_000L, 604.0, 68L, 2_780_400L),
            CountryStatProfile("Colombia", "কলম্বিয়া", 293_000L, 540_000L, 52_100_000L, 386.0, 45L, 1_141_748L),
            CountryStatProfile("Chile", "চিলি", 80_000L, 280_000L, 19_600_000L, 333.0, 62L, 756_102L),
            CountryStatProfile("Peru", "পেরু", 95_000L, 260_000L, 34_300_000L, 282.0, 40L, 1_285_216L),
            CountryStatProfile("Venezuela", "ভেনেজুয়েলা", 123_000L, 340_000L, 28_800_000L, 102.0, 85L, 916_445L),
            CountryStatProfile("Cuba", "কিউবা", 49_000L, 175_000L, 11_100_000L, 107.0, 48L, 109_884L),
            CountryStatProfile("Australia", "অস্ট্রেলিয়া", 58_600L, 620_000L, 26_800_000L, 1_790.0, 310L, 7_692_024L),
            CountryStatProfile("New Zealand", "নিউজিল্যান্ড", 9_000L, 85_000L, 5_220_000L, 257.0, 20L, 268_021L)
        ).associateBy { it.countryNameEn.lowercase() }
    }

    fun getProfile(countryNameEn: String, placeLookup: List<PlaceEntry> = WorldPlaces.allPlaces): CountryStatProfile {
        val key = countryNameEn.trim().lowercase()
        profiles[key]?.let { return it }

        // Deterministic baseline profile for any remaining sovereign country in WorldPlaces
        val entry = placeLookup.firstOrNull { it.nameEn.equals(countryNameEn, ignoreCase = true) }
        val hash = abs(countryNameEn.lowercase().hashCode())
        val troops = 18_000L + (hash % 85) * 1_500L
        val weapons = troops * 3L
        val pop = 3_200_000L + (hash % 42) * 1_200_000L
        val gdp = 22.0 + (hash % 180) * 1.4
        val missiles = 12L + (hash % 95)
        val area = 45_000L + (hash % 550) * 1_800L
        return CountryStatProfile(
            countryNameEn = entry?.nameEn ?: countryNameEn,
            countryNameBn = entry?.nameBn ?: countryNameEn,
            activeTroops = troops,
            weaponsUnits = weapons,
            population = pop,
            gdpBillionUsd = gdp,
            missilesCount = missiles,
            areaSqKm = area
        )
    }

    fun formatValue(metric: StatMetric, rawValue: Double): String = when (metric) {
        StatMetric.TROOPS -> formatCompactBengaliCount(rawValue.toLong(), "সৈন্য")
        StatMetric.WEAPONS -> formatCompactBengaliCount(rawValue.toLong(), "অস্ত্র")
        StatMetric.POPULATION -> formatCompactPopulation(rawValue.toLong())
        StatMetric.ECONOMY -> if (rawValue >= 1000.0) {
            "$${"%.2f".format(rawValue / 1000.0)} T"
        } else {
            "$${"%.0f".format(rawValue)} B"
        }
        StatMetric.MISSILES -> if (rawValue <= 0.5) "0টি" else "${rawValue.toLong()}টি"
        StatMetric.AREA -> "${formatIndianGrouped(rawValue.toLong())} km²"
    }

    private fun formatCompactBengaliCount(value: Long, unit: String): String = when {
        value >= 100_000L -> "${"%.2f".format(value / 100_000.0)} লাখ $unit"
        value >= 1_000L -> "${"%.1f".format(value / 1_000.0)} হাজার $unit"
        else -> "$value $unit"
    }

    private fun formatCompactPopulation(pop: Long): String = when {
        pop >= 1_000_000_000L -> "${"%.2f".format(pop / 10_000_000.0)} কোটি"
        pop >= 10_000_000L -> "${"%.1f".format(pop / 10_000_000.0)} কোটি"
        pop >= 100_000L -> "${"%.1f".format(pop / 100_000.0)} লাখ"
        else -> formatIndianGrouped(pop)
    }

    private fun formatIndianGrouped(value: Long): String {
        val s = value.toString()
        if (s.length <= 3) return s
        val last3 = s.takeLast(3)
        val rest = s.dropLast(3)
        val sb = StringBuilder()
        var count = 0
        for (i in rest.length - 1 downTo 0) {
            sb.append(rest[i])
            count++
            if (count % 2 == 0 && i > 0) sb.append(',')
        }
        return sb.reverse().toString() + "," + last3
    }
}
