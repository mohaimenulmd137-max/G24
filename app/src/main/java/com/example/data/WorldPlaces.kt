package com.example.data

data class PlaceEntry(
    val nameEn: String,
    val nameBn: String,
    val country: String,
    val lat: Double,
    val lon: Double,
    val defaultZoom: Float,
    val category: String,
    val aliases: List<String> = emptyList()
)

/**
 * Self-contained Offline Global & Bangladesh Gazetteer.
 * Supports multilingual lookup (English, Bengali, Banglish) + fuzzy typo correction.
 */
object WorldPlaces {

    val allPlaces: List<PlaceEntry> = listOf(
        // === BANGLADESH (Major Cities, Divisions, Iconic Spots) ===
        PlaceEntry("Dhaka", "ঢাকা", "Bangladesh", 23.8103, 90.4125, 13f, "Capital", listOf("daka", "dhka", "dahka", "dacca", "ঢকা", "ডাকা")),
        PlaceEntry("Cox's Bazar", "কক্সবাজার", "Bangladesh", 21.4272, 92.0058, 13f, "Beach", listOf("coxs bazar", "coxbazar", "coksbajar", "cox bazar", "cox's", "কক্স", "কক্সবজার", "ককসবাজার")),
        PlaceEntry("Chattogram", "চট্টগ্রাম", "Bangladesh", 22.3569, 91.7832, 12.5f, "Port City", listOf("chittagong", "ctg", "chattagram", "চট্টগ্রাম", "চিটাগাং", "চিটাগং")),
        PlaceEntry("Sylhet", "সিলেট", "Bangladesh", 24.8949, 91.8687, 13f, "Nature", listOf("sylet", "silhet", "shylet", "সিলেট", "শিলেট")),
        PlaceEntry("Saint Martin's Island", "সেন্ট মার্টিন", "Bangladesh", 20.6237, 92.3234, 16f, "Island", listOf("saint martin", "st martin", "sent martin", "narikel jinjira", "সেন্টমার্টিন", "সেন্ট মার্টিন্স")),
        PlaceEntry("Sundarbans", "সুন্দরবন", "Bangladesh", 21.9497, 89.1833, 12f, "Forest", listOf("sundorbon", "sundarban", "shundorbon", "সুন্দরবন", "সুন্দারবন")),
        PlaceEntry("Bandarban", "বান্দরবান", "Bangladesh", 22.1953, 92.2184, 13f, "Hills", listOf("bandorban", "bandarbon", "nilgiri", "বান্দরবন")),
        PlaceEntry("Sajek Valley", "সাজেক ভ্যালি", "Bangladesh", 23.3818, 92.2938, 15f, "Hills", listOf("sajek", "sajk", "sajek vally", "সাজেক")),
        PlaceEntry("Rangamati", "রাঙ্গামাটি", "Bangladesh", 22.7324, 92.2985, 13f, "Lake", listOf("rangamti", "rongamati", "kaptai", "রাঙামাটি")),
        PlaceEntry("Khagrachari", "খাগড়াছড়ি", "Bangladesh", 23.1193, 91.9847, 13f, "Hills", listOf("khagrachori", "খাগড়াছড়ি")),
        PlaceEntry("Kuakata", "কুয়াকাটা", "Bangladesh", 21.8170, 90.1190, 14f, "Beach", listOf("kuakata", "kuyakata", "কুয়াকাটা")),
        PlaceEntry("Rajshahi", "রাজশাহী", "Bangladesh", 24.3745, 88.6042, 13f, "City", listOf("rajshai", "rajshahy", "রাজশাহি")),
        PlaceEntry("Khulna", "খুলনা", "Bangladesh", 22.8456, 89.5403, 13f, "City", listOf("kulna", "khulnaa", "খূলনা")),
        PlaceEntry("Barishal", "বরিশাল", "Bangladesh", 22.7010, 90.3535, 13f, "River City", listOf("barisal", "borishal", "বরিশাল")),
        PlaceEntry("Rangpur", "রংপুর", "Bangladesh", 25.7439, 89.2752, 13f, "City", listOf("rongpur", "রঙপুর")),
        PlaceEntry("Mymensingh", "ময়মনসিংহ", "Bangladesh", 24.7471, 90.4203, 13f, "City", listOf("mymensing", "moymonsingho", "ময়মনসিংহ")),
        PlaceEntry("Cumilla", "কুমিল্লা", "Bangladesh", 23.4607, 91.1809, 13f, "City", listOf("comilla", "kumilla", "কুমিল্লা")),
        PlaceEntry("Bogura", "বগুড়া", "Bangladesh", 24.8481, 89.3730, 13f, "City", listOf("bogra", "বগুড়া")),
        PlaceEntry("Dinajpur", "দিনাজপুর", "Bangladesh", 25.6279, 88.6332, 13f, "City", listOf("dinajpor", "দিনাজপুর")),
        PlaceEntry("Padma Bridge", "পদ্মা সেতু", "Bangladesh", 23.4461, 90.2625, 14.5f, "Landmark", listOf("padma setu", "mawa", "পদ্মা ব্রিজ")),
        PlaceEntry("Tanguar Haor", "টাঙ্গুয়ার হাওর", "Bangladesh", 25.1380, 91.0730, 13.5f, "Nature", listOf("tanguar", "sunamganj", "সুনামগঞ্জ")),
        PlaceEntry("Sreemangal", "শ্রীমঙ্গল", "Bangladesh", 24.3065, 91.7296, 14f, "Tea Valley", listOf("srimangal", "sreemongol", "শ্রীমঙ্গল")),
        PlaceEntry("Paharpur", "পাহাড়পুর", "Bangladesh", 25.0310, 88.9767, 15f, "Heritage", listOf("paharpur", "naogaon")),
        PlaceEntry("Gazipur", "গাজীপুর", "Bangladesh", 24.0023, 90.4264, 13f, "City", listOf("gajipur", "গাজিপুর")),
        PlaceEntry("Narayanganj", "নারায়ণগঞ্জ", "Bangladesh", 23.6238, 90.5000, 13.5f, "City", listOf("narayangonj", "নারায়নগঞ্জ")),
        PlaceEntry("Jashore", "যশোর", "Bangladesh", 23.1634, 89.2182, 13f, "City", listOf("jessore", "jossore", "যশোর")),
        PlaceEntry("Tangail", "টাঙ্গাইল", "Bangladesh", 24.2513, 89.9167, 13f, "City", listOf("tangil", "টাঙ্গাইল")),
        PlaceEntry("Pabna", "পাবনা", "Bangladesh", 24.0064, 89.2372, 13f, "City", listOf("pabna")),
        PlaceEntry("Noakhali", "নোয়াখালী", "Bangladesh", 22.8696, 91.0994, 13f, "City", listOf("noakali", "নোয়াখালী")),
        PlaceEntry("Feni", "ফেনী", "Bangladesh", 23.0159, 91.3976, 13.5f, "City", listOf("feni")),
        PlaceEntry("Kushtia", "কুষ্টিয়া", "Bangladesh", 23.9013, 89.1205, 13f, "City", listOf("kustia", "কুষ্টিয়া")),
        PlaceEntry("Jaflong", "জাফলং", "Bangladesh", 25.1633, 92.0175, 14.5f, "Nature", listOf("jaflong", "Sylhet border")),
        PlaceEntry("Ratargul", "রাতারগুল", "Bangladesh", 25.0020, 91.9280, 14.5f, "Swamp Forest", listOf("ratargul", "swamp")),
        PlaceEntry("Nilgiri", "নীলগিরি", "Bangladesh", 21.9114, 92.3239, 14.5f, "Mountains", listOf("nilgiri", "নীলগিরি পাহাড়")),
        PlaceEntry("Sonargaon", "সোনারগাঁও", "Bangladesh", 23.6447, 90.5988, 15f, "Heritage", listOf("panam city", "পানাম নগর")),
        PlaceEntry("Bagerhat", "বাগেরহাট", "Bangladesh", 22.6516, 89.7859, 13.5f, "Heritage", listOf("shat gombuj", "ষাট গম্বুজ")),
        PlaceEntry("Satkhira", "সাতক্ষীরা", "Bangladesh", 22.7185, 89.0705, 13f, "City", listOf("satkhira")),
        PlaceEntry("Brahmanbaria", "ব্রাহ্মণবাড়িয়া", "Bangladesh", 23.9571, 91.1119, 13f, "City", listOf("bbaria", "ব্রাহ্মণবাড়িয়া")),
        PlaceEntry("Chandpur", "চাঁদপুর", "Bangladesh", 23.2333, 90.6500, 13.5f, "River Port", listOf("chandpur", "ilish")),
        PlaceEntry("Jamalpur", "জামালপুর", "Bangladesh", 24.9375, 89.9378, 13f, "City", listOf("jamalpur")),
        PlaceEntry("Moulvibazar", "মৌলভীবাজার", "Bangladesh", 24.4829, 91.7774, 13f, "Tea Valley", listOf("moulovibazar")),
        PlaceEntry("Habiganj", "হবিগঞ্জ", "Bangladesh", 24.3749, 91.4155, 13f, "City", listOf("hobigonj")),
        PlaceEntry("Panchagarh", "পঞ্চগড়", "Bangladesh", 26.3411, 88.5542, 13f, "Northern Tip", listOf("tetulia", "তেঁতুলিয়া")),
        PlaceEntry("Savar", "সাভার", "Bangladesh", 23.8583, 90.2667, 14f, "Memorial", listOf("smriti soudho", "স্মৃতিসৌধ")),
        PlaceEntry("Hazrat Shahjalal Airport", "শাহজালাল বিমানবন্দর", "Bangladesh", 23.8433, 90.3978, 15f, "Airport", listOf("dhaka airport", "hsia", "dac")),

        // === SOUTH ASIA ===
        PlaceEntry("Kolkata", "কলকাতা", "India", 22.5726, 88.3639, 12.5f, "MegaCity", listOf("calcutta", "kolkataa", "কলিকাতা")),
        PlaceEntry("New Delhi", "নতুন দিল্লি", "India", 28.6139, 77.2090, 12f, "Capital", listOf("delhi", "dilli", "দিল্লি")),
        PlaceEntry("Mumbai", "মুম্বাই", "India", 19.0760, 72.8777, 12f, "MegaCity", listOf("bombay", "mumbay", "মুম্বই")),
        PlaceEntry("Taj Mahal", "তাজমহল", "India", 27.1751, 78.0421, 15f, "Landmark", listOf("agra", "tajmahal", "আগ্রা")),
        PlaceEntry("Bengaluru", "বেঙ্গালুরু", "India", 12.9716, 77.5946, 12f, "Tech Hub", listOf("bangalore")),
        PlaceEntry("Darjeeling", "দার্জিলিং", "India", 27.0410, 88.2663, 14f, "Hills", listOf("darjiling")),
        PlaceEntry("Kashmir", "কাশ্মীর", "India", 34.0837, 74.7973, 11f, "Valley", listOf("srinagar", "শ্রীনগর")),
        PlaceEntry("Kathmandu", "কাঠমান্ডু", "Nepal", 27.7172, 85.3240, 12.5f, "Capital", listOf("kathmandu")),
        PlaceEntry("Mount Everest", "মাউন্ট এভারেস্ট", "Nepal/Tibet", 27.9881, 86.9250, 14f, "Mountain", listOf("everest", "sagarmatha", "এভারেস্ট")),
        PlaceEntry("Thimphu", "থিম্পু", "Bhutan", 27.4728, 89.6393, 13f, "Capital", listOf("thimphu")),
        PlaceEntry("Colombo", "কলম্বো", "Sri Lanka", 6.9271, 79.8612, 12.5f, "Capital", listOf("colombo")),
        PlaceEntry("Malé", "মালে", "Maldives", 4.1755, 73.5093, 14f, "Island", listOf("maldives", "male", "মালদ্বীপ")),
        PlaceEntry("Karachi", "করাচি", "Pakistan", 24.8607, 67.0011, 12f, "MegaCity", listOf("karaci")),
        PlaceEntry("Lahore", "লাহোর", "Pakistan", 31.5204, 74.3587, 12f, "City", listOf("lahor")),
        PlaceEntry("Islamabad", "ইসলামাবাদ", "Pakistan", 33.6844, 73.0479, 12.5f, "Capital", listOf("islamabad")),

        // === MIDDLE EAST ===
        PlaceEntry("Makkah", "মক্কা", "Saudi Arabia", 21.4225, 39.8262, 14f, "Sacred", listOf("mecca", "makka", "মক্কা শরীফ")),
        PlaceEntry("Madinah", "মদিনা", "Saudi Arabia", 24.4672, 39.6112, 14f, "Sacred", listOf("medina", "madina", "মদীনা")),
        PlaceEntry("Riyadh", "রিয়াদ", "Saudi Arabia", 24.7136, 46.6753, 12f, "Capital", listOf("riyad")),
        PlaceEntry("Dubai", "দুবাই", "UAE", 25.2048, 55.2708, 12.5f, "MegaCity", listOf("dubi", "burj khalifa", "দুবাই")),
        PlaceEntry("Abu Dhabi", "আবুধাবি", "UAE", 24.4539, 54.3773, 12.5f, "Capital", listOf("abudhabi", "আবু ধাবি")),
        PlaceEntry("Doha", "দোহা", "Qatar", 25.2854, 51.5310, 12.5f, "Capital", listOf("doha")),
        PlaceEntry("Muscat", "মাস্কাট", "Oman", 23.5880, 58.3829, 12.5f, "Capital", listOf("muscat")),
        PlaceEntry("Kuwait City", "কুয়েত সিটি", "Kuwait", 29.3759, 47.9774, 12.5f, "Capital", listOf("kuwait city")),
        PlaceEntry("Istanbul", "ইস্তাম্বুল", "Turkey", 41.0082, 28.9784, 12f, "MegaCity", listOf("istanbul", "constantinople")),
        PlaceEntry("Ankara", "আঙ্কারা", "Turkey", 39.9334, 32.8597, 12f, "Capital", listOf("ankara")),
        PlaceEntry("Jerusalem", "জেরুজালেম", "Levant", 31.7683, 35.2137, 13.5f, "Historic", listOf("al quds", "jerusalem")),
        PlaceEntry("Petra", "পেত্রা", "Jordan", 30.3285, 35.4444, 14.5f, "Landmark", listOf("petra")),
        PlaceEntry("Tehran", "তেহরান", "Iran", 35.6892, 51.3890, 12f, "Capital", listOf("tehran")),
        PlaceEntry("Baghdad", "বাগদাদ", "Iraq", 33.3152, 44.3661, 12f, "Capital", listOf("baghdad")),

        // === EAST & SOUTHEAST ASIA ===
        PlaceEntry("Tokyo", "টোকিও", "Japan", 35.6762, 139.6503, 12f, "MegaCity", listOf("tokiyo", "toko", "tokio")),
        PlaceEntry("Mount Fuji", "মাউন্ট ফুজি", "Japan", 35.3606, 138.7274, 14f, "Mountain", listOf("fuji", "ফুজি")),
        PlaceEntry("Kyoto", "কিয়োটো", "Japan", 35.0116, 135.7681, 13f, "Heritage", listOf("kioto")),
        PlaceEntry("Osaka", "ওসাকা", "Japan", 34.6937, 135.5023, 12.5f, "City", listOf("osaka")),
        PlaceEntry("Seoul", "সিউল", "South Korea", 37.5665, 126.9780, 12f, "Capital", listOf("seoul")),
        PlaceEntry("Beijing", "বেইজিং", "China", 39.9042, 116.4074, 11.5f, "Capital", listOf("peking")),
        PlaceEntry("Shanghai", "সাংহাই", "China", 31.2304, 121.4737, 12f, "MegaCity", listOf("shanghai", "সাংহাই")),
        PlaceEntry("Great Wall", "মহাপ্রাচীর", "China", 40.4319, 116.5704, 14f, "Landmark", listOf("great wall of china")),
        PlaceEntry("Hong Kong", "হংকং", "China", 22.3193, 114.1694, 13f, "MegaCity", listOf("hongkong")),
        PlaceEntry("Taipei", "তাইপে", "Taiwan", 25.0330, 121.5654, 12.5f, "Capital", listOf("taipei")),
        PlaceEntry("Singapore", "সিঙ্গাপুর", "Singapore", 1.3521, 103.8198, 13.5f, "Country", listOf("singapur", "singapure", "সিঙ্গাপুর")),
        PlaceEntry("Kuala Lumpur", "কুয়ালালামপুর", "Malaysia", 3.1390, 101.6869, 12.5f, "Capital", listOf("kl", "কুয়ালালামপুর")),
        PlaceEntry("Bangkok", "ব্যাংকক", "Thailand", 13.7563, 100.5018, 12f, "Capital", listOf("bankok")),
        PlaceEntry("Phuket", "ফুকেট", "Thailand", 7.8804, 98.3923, 13f, "Island", listOf("phuket")),
        PlaceEntry("Jakarta", "জাকার্তা", "Indonesia", -6.2088, 106.8456, 12f, "Capital", listOf("jakarta")),
        PlaceEntry("Bali", "বালি", "Indonesia", -8.3405, 115.0920, 12.5f, "Island", listOf("bali", "denpasar")),
        PlaceEntry("Hanoi", "হ্যানয়", "Vietnam", 21.0278, 105.8342, 12.5f, "Capital", listOf("hanoi")),
        PlaceEntry("Ho Chi Minh City", "হো চি মিন সিটি", "Vietnam", 10.8231, 106.6297, 12.5f, "MegaCity", listOf("saigon")),
        PlaceEntry("Manila", "ম্যানিলা", "Philippines", 14.5995, 120.9842, 12.5f, "Capital", listOf("manila")),

        // === EUROPE ===
        PlaceEntry("London", "লন্ডন", "United Kingdom", 51.5074, -0.1278, 12f, "Capital", listOf("londn", "landon")),
        PlaceEntry("Paris", "প্যারিস", "France", 48.8566, 2.3522, 12.5f, "Capital", listOf("pari", "eiffel tower")),
        PlaceEntry("Rome", "রোম", "Italy", 41.9028, 12.4964, 12.5f, "Capital", listOf("roma", "colosseum")),
        PlaceEntry("Venice", "ভেনিস", "Italy", 45.4408, 12.3155, 13.5f, "Historic", listOf("venice")),
        PlaceEntry("Milan", "মিলান", "Italy", 45.4642, 9.1900, 12.5f, "City", listOf("milano")),
        PlaceEntry("Berlin", "বার্লিন", "Germany", 52.5200, 13.4050, 12f, "Capital", listOf("berlin")),
        PlaceEntry("Munich", "মিউনিখ", "Germany", 48.1351, 11.5820, 12.5f, "City", listOf("munchen")),
        PlaceEntry("Madrid", "মাদ্রিদ", "Spain", 40.4168, -3.7038, 12f, "Capital", listOf("madrid")),
        PlaceEntry("Barcelona", "বার্সেলোনা", "Spain", 41.3874, 2.1686, 12.5f, "City", listOf("barca", "barselona")),
        PlaceEntry("Lisbon", "লিসবন", "Portugal", 38.7223, -9.1393, 12.5f, "Capital", listOf("lisbon")),
        PlaceEntry("Amsterdam", "আমস্টারডাম", "Netherlands", 52.3676, 4.9041, 13f, "Capital", listOf("amsterdam")),
        PlaceEntry("Zurich", "জুরিখ", "Switzerland", 47.3769, 8.5417, 13f, "City", listOf("zurich")),
        PlaceEntry("Swiss Alps", "সুইস আল্পস", "Switzerland", 46.5775, 7.9822, 13.5f, "Mountain", listOf("alps", "interlaken", "zermatt")),
        PlaceEntry("Vienna", "ভিয়েনা", "Austria", 48.2082, 16.3738, 12.5f, "Capital", listOf("vienna")),
        PlaceEntry("Prague", "প্রাগ", "Czechia", 50.0755, 14.4378, 13f, "Capital", listOf("praha")),
        PlaceEntry("Athens", "এথেন্স", "Greece", 37.9838, 23.7275, 12.5f, "Capital", listOf("athens")),
        PlaceEntry("Santorini", "সান্তোরিনি", "Greece", 36.3932, 25.4615, 14f, "Island", listOf("santorini")),
        PlaceEntry("Stockholm", "স্টকহোম", "Sweden", 59.3293, 18.0686, 12.5f, "Capital", listOf("stockholm")),
        PlaceEntry("Oslo", "অসলো", "Norway", 59.9139, 10.7522, 12.5f, "Capital", listOf("oslo")),
        PlaceEntry("Reykjavik", "রেইকিয়াভিক", "Iceland", 64.1466, -21.9426, 12.5f, "Capital", listOf("reykjavik")),
        PlaceEntry("Moscow", "মস্কো", "Russia", 55.7558, 37.6173, 11.5f, "Capital", listOf("moscow")),

        // === AFRICA ===
        PlaceEntry("Cairo", "কায়রো", "Egypt", 30.0444, 31.2357, 12f, "Capital", listOf("cairo", "কায়রো")),
        PlaceEntry("Pyramids of Giza", "গিজার পিরামিড", "Egypt", 29.9792, 31.1342, 15f, "Landmark", listOf("giza", "pyramid", "পিরামিড")),
        PlaceEntry("Casablanca", "কাসাব্লাঙ্কা", "Morocco", 33.5731, -7.5898, 12.5f, "City", listOf("casablanca")),
        PlaceEntry("Nairobi", "নাইরোবি", "Kenya", -1.2921, 36.8219, 12f, "Capital", listOf("nairobi")),
        PlaceEntry("Cape Town", "কেপ টাউন", "South Africa", -33.9249, 18.4241, 12.5f, "City", listOf("capetown")),
        PlaceEntry("Lagos", "লাগোস", "Nigeria", 6.5244, 3.3792, 12f, "MegaCity", listOf("lagos")),
        PlaceEntry("Addis Ababa", "আদ্দিস আবাবা", "Ethiopia", 9.0320, 38.7469, 12f, "Capital", listOf("addis ababa")),

        // === AMERICAS ===
        PlaceEntry("New York", "নিউ ইয়র্ক", "USA", 40.7128, -74.0060, 12f, "MegaCity", listOf("newyork", "ny", "nyc", "manhattan", "নিউইয়র্ক")),
        PlaceEntry("Washington D.C.", "ওয়াশিংটন ডিসি", "USA", 38.9072, -77.0369, 12.5f, "Capital", listOf("washington", "dc")),
        PlaceEntry("Los Angeles", "লস অ্যাঞ্জেলেস", "USA", 34.0522, -118.2437, 12f, "MegaCity", listOf("la", "hollywood")),
        PlaceEntry("San Francisco", "সান ফ্রান্সিসকো", "USA", 37.7749, -122.4194, 12.5f, "City", listOf("sf", "silicon valley")),
        PlaceEntry("Miami", "মায়ামি", "USA", 25.7617, -80.1918, 12.5f, "Coastal", listOf("miami")),
        PlaceEntry("Chicago", "শিকাগো", "USA", 41.8781, -87.6298, 12f, "City", listOf("chicago")),
        PlaceEntry("Toronto", "টরন্টো", "Canada", 43.6532, -79.3832, 12f, "City", listOf("toronto")),
        PlaceEntry("Vancouver", "ভ্যাঙ্কুভার", "Canada", 49.2827, -123.1207, 12.5f, "Coastal", listOf("vancouver")),
        PlaceEntry("Mexico City", "মেক্সিকো সিটি", "Mexico", 19.4326, -99.1332, 12f, "Capital", listOf("mexico city")),
        PlaceEntry("Rio de Janeiro", "রিও ডি জেনেইরো", "Brazil", -22.9068, -43.1729, 12.5f, "Coastal", listOf("rio")),
        PlaceEntry("São Paulo", "সাও পাওলো", "Brazil", -23.5505, -46.6333, 12f, "MegaCity", listOf("sao paulo")),
        PlaceEntry("Buenos Aires", "বুয়েনস আইরেস", "Argentina", -34.6037, -58.3816, 12f, "Capital", listOf("buenos aires")),
        PlaceEntry("Machu Picchu", "মাচু পিচু", "Peru", -13.1631, -72.5450, 15f, "Landmark", listOf("machu picchu")),

        // === OCEANIA ===
        PlaceEntry("Sydney", "সিডনি", "Australia", -33.8688, 151.2093, 12.5f, "Coastal", listOf("sidney", "সিডনী")),
        PlaceEntry("Melbourne", "মেলবোর্ন", "Australia", -37.8136, 144.9631, 12.5f, "City", listOf("melborn")),
        PlaceEntry("Auckland", "অকল্যান্ড", "New Zealand", -36.8485, 174.7633, 12.5f, "Coastal", listOf("auckland")),
        PlaceEntry("Queenstown", "কুইন্সটাউন", "New Zealand", -45.0312, 168.6626, 14f, "Mountains", listOf("queenstown")),

        // === COUNTRIES (All 36 Highlightable Polygons) ===
        PlaceEntry("Bangladesh", "বাংলাদেশ", "South Asia", 23.6850, 90.3563, 6.8f, "Country", listOf("bd", "bangla", "বাংলাদেশ", "বাংলা দেশ")),
        PlaceEntry("India", "ভারত", "South Asia", 22.5, 79.0, 4.5f, "Country", listOf("india", "bharat", "ভারত", "ইন্ডিয়া", "ইন্ডিয়া")),
        PlaceEntry("Pakistan", "পাকিস্তান", "South Asia", 30.3753, 69.3451, 5.2f, "Country", listOf("pakistan", "পাকিস্তান")),
        PlaceEntry("Nepal", "নেপাল", "South Asia", 28.3949, 84.1240, 6.5f, "Country", listOf("nepal", "নেপাল")),
        PlaceEntry("Bhutan", "ভুটান", "South Asia", 27.5142, 90.4336, 7.5f, "Country", listOf("bhutan", "ভুটান")),
        PlaceEntry("Sri Lanka", "শ্রীলঙ্কা", "South Asia", 7.8731, 80.7718, 6.8f, "Country", listOf("sri lanka", "শ্রীলঙ্কা", "শ্রী লঙ্কা")),
        PlaceEntry("Myanmar", "মিয়ানমার", "Southeast Asia", 21.9162, 95.9560, 5.3f, "Country", listOf("myanmar", "burma", "মিয়ানমার", "বার্মা")),
        PlaceEntry("China", "চীন", "East Asia", 35.8617, 104.1954, 4.0f, "Country", listOf("china", "চীন", "চায়না", "চায়না")),
        PlaceEntry("Japan", "জাপান", "East Asia", 36.2048, 138.2529, 5.3f, "Country", listOf("japan", "জাপান")),
        PlaceEntry("South Korea", "দক্ষিণ কোরিয়া", "East Asia", 35.9078, 127.7669, 6.3f, "Country", listOf("korea", "south korea", "কোরিয়া", "কোরিয়া", "কুরিয়া", "কুরিয়া", "কুরিয়ার", "কোরিয়ার", "সাউথ কোরিয়া", "সাউথ কোরিয়া")),
        PlaceEntry("Thailand", "থাইল্যান্ড", "Southeast Asia", 15.8700, 100.9925, 5.5f, "Country", listOf("thailand", "থাইল্যান্ড")),
        PlaceEntry("Malaysia", "মালয়েশিয়া", "Southeast Asia", 4.2105, 101.9758, 5.8f, "Country", listOf("malaysia", "মালয়েশিয়া", "মালয়েশিয়া")),
        PlaceEntry("Indonesia", "ইন্দোনেশিয়া", "Southeast Asia", -2.5489, 118.0149, 4.2f, "Country", listOf("indonesia", "ইন্দোনেশিয়া")),
        PlaceEntry("Vietnam", "ভিয়েতনাম", "Southeast Asia", 14.0583, 108.2772, 5.5f, "Country", listOf("vietnam", "ভিয়েতনাম")),
        PlaceEntry("Saudi Arabia", "সৌদি আরব", "Middle East", 23.8859, 45.0792, 5.2f, "Country", listOf("saudi", "ksa", "সৌদি আরব", "সৌদি")),
        PlaceEntry("UAE", "সংযুক্ত আরব আমিরাত", "Middle East", 23.4241, 53.8478, 6.5f, "Country", listOf("uae", "emirates", "আমিরাত", "আরব আমিরাত")),
        PlaceEntry("Qatar", "কাতার", "Middle East", 25.3548, 51.1839, 8.0f, "Country", listOf("qatar", "কাতার")),
        PlaceEntry("Oman", "ওমান", "Middle East", 21.4735, 55.9754, 5.8f, "Country", listOf("oman", "ওমান")),
        PlaceEntry("Iran", "ইরান", "Middle East", 32.4279, 53.6880, 5.0f, "Country", listOf("iran", "ইরান")),
        PlaceEntry("Turkey", "তুরস্ক", "Eurasia", 38.9637, 35.2433, 5.6f, "Country", listOf("turkey", "turkiye", "তুরস্ক", "টার্কি")),
        PlaceEntry("Egypt", "মিশর", "Africa", 26.8206, 30.8025, 5.6f, "Country", listOf("egypt", "মিশর", "ইজিপ্ট")),
        PlaceEntry("Morocco", "মরক্কো", "Africa", 31.7917, -7.0926, 5.6f, "Country", listOf("morocco", "মরক্কো")),
        PlaceEntry("South Africa", "দক্ষিণ আফ্রিকা", "Africa", -30.5595, 22.9375, 5.0f, "Country", listOf("south africa", "দক্ষিণ আফ্রিকা")),
        PlaceEntry("United Kingdom", "যুক্তরাজ্য", "Europe", 54.5, -2.5, 5.6f, "Country", listOf("britain", "england", "uk", "যুক্তরাজ্য", "ইংল্যান্ড", "ব্রিটেন")),
        PlaceEntry("France", "ফ্রান্স", "Europe", 46.2276, 2.2137, 5.6f, "Country", listOf("france", "ফ্রান্স")),
        PlaceEntry("Germany", "জার্মানি", "Europe", 51.1657, 10.4515, 5.6f, "Country", listOf("germany", "জার্মানি", "জার্মান")),
        PlaceEntry("Italy", "ইতালি", "Europe", 41.8719, 12.5674, 5.5f, "Country", listOf("italy", "ইতালি", "ইটালি")),
        PlaceEntry("Spain", "স্পেন", "Europe", 40.4637, -3.7492, 5.5f, "Country", listOf("spain", "স্পেন")),
        PlaceEntry("Switzerland", "সুইজারল্যান্ড", "Europe", 46.8182, 8.2275, 7.2f, "Country", listOf("switzerland", "swiss", "সুইজারল্যান্ড")),
        PlaceEntry("Greece", "গ্রিস", "Europe", 39.0742, 21.8243, 6.0f, "Country", listOf("greece", "গ্রিস")),
        PlaceEntry("Russia", "রাশিয়া", "Eurasia", 61.5240, 105.3188, 3.0f, "Country", listOf("russia", "রাশিয়া")),
        PlaceEntry("Ukraine", "ইউক্রেন", "Europe", 48.3794, 31.1656, 5.5f, "Country", listOf("ukraine", "ইউক্রেন")),
        PlaceEntry("United States", "যুক্তরাষ্ট্র", "North America", 39.8, -98.5, 3.8f, "Country", listOf("usa", "america", "যুক্তরাষ্ট্র", "আমেরিকা", "ইউএসএ", "যুক্ত রাষ্ট্র")),
        PlaceEntry("Canada", "কানাডা", "North America", 56.1304, -106.3468, 3.5f, "Country", listOf("canada", "কানাডা")),
        PlaceEntry("Brazil", "ব্রাজিল", "South America", -14.2350, -51.9253, 4.0f, "Country", listOf("brazil", "ব্রাজিল")),
        PlaceEntry("Australia", "অস্ট্রেলিয়া", "Oceania", -25.2744, 133.7751, 4.2f, "Country", listOf("australia", "অস্ট্রেলিয়া")),
        PlaceEntry("New Zealand", "নিউজিল্যান্ড", "Oceania", -40.9006, 174.8860, 5.2f, "Country", listOf("new zealand", "নিউজিল্যান্ড")),
        // === EXTENDED GLOBAL COUNTRIES (All Sovereign Countries Support Underlines!) ===
        PlaceEntry("Afghanistan", "আফগানিস্তান", "South Asia", 33.9391, 67.7100, 5.5f, "Country", listOf("afghanistan", "afganistan", "কাবুল", "আফগান", "আফগানিস্তানে")),
        PlaceEntry("Maldives", "মালদ্বীপ", "South Asia", 3.2028, 73.2207, 6.2f, "Country", listOf("maldives", "মালদ্বীপ")),
        PlaceEntry("Kazakhstan", "কাজাখস্তান", "Central Asia", 48.0196, 66.9237, 4.0f, "Country", listOf("kazakhstan", "কাজাখস্তান")),
        PlaceEntry("Uzbekistan", "উজবেকিস্তান", "Central Asia", 41.3775, 64.5853, 5.2f, "Country", listOf("uzbekistan", "উজবেকিস্তান")),
        PlaceEntry("Turkmenistan", "তুর্কমেনিস্তান", "Central Asia", 38.9697, 59.5563, 5.4f, "Country", listOf("turkmenistan", "তুর্কমেনিস্তান")),
        PlaceEntry("Kyrgyzstan", "কিরগিজস্তান", "Central Asia", 41.2044, 74.7661, 6.0f, "Country", listOf("kyrgyzstan", "কিরগিজস্তান")),
        PlaceEntry("Tajikistan", "তাজিকিস্তান", "Central Asia", 38.8610, 71.2761, 6.2f, "Country", listOf("tajikistan", "তাজিকিস্তান")),
        PlaceEntry("Mongolia", "মঙ্গোলিয়া", "East Asia", 46.8625, 103.8467, 4.5f, "Country", listOf("mongolia", "মঙ্গোলিয়া", "মঙ্গোলিয়া")),
        PlaceEntry("North Korea", "উত্তর কোরিয়া", "East Asia", 40.3399, 127.5101, 6.0f, "Country", listOf("north korea", "dprk", "উত্তর কোরিয়া")),
        PlaceEntry("Taiwan", "তাইওয়ান", "East Asia", 23.6978, 120.9605, 6.8f, "Country", listOf("taiwan", "তাইওয়ান")),
        PlaceEntry("Philippines", "ফিলিপাইন", "Southeast Asia", 12.8797, 121.7740, 5.2f, "Country", listOf("philippines", "ফিলিপাইন")),
        PlaceEntry("Cambodia", "কম্বোডিয়া", "Southeast Asia", 12.5657, 104.9910, 6.2f, "Country", listOf("cambodia", "কম্বোডিয়া")),
        PlaceEntry("Laos", "লাওস", "Southeast Asia", 19.8563, 102.4955, 5.8f, "Country", listOf("laos", "লাওস")),
        PlaceEntry("Brunei", "ব্রুনাই", "Southeast Asia", 4.5353, 114.7277, 8.2f, "Country", listOf("brunei", "ব্রুনাই")),
        PlaceEntry("Timor-Leste", "পূর্ব তিমুর", "Southeast Asia", -8.8742, 125.7275, 7.5f, "Country", listOf("east timor", "timor leste", "পূর্ব তিমুর")),
        PlaceEntry("Iraq", "ইরাক", "Middle East", 33.2232, 43.6793, 5.5f, "Country", listOf("iraq", "ইরাক")),
        PlaceEntry("Syria", "সিরিয়া", "Middle East", 34.8021, 38.9968, 6.0f, "Country", listOf("syria", "সিরিয়া")),
        PlaceEntry("Jordan", "জর্ডান", "Middle East", 30.5852, 36.2384, 6.3f, "Country", listOf("jordan", "জর্ডান")),
        PlaceEntry("Lebanon", "লেবানন", "Middle East", 33.8547, 35.8623, 7.6f, "Country", listOf("lebanon", "লেবানন")),
        PlaceEntry("Palestine", "ফিলিস্তিন", "Middle East", 31.9522, 35.2332, 7.8f, "Country", listOf("palestine", "gaza", "ফিলিস্তিন")),
        PlaceEntry("Israel", "ইসরায়েল", "Middle East", 31.0461, 34.8516, 7.0f, "Country", listOf("israel", "ইসরায়েল")),
        PlaceEntry("Kuwait", "কুয়েত", "Middle East", 29.3117, 47.4818, 7.5f, "Country", listOf("kuwait", "কুয়েত", "কুয়েত")),
        PlaceEntry("Bahrain", "বাহরাইন", "Middle East", 26.0667, 50.5577, 9.0f, "Country", listOf("bahrain", "বাহরাইন")),
        PlaceEntry("Yemen", "ইয়েমেন", "Middle East", 15.5527, 48.5164, 5.5f, "Country", listOf("yemen", "ইয়েমেন")),
        PlaceEntry("Georgia", "জর্জিয়া", "Eurasia", 42.3154, 43.3569, 6.8f, "Country", listOf("georgia", "জর্জিয়া")),
        PlaceEntry("Armenia", "আর্মেনিয়া", "Eurasia", 40.0691, 45.0382, 7.2f, "Country", listOf("armenia", "আর্মেনিয়া")),
        PlaceEntry("Azerbaijan", "আজারবাইজান", "Eurasia", 40.1431, 47.5769, 6.8f, "Country", listOf("azerbaijan", "আজারবাইজান")),
        PlaceEntry("Cyprus", "সাইপ্রাস", "Europe", 35.1264, 33.4299, 7.8f, "Country", listOf("cyprus", "সাইপ্রাস")),
        PlaceEntry("Portugal", "পর্তুগাল", "Europe", 39.3999, -8.2245, 6.0f, "Country", listOf("portugal", "পর্তুগাল")),
        PlaceEntry("Ireland", "আয়ারল্যান্ড", "Europe", 53.1424, -7.6921, 6.2f, "Country", listOf("ireland", "আয়ারল্যান্ড")),
        PlaceEntry("Netherlands", "নেদারল্যান্ডস", "Europe", 52.1326, 5.2913, 6.8f, "Country", listOf("netherlands", "holland", "নেদারল্যান্ডস", "হল্যান্ড")),
        PlaceEntry("Belgium", "বেলজিয়াম", "Europe", 50.5039, 4.4699, 7.2f, "Country", listOf("belgium", "বেলজিয়াম")),
        PlaceEntry("Luxembourg", "লুক্সেমবার্গ", "Europe", 49.8153, 6.1296, 8.8f, "Country", listOf("luxembourg", "লুক্সেমবার্গ")),
        PlaceEntry("Austria", "অস্ট্রিয়া", "Europe", 47.5162, 14.5501, 6.3f, "Country", listOf("austria", "অস্ট্রিয়া")),
        PlaceEntry("Poland", "পোল্যান্ড", "Europe", 51.9194, 19.1451, 5.6f, "Country", listOf("poland", "পোল্যান্ড")),
        PlaceEntry("Czechia", "চেক প্রজাতন্ত্র", "Europe", 49.8175, 15.4730, 6.5f, "Country", listOf("czech republic", "czechia", "চেক")),
        PlaceEntry("Slovakia", "স্লোভাকিয়া", "Europe", 48.6690, 19.6990, 6.8f, "Country", listOf("slovakia", "স্লোভাকিয়া")),
        PlaceEntry("Hungary", "হাঙ্গেরি", "Europe", 47.1625, 19.5033, 6.5f, "Country", listOf("hungary", "হাঙ্গেরি")),
        PlaceEntry("Romania", "রোমানিয়া", "Europe", 45.9432, 24.9668, 5.9f, "Country", listOf("romania", "রোমানিয়া")),
        PlaceEntry("Bulgaria", "বুলগেরিয়া", "Europe", 42.7339, 25.4858, 6.4f, "Country", listOf("bulgaria", "বুলগেরিয়া")),
        PlaceEntry("Serbia", "সার্বিয়া", "Europe", 44.0165, 21.0059, 6.5f, "Country", listOf("serbia", "সার্বিয়া")),
        PlaceEntry("Croatia", "ক্রোয়েশিয়া", "Europe", 45.1000, 15.2000, 6.5f, "Country", listOf("croatia", "ক্রোয়েশিয়া")),
        PlaceEntry("Bosnia and Herzegovina", "বসনিয়া", "Europe", 43.9159, 17.6791, 6.8f, "Country", listOf("bosnia", "বসনিয়া")),
        PlaceEntry("Slovenia", "স্লোভেনিয়া", "Europe", 46.1512, 14.9955, 7.4f, "Country", listOf("slovenia", "স্লোভেনিয়া")),
        PlaceEntry("Albania", "আলবেনিয়া", "Europe", 41.1533, 20.1683, 7.0f, "Country", listOf("albania", "আলবেনিয়া")),
        PlaceEntry("North Macedonia", "উত্তর মেসিডোনিয়া", "Europe", 41.6086, 21.7453, 7.4f, "Country", listOf("macedonia", "মেসিডোনিয়া")),
        PlaceEntry("Montenegro", "মন্টিনিগ্রো", "Europe", 42.7087, 19.3744, 7.6f, "Country", listOf("montenegro", "মন্টিনিগ্রো")),
        PlaceEntry("Kosovo", "কসোভো", "Europe", 42.6026, 20.9030, 8.0f, "Country", listOf("kosovo", "কসোভো")),
        PlaceEntry("Denmark", "ডেনমার্ক", "Europe", 56.2639, 9.5018, 6.5f, "Country", listOf("denmark", "ডেনমার্ক")),
        PlaceEntry("Norway", "নরওয়ে", "Europe", 60.4720, 8.4689, 4.8f, "Country", listOf("norway", "নরওয়ে")),
        PlaceEntry("Sweden", "সুইডেন", "Europe", 60.1282, 18.6435, 4.8f, "Country", listOf("sweden", "সুইডেন")),
        PlaceEntry("Finland", "ফিনল্যান্ড", "Europe", 61.9241, 25.7482, 5.0f, "Country", listOf("finland", "ফিনল্যান্ড")),
        PlaceEntry("Iceland", "আইসল্যান্ড", "Europe", 64.9631, -19.0208, 5.8f, "Country", listOf("iceland", "আইসল্যান্ড")),
        PlaceEntry("Belarus", "বেলারুশ", "Europe", 53.7098, 27.9534, 5.9f, "Country", listOf("belarus", "বেলারুশ")),
        PlaceEntry("Lithuania", "লিথুয়ানিয়া", "Europe", 55.1694, 23.8813, 6.6f, "Country", listOf("lithuania", "লিথুয়ানিয়া")),
        PlaceEntry("Latvia", "লাতভিয়া", "Europe", 56.8796, 24.6032, 6.6f, "Country", listOf("latvia", "লাতভিয়া")),
        PlaceEntry("Estonia", "এস্তোনিয়া", "Europe", 58.5953, 25.0136, 6.8f, "Country", listOf("estonia", "এস্তোনিয়া")),
        PlaceEntry("Moldova", "মলদোভা", "Europe", 47.4116, 28.3699, 7.0f, "Country", listOf("moldova", "মলদোভা")),
        PlaceEntry("Malta", "মাল্টা", "Europe", 35.9375, 14.3754, 9.5f, "Country", listOf("malta", "মাল্টা")),
        PlaceEntry("Algeria", "আলজেরিয়া", "Africa", 28.0339, 1.6596, 4.5f, "Country", listOf("algeria", "আলজেরিয়া")),
        PlaceEntry("Tunisia", "তিউনিসিয়া", "Africa", 33.8869, 9.5375, 6.0f, "Country", listOf("tunisia", "তিউনিসিয়া")),
        PlaceEntry("Libya", "লিবিয়া", "Africa", 26.3351, 17.2283, 4.9f, "Country", listOf("libya", "লিবিয়া")),
        PlaceEntry("Sudan", "সুদান", "Africa", 12.8628, 30.2176, 4.9f, "Country", listOf("sudan", "সুদান")),
        PlaceEntry("South Sudan", "দক্ষিণ সুদান", "Africa", 6.8770, 31.3070, 5.8f, "Country", listOf("south sudan", "দক্ষিণ সুদান")),
        PlaceEntry("Ethiopia", "ইথিওপিয়া", "Africa", 9.1450, 40.4897, 5.2f, "Country", listOf("ethiopia", "ইথিওপিয়া")),
        PlaceEntry("Somalia", "সোমালিয়া", "Africa", 5.1521, 46.1996, 5.3f, "Country", listOf("somalia", "সোমালিয়া")),
        PlaceEntry("Kenya", "কেনিয়া", "Africa", -0.0236, 37.9062, 5.5f, "Country", listOf("kenya", "কেনিয়া")),
        PlaceEntry("Tanzania", "তানজানিয়া", "Africa", -6.3690, 34.8888, 5.3f, "Country", listOf("tanzania", "তানজানিয়া")),
        PlaceEntry("Uganda", "উগান্ডা", "Africa", 1.3733, 32.2903, 6.3f, "Country", listOf("uganda", "উগান্ডা")),
        PlaceEntry("Rwanda", "রুয়ান্ডা", "Africa", -1.9403, 29.8739, 7.6f, "Country", listOf("rwanda", "রুয়ান্ডা")),
        PlaceEntry("Burundi", "বুরুন্ডি", "Africa", -3.3731, 29.9189, 7.8f, "Country", listOf("burundi", "বুরুন্ডি")),
        PlaceEntry("DR Congo", "কঙ্গো", "Africa", -4.0383, 21.7587, 4.6f, "Country", listOf("congo", "drc", "কঙ্গো")),
        PlaceEntry("Republic of the Congo", "কঙ্গো প্রজাতন্ত্র", "Africa", -0.2280, 15.8277, 5.8f, "Country", listOf("congo brazzaville")),
        PlaceEntry("Nigeria", "নাইজেরিয়া", "Africa", 9.0820, 8.6753, 5.4f, "Country", listOf("nigeria", "নাইজেরিয়া")),
        PlaceEntry("Ghana", "ঘানা", "Africa", 7.9465, -1.0232, 6.2f, "Country", listOf("ghana", "ঘানা")),
        PlaceEntry("Ivory Coast", "আইভরি কোস্ট", "Africa", 7.5400, -5.5471, 6.2f, "Country", listOf("cote d'ivoire", "ivory coast")),
        PlaceEntry("Senegal", "সেনেগাল", "Africa", 14.4974, -14.4524, 6.2f, "Country", listOf("senegal", "সেনেগাল")),
        PlaceEntry("Mali", "মালি", "Africa", 17.5707, -3.9962, 5.1f, "Country", listOf("mali", "মালি")),
        PlaceEntry("Niger", "নাইজার", "Africa", 17.6078, 8.0817, 5.1f, "Country", listOf("niger", "নাইজার")),
        PlaceEntry("Chad", "চাদ", "Africa", 15.4542, 18.7322, 5.1f, "Country", listOf("chad", "চাদ")),
        PlaceEntry("Cameroon", "ক্যামেরুন", "Africa", 7.3697, 12.3547, 5.6f, "Country", listOf("cameroon", "ক্যামেরুন")),
        PlaceEntry("Angola", "অ্যাঙ্গোলা", "Africa", -11.2027, 17.8739, 5.1f, "Country", listOf("angola", "অ্যাঙ্গোলা")),
        PlaceEntry("Zambia", "জাম্বিয়া", "Africa", -13.1339, 27.8493, 5.4f, "Country", listOf("zambia", "জাম্বিয়া")),
        PlaceEntry("Zimbabwe", "জিম্বাবুয়ে", "Africa", -19.0154, 29.1549, 6.0f, "Country", listOf("zimbabwe", "জিম্বাবুয়ে")),
        PlaceEntry("Mozambique", "মোজাম্বিক", "Africa", -18.6657, 35.5296, 5.0f, "Country", listOf("mozambique", "মোজাম্বিক")),
        PlaceEntry("Madagascar", "মাদাগাস্কার", "Africa", -18.7669, 46.8691, 5.4f, "Country", listOf("madagascar", "মাদাগাস্কার")),
        PlaceEntry("Namibia", "নামিবিয়া", "Africa", -22.9576, 18.4904, 5.3f, "Country", listOf("namibia", "নামিবিয়া")),
        PlaceEntry("Botswana", "বতসোয়ানা", "Africa", -22.3285, 24.6849, 5.6f, "Country", listOf("botswana", "বতসোয়ানা")),
        PlaceEntry("Mauritius", "মরিশাস", "Africa", -20.3484, 57.5522, 8.8f, "Country", listOf("mauritius", "মরিশাস")),
        PlaceEntry("Seychelles", "সেশেলস", "Africa", -4.6796, 55.4920, 8.8f, "Country", listOf("seychelles", "সেশেলস")),
        PlaceEntry("Mexico", "মেক্সিকো", "North America", 23.6345, -102.5528, 4.4f, "Country", listOf("mexico", "মেক্সিকো")),
        PlaceEntry("Cuba", "কিউবা", "Caribbean", 21.5218, -77.7812, 6.0f, "Country", listOf("cuba", "কিউবা")),
        PlaceEntry("Jamaica", "জ্যামাইকা", "Caribbean", 18.1096, -77.2975, 7.6f, "Country", listOf("jamaica", "জ্যামাইকা")),
        PlaceEntry("Haiti", "হাইতি", "Caribbean", 18.9712, -72.2852, 7.4f, "Country", listOf("haiti", "হাইতি")),
        PlaceEntry("Dominican Republic", "ডোমিনিকান প্রজাতন্ত্র", "Caribbean", 18.7357, -70.1627, 7.2f, "Country", listOf("dominican", "ডোমিনিকান")),
        PlaceEntry("Guatemala", "গুয়াতেমালা", "Central America", 15.7835, -90.2308, 6.8f, "Country", listOf("guatemala")),
        PlaceEntry("Honduras", "হন্ডুরাস", "Central America", 15.2000, -86.2419, 6.6f, "Country", listOf("honduras")),
        PlaceEntry("Nicaragua", "নিকারাগুয়া", "Central America", 12.8654, -85.2072, 6.6f, "Country", listOf("nicaragua")),
        PlaceEntry("Costa Rica", "কোস্টা রিকা", "Central America", 9.7489, -83.7534, 7.0f, "Country", listOf("costa rica")),
        PlaceEntry("Panama", "পানামা", "Central America", 8.5380, -80.7821, 6.8f, "Country", listOf("panama", "পানামা")),
        PlaceEntry("Colombia", "কলম্বিয়া", "South America", 4.5709, -74.2973, 5.0f, "Country", listOf("colombia", "কলম্বিয়া")),
        PlaceEntry("Venezuela", "ভেনেজুয়েলা", "South America", 6.4238, -66.5897, 5.2f, "Country", listOf("venezuela", "ভেনেজুয়েলা")),
        PlaceEntry("Ecuador", "ইকুয়েডর", "South America", -1.8312, -78.1834, 6.2f, "Country", listOf("ecuador", "ইকুয়েডর")),
        PlaceEntry("Peru", "পেরু", "South America", -9.1900, -75.0152, 5.0f, "Country", listOf("peru", "পেরু")),
        PlaceEntry("Bolivia", "বলিভিয়া", "South America", -16.2902, -63.5887, 5.3f, "Country", listOf("bolivia", "বলিভিয়া")),
        PlaceEntry("Paraguay", "প্যারাগুয়ে", "South America", -23.4425, -58.4438, 6.0f, "Country", listOf("paraguay")),
        PlaceEntry("Uruguay", "উরুগুয়ে", "South America", -32.5228, -55.7658, 6.4f, "Country", listOf("uruguay", "উরুগুয়ে")),
        PlaceEntry("Chile", "চিলি", "South America", -35.6751, -71.5430, 4.3f, "Country", listOf("chile", "চিলি")),
        PlaceEntry("Argentina", "আর্জেন্টিনা", "South America", -38.4161, -63.6167, 4.2f, "Country", listOf("argentina", "আর্জেন্টিনা")),
        PlaceEntry("Papua New Guinea", "পাপুয়া নিউ গিনি", "Oceania", -6.3150, 143.9555, 5.5f, "Country", listOf("png", "papua")),
        PlaceEntry("Fiji", "ফিজি", "Oceania", -17.7134, 178.0650, 7.2f, "Country", listOf("fiji", "ফিজি")),
        PlaceEntry("Africa", "আফ্রিকা", "Continent", 2.0, 20.0, 3.2f, "Continent", listOf("africa", "আফ্রিকা")),
        PlaceEntry("Europe", "ইউরোপ", "Continent", 50.0, 12.0, 3.6f, "Continent", listOf("europe", "ইউরোপ")),
        PlaceEntry("Asia", "এশিয়া", "Continent", 34.0, 95.0, 3.0f, "Continent", listOf("asia", "এশিয়া", "এশিয়া")),
        PlaceEntry("World View", "বিশ্ব মানচিত্র", "Earth", 20.0, 15.0, 1.8f, "Globe", listOf("earth", "world", "globe", "পৃথিবী")),

        // === STRATEGIC GEOPOLITICAL CHOKEPOINTS & HOTSPOTS ===
        PlaceEntry("Strait of Hormuz", "হরমুজ প্রণালী", "Middle East", 26.5667, 56.2500, 7.5f, "Chokepoint", listOf("hormuz", "strait of hormuz", "হরমুজ", "হরমুজ প্রণালি")),
        PlaceEntry("Suez Canal", "সুয়েজ খাল", "Egypt", 30.5852, 32.2654, 8.2f, "Chokepoint", listOf("suez", "suez canal", "সুয়েজ খাল", "সুয়েজ", "সুয়েজ")),
        PlaceEntry("Bab el-Mandeb", "বাব এল-মান্দেব", "Red Sea", 12.5833, 43.3333, 7.5f, "Chokepoint", listOf("bab el mandeb", "mandeb", "বাব এল মান্দেব", "বাব-এল-মান্দেব")),
        PlaceEntry("Strait of Malacca", "মালাক্কা প্রণালী", "Southeast Asia", 2.5000, 101.2000, 6.5f, "Chokepoint", listOf("malacca", "মালাক্কা", "মালাক্কা প্রণালি")),
        PlaceEntry("Taiwan Strait", "তাইওয়ান প্রণালী", "East Asia", 24.4798, 119.5313, 6.8f, "Chokepoint", listOf("taiwan strait", "তাইওয়ান প্রণালী", "তাইওয়ান প্রণালি")),
        PlaceEntry("Red Sea", "লোহিত সাগর", "Middle East", 20.2802, 38.5126, 5.5f, "Sea", listOf("red sea", "লোহিত সাগর")),
        PlaceEntry("Black Sea", "কৃষ্ণ সাগর", "Eurasia", 43.4130, 34.2993, 5.8f, "Sea", listOf("black sea", "কৃষ্ণ সাগর")),
        PlaceEntry("South China Sea", "দক্ষিণ চীন সাগর", "East Asia", 12.0000, 114.0000, 5.0f, "Sea", listOf("south china sea", "দক্ষিণ চীন সাগর")),
        PlaceEntry("Persian Gulf", "পারস্য উপসাগর", "Middle East", 26.7500, 51.6000, 6.2f, "Sea", listOf("persian gulf", "পারস্য উপসাগর")),
        PlaceEntry("Crimea", "ক্রিমিয়া", "Eurasia", 45.3453, 34.4997, 7.2f, "Hotspot", listOf("crimea", "ক্রিমিয়া")),
        PlaceEntry("Gaza", "গাজা", "Palestine", 31.3547, 34.3088, 9.8f, "Hotspot", listOf("gaza strip", "গাজা উপত্যকা")),
        PlaceEntry("Chabahar Port", "চাবাহার বন্দর", "Iran", 25.2919, 60.6430, 8.5f, "Port", listOf("chabahar", "চাবাহার")),
        PlaceEntry("Gwadar Port", "গোয়াদর বন্দর", "Pakistan", 25.1216, 62.3254, 8.5f, "Port", listOf("gwadar", "গোয়াদর")),

        // === MAJOR SEAS, OCEANS & HISTORICAL EAST-WEST TRADE CORRIDOR HUBS ===
        PlaceEntry("Arabian Sea", "আরব সাগর", "Indian Ocean", 16.0000, 64.0000, 4.4f, "Sea", listOf("arabian sea", "আরব সাগর", "আরব সাগরে")),
        PlaceEntry("Indian Ocean", "ভারত মহাসাগর", "Global", -6.0000, 76.0000, 3.2f, "Sea", listOf("indian ocean", "ভারত মহাসাগর", "ভারত মহাসাগরে")),
        PlaceEntry("Bay of Bengal", "বঙ্গোপসাগর", "South Asia", 14.5000, 88.5000, 4.8f, "Sea", listOf("bay of bengal", "বঙ্গোপসাগর", "বঙ্গোপসাগরে", "বঙ্গ সাগর")),
        PlaceEntry("Mediterranean Sea", "ভূমধ্যসাগর", "Eurasia/Africa", 35.0000, 18.0000, 4.2f, "Sea", listOf("mediterranean", "mediterranean sea", "ভূমধ্যসাগর", "ভূমধ্য সাগর")),
        PlaceEntry("Strait of Gibraltar", "জিব্রাল্টার প্রণালী", "Mediterranean", 35.9667, -5.5000, 7.2f, "Chokepoint", listOf("gibraltar", "জিব্রাল্টার", "জিব্রাল্টার প্রণালি")),
        PlaceEntry("Bosporus Strait", "বসফরাস প্রণালী", "Turkey", 41.1194, 29.0753, 8.2f, "Chokepoint", listOf("bosporus", "bosphorus", "বসফরাস", "বসফরাস প্রণালি")),
        PlaceEntry("Port Said", "পোর্ট সাইদ", "Egypt", 31.2653, 32.3019, 8.2f, "Port", listOf("port said", "পোর্ট সাঈদ", "পোর্ট সাইদ")),
        PlaceEntry("Alexandria", "আলেকজান্দ্রিয়া", "Egypt", 31.2001, 29.9187, 8.5f, "Historic", listOf("alexandria", "আলেকজান্দ্রিয়া", "আলেকজান্দ্রিয়া")),
        PlaceEntry("Jeddah", "জেদ্দা", "Saudi Arabia", 21.4858, 39.1925, 8.2f, "Port", listOf("jeddah", "jiddah", "জেদ্দা", "জেদ্দা বন্দর")),
        PlaceEntry("Aden", "এডেন", "Yemen", 12.7855, 45.0187, 8.0f, "Port", listOf("aden", "port of aden", "এডেন", "এডেন বন্দর", "এডেন উপসাগর", "gulf of aden")),
        PlaceEntry("Samarkand", "সমরকন্দ", "Uzbekistan", 39.6542, 66.9597, 6.8f, "Historic", listOf("samarkand", "সমরকন্দ", "সমরখন্দ")),
        PlaceEntry("Xi'an", "শিয়ান", "China", 34.3416, 108.9398, 6.2f, "Historic", listOf("xian", "xi'an", "changan", "শিয়ান", "শিআন")),
        PlaceEntry("Calicut", "কালিকট", "India", 11.2588, 75.7804, 7.8f, "Port", listOf("calicut", "kozhikode", "কালিকট", "মালাবার", "malabar")),

        // === ARCTIC, SIBERIA & RUSSIAN ENERGY/DOCUMENTARY HOTSPOTS ===
        PlaceEntry("Yamal Peninsula", "ইয়ামাল উপদ্বীপ", "Russia", 70.2500, 69.8500, 5.4f, "Region", listOf("yamal", "yamal peninsula", "ইয়ামাল", "ইয়ামাল", "ইয়ামাল উপদ্বীপ", "ইয়ামাল উপদ্বীপ")),
        PlaceEntry("Siberia", "সাইবেরিয়া", "Russia", 63.0000, 99.0000, 3.3f, "Region", listOf("siberia", "সাইবেরিয়া", "সাইবেরিয়া")),
        PlaceEntry("Arctic Tundra", "আর্কটিক তুন্দ্রা", "Arctic", 71.2000, 82.0000, 3.8f, "Region", listOf("arctic tundra", "tundra", "আর্কটিক তুন্দ্রা", "তুন্দ্রা", "আর্কটিক অঞ্চল", "arctic")),
        PlaceEntry("Salekhard", "সালেখার্ড", "Russia", 66.5299, 66.6145, 7.8f, "City", listOf("salekhard", "সালেখার্ড", "নেটস", "nenets", "নেনেটস")),
        PlaceEntry("Sabetta Gas Field", "সাবেত্তা গ্যাসক্ষেত্র", "Russia", 71.2494, 72.0736, 7.8f, "Energy", listOf("sabetta", "yamal lng", "সাবেত্তা", "গ্যাসক্ষেত্র")),
        PlaceEntry("Bovanenkovo Gas Field", "বোভানেনকোভো গ্যাসক্ষেত্র", "Russia", 70.3667, 68.4167, 7.6f, "Energy", listOf("bovanenkovo", "বোভানেনকোভো", "ইয়ামাল গ্যাস")),
        PlaceEntry("Kara Sea", "কারা সাগর", "Arctic Ocean", 74.5000, 68.0000, 4.4f, "Sea", listOf("kara sea", "কারা সাগর")),
        PlaceEntry("Arctic Ocean", "আর্কটিক মহাসাগর", "Global", 82.0000, 75.0000, 2.5f, "Sea", listOf("arctic ocean", "আর্কটিক মহাসাগর", "উত্তর মেরু")),
        PlaceEntry("Taymyr Peninsula", "তাইমির উপদ্বীপ", "Russia", 73.5000, 98.0000, 4.8f, "Region", listOf("taymyr", "taimyr", "তাইমির", "তাইমির উপদ্বীপ")),
        PlaceEntry("Norilsk", "নরিলস্ক", "Russia", 69.3558, 88.1893, 7.2f, "City", listOf("norilsk", "নরিলস্ক")),
        PlaceEntry("Yakutsk", "ইয়াকুতস্ক", "Russia", 62.0355, 129.6755, 6.2f, "City", listOf("yakutsk", "ইয়াকুতস্ক", "ইয়াকুতস্ক", "পার্মাফ্রস্ট")),
        PlaceEntry("Murmansk", "মুরমানস্ক", "Russia", 68.9585, 33.0827, 7.0f, "Port", listOf("murmansk", "মুরমানস্ক")),
        PlaceEntry("Novaya Zemlya", "নোভায়া জেমল্যা", "Russia", 74.0000, 56.0000, 5.2f, "Island", listOf("novaya zemlya", "নোভায়া জেমল্যা", "নোভায়া জেমল্যা"))
    )

    fun searchPlaces(
        query: String,
        limit: Int = 20,
        extraPlaces: List<PlaceEntry> = emptyList()
    ): List<PlaceEntry> {
        val combined = if (extraPlaces.isEmpty()) allPlaces else (extraPlaces + allPlaces)
        val q = query.trim().lowercase()
        if (q.isBlank()) return combined.take(limit)
        return combined
            .mapNotNull { place ->
                val score = matchScore(q, place)
                if (score > 0) place to score else null
            }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
    }

    private fun matchScore(q: String, place: PlaceEntry): Int {
        val en = place.nameEn.lowercase()
        val bn = place.nameBn.lowercase()
        val country = place.country.lowercase()
        if (en == q || bn == q || place.aliases.any { it.lowercase() == q }) return 1000
        if (en.startsWith(q) || bn.startsWith(q)) return 800
        if (en.contains(q) || bn.contains(q) || country.contains(q)) return 600
        if (place.aliases.any { it.lowercase().contains(q) }) return 550
        val dist = minOf(
            editDistance(q, en),
            place.aliases.minOfOrNull { editDistance(q, it.lowercase()) } ?: 99
        )
        val threshold = maxOf(1, q.length / 3)
        return if (dist <= threshold) 400 - dist * 40 else 0
    }

    fun editDistance(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        val dp = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 0..a.length) dp[i][0] = i
        for (j in 0..b.length) dp[0][j] = j
        for (i in 1..a.length) {
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[i][j] = minOf(
                    dp[i - 1][j] + 1,
                    dp[i][j - 1] + 1,
                    dp[i - 1][j - 1] + cost
                )
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    dp[i][j] = minOf(dp[i][j], dp[i - 2][j - 2] + cost)
                }
            }
        }
        return dp[a.length][b.length]
    }
}
