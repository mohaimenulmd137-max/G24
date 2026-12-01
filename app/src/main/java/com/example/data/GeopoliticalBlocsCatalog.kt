package com.example.data

/**
 * 100% Offline Geopolitical Alliances, Economic Blocs & Regional Groupings Catalog.
 * Every member uses canonical WorldPlaces/WorldAtlasData names so every single country
 * polygon highlights cleanly without omitting any member.
 */
data class GeopoliticalBloc(
    val id: String,
    val displayNameEn: String,
    val displayNameBn: String,
    val defaultColorHex: Int,
    val keywords: List<String>,
    val members: List<String>,
    val requiresGroupKeyword: Boolean = false
)

object GeopoliticalBlocsCatalog {

    val allBlocs: List<GeopoliticalBloc> by lazy {
        val europeanCountries = WorldPlaces.allPlaces
            .filter { it.category == "Country" && it.country == "Europe" }
            .map { it.nameEn }
            .distinct()
        val africanCountries = WorldPlaces.allPlaces
            .filter { it.category == "Country" && it.country == "Africa" }
            .map { it.nameEn }
            .distinct()
        val southAmericanCountries = WorldPlaces.allPlaces
            .filter { it.category == "Country" && it.country == "South America" }
            .map { it.nameEn }
            .distinct()

        listOf(
            GeopoliticalBloc(
                id = "NATO",
                displayNameEn = "NATO",
                displayNameBn = "ন্যাটো (NATO)",
                defaultColorHex = 0xFF2979FF.toInt(),
                keywords = listOf(
                    "nato", "ন্যাটো", "ন্যাটোর", "নেটো", "নেটোর",
                    "নেতাদের", "নেতার", "নেতারা", "নাটো", "নাটোর", "নেটও", "ন্যাট"
                ),
                members = listOf(
                    "United States", "Canada", "United Kingdom", "France", "Germany", "Italy", "Spain",
                    "Portugal", "Netherlands", "Belgium", "Luxembourg", "Denmark", "Norway", "Iceland",
                    "Turkey", "Greece", "Poland", "Czechia", "Hungary", "Slovakia", "Slovenia",
                    "Croatia", "Albania", "Montenegro", "North Macedonia", "Bulgaria", "Romania",
                    "Estonia", "Latvia", "Lithuania", "Finland", "Sweden"
                )
            ),
            GeopoliticalBloc(
                id = "BRICS",
                displayNameEn = "BRICS+",
                displayNameBn = "ব্রিকস (BRICS)",
                defaultColorHex = 0xFFFF9100.toInt(),
                keywords = listOf("brics", "ব্রিকস", "ব্রিক্স", "বিকস", "ব্রিক", "ব্রীকস", "ব্রিকসের"),
                members = listOf(
                    "Brazil", "Russia", "India", "China", "South Africa",
                    "Egypt", "Ethiopia", "Iran", "UAE", "Indonesia", "Saudi Arabia"
                )
            ),
            GeopoliticalBloc(
                id = "EU",
                displayNameEn = "European Union",
                displayNameBn = "ইউরোপীয় ইউনিয়ন (EU)",
                defaultColorHex = 0xFF00B0FF.toInt(),
                keywords = listOf(
                    "european union", "ইউরোপীয় ইউনিয়ন", "ইউরোপীয় ইউনিয়ন", "ইউরোপিয়ান ইউনিয়ন",
                    "ইউরোপীয় জোট", "ইউরোপীয় জোট", "ইইউ"
                ),
                members = listOf(
                    "France", "Germany", "Italy", "Spain", "Portugal", "Netherlands", "Belgium",
                    "Luxembourg", "Ireland", "Denmark", "Sweden", "Finland", "Austria", "Poland",
                    "Czechia", "Slovakia", "Hungary", "Romania", "Bulgaria", "Greece", "Croatia",
                    "Slovenia", "Estonia", "Latvia", "Lithuania", "Cyprus", "Malta"
                )
            ),
            GeopoliticalBloc(
                id = "OIC",
                displayNameEn = "OIC / Muslim World",
                displayNameBn = "ওআইসি / মুসলিম বিশ্ব",
                defaultColorHex = 0xFF00E676.toInt(),
                keywords = listOf("oic", "ওআইসি", "ও আই সি", "মুসলিম বিশ্ব", "মুসলিম দেশ", "ইসলামিক জোট", "ইসলামি জোট"),
                members = listOf(
                    "Saudi Arabia", "Turkey", "Iran", "Egypt", "Pakistan", "Bangladesh", "Indonesia",
                    "Malaysia", "UAE", "Qatar", "Kuwait", "Oman", "Bahrain", "Iraq", "Syria",
                    "Jordan", "Lebanon", "Palestine", "Yemen", "Afghanistan", "Kazakhstan",
                    "Uzbekistan", "Turkmenistan", "Kyrgyzstan", "Tajikistan", "Azerbaijan",
                    "Morocco", "Algeria", "Tunisia", "Libya", "Sudan", "Nigeria", "Somalia",
                    "Senegal", "Mali", "Niger", "Chad", "Maldives", "Brunei"
                )
            ),
            GeopoliticalBloc(
                id = "ARAB_LEAGUE",
                displayNameEn = "Arab League",
                displayNameBn = "আরব লীগ",
                defaultColorHex = 0xFF10B981.toInt(),
                keywords = listOf("arab league", "আরব লীগ", "আরব লিগ", "আরব বিশ্ব", "আরব দেশ"),
                members = listOf(
                    "Saudi Arabia", "Egypt", "Iraq", "Syria", "Jordan", "Lebanon", "Palestine",
                    "UAE", "Qatar", "Kuwait", "Oman", "Bahrain", "Yemen", "Morocco", "Algeria",
                    "Tunisia", "Libya", "Sudan", "Somalia"
                )
            ),
            GeopoliticalBloc(
                id = "GCC",
                displayNameEn = "GCC",
                displayNameBn = "গালফ জোট (GCC)",
                defaultColorHex = 0xFFFFD600.toInt(),
                keywords = listOf("gcc", "জিসিসি", "গালফ", "উপসাগরীয়", "উপসাগরীয়"),
                members = listOf("Saudi Arabia", "UAE", "Qatar", "Kuwait", "Oman", "Bahrain")
            ),
            GeopoliticalBloc(
                id = "SAARC",
                displayNameEn = "SAARC",
                displayNameBn = "সার্ক (SAARC)",
                defaultColorHex = 0xFF00E5FF.toInt(),
                keywords = listOf("saarc", "সার্ক", "সার্কভুক্ত", "সার্কে"),
                members = listOf(
                    "Bangladesh", "India", "Pakistan", "Nepal", "Bhutan", "Sri Lanka", "Maldives", "Afghanistan"
                )
            ),
            GeopoliticalBloc(
                id = "ASEAN",
                displayNameEn = "ASEAN",
                displayNameBn = "আসিয়ান (ASEAN)",
                defaultColorHex = 0xFF38BDF8.toInt(),
                keywords = listOf("asean", "আসিয়ান", "আসিয়ান", "আসিয়ানভুক্ত"),
                members = listOf(
                    "Indonesia", "Malaysia", "Thailand", "Vietnam", "Philippines",
                    "Singapore", "Myanmar", "Cambodia", "Laos", "Brunei"
                )
            ),
            GeopoliticalBloc(
                id = "G7",
                displayNameEn = "G7",
                displayNameBn = "জি-৭ (G7)",
                defaultColorHex = 0xFF60A5FA.toInt(),
                keywords = listOf("g7", "g-7", "জি৭", "জি-৭", "জি সেভেন"),
                members = listOf(
                    "United States", "United Kingdom", "France", "Germany", "Italy", "Canada", "Japan"
                )
            ),
            GeopoliticalBloc(
                id = "G20",
                displayNameEn = "G20",
                displayNameBn = "জি-২০ (G20)",
                defaultColorHex = 0xFFA855F7.toInt(),
                keywords = listOf("g20", "g-20", "জি২০", "জি-২০", "জি টুয়েন্টি"),
                members = listOf(
                    "United States", "China", "India", "Russia", "Japan", "Germany", "United Kingdom",
                    "France", "Italy", "Canada", "Brazil", "Argentina", "Mexico", "Australia",
                    "South Korea", "Indonesia", "Saudi Arabia", "Turkey", "South Africa"
                )
            ),
            GeopoliticalBloc(
                id = "QUAD",
                displayNameEn = "QUAD",
                displayNameBn = "কোয়াড (QUAD)",
                defaultColorHex = 0xFF06B6D4.toInt(),
                keywords = listOf("quad", "কোয়াড", "কোয়াড", "কুয়াড", "কুয়াড"),
                members = listOf("United States", "Japan", "India", "Australia")
            ),
            GeopoliticalBloc(
                id = "SCO",
                displayNameEn = "SCO",
                displayNameBn = "এসসিও (SCO)",
                defaultColorHex = 0xFFEF4444.toInt(),
                keywords = listOf("sco", "এসসিও", "সাংহাই জোট", "সাংহাই সহযোগিতা"),
                members = listOf(
                    "China", "Russia", "India", "Pakistan", "Iran",
                    "Kazakhstan", "Uzbekistan", "Kyrgyzstan", "Tajikistan", "Belarus"
                )
            ),
            GeopoliticalBloc(
                id = "AUKUS",
                displayNameEn = "AUKUS",
                displayNameBn = "অকাস (AUKUS)",
                defaultColorHex = 0xFF3B82F6.toInt(),
                keywords = listOf("aukus", "অকাস"),
                members = listOf("Australia", "United Kingdom", "United States")
            ),
            GeopoliticalBloc(
                id = "MIDDLE_EAST",
                displayNameEn = "Middle East",
                displayNameBn = "মধ্যপ্রাচ্য",
                defaultColorHex = 0xFF00E676.toInt(),
                keywords = listOf("middle east", "মধ্যপ্রাচ্য", "মধ্য প্রাচ্য"),
                members = listOf(
                    "Saudi Arabia", "Iran", "Iraq", "Israel", "Palestine", "Jordan", "Lebanon",
                    "Syria", "Yemen", "UAE", "Qatar", "Kuwait", "Oman", "Bahrain", "Turkey", "Egypt"
                )
            ),
            GeopoliticalBloc(
                id = "SOUTH_ASIA",
                displayNameEn = "South Asia",
                displayNameBn = "দক্ষিণ এশিয়া",
                defaultColorHex = 0xFF00E5FF.toInt(),
                keywords = listOf("south asia", "দক্ষিণ এশিয়া", "দক্ষিণ এশিয়া", "ভারতীয় উপমহাদেশ", "উপমহাদেশ"),
                members = listOf(
                    "Bangladesh", "India", "Pakistan", "Nepal", "Bhutan", "Sri Lanka", "Maldives", "Afghanistan"
                )
            ),
            GeopoliticalBloc(
                id = "SOUTHEAST_ASIA",
                displayNameEn = "Southeast Asia",
                displayNameBn = "দক্ষিণ-পূর্ব এশিয়া",
                defaultColorHex = 0xFF22D3EE.toInt(),
                keywords = listOf("southeast asia", "দক্ষিণ-পূর্ব এশিয়া", "দক্ষিণ-পূর্ব এশিয়া", "দক্ষিণ পূর্ব এশিয়া"),
                members = listOf(
                    "Indonesia", "Malaysia", "Thailand", "Vietnam", "Philippines",
                    "Singapore", "Myanmar", "Cambodia", "Laos", "Brunei", "Timor-Leste"
                )
            ),
            GeopoliticalBloc(
                id = "EAST_ASIA",
                displayNameEn = "East Asia",
                displayNameBn = "পূর্ব এশিয়া",
                defaultColorHex = 0xFFFF4081.toInt(),
                keywords = listOf("east asia", "পূর্ব এশিয়া", "পূর্ব এশিয়া"),
                members = listOf("China", "Japan", "South Korea", "North Korea", "Taiwan", "Mongolia")
            ),
            GeopoliticalBloc(
                id = "CENTRAL_ASIA",
                displayNameEn = "Central Asia",
                displayNameBn = "মধ্য এশিয়া",
                defaultColorHex = 0xFFF59E0B.toInt(),
                keywords = listOf("central asia", "মধ্য এশিয়া", "মধ্য এশিয়া"),
                members = listOf("Kazakhstan", "Uzbekistan", "Turkmenistan", "Kyrgyzstan", "Tajikistan")
            ),
            GeopoliticalBloc(
                id = "NORDIC",
                displayNameEn = "Nordic Countries",
                displayNameBn = "নর্ডিক দেশগুলো",
                defaultColorHex = 0xFF38BDF8.toInt(),
                keywords = listOf("nordic", "scandinavia", "নর্ডিক", "স্ক্যান্ডিনেভিয়া", "স্ক্যান্ডিনেভিয়া"),
                members = listOf("Norway", "Sweden", "Finland", "Denmark", "Iceland")
            ),
            GeopoliticalBloc(
                id = "EUROPE_BLOC",
                displayNameEn = "All Europe",
                displayNameBn = "সমগ্র ইউরোপ",
                defaultColorHex = 0xFF3B82F6.toInt(),
                keywords = listOf("ইউরোপ", "europe"),
                members = europeanCountries,
                requiresGroupKeyword = true
            ),
            GeopoliticalBloc(
                id = "AFRICA_BLOC",
                displayNameEn = "All Africa",
                displayNameBn = "সমগ্র আফ্রিকা",
                defaultColorHex = 0xFF10B981.toInt(),
                keywords = listOf("আফ্রিকা", "africa"),
                members = africanCountries,
                requiresGroupKeyword = true
            ),
            GeopoliticalBloc(
                id = "SOUTH_AMERICA_BLOC",
                displayNameEn = "South America",
                displayNameBn = "দক্ষিণ আমেরিকা",
                defaultColorHex = 0xFFFBBF24.toInt(),
                keywords = listOf("দক্ষিণ আমেরিকা", "south america", "ল্যাটিন আমেরিকা", "latin america"),
                members = southAmericanCountries
            )
        )
    }

    private val groupIntentStems = listOf(
        "দেশগুলো", "দেশগুলি", "সব দেশ", "জোট", "জোটভুক্ত", "যোগবোধ", "ব্লক", "সদস্য", "অঞ্চল",
        "হাইলাইট", "মার্ক", "রঙ", "রং", "কালার", "বর্ডার", "countries", "members", "bloc", "alliance", "region"
    )

    private val genericAllianceStems = listOf(
        "জোটভুক্ত", "জোটের দেশ", "জোটের", "যোগবোধ তো", "যোগবোধ", "অ্যালায়েন্স", "অ্যালায়েন্স",
        "alliance countries", "bloc countries"
    )

    fun hasGenericAllianceIntent(lower: String): Boolean =
        genericAllianceStems.any { lower.contains(it) }

    fun findMatchingBlocs(lower: String): List<GeopoliticalBloc> {
        val hasGroupIntent = groupIntentStems.any { lower.contains(it) }
        return allBlocs.filter { bloc ->
            if (bloc.requiresGroupKeyword && !hasGroupIntent) return@filter false
            bloc.keywords.any { kw ->
                if (kw.all { it.code < 128 }) {
                    Regex("""(?<!\p{L})${Regex.escape(kw)}(?!\p{L})""").containsMatchIn(lower)
                } else {
                    lower.contains(kw)
                }
            }
        }
    }
}
