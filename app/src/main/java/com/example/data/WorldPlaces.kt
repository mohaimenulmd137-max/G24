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

        // === SOUTH ASIA ===
        PlaceEntry("Kolkata", "কলকাতা", "India", 22.5726, 88.3639, 12.5f, "MegaCity", listOf("calcutta", "kolkataa", "কলিকাতা")),
        PlaceEntry("New Delhi", "নতুন দিল্লি", "India", 28.6139, 77.2090, 12f, "Capital", listOf("delhi", "dilli", "দিল্লি")),
        PlaceEntry("Mumbai", "মুম্বাই", "India", 19.0760, 72.8777, 12f, "MegaCity", listOf("bombay", "mumbay", "মুম্বই")),
        PlaceEntry("Taj Mahal", "তাজমহল", "India", 27.1751, 78.0421, 15f, "Landmark", listOf("agra", "tajmahal", "আগ্রা")),
        PlaceEntry("Bengaluru", "বেঙ্গালুরু", "India", 12.9716, 77.5946, 12f, "Tech Hub", listOf("bangalore")),
        PlaceEntry("Darjeeling", "দার্জিলিং", "India", 27.0410, 88.2663, 14f, "Hills", listOf("darjiling")),
        PlaceEntry("Kashmir", "কাশ্মীর", "India", 34.0837, 74.7973, 11f, "Valley", listOf("srinagar", "শ্রীনগর")),
        PlaceEntry("Kathmandu", "কাঠমান্ডু", "Nepal", 27.7172, 85.3240, 12.5f, "Capital", listOf("nepal", "নেপাল")),
        PlaceEntry("Mount Everest", "মাউন্ট এভারেস্ট", "Nepal/Tibet", 27.9881, 86.9250, 14f, "Mountain", listOf("everest", "sagarmatha", "এভারেস্ট")),
        PlaceEntry("Thimphu", "থিম্পু", "Bhutan", 27.4728, 89.6393, 13f, "Capital", listOf("bhutan", "ভুটান")),
        PlaceEntry("Colombo", "কলম্বো", "Sri Lanka", 6.9271, 79.8612, 12.5f, "Capital", listOf("sri lanka", "শ্রীলঙ্কা")),
        PlaceEntry("Malé", "মালে", "Maldives", 4.1755, 73.5093, 14f, "Island", listOf("maldives", "male", "মালদ্বীপ")),
        PlaceEntry("Karachi", "করাচি", "Pakistan", 24.8607, 67.0011, 12f, "MegaCity", listOf("karaci")),
        PlaceEntry("Lahore", "লাহোর", "Pakistan", 31.5204, 74.3587, 12f, "City", listOf("lahor")),
        PlaceEntry("Islamabad", "ইসলামাবাদ", "Pakistan", 33.6844, 73.0479, 12.5f, "Capital", listOf("pakistan", "পাকিস্তান")),

        // === MIDDLE EAST ===
        PlaceEntry("Makkah", "মক্কা", "Saudi Arabia", 21.4225, 39.8262, 14f, "Sacred", listOf("mecca", "makka", "মক্কা শরীফ")),
        PlaceEntry("Madinah", "মদিনা", "Saudi Arabia", 24.4672, 39.6112, 14f, "Sacred", listOf("medina", "madina", "মদীনা")),
        PlaceEntry("Riyadh", "রিয়াদ", "Saudi Arabia", 24.7136, 46.6753, 12f, "Capital", listOf("riyad", "saudi arabia", "সৌদি আরব")),
        PlaceEntry("Dubai", "দুবাই", "UAE", 25.2048, 55.2708, 12.5f, "MegaCity", listOf("dubi", "burj khalifa", "uae", "দুবাই")),
        PlaceEntry("Abu Dhabi", "আবুধাবি", "UAE", 24.4539, 54.3773, 12.5f, "Capital", listOf("abudhabi", "আবু ধাবি")),
        PlaceEntry("Doha", "দোহা", "Qatar", 25.2854, 51.5310, 12.5f, "Capital", listOf("qatar", "কাতার")),
        PlaceEntry("Muscat", "মাস্কাট", "Oman", 23.5880, 58.3829, 12.5f, "Capital", listOf("oman", "ওমান")),
        PlaceEntry("Kuwait City", "কুয়েত সিটি", "Kuwait", 29.3759, 47.9774, 12.5f, "Capital", listOf("kuwait", "কুয়েত")),
        PlaceEntry("Istanbul", "ইস্তাম্বুল", "Turkey", 41.0082, 28.9784, 12f, "MegaCity", listOf("istanbul", "constantinople", "turkey", "তুরস্ক")),
        PlaceEntry("Ankara", "আঙ্কারা", "Turkey", 39.9334, 32.8597, 12f, "Capital", listOf("ankara")),
        PlaceEntry("Jerusalem", "জেরুজালেম", "Levant", 31.7683, 35.2137, 13.5f, "Historic", listOf("al quds", "jerusalem")),
        PlaceEntry("Petra", "পেত্রা", "Jordan", 30.3285, 35.4444, 14.5f, "Landmark", listOf("jordan", "জর্ডান")),
        PlaceEntry("Tehran", "তেহরান", "Iran", 35.6892, 51.3890, 12f, "Capital", listOf("iran", "ইরান")),
        PlaceEntry("Baghdad", "বাগদাদ", "Iraq", 33.3152, 44.3661, 12f, "Capital", listOf("iraq", "ইরাক")),

        // === EAST & SOUTHEAST ASIA ===
        PlaceEntry("Tokyo", "টোকিও", "Japan", 35.6762, 139.6503, 12f, "MegaCity", listOf("tokiyo", "toko", "tokio", "japan", "জাপান")),
        PlaceEntry("Mount Fuji", "মাউন্ট ফুজি", "Japan", 35.3606, 138.7274, 14f, "Mountain", listOf("fuji", "ফুজি")),
        PlaceEntry("Kyoto", "কিয়োটো", "Japan", 35.0116, 135.7681, 13f, "Heritage", listOf("kioto")),
        PlaceEntry("Osaka", "ওসাকা", "Japan", 34.6937, 135.5023, 12.5f, "City", listOf("osaka")),
        PlaceEntry("Seoul", "সিউল", "South Korea", 37.5665, 126.9780, 12f, "Capital", listOf("seoul", "korea", "কোরিয়া")),
        PlaceEntry("Beijing", "বেইজিং", "China", 39.9042, 116.4074, 11.5f, "Capital", listOf("peking", "china", "চীন")),
        PlaceEntry("Shanghai", "সাংহাই", "China", 31.2304, 121.4737, 12f, "MegaCity", listOf("shanghai", "সাংহাই")),
        PlaceEntry("Great Wall", "মহাপ্রাচীর", "China", 40.4319, 116.5704, 14f, "Landmark", listOf("great wall of china")),
        PlaceEntry("Hong Kong", "হংকং", "China", 22.3193, 114.1694, 13f, "MegaCity", listOf("hongkong")),
        PlaceEntry("Taipei", "তাইপে", "Taiwan", 25.0330, 121.5654, 12.5f, "Capital", listOf("taiwan", "তাইওয়ান")),
        PlaceEntry("Singapore", "সিঙ্গাপুর", "Singapore", 1.3521, 103.8198, 13.5f, "City-State", listOf("singapur", "singapure")),
        PlaceEntry("Kuala Lumpur", "কুয়ালালামপুর", "Malaysia", 3.1390, 101.6869, 12.5f, "Capital", listOf("malaysia", "kl", "মালয়েশিয়া", "মালয়েশিয়া")),
        PlaceEntry("Bangkok", "ব্যাংকক", "Thailand", 13.7563, 100.5018, 12f, "Capital", listOf("thailand", "bankok", "থাইল্যান্ড")),
        PlaceEntry("Phuket", "ফুকেট", "Thailand", 7.8804, 98.3923, 13f, "Island", listOf("phuket")),
        PlaceEntry("Jakarta", "জাকার্তা", "Indonesia", -6.2088, 106.8456, 12f, "Capital", listOf("indonesia", "ইন্দোনেশিয়া")),
        PlaceEntry("Bali", "বালি", "Indonesia", -8.3405, 115.0920, 12.5f, "Island", listOf("bali", "denpasar")),
        PlaceEntry("Hanoi", "হ্যানয়", "Vietnam", 21.0278, 105.8342, 12.5f, "Capital", listOf("vietnam", "ভিয়েতনাম")),
        PlaceEntry("Ho Chi Minh City", "হো চি মিন সিটি", "Vietnam", 10.8231, 106.6297, 12.5f, "MegaCity", listOf("saigon")),
        PlaceEntry("Manila", "ম্যানিলা", "Philippines", 14.5995, 120.9842, 12.5f, "Capital", listOf("philippines", "ফিলিপাইন")),

        // === EUROPE ===
        PlaceEntry("London", "লন্ডন", "United Kingdom", 51.5074, -0.1278, 12f, "Capital", listOf("londn", "landon", "uk", "england", "যুক্তরাজ্য", "ইংল্যান্ড")),
        PlaceEntry("Paris", "প্যারিস", "France", 48.8566, 2.3522, 12.5f, "Capital", listOf("pari", "eiffel tower", "france", "ফ্রান্স")),
        PlaceEntry("Rome", "রোম", "Italy", 41.9028, 12.4964, 12.5f, "Capital", listOf("roma", "colosseum", "italy", "ইতালি")),
        PlaceEntry("Venice", "ভেনিস", "Italy", 45.4408, 12.3155, 13.5f, "Historic", listOf("venice")),
        PlaceEntry("Milan", "মিলান", "Italy", 45.4642, 9.1900, 12.5f, "City", listOf("milano")),
        PlaceEntry("Berlin", "বার্লিন", "Germany", 52.5200, 13.4050, 12f, "Capital", listOf("germany", "জার্মানি")),
        PlaceEntry("Munich", "মিউনিখ", "Germany", 48.1351, 11.5820, 12.5f, "City", listOf("munchen")),
        PlaceEntry("Madrid", "মাদ্রিদ", "Spain", 40.4168, -3.7038, 12f, "Capital", listOf("spain", "স্পেন")),
        PlaceEntry("Barcelona", "বার্সেলোনা", "Spain", 41.3874, 2.1686, 12.5f, "City", listOf("barca", "barselona")),
        PlaceEntry("Lisbon", "লিসবন", "Portugal", 38.7223, -9.1393, 12.5f, "Capital", listOf("portugal", "পর্তুগাল")),
        PlaceEntry("Amsterdam", "আমস্টারডাম", "Netherlands", 52.3676, 4.9041, 13f, "Capital", listOf("holland", "netherlands", "নেদারল্যান্ডস")),
        PlaceEntry("Zurich", "জুরিখ", "Switzerland", 47.3769, 8.5417, 13f, "City", listOf("switzerland", "swiss", "সুইজারল্যান্ড")),
        PlaceEntry("Swiss Alps", "সুইস আল্পস", "Switzerland", 46.5775, 7.9822, 13.5f, "Mountain", listOf("alps", "interlaken", "zermatt")),
        PlaceEntry("Vienna", "ভিয়েনা", "Austria", 48.2082, 16.3738, 12.5f, "Capital", listOf("austria", "অস্ট্রিয়া")),
        PlaceEntry("Prague", "প্রাগ", "Czechia", 50.0755, 14.4378, 13f, "Capital", listOf("praha")),
        PlaceEntry("Athens", "এথেন্স", "Greece", 37.9838, 23.7275, 12.5f, "Capital", listOf("greece", "গ্রিস")),
        PlaceEntry("Santorini", "সান্তোরিনি", "Greece", 36.3932, 25.4615, 14f, "Island", listOf("santorini")),
        PlaceEntry("Stockholm", "স্টকহোম", "Sweden", 59.3293, 18.0686, 12.5f, "Capital", listOf("sweden", "সুইডেন")),
        PlaceEntry("Oslo", "অসলো", "Norway", 59.9139, 10.7522, 12.5f, "Capital", listOf("norway", "নরওয়ে")),
        PlaceEntry("Reykjavik", "রেইকিয়াভিক", "Iceland", 64.1466, -21.9426, 12.5f, "Capital", listOf("iceland", "আইসল্যান্ড")),
        PlaceEntry("Moscow", "মস্কো", "Russia", 55.7558, 37.6173, 11.5f, "Capital", listOf("russia", "রাশিয়া")),

        // === AFRICA ===
        PlaceEntry("Cairo", "কায়রো", "Egypt", 30.0444, 31.2357, 12f, "Capital", listOf("cairo", "egypt", "মিশর", "কায়রো")),
        PlaceEntry("Pyramids of Giza", "গিজার পিরামিড", "Egypt", 29.9792, 31.1342, 15f, "Landmark", listOf("giza", "pyramid", "পিরামিড")),
        PlaceEntry("Casablanca", "কাসাব্লাঙ্কা", "Morocco", 33.5731, -7.5898, 12.5f, "City", listOf("morocco", "মরক্কো")),
        PlaceEntry("Nairobi", "নাইরোবি", "Kenya", -1.2921, 36.8219, 12f, "Capital", listOf("kenya", "কেনিয়া")),
        PlaceEntry("Cape Town", "কেপ টাউন", "South Africa", -33.9249, 18.4241, 12.5f, "City", listOf("south africa", "capetown")),
        PlaceEntry("Lagos", "লাগোস", "Nigeria", 6.5244, 3.3792, 12f, "MegaCity", listOf("nigeria")),
        PlaceEntry("Addis Ababa", "আদ্দিস আবাবা", "Ethiopia", 9.0320, 38.7469, 12f, "Capital", listOf("ethiopia")),

        // === AMERICAS ===
        PlaceEntry("New York", "নিউ ইয়র্ক", "USA", 40.7128, -74.0060, 12f, "MegaCity", listOf("newyork", "ny", "nyc", "manhattan", "usa", "america", "আমেরিকা", "নিউইয়র্ক")),
        PlaceEntry("Washington D.C.", "ওয়াশিংটন ডিসি", "USA", 38.9072, -77.0369, 12.5f, "Capital", listOf("washington", "dc")),
        PlaceEntry("Los Angeles", "লস অ্যাঞ্জেলেস", "USA", 34.0522, -118.2437, 12f, "MegaCity", listOf("la", "hollywood")),
        PlaceEntry("San Francisco", "সান ফ্রান্সিসকো", "USA", 37.7749, -122.4194, 12.5f, "City", listOf("sf", "silicon valley")),
        PlaceEntry("Miami", "মায়ামি", "USA", 25.7617, -80.1918, 12.5f, "Coastal", listOf("miami")),
        PlaceEntry("Chicago", "শিকাগো", "USA", 41.8781, -87.6298, 12f, "City", listOf("chicago")),
        PlaceEntry("Toronto", "টরন্টো", "Canada", 43.6532, -79.3832, 12f, "City", listOf("canada", "কানাডা")),
        PlaceEntry("Vancouver", "ভ্যাঙ্কুভার", "Canada", 49.2827, -123.1207, 12.5f, "Coastal", listOf("vancouver")),
        PlaceEntry("Mexico City", "মেক্সিকো সিটি", "Mexico", 19.4326, -99.1332, 12f, "Capital", listOf("mexico", "মেক্সিকো")),
        PlaceEntry("Rio de Janeiro", "রিও ডি জেনেইরো", "Brazil", -22.9068, -43.1729, 12.5f, "Coastal", listOf("rio", "brazil", "ব্রাজিল")),
        PlaceEntry("São Paulo", "সাও পাওলো", "Brazil", -23.5505, -46.6333, 12f, "MegaCity", listOf("sao paulo")),
        PlaceEntry("Buenos Aires", "বুয়েনস আইরেস", "Argentina", -34.6037, -58.3816, 12f, "Capital", listOf("argentina", "আর্জেন্টিনা")),
        PlaceEntry("Machu Picchu", "মাচু পিচু", "Peru", -13.1631, -72.5450, 15f, "Landmark", listOf("peru", "পেরু")),

        // === OCEANIA ===
        PlaceEntry("Sydney", "সিডনি", "Australia", -33.8688, 151.2093, 12.5f, "Coastal", listOf("sidney", "australia", "অস্ট্রেলিয়া", "সিডনী")),
        PlaceEntry("Melbourne", "মেলবোর্ন", "Australia", -37.8136, 144.9631, 12.5f, "City", listOf("melborn")),
        PlaceEntry("Auckland", "অকল্যান্ড", "New Zealand", -36.8485, 174.7633, 12.5f, "Coastal", listOf("new zealand", "নিউজিল্যান্ড")),
        PlaceEntry("Queenstown", "কুইন্সটাউন", "New Zealand", -45.0312, 168.6626, 14f, "Mountains", listOf("queenstown")),

        // === CONTINENT / COUNTRY CENTERS (For Country Highlight Scenes) ===
        PlaceEntry("Bangladesh", "বাংলাদেশ", "South Asia", 23.6850, 90.3563, 6.8f, "Country", listOf("bd", "bangla", "বাংলাদেশ")),
        PlaceEntry("India", "ভারত", "South Asia", 22.5, 79.0, 4.5f, "Country", listOf("india", "bharat", "ভারত")),
        PlaceEntry("Saudi Arabia", "সৌদি আরব", "Middle East", 23.8859, 45.0792, 5.2f, "Country", listOf("saudi", "ksa", "সৌদি আরব")),
        PlaceEntry("United Kingdom", "যুক্তরাজ্য", "Europe", 54.5, -2.5, 5.6f, "Country", listOf("britain", "england", "uk", "যুক্তরাজ্য")),
        PlaceEntry("France", "ফ্রান্স", "Europe", 46.2276, 2.2137, 5.6f, "Country", listOf("france", "ফ্রান্স")),
        PlaceEntry("Japan", "জাপান", "East Asia", 36.2048, 138.2529, 5.3f, "Country", listOf("japan", "জাপান")),
        PlaceEntry("Turkey", "তুরস্ক", "Eurasia", 38.9637, 35.2433, 5.6f, "Country", listOf("turkey", "turkiye", "তুরস্ক")),
        PlaceEntry("Egypt", "মিশর", "Africa", 26.8206, 30.8025, 5.6f, "Country", listOf("egypt", "মিশর")),
        PlaceEntry("United States", "যুক্তরাষ্ট্র", "North America", 39.8, -98.5, 3.8f, "Country", listOf("usa", "america", "যুক্তরাষ্ট্র", "আমেরিকা")),
        PlaceEntry("Australia", "অস্ট্রেলিয়া", "Oceania", -25.2744, 133.7751, 4.2f, "Country", listOf("australia", "অস্ট্রেলিয়া")),
        PlaceEntry("World View", "বিশ্ব মানচিত্র", "Earth", 20.0, 15.0, 1.8f, "Globe", listOf("earth", "world", "globe", "পৃথিবী"))
    )

    fun searchPlaces(query: String, limit: Int = 20): List<PlaceEntry> {
        val q = query.trim().lowercase()
        if (q.isBlank()) return allPlaces.take(limit)
        return allPlaces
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
