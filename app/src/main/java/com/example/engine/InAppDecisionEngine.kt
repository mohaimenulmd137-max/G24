package com.example.engine

import com.example.data.CountryStatsCatalog
import com.example.data.GeopoliticalBloc
import com.example.data.GeopoliticalBlocsCatalog
import com.example.data.PlaceEntry
import com.example.data.StatMetric
import com.example.data.WorldAtlasData
import com.example.data.WorldPlaces
import com.example.model.ActionSpeed
import com.example.model.AnimationScene
import com.example.model.AspectRatioPreset
import com.example.model.AudioTrackInfo
import com.example.model.CameraFocusMode
import com.example.model.DecisionReport
import com.example.model.EasingCurve
import com.example.model.HighlightStyle
import com.example.model.HighlightedCountryLayer
import com.example.model.LaunchPattern
import com.example.model.MapCalloutOverlay
import com.example.model.MapStyle
import com.example.model.MarchingUnitLayer
import com.example.model.MarkerStyle
import com.example.model.RangeRingOverlay
import com.example.model.RouteStyle
import com.example.model.SceneType
import com.example.model.StatCounterOverlay
import com.example.model.TimelineCommandAction
import com.example.model.TrailDirection
import com.example.model.TrailLineStyle
import com.example.model.TransitionStyle
import com.example.model.VehicleType
import com.example.model.VideoProject
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 100% Self-Contained In-App Intelligent Decision Engine.
 * Supports:
 * - Natural Bengali, English & Banglish prompts (all-in-one OR step-by-step conversational)
 * - Every country underline/border highlight with per-country colors (red, blue, green, etc.)
 * - Slow/fast border drawing speeds & multi-country simultaneous screen comparison
 * - Animated vehicles (Plane, Car, Ship, Train, Drone), 3D tilt, easing curves
 * - Custom learned places/aliases & learned command rules from AdaptivePreferenceEngine
 */
object InAppDecisionEngine {

    data class GenerationResult(
        val project: VideoProject,
        val report: DecisionReport
    )

    private val stopConnectors = setOf(
        "to", "then", "and", "via", "towards", "into", "from", "toward", "over", "above",
        "থেকে", "হয়ে", "হয়ে", "তারপর", "তারপরে", "এরপর", "এবং", "ও", "দিয়ে", "দিয়ে", "যাবে", "যাও", "পর্যন্ত", "আর", "দিকে"
    )

    private val multiWordPlaceTokens: Set<String> by lazy {
        WorldPlaces.allPlaces
            .flatMap { listOf(it.nameEn, it.nameBn) + it.aliases }
            .map { normalizeBengaliNukta(it.trim().lowercase()) }
            .filter { it.contains(' ') || it.contains('-') }
            .flatMap { it.split(Regex("""[\s-]+""")) }
            .filter { it.length >= 2 && it !in stopConnectors }
            .toSet()
    }

    private val noiseWords = setOf(
        "make", "create", "build", "generate", "show", "video", "map", "animation", "animated",
        "travel", "trip", "tour", "journey", "route", "path", "please", "pls", "a", "an", "the",
        "with", "for", "me", "my", "in", "on", "of", "sec", "secs", "second", "seconds", "min",
        "mins", "minute", "minutes", "hour", "hours", "hr", "hrs", "s", "m", "h",
        "fast", "slow", "slowly", "cinematic", "beat", "sync", "synced", "highlight", "country", "orbit",
        "dark", "night", "satellite", "street", "topo", "terrain", "atlas", "reels", "shorts",
        "vertical", "square", "landscape", "drone", "fly", "zoom", "track", "blank", "pause", "nothing",
        "title", "card", "text", "underline", "draw", "mark", "border", "outline", "color", "colour", "ink",
        "line", "compare", "both", "together", "screen", "now", "next", "only", "will", "stay",
        "red", "blue", "green", "yellow", "gold", "orange", "pink", "purple", "white", "cyan",
        "march", "marching", "walk", "walking", "army", "troops", "soldier", "soldiers", "people",
        "crowd", "vector", "emerge", "rise", "stand", "preparation", "preparing", "camera", "overview", "wide", "facing",
        "missile", "missiles", "rocket", "rockets", "warhead", "ballistic", "nuke", "nuclear", "bomb",
        "strike", "impact", "crater", "hole", "fire", "flame", "flames", "burn", "burning", "explode",
        "explosion", "blast", "sky", "air", "space", "hit", "hits", "land", "lands", "crash", "crashes",
        "capital", "territory", "ground", "soil", "after", "going",
        "আমাকে", "একটা", "একটি", "ভিডিও", "ম্যাপ", "ম্যাপটা", "মানচিত্র", "মানচিত্রটা", "মাঠ", "মাঠটা", "অ্যানিমেশন",
        "বানাও", "তৈরি", "করো", "কর", "দাও", "দিবা", "দেখাও", "দেখা", "সুন্দর", "ভালো",
        "সেকেন্ড", "সেকেন্ডে", "মিনিট", "মিনিটে", "ঘন্টা", "ঘণ্টা",
        "দ্রুত", "স্লো", "আস্তে", "ধীরে", "রাত", "ডার্ক", "স্যাটেলাইট", "ভ্রমণ", "রুট",
        "বিট", "সিঙ্ক", "অডিও", "সহ", "সাথে", "দিয়ে", "দিয়ে", "করতে", "চাই", "চাচ্ছি", "যেতে", "যাব", "যাবে",
        "যাওয়ার", "যাওয়ার", "যায়", "যায়", "যাইতেছে", "যাচ্ছে", "যাচ্ছি", "গিয়ে", "গিয়ে", "পরে", "পর", "দের", "রাজধানী",
        "যাত্রা", "শহর", "দেশ", "দেশের", "স্থান", "সব", "পৃথিবীর", "প্রথমে", "সর্বপ্রথম", "প্রথম", "হাইলাইট", "বিরতি",
        "কিছু", "দেখাবে", "দেখতে", "না", "নাই", "নেই", "ফাঁকা", "আঁকো", "আঁক", "এঁকে", "একে", "আন্ডারলাইন", "মার্ক",
        "বর্ডার", "বডার", "সীমানা", "সীমান্ত", "কালি", "রঙ", "রং", "রেখা", "টানো", "টান", "দাগ", "উপর", "উপরে", "দিকে",
        "লাল", "নীল", "সবুজ", "হলুদ", "সোনালি", "কমলা", "গোলাপি", "গোলাপী", "বেগুনি", "সাদা", "সায়ান",
        "দুটো", "দুটি", "দুই", "একসাথে", "একই", "স্ক্রিনে", "স্কিনে", "আমি", "আমরা", "তুমি", "সে", "সেও", "তারা", "তাদের",
        "এবার", "এখন", "এটা", "এটার", "এই", "ওই", "ওখান", "ওখানে", "সেখান", "সেখানে", "থাকবে", "হোক", "যাই", "তবে", "কোনো", "কোন",
        "এ", "তে", "এর", "কে", "র", "চলো", "নিয়ে", "নিয়ে", "ঘুরে", "আসি", "আসুন", "শুধু", "খালি",
        "লাগাও", "লাগবে", "লাগবেনা", "লাগতেছে", "দরকার", "কখনো", "কিন্তু", "তবুও", "তাও", "একদম", "একেবারে",
        "করবে", "দিবে", "দেবে", "দিও", "বলিনি",
        "সোজা", "সুজা", "টুক", "টুকর", "পায়ে", "পায়ে", "হাঁটতে", "হাঁটবে", "হাঁটছে", "হেঁটে", "হাঁটা",
        "উঠবে", "উঠে", "উঠছে", "দাঁড়াবে", "সেনাবাহিনী", "সৈন্য", "আর্মি", "ফৌজ", "দল", "দলবল", "মানুষ", "মানুষজন", "জনগণ", "যোদ্ধা", "ভেক্টর",
        "প্রস্তুতি", "দুজনের", "দৃশ্য", "দৃশ্যটা", "দৃশ্যরহাটা", "ক্যামেরা", "ক্যামেরাগুলো", "কেমন", "ভাবে", "রাখো", "রাখ", "বোঝা", "কী", "কি", "করছে",
        "বলল", "বললেই", "বলে", "ঠিক", "যাইহোক", "এমন", "যেন", "হচ্ছে", "হয়ে", "হয়ে", "হয়", "হয়", "হলো", "উল্টো", "পাল্টা", "মুখোমুখি",
        "মিসাইল", "মিসাইলডা", "মিসাইলটা", "রকেট", "রকেটটা", "ক্ষেপণাস্ত্র", "ক্ষেপনাস্ত্র", "বোমা",
        "আকাশ", "আকাশে", "আকাশপথ", "আকাশপথে", "পথ", "পথে", "পড়বে", "পড়বে", "পড়ে", "পড়ে", "পড়লো", "পড়লো",
        "ভূখণ্ড", "ভূখণ্ডে", "ভূখন্ড", "ভূখন্ডে", "মাটি", "মাটিতে", "জমিন", "জমিনে", "এলাকা", "এলাকায়", "জায়গায়", "জায়গায়",
        "গর্ত", "আগুন", "আগুনে", "জ্বলবে", "জ্বলে", "ধরে", "ধরবে", "বিস্ফোরণ", "আঘাত", "হামলা", "উড়ে", "উড়ে", "উড়বে", "উড়বে",
        "নিক্ষেপ", "ছোড়া", "ছোঁড়া", "ছাড়া", "ছাড়া", "ছাড়াই", "ছাড়াই", "ধ্বংস", "ক্ষতি", "ধসে", "বাজে", "বিভিন্ন", "তো", "বা", "নাকি",
        "বিমান", "প্লেন", "ফ্লাইট", "উড়োজাহাজ", "উড়োজাহাজ", "হেলিকপ্টার", "চপার", "গাড়ি", "গাড়ি", "বাস", "ট্রাক", "বাইক",
        "ট্রেন", "রেল", "মেট্রো", "জাহাজ", "নৌকা", "বোট", "লঞ্চ", "স্টিমার", "ড্রোন", "থ্রিডি",
        "plane", "flight", "helicopter", "chopper", "car", "bus", "train", "ship", "boat", "3d", "flat",
        "ট্রেইল", "সংযোগ", "বাণিজ্যপথ", "বাণিজ্য", "যাতায়াত", "যাতায়াত", "চলাচল", "কানেক্ট",
        "ডটেড", "ড্যাশ", "ড্যাশড", "ভাঙা", "গ্লো", "গ্লোইং", "চকচকে", "জ্বলজ্বলে", "নিয়ন", "নিয়ন",
        "সলিড", "সরল", "কার্ভ", "বাঁকানো", "বাকা", "আর্ক", "উভয়", "উভয়", "ফেরা", "ফিরে", "রিটার্ন",
        "জুম", "ইন", "আউট", "ফোকাস", "কাছে", "দূরে", "বড়", "বড়", "পুরো", "পুরা", "বিশ্ব", "স্বাভাবিক", "রিসেট",
        "বাকি", "অন্যসব", "চারপাশ", "পাশের", "আশপাশ", "অন্ধকার", "কালো", "ঝাপসা", "ডিম", "আবছা", "অস্পষ্ট", "স্পটলাইট",
        "ফলো", "অনুসরণ", "পিছনে", "ভরাট", "ফিল", "চিহ্নিত", "আলাদা", "পালস", "ধুকধুক", "ব্লিঙ্ক", "কম্পন",
        "মোটা", "ভারী", "চিকন", "পাতলা", "সরু", "হালকা", "পিন", "মার্কার", "লোকেশন", "চরিত্র",
        "অনেকগুলো", "ঝাঁক", "ঝাক", "বৃষ্টি", "অজস্র", "কয়েকটা", "কয়েকটা", "একসঙ্গে", "একযোগে", "সমান্তরালে", "একবারে",
        "পরপর", "ধারাবাহিক", "ধারাবাহিকভাবে", "বিরতি", "ধাপে", "ধোঁয়া", "ধোয়া", "ধোঁয়া", "শেক", "কাঁপ", "পুড়ে", "পুড়ে",
        "শেষে", "অবশেষে", "সবশেষে", "তাড়াতাড়ি", "তাড়াতাড়ি", "ঝড়ের", "জোরে", "স্পিড", "ক্ষিপ্র",
        "zoom", "focus", "dim", "dark", "blur", "follow", "chase", "trail", "solid", "dotted", "dashed", "glow", "glowing",
        "neon", "curve", "curved", "pulse", "fill", "shade", "thick", "thin", "fine", "pin", "pins", "markers",
        "swarm", "barrage", "salvo", "volley", "simultaneous", "together", "sequential", "smoke", "shake", "finally",
        "তুলনা", "তুলনামূলক", "পার্থক্য", "সংখ্যা", "সেনা", "সৈনিক", "মিলিটারি", "সামরিক", "শক্তি",
        "বন্দুক", "রাইফেল", "অস্ত্র", "গোলাবারুদ", "যুদ্ধাস্ত্র", "ট্যাংক", "কামান", "হাতিয়ার", "হাতিয়ার",
        "জনসংখ্যা", "জনগণ", "লোকসংখ্যা", "নাগরিক", "পপুলেশন", "কোটি", "লাখ", "হাজার",
        "অর্থনৈতিক", "অর্থনীতি", "অবস্থা", "জিডিপি", "বাজেট", "রিজার্ভ", "ধনী", "ইকোনমি", "টাকা", "আর্থিক",
        "পরমাণু", "আয়তন", "আয়তন", "বর্গ", "কিলোমিটার", "কিমি", "এরিয়া", "এরিয়া", "জমি",
        "সবগুলো", "সবকিছু", "পাশাপাশি", "কার", "বেশি", "কম", "এগিয়ে", "এগিয়ে", "ভার্সেস",
        "পরিসংখ্যান", "রিপোর্ট", "তথ্য", "কত", "কতগুলো", "কতজন", "আগে",
        "comparison", "versus", "vs", "troops", "soldiers", "military", "personnel", "weapons", "gun", "guns",
        "rifle", "arms", "artillery", "tank", "tanks", "population", "citizens", "economy", "economic",
        "gdp", "wealth", "budget", "area", "territory", "stats", "statistics", "report", "strength", "power", "ranking",
        "সাল", "সালে", "সালের", "থামো", "ইতিহাস", "শতাব্দী", "রেঞ্জ", "রাডার", "বৃত্ত", "সার্কেল", "আওতা", "পাল্লা",
        "সতর্কতা", "অ্যালার্ট", "বিপদ", "ওয়ার্নিং", "ব্লকেড", "অবরোধ", "তীর", "লিখো", "লেখো", "লেখ", "লিখে",
        "নোট", "লেবেল", "কলআউট", "পয়েন্ট", "শিরোনাম", "ইন্ট্রো", "হুক", "হেডলাইন", "টাইটেল",
        "সাবটাইটেল", "ক্যাপশন", "ব্রেকিং", "ব্যানার", "লোয়ার", "লোয়ার", "থার্ড",
        "জোট", "ব্লক", "সদস্য", "অঞ্চল", "ন্যাটো", "নেটো", "ব্রিকস", "ব্রিক্স", "সার্ক", "আসিয়ান", "আসিয়ান",
        "ওআইসি", "জিসিসি", "ইইউ", "কোয়াড", "কোয়াড", "এসসিও", "অকাস", "গালফ", "উপসাগরীয়", "উপসাগরীয়",
        "nato", "brics", "saarc", "asean", "oic", "gcc", "quad", "sco", "aukus",
        "range", "radar", "circle", "radius", "callout", "alert", "warning", "blockade",
        "subtitle", "caption", "hook", "headline", "banner", "year", "era", "timeline", "hold", "freeze", "bloc", "alliance", "members",
        "নেতাদের", "নেতার", "নেতারা", "নাটো", "নাটোর", "ন্যাটোর", "নেটোর", "নেটও", "ন্যাট",
        "বিকস", "ব্রিক", "ব্রীকস", "ব্রিকসের", "সার্কভুক্ত", "সার্কে", "আসিয়ানভুক্ত", "কুয়াড", "কুয়াড",
        "জোটভুক্ত", "যোগবোধ", "জোটের", "অ্যালায়েন্স", "অ্যালায়েন্স",
        "অ্যাঙ্গেল", "এঙ্গেল", "এ্যাঙ্গেল", "ডিগ্রি", "ডিগ্রী", "টিল্ট", "হেলানো", "তির্যক", "কাত",
        "উপর", "ওপর", "টপ", "ভিউ", "লো", "ডান", "বাম", "বাঁ", "পিছন", "পেছন", "উল্টো", "বিপরীত",
        "যেকোনো", "যেকোন", "কোনাকুনি", "কৌণিক", "ঘোরাও", "ঘুরিয়ে", "ঘুরিয়ে", "সামনে", "সামনের", "নর্থ",
        "বাকিগুলো", "বাকিরা", "অন্যগুলো", "অন্য", "এগুলো", "বাদে", "ছাড়া", "ছাড়া", "বাদ",
        "দেশকে", "দেশগুলো", "দেশগুলি", "দেশের", "তিনটা", "তিনটি", "চারটা", "চারটি", "দুইটা",
        "মার্ক", "মাখ", "কালার", "ভিন্ন", "বিভিন্ন", "একেক", "আলাদা", "একসাথে", "ফোরকে", "4k",
        "সাড়ে", "সাড়ে", "আড়াই", "আড়াই", "দেড়", "দেড়", "আধা", "অর্ধেক", "ধরে", "পর্যন্ত", "হয়ে", "হয়ে", "যাক", "যাও", "পার", "পারে",
        "ইসমতলে", "ইসমুথলি", "স্মুথলি", "স্মুদলি", "স্মুথ", "স্মুদ", "সাবলীল", "মাখনের", "মতো", "মত", "খুব",
        "সিনেমা", "সিনেমার", "সিনেমাটিক", "সিনেম্যাটিক", "মুভি", "মুভির", "ফ্রেম", "লেটারবক্স", "ডকুমেন্টারি", "হলিউড", "স্টাইল",
        "গোয়েন্দা", "গোয়েন্দা", "স্পাই", "নজরদারি", "উপগ্রহ", "কৃত্রিম", "মহাকাশ",
        "সাবমেরিন", "ডুবোজাহাজ", "ডুবো", "পানির", "নিচ", "নিচে", "সমুদ্রের", "ট্যাঙ্ক", "ট্যাংকের", "আর্মার্ড", "আর্মার", "সাঁজোয়া", "সাঁজোয়া", "যুদ্ধযান",
        "কাউন্টার", "মিটার", "গণনা", "লাইভ", "ডাটা", "ডেটা", "বাড়তে", "বাড়তে", "থাকুক", "গুনতে",
        "ফ্লো", "অ্যারো", "এ্যারো", "ভক্স", "চওড়া", "চওড়া", "করিডোর",
        "ভাসিয়ে", "ভাসিয়ে", "ভেসে", "উঠবে", "উঠ", "তুলে", "ভাসমান", "ভাস", "পপ", "আউট", "জয়", "জয়", "অথবা",
        "উপকূল", "উপকূলে", "উপকূলীয়", "উপকূলীয়", "উপকূলবর্তী", "ঘেঁষে", "গড়ে", "গড়ে", "ওঠা", "উঠেছিল",
        "অঞ্চল", "অঞ্চলটি", "অঞ্চলে", "ছিল", "পূর্ব", "পশ্চিম", "পশ্চিমের", "পূর্বের", "প্রাচ্য", "পাশ্চাত্য",
        "গুরুত্বপূর্ণ", "সংযোগস্থল", "সংযোগ", "মিলনস্থল", "কেন্দ্রস্থল", "সেতুবন্ধন", "প্রবেশদ্বার", "মোহনা",
        "পথের", "বাণিজ্যের", "বাণিজ্যিক", "ব্যবসা", "সওদাগরি", "নৌবাণিজ্য", "সমুদ্রপথ", "সমুদ্রপথে", "জলপথ", "স্থলপথ",
        "রেশম", "সিল্ক", "মসলা", "পণ্য", "কার্গো", "রপ্তানি", "আমদানি", "ঐতিহাসিক", "প্রাচীন", "সভ্যতা",
        "সাম্রাজ্য", "শিক্ষামূলক", "এডুকেশন", "পাঠ", "জানুন", "ভৌগোলিক", "ভূগোল", "কাহিনী", "কাহিনি", "গল্প",
        "কৌশলগত", "অবস্থান", "তীরে", "বন্দর", "সমুদ্র",
        "coast", "coastal", "shore", "shoreline", "junction", "crossroads", "corridor", "maritime",
        "trade", "commerce", "merchant", "cargo", "historical", "documentary", "educational", "ancient",
        "civilization", "empire", "geography", "explained", "strategic", "gateway", "bridge", "east", "west",
        "angle", "tilt", "bearing", "overhead", "top-down", "degree", "degrees", "right", "left", "behind", "reverse", "diagonal", "multicolor", "different", "smoothly", "smooth"
    )

    private val countryCapitalNames = mapOf(
        "Bangladesh" to "Dhaka",
        "India" to "New Delhi",
        "Pakistan" to "Islamabad",
        "Nepal" to "Kathmandu",
        "Bhutan" to "Thimphu",
        "Sri Lanka" to "Colombo",
        "South Korea" to "Seoul",
        "Japan" to "Tokyo",
        "China" to "Beijing",
        "Taiwan" to "Taipei",
        "Thailand" to "Bangkok",
        "Malaysia" to "Kuala Lumpur",
        "Indonesia" to "Jakarta",
        "Vietnam" to "Hanoi",
        "Philippines" to "Manila",
        "Saudi Arabia" to "Riyadh",
        "UAE" to "Abu Dhabi",
        "Qatar" to "Doha",
        "Oman" to "Muscat",
        "Kuwait" to "Kuwait City",
        "Turkey" to "Ankara",
        "Iran" to "Tehran",
        "Iraq" to "Baghdad",
        "Egypt" to "Cairo",
        "United Kingdom" to "London",
        "France" to "Paris",
        "Germany" to "Berlin",
        "Italy" to "Rome",
        "Spain" to "Madrid",
        "Portugal" to "Lisbon",
        "Netherlands" to "Amsterdam",
        "Austria" to "Vienna",
        "Czechia" to "Prague",
        "Greece" to "Athens",
        "Sweden" to "Stockholm",
        "Norway" to "Oslo",
        "Iceland" to "Reykjavik",
        "Russia" to "Moscow",
        "Kenya" to "Nairobi",
        "Ethiopia" to "Addis Ababa",
        "United States" to "Washington D.C.",
        "Mexico" to "Mexico City",
        "Argentina" to "Buenos Aires"
    )

    fun analyzeAndBuildProject(
        rawPrompt: String,
        currentProject: VideoProject,
        audioTrack: AudioTrackInfo? = currentProject.audioTrack,
        learnedMemory: AdaptivePreferenceEngine.AdaptiveMemorySnapshot? = null,
        appendMode: Boolean = false
    ): GenerationResult {
        val normalized = normalizeBengaliInput(rawPrompt.trim())
        val lower = normalized.lowercase()
        val learnedRules = learnedMemory?.learnedRules ?: emptyList()

        // Timeline Reset / Undo Voice & Text Commands
        if (BrainLexicon.isClearAllCommand(lower)) {
            val cleared = currentProject.copy(
                title = "New GeoMotion Video",
                scenes = emptyList(),
                lastModifiedMs = System.currentTimeMillis()
            )
            return GenerationResult(
                project = cleared,
                report = DecisionReport(
                    originalPrompt = rawPrompt,
                    understoodSummary = "টাইমলাইন পরিষ্কার করা হয়েছে (Cleared)",
                    correctionsApplied = emptyList(),
                    detectedMood = "Clean Reset",
                    stopCount = 0,
                    commandAction = TimelineCommandAction.CLEAR_ALL
                )
            )
        }
        if (BrainLexicon.isUndoCommand(lower)) {
            val undoneScenes = if (currentProject.scenes.isNotEmpty()) currentProject.scenes.dropLast(1) else emptyList()
            val undone = currentProject.copy(
                scenes = undoneScenes,
                lastModifiedMs = System.currentTimeMillis()
            )
            return GenerationResult(
                project = undone,
                report = DecisionReport(
                    originalPrompt = rawPrompt,
                    understoodSummary = "আগের ধাপ বাতিল করা হয়েছে (Undo)",
                    correctionsApplied = emptyList(),
                    detectedMood = "Undo Step",
                    stopCount = undoneScenes.size,
                    commandAction = TimelineCommandAction.UNDO_LAST
                )
            )
        }

        val defaultStyle = learnedMemory?.takeIf { it.experienceCount > 0 }?.preferredStyle ?: currentProject.mapStyle
        val inferredStyle = inferMapStyle(lower, defaultStyle)
        val inferredAspect = inferAspectRatio(lower, currentProject.aspectRatio)
        val (inferredTransition, moodLabel, beatSyncRequested) = inferMoodAndMotion(lower)
        val inferredTilt = inferTiltDegrees(lower, learnedMemory?.takeIf { it.experienceCount > 0 }?.preferredTiltDegrees ?: 24f)
        val inferredEasing = inferEasingCurve(lower, learnedMemory?.takeIf { it.experienceCount > 0 }?.preferredEasing ?: EasingCurve.CINEMATIC_EASE)
        val extraPlaces = learnedMemory?.learnedPlaces ?: emptyList()

        val corrections = mutableListOf<String>()

        // Split sequential & coordinated multi-action clauses
        val clauses = splitPromptClauses(normalized)

        // Check whether this single-clause prompt is a conversational follow-up modification on the existing timeline
        val lastExisting = currentProject.scenes.lastOrNull()
        val firstClause = clauses.first()
        val firstClausePlaces = extractOrderedPlacesSmart(firstClause, mutableListOf(), extraPlaces)
        val firstOverlays = parseClauseOverlays(firstClause, firstClause.lowercase())
        val firstHasBlocs = GeopoliticalBlocsCatalog.findMatchingBlocs(lower).isNotEmpty() ||
            GeopoliticalBlocsCatalog.hasGenericAllianceIntent(lower)
        val isComparisonRefUpdate = lastExisting?.sceneType == SceneType.COUNTRY_COMPARISON &&
            firstClausePlaces.isEmpty() &&
            !firstHasBlocs &&
            !isFollowUpAppendPrompt(lower, learnedRules) &&
            (BrainLexicon.extractOrderedStatMetrics(lower).isNotEmpty() || isFollowUpModificationClause(lower))

        val isPureTitleIntroOnly = (isTitleClause(lower) || firstOverlays.hookTitle != null) &&
            firstOverlays.calloutPair == null &&
            firstOverlays.rangeKm == null &&
            firstOverlays.yearRange == null &&
            firstOverlays.lowerThird == null &&
            !lower.contains("এখানে") &&
            !lower.contains("এই দৃশ্যে")

        val isReferentialModifyOnly = currentProject.scenes.isNotEmpty() &&
            clauses.size == 1 &&
            !firstHasBlocs &&
            !isDualPreparationClause(lower, learnedRules) &&
            !isCompareCountriesClause(lower, learnedRules) &&
            !isEmergeMarchClause(lower, learnedRules) &&
            !isMissileClause(lower, learnedRules) &&
            !isBlankClause(lower, learnedRules) &&
            !isPureTitleIntroOnly &&
            (!isComparisonStatsClause(lower, learnedRules) || isComparisonRefUpdate) &&
            firstClausePlaces.isEmpty() &&
            (appendMode || isFollowUpModificationClause(lower) || isComparisonRefUpdate)

        if (isReferentialModifyOnly) {
            val cLower = firstClause.lowercase()
            val modDur = extractDurationMs(cLower)
            val modColor = inferColorHex(cLower, learnedRules)
            val modSlow = isSlowDrawClause(cLower, learnedRules)
            val modNegatedBorder = hasNegatedBorder(cLower)
            val modDraw = isDrawBorderClause(cLower, learnedRules)
            val modVehicle = inferExplicitVehicle(cLower, learnedRules)
            val modTilt = inferTiltDegreesOrNull(cLower)
            val modBearing = BrainLexicon.inferCameraBearingOrNull(cLower)
            val modOrbit = BrainLexicon.isOrbitRequested(cLower)
            val modStyle = inferMapStyleOrNull(cLower)
            val modFocusMode = BrainLexicon.inferCameraFocusMode(cLower)
            val modDim = BrainLexicon.isDimSurroundingsRequested(cLower)
            val modFollow = BrainLexicon.isFollowCameraRequested(cLower)
            val modHighlightStyle = BrainLexicon.inferHighlightStyle(cLower)
            val modBorderWidth = BrainLexicon.inferBorderWidthPx(cLower)
            val modPinCount = BrainLexicon.extractPinCount(cLower)
            val modTrailStyle = BrainLexicon.inferTrailLineStyle(cLower)
            val modTrailDir = BrainLexicon.inferTrailDirection(cLower)
            val modSpeed = BrainLexicon.inferActionSpeed(cLower)
            val modMetrics = BrainLexicon.extractOrderedStatMetrics(cLower)
            val modOverlays = parseClauseOverlays(firstClause, cLower)
            val modLimit = BrainLexicon.extractSelectionLimitOrNull(cLower)

            val lastIdx = currentProject.scenes.lastIndex
            val last = currentProject.scenes[lastIdx]
            val wantsBorderUpdate = !modNegatedBorder && (modDraw || modOverlays.popOut3D || (modColor != null && modOverlays.calloutPair == null && modOverlays.rangeKm == null && modOverlays.statCounter == null))
            val ringZoom = modOverlays.rangeKm?.let { computeRangeRingZoom(last.lat, it) }
            val trimmedExtra = if (modLimit != null && last.extraHighlightCountries.size > modLimit) {
                last.extraHighlightCountries.take(modLimit)
            } else if (BrainLexicon.wantsDistinctMultiColors(cLower) && last.extraHighlightCountries.isNotEmpty()) {
                last.extraHighlightCountries.mapIndexed { i, layer -> layer.copy(colorHex = distinctCountryColor(i)) }
            } else {
                last.extraHighlightCountries
            }
            val updatedZoom = when {
                ringZoom != null -> minOf(last.zoom, ringZoom)
                modFocusMode == CameraFocusMode.ZOOM_IN -> (last.zoom + 2.2f).coerceIn(5.0f, 15.0f)
                modFocusMode == CameraFocusMode.ZOOM_OUT_RESET -> 2.4f
                else -> last.zoom
            }
            val updatedComparisonMetrics = if (last.sceneType == SceneType.COUNTRY_COMPARISON && modMetrics.isNotEmpty()) {
                val wantsMoveFirst = (cLower.contains("আগে") || cLower.contains("প্রথমে") || cLower.contains("first")) &&
                    !cLower.contains("শুধু") && !cLower.contains("only")
                if (wantsMoveFirst && modMetrics.size < last.comparisonMetrics.size) {
                    (modMetrics + last.comparisonMetrics).distinct()
                } else {
                    modMetrics
                }
            } else {
                last.comparisonMetrics
            }
            val updatedLast = attachOverlays(
                scene = last.copy(
                    durationMs = modDur ?: last.durationMs,
                    transitionMs = minOf(last.transitionMs, modDur ?: last.durationMs),
                    zoom = updatedZoom,
                    sceneType = when {
                        last.sceneType == SceneType.COUNTRY_COMPARISON -> SceneType.COUNTRY_COMPARISON
                        modOrbit -> SceneType.ORBIT_360
                        modFocusMode == CameraFocusMode.ZOOM_OUT_RESET -> SceneType.FLY_TO_PLACE
                        modNegatedBorder && last.sceneType == SceneType.COUNTRY_HIGHLIGHT -> SceneType.FLY_TO_PLACE
                        (wantsBorderUpdate || modDim) && WorldAtlasData.findCountryHighlight(last.highlightCountry ?: last.placeName) != null ->
                            SceneType.COUNTRY_HIGHLIGHT
                        else -> last.sceneType
                    },
                    highlightCountry = if (modNegatedBorder || modFocusMode == CameraFocusMode.ZOOM_OUT_RESET) null else (
                        last.highlightCountry ?: if ((wantsBorderUpdate || modDim) && WorldAtlasData.findCountryHighlight(last.placeName) != null) last.placeName else null
                    ),
                    borderColorHex = if (modNegatedBorder) null else (modColor ?: last.borderColorHex),
                    extraHighlightCountries = if (modNegatedBorder) emptyList() else trimmedExtra,
                    borderDrawSpeedSlow = if (modNegatedBorder) false else (modSlow || last.borderDrawSpeedSlow),
                    borderWidthPx = if (BrainLexicon.thickBorderStems.any { cLower.contains(it) } || BrainLexicon.thinBorderStems.any { cLower.contains(it) }) modBorderWidth else last.borderWidthPx,
                    pinCount = if (BrainLexicon.pinCommandStems.any { cLower.contains(it) }) modPinCount else last.pinCount,
                    dimSurroundings = when {
                        modFocusMode == CameraFocusMode.ZOOM_OUT_RESET -> false
                        modDim -> true
                        else -> last.dimSurroundings
                    },
                    followActionCamera = modFollow || last.followActionCamera,
                    cameraFocusMode = if (modFocusMode != CameraFocusMode.AUTO) modFocusMode else last.cameraFocusMode,
                    highlightStyle = if (BrainLexicon.highlightGlowStems.any { cLower.contains(it) } ||
                        BrainLexicon.highlightPulseStems.any { cLower.contains(it) } ||
                        BrainLexicon.highlightSolidStems.any { cLower.contains(it) }
                    ) modHighlightStyle else last.highlightStyle,
                    trailLineStyle = if (modTrailStyle != TrailLineStyle.CURVED) modTrailStyle else last.trailLineStyle,
                    trailDirection = if (modTrailDir != TrailDirection.FORWARD) modTrailDir else last.trailDirection,
                    actionSpeed = if (modSpeed != ActionSpeed.NORMAL) modSpeed else last.actionSpeed,
                    vehicleType = modVehicle ?: last.vehicleType,
                    bearing = modBearing ?: if (modOrbit) 45f else last.bearing,
                    tiltDegrees = when {
                        modFocusMode == CameraFocusMode.ZOOM_OUT_RESET -> 0f
                        modTilt != null -> modTilt
                        modOrbit -> maxOf(34f, last.tiltDegrees)
                        else -> last.tiltDegrees
                    },
                    mapStyleOverride = modStyle ?: last.mapStyleOverride,
                    comparisonMetrics = updatedComparisonMetrics,
                    subtitle = if (last.sceneType == SceneType.COUNTRY_COMPARISON && updatedComparisonMetrics.isNotEmpty()) {
                        updatedComparisonMetrics.joinToString(" • ") { it.displayBn }
                    } else {
                        last.subtitle
                    }
                ),
                overlays = modOverlays,
                calloutLat = last.lat,
                calloutLon = last.lon,
                ringName = last.placeName,
                ringLat = last.lat,
                ringLon = last.lon,
                overlayColor = modColor,
                defaultAccent = last.accentColorHex
            )
            val updatedList = currentProject.scenes.toMutableList().apply { set(lastIdx, updatedLast) }
            val updatedProject = currentProject.copy(
                scenes = enforceOneHourCap(updatedList),
                lastModifiedMs = System.currentTimeMillis()
            )
            return GenerationResult(
                project = updatedProject,
                report = DecisionReport(
                    originalPrompt = rawPrompt,
                    understoodSummary = "Updated #${lastIdx + 1} (${updatedLast.placeName}) • ${com.example.model.formatDurationHms(updatedLast.durationMs)}",
                    correctionsApplied = listOf("Applied follow-up update to previous scene"),
                    detectedMood = moodLabel,
                    stopCount = updatedProject.scenes.size
                )
            )
        }

        val shouldAppendToExisting = currentProject.scenes.isNotEmpty() &&
            (appendMode || isFollowUpAppendPrompt(lower, learnedRules))

        val baseScenesSeed: MutableList<AnimationScene> = if (shouldAppendToExisting) {
            currentProject.scenes.toMutableList()
        } else {
            mutableListOf()
        }

        val builtScenes = mutableListOf<AnimationScene>()
        var addedNewContent = false

        if (clauses.size >= 2 || shouldAppendToExisting) {
            for (clause in clauses) {
                val cLower = clause.lowercase()
                val clauseDuration = extractDurationMs(cLower)
                val clauseStyle = inferMapStyleOrNull(cLower)
                val clauseColor = inferColorHex(cLower, learnedRules)
                val clauseSlowDraw = isSlowDrawClause(cLower, learnedRules)
                val allPriorScenes = baseScenesSeed + builtScenes

                // 1a. Dual Forces Preparation & Marching Overview Camera ("দুজনের প্রস্তুতি দেখাও")
                if (isDualPreparationClause(cLower, learnedRules)) {
                    val explicitInClause = extractOrderedPlaces(clause, corrections, extraPlaces)
                    val layers = collectHighlightedLayersForCompare(allPriorScenes, explicitInClause, clauseColor, inferredStyle)
                    val marchVehicle = inferExplicitVehicle(cLower, learnedRules)
                        ?: allPriorScenes.lastOrNull { it.vehicleType == VehicleType.ARMY || it.vehicleType == VehicleType.PEOPLE }?.vehicleType
                        ?: VehicleType.ARMY
                    val dualUnits = collectDualMarchUnits(allPriorScenes, layers, marchVehicle, extraPlaces)
                    if (layers.isNotEmpty() || dualUnits.isNotEmpty()) {
                        val fitLayers = if (layers.isNotEmpty()) layers else dualUnits.map { HighlightedCountryLayer(it.originName, it.colorHex) }.distinctBy { it.countryName }
                        val (fitLat, fitLon, fitZoom) = computeBoundingCamera(fitLayers, extraPlaces)
                        builtScenes.add(
                            AnimationScene(
                                sceneType = SceneType.COUNTRY_HIGHLIGHT,
                                placeName = fitLayers.joinToString(" ⚔ ") { it.countryName },
                                subtitle = "Both Forces Emerging & Advancing",
                                lat = fitLat,
                                lon = fitLon,
                                zoom = fitZoom,
                                tiltDegrees = inferTiltDegrees(cLower, 16f),
                                durationMs = (clauseDuration ?: 8_000L).coerceIn(1_000L, 3_600_000L),
                                transitionMs = minOf(1_500L, (clauseDuration ?: 8_000L) / 2),
                                easingCurve = inferredEasing,
                                vehicleType = marchVehicle,
                                emergeOriginFromMap = true,
                                extraHighlightCountries = fitLayers,
                                dualMarchUnits = dualUnits,
                                mapStyleOverride = clauseStyle,
                                accentColorHex = (clauseStyle ?: inferredStyle).accentHex
                            )
                        )
                        addedNewContent = true
                        continue
                    }
                }

                val overlays = parseClauseOverlays(clause, cLower)
                val clauseFocusMode = BrainLexicon.inferCameraFocusMode(cLower)
                val clauseDim = BrainLexicon.isDimSurroundingsRequested(cLower)
                val clauseFollow = BrainLexicon.isFollowCameraRequested(cLower) || clauseFocusMode == CameraFocusMode.FOLLOW_ACTION
                val clauseHighlightStyle = BrainLexicon.inferHighlightStyle(cLower)
                val clauseBorderWidth = BrainLexicon.inferBorderWidthPx(cLower)
                val clausePinCount = BrainLexicon.extractPinCount(cLower)
                val clauseTrailStyle = BrainLexicon.inferTrailLineStyle(cLower)
                val clauseTrailDir = BrainLexicon.inferTrailDirection(cLower)
                val clauseSpeed = BrainLexicon.inferActionSpeed(cLower)

                // 1a-stats. Country Comparison & Single-Country Statistics (Exact Metric Order + Smooth Pacing)
                if (isComparisonStatsClause(cLower, learnedRules)) {
                    val explicitInClause = extractOrderedPlacesSmart(clause, corrections, extraPlaces)
                    val targetCountries = resolveCountryNamesForComparison(explicitInClause, allPriorScenes)
                    if (targetCountries.isNotEmpty()) {
                        val compScene = buildComparisonScene(
                            countryNames = targetCountries,
                            clauseLower = cLower,
                            requestedDurationMs = clauseDuration,
                            clauseStyle = clauseStyle,
                            clauseColor = clauseColor,
                            inferredStyle = inferredStyle,
                            inferredEasing = inferredEasing,
                            extraPlaces = extraPlaces
                        )
                        builtScenes.add(
                            attachOverlays(
                                scene = compScene,
                                overlays = overlays,
                                calloutLat = compScene.lat,
                                calloutLon = compScene.lon,
                                ringName = compScene.placeName,
                                ringLat = compScene.lat,
                                ringLon = compScene.lon,
                                overlayColor = clauseColor,
                                defaultAccent = compScene.accentColorHex
                            )
                        )
                        addedNewContent = true
                        continue
                    }
                }

                val clauseBearing = BrainLexicon.inferCameraBearingOrNull(cLower)
                val clauseOrbit = BrainLexicon.isOrbitRequested(cLower)

                // 1a-bloc. Geopolitical Alliances & Regional Blocs (NATO, BRICS, EU, SAARC, OIC, Middle East, Generic Alliance)
                val matchedBlocs = GeopoliticalBlocsCatalog.findMatchingBlocs(cLower)
                val rawBlocPlaces = extractOrderedPlacesSmart(clause, corrections, extraPlaces)
                val hasGenericAlliance = matchedBlocs.isEmpty() && GeopoliticalBlocsCatalog.hasGenericAllianceIntent(cLower)
                if (matchedBlocs.isNotEmpty() || (hasGenericAlliance && rawBlocPlaces.size < 2)) {
                    val effectiveBlocs = if (matchedBlocs.isNotEmpty()) {
                        matchedBlocs
                    } else {
                        listOf(GeopoliticalBlocsCatalog.allBlocs.first { it.id == "NATO" })
                    }
                    val blocScene = buildBlocScene(
                        blocs = effectiveBlocs,
                        clauseLower = cLower,
                        explicitSubsetPlaces = rawBlocPlaces,
                        requestedDurationMs = clauseDuration,
                        clauseStyle = clauseStyle,
                        clauseColor = clauseColor,
                        clauseSlowDraw = clauseSlowDraw,
                        clauseHighlightStyle = clauseHighlightStyle,
                        clauseBorderWidth = clauseBorderWidth,
                        clauseDim = clauseDim,
                        clauseBearing = clauseBearing ?: if (clauseOrbit) 45f else null,
                        clauseOrbit = clauseOrbit,
                        inferredStyle = inferredStyle,
                        inferredEasing = inferredEasing,
                        overlays = overlays,
                        extraPlaces = extraPlaces,
                        learnedRules = learnedRules
                    )
                    builtScenes.add(blocScene)
                    addedNewContent = true
                    continue
                }

                // 1b. Multi-country simultaneous screen comparison / arbitrary subset marking & spotlight dimming
                val explicitCountriesInClause = rawBlocPlaces.filter { WorldAtlasData.findCountryHighlight(it.nameEn) != null }
                val isDirectMultiCountryMark = explicitCountriesInClause.size >= 2 &&
                    !isRouteLineClause(cLower, learnedRules) &&
                    !isMissileClause(cLower, learnedRules) &&
                    !isEmergeMarchClause(cLower, learnedRules) &&
                    !hasNegatedBorder(cLower) &&
                    (isDrawBorderClause(cLower, learnedRules) || clauseDim || BrainLexicon.extractSelectionLimitOrNull(cLower) != null)
                if (isCompareCountriesClause(cLower, learnedRules) || isDirectMultiCountryMark) {
                    val selectionLimit = BrainLexicon.extractSelectionLimitOrNull(cLower)
                    val layers = collectHighlightedLayersForCompare(
                        priorScenes = allPriorScenes,
                        explicitInClause = rawBlocPlaces,
                        overrideColor = clauseColor,
                        style = inferredStyle,
                        selectionLimit = selectionLimit,
                        forceDistinctColors = isDirectMultiCountryMark && clauseColor == null || BrainLexicon.wantsDistinctMultiColors(cLower)
                    )
                    if (layers.isNotEmpty()) {
                        val (fitLat, fitLon, fitZoom) = computeBoundingCamera(layers, extraPlaces)
                        val dur = (clauseDuration ?: 5_500L).coerceIn(1_000L, 3_600_000L)
                        builtScenes.add(
                            attachOverlays(
                                scene = AnimationScene(
                                    sceneType = if (clauseOrbit) SceneType.ORBIT_360 else SceneType.COUNTRY_HIGHLIGHT,
                                    placeName = layers.joinToString(" & ") { it.countryName },
                                    subtitle = if (clauseDim) "Spotlight Focus • ${layers.size} Countries" else "Highlighted Countries • ${layers.size}",
                                    lat = fitLat,
                                    lon = fitLon,
                                    zoom = fitZoom,
                                    bearing = clauseBearing ?: if (clauseOrbit) 45f else 0f,
                                    tiltDegrees = if (clauseOrbit) maxOf(34f, inferTiltDegrees(cLower, 18f)) else inferTiltDegrees(cLower, 12f),
                                    durationMs = dur,
                                    transitionMs = minOf(1_400L, dur / 2),
                                    easingCurve = inferredEasing,
                                    vehicleType = VehicleType.NONE,
                                    borderDrawSpeedSlow = clauseSlowDraw,
                                    borderWidthPx = clauseBorderWidth,
                                    highlightStyle = clauseHighlightStyle,
                                    dimSurroundings = clauseDim,
                                    highlightCountry = layers.firstOrNull()?.countryName,
                                    borderColorHex = layers.firstOrNull()?.colorHex,
                                    extraHighlightCountries = layers,
                                    mapStyleOverride = clauseStyle,
                                    accentColorHex = (clauseStyle ?: inferredStyle).accentHex
                                ),
                                overlays = overlays,
                                calloutLat = fitLat,
                                calloutLon = fitLon,
                                ringName = layers.first().countryName,
                                ringLat = fitLat,
                                ringLon = fitLon,
                                overlayColor = clauseColor,
                                defaultAccent = (clauseStyle ?: inferredStyle).accentHex
                            )
                        )
                        addedNewContent = true
                        continue
                    }
                }

                // 2. Blank / Nothing clause
                if (isBlankClause(cLower, learnedRules)) {
                    val lastValid = allPriorScenes.lastOrNull()
                    builtScenes.add(
                        AnimationScene(
                            sceneType = SceneType.BLANK_PAUSE,
                            placeName = "Pause / Blank",
                            subtitle = "Silent Interval",
                            lat = lastValid?.lat ?: 23.8103,
                            lon = lastValid?.lon ?: 90.4125,
                            zoom = lastValid?.zoom ?: 6f,
                            durationMs = (clauseDuration ?: 2_000L).coerceIn(1_000L, 3_600_000L),
                            transitionMs = 300L,
                            mapStyleOverride = clauseStyle,
                            accentColorHex = (clauseStyle ?: inferredStyle).accentHex
                        )
                    )
                    addedNewContent = true
                    continue
                }

                val rawClausePlaces = extractOrderedPlacesSmart(clause, corrections, extraPlaces)

                // 3. Title Card / YouTube Intro Hook Card clause
                if ((isTitleClause(cLower) || overlays.hookTitle != null) &&
                    rawClausePlaces.isEmpty() &&
                    overlays.rangeKm == null &&
                    overlays.calloutPair == null &&
                    overlays.yearRange == null &&
                    !isEmergeMarchClause(cLower, learnedRules)
                ) {
                    val lastValid = allPriorScenes.lastOrNull()
                    val titleStr = overlays.hookTitle ?: clause.take(60)
                    builtScenes.add(
                        AnimationScene(
                            sceneType = SceneType.TEXT_TITLE_CARD,
                            placeName = titleStr,
                            subtitle = overlays.lowerThird ?: "Documentary Title Card",
                            lat = lastValid?.lat ?: 23.8103,
                            lon = lastValid?.lon ?: 90.4125,
                            zoom = lastValid?.zoom ?: 6f,
                            tiltDegrees = 0f,
                            durationMs = (clauseDuration ?: 4_500L).coerceIn(1_000L, 3_600_000L),
                            transitionMs = 600L,
                            vehicleType = VehicleType.NONE,
                            hookTitleText = titleStr,
                            lowerThirdText = overlays.lowerThird,
                            mapStyleOverride = clauseStyle,
                            accentColorHex = (clauseStyle ?: inferredStyle).accentHex
                        )
                    )
                    addedNewContent = true
                    continue
                }

                // 4. Places / Countries / Ballistic Missile Strike / Map-Emerging Vector Army Marching / 5-System Control
                val capitalResolved = resolveCapitalIfRequested(cLower, rawClausePlaces, extraPlaces)
                val clausePlaces = orderOriginWaypointTarget(cLower, capitalResolved)
                val isMissile = isMissileClause(cLower, learnedRules)
                val isEmergeMarch = !isMissile && isEmergeMarchClause(cLower, learnedRules)

                if (isMissile && clausePlaces.isNotEmpty()) {
                    val missileDrawBorder = !hasNegatedBorder(cLower) && (isDrawBorderClause(cLower, learnedRules) || clauseColor != null)
                    val missileCount = BrainLexicon.extractMissileCount(cLower)
                    val missilePattern = BrainLexicon.inferLaunchPattern(cLower, missileCount)
                    val missileSmoke = BrainLexicon.impactSmokeStems.any { cLower.contains(it) } ||
                        BrainLexicon.impactFireStems.any { cLower.contains(it) } ||
                        missileCount >= 3
                    val missileShake = BrainLexicon.impactShakeStems.any { cLower.contains(it) } || missileCount >= 2
                    val missileBuilt = buildMissileScenes(
                        places = clausePlaces,
                        allPriorScenes = allPriorScenes,
                        requestedDurationMs = clauseDuration,
                        clauseTilt = inferTiltDegrees(cLower, inferredTilt),
                        clauseColor = clauseColor,
                        clauseStyle = clauseStyle,
                        inferredStyle = inferredStyle,
                        inferredTransition = inferredTransition,
                        inferredEasing = inferredEasing,
                        drawBorder = missileDrawBorder,
                        missileCount = missileCount,
                        launchPattern = missilePattern,
                        impactSmoke = missileSmoke,
                        impactShake = missileShake,
                        followCamera = clauseFollow,
                        dimSurroundings = clauseDim,
                        actionSpeed = clauseSpeed
                    ).mapIndexed { mIdx, ms ->
                        if (mIdx == 0) ms.copy(startYear = overlays.yearRange?.first ?: ms.startYear, endYear = overlays.yearRange?.second ?: ms.endYear)
                        else attachOverlays(ms, overlays, ms.lat, ms.lon, ms.placeName, ms.lat, ms.lon, clauseColor, ms.accentColorHex)
                    }
                    builtScenes.addAll(missileBuilt)
                    addedNewContent = true
                    continue
                }

                // 4b. Referential Camera Zoom / Angle / Dim / Follow / Pin / Border / YouTube Overlays with no new explicit place
                val hasOverlayIntent = overlays.hasAny()
                val hasAngleUpdate = clauseBearing != null || inferTiltDegreesOrNull(cLower) != null || clauseOrbit
                if (clausePlaces.isEmpty() && !isEmergeMarch &&
                    (clauseFocusMode != CameraFocusMode.AUTO || clauseDim || clauseFollow || hasOverlayIntent || hasAngleUpdate ||
                        BrainLexicon.pinCommandStems.any { cLower.contains(it) } || isDrawBorderClause(cLower, learnedRules))
                ) {
                    val lastValid = (baseScenesSeed + builtScenes).lastOrNull {
                        it.sceneType != SceneType.BLANK_PAUSE && it.sceneType != SceneType.TEXT_TITLE_CARD
                    }
                    if (lastValid != null) {
                        val isPureModifierOnly = clauseFocusMode == CameraFocusMode.AUTO && clauseDuration == null &&
                            (clauseDim || clauseFollow || hasOverlayIntent || hasAngleUpdate || isDrawBorderClause(cLower, learnedRules) ||
                                BrainLexicon.pinCommandStems.any { cLower.contains(it) })
                        if (isPureModifierOnly && builtScenes.isNotEmpty() &&
                            builtScenes.last().sceneType != SceneType.BLANK_PAUSE &&
                            builtScenes.last().sceneType != SceneType.TEXT_TITLE_CARD
                        ) {
                            val idxToPatch = builtScenes.lastIndex
                            val targetScene = builtScenes[idxToPatch]
                            val canHighlight = !hasNegatedBorder(cLower) && (isDrawBorderClause(cLower, learnedRules) || clauseDim || overlays.popOut3D) &&
                                WorldAtlasData.findCountryHighlight(targetScene.placeName) != null
                            val hasExplicitHighlightStyle = BrainLexicon.highlightGlowStems.any { cLower.contains(it) } ||
                                BrainLexicon.highlightPulseStems.any { cLower.contains(it) } ||
                                BrainLexicon.highlightSolidStems.any { cLower.contains(it) }
                            val hasExplicitBorderWidth = BrainLexicon.thickBorderStems.any { cLower.contains(it) } ||
                                BrainLexicon.thinBorderStems.any { cLower.contains(it) }
                            val ringZoom = overlays.rangeKm?.let { computeRangeRingZoom(targetScene.lat, it) }
                            val patchedTilt = inferTiltDegreesOrNull(cLower) ?: if (clauseOrbit) maxOf(34f, targetScene.tiltDegrees) else targetScene.tiltDegrees
                            builtScenes[idxToPatch] = attachOverlays(
                                scene = targetScene.copy(
                                    sceneType = if (clauseOrbit) SceneType.ORBIT_360 else targetScene.sceneType,
                                    zoom = if (ringZoom != null) minOf(targetScene.zoom, ringZoom) else targetScene.zoom,
                                    bearing = clauseBearing ?: if (clauseOrbit) 45f else targetScene.bearing,
                                    tiltDegrees = patchedTilt,
                                    dimSurroundings = clauseDim || targetScene.dimSurroundings,
                                    followActionCamera = clauseFollow || targetScene.followActionCamera,
                                    borderWidthPx = if (hasExplicitBorderWidth) clauseBorderWidth else targetScene.borderWidthPx,
                                    highlightStyle = if (hasExplicitHighlightStyle) clauseHighlightStyle else targetScene.highlightStyle,
                                    pinCount = maxOf(targetScene.pinCount, clausePinCount),
                                    highlightCountry = targetScene.highlightCountry ?: if (canHighlight) targetScene.placeName else null,
                                    borderColorHex = if (overlays.calloutPair == null && overlays.rangeKm == null) (clauseColor ?: targetScene.borderColorHex) else targetScene.borderColorHex
                                ),
                                overlays = overlays,
                                calloutLat = targetScene.lat,
                                calloutLon = targetScene.lon,
                                ringName = targetScene.placeName,
                                ringLat = targetScene.lat,
                                ringLon = targetScene.lon,
                                overlayColor = clauseColor,
                                defaultAccent = targetScene.accentColorHex
                            )
                        } else {
                            val hasExplicitHighlightStyle = BrainLexicon.highlightGlowStems.any { cLower.contains(it) } ||
                                BrainLexicon.highlightPulseStems.any { cLower.contains(it) } ||
                                BrainLexicon.highlightSolidStems.any { cLower.contains(it) }
                            val hasExplicitBorderWidth = BrainLexicon.thickBorderStems.any { cLower.contains(it) } ||
                                BrainLexicon.thinBorderStems.any { cLower.contains(it) }
                            val ringZoom = overlays.rangeKm?.let { computeRangeRingZoom(lastValid.lat, it) }
                            val focusZoom = when {
                                ringZoom != null -> ringZoom
                                clauseFocusMode == CameraFocusMode.ZOOM_IN -> (lastValid.zoom + 2.4f).coerceIn(5.5f, 14.5f)
                                clauseFocusMode == CameraFocusMode.ZOOM_OUT_RESET -> 2.4f
                                else -> lastValid.zoom
                            }
                            val focusDur = (clauseDuration ?: 4_500L).coerceIn(1_000L, 3_600_000L)
                            val wantsBorder = !hasNegatedBorder(cLower) && (isDrawBorderClause(cLower, learnedRules) || clauseDim || overlays.popOut3D) &&
                                WorldAtlasData.findCountryHighlight(lastValid.placeName) != null &&
                                clauseFocusMode != CameraFocusMode.ZOOM_OUT_RESET
                            val nextTilt = when {
                                clauseFocusMode == CameraFocusMode.ZOOM_OUT_RESET -> 0f
                                inferTiltDegreesOrNull(cLower) != null -> inferTiltDegreesOrNull(cLower)!!
                                clauseOrbit -> maxOf(34f, lastValid.tiltDegrees)
                                else -> lastValid.tiltDegrees
                            }
                            builtScenes.add(
                                attachOverlays(
                                    scene = AnimationScene(
                                        sceneType = when {
                                            clauseOrbit -> SceneType.ORBIT_360
                                            wantsBorder -> SceneType.COUNTRY_HIGHLIGHT
                                            else -> SceneType.FLY_TO_PLACE
                                        },
                                        placeName = lastValid.placeName,
                                        subtitle = when {
                                            overlays.rangeKm != null -> "${lastValid.placeName} • ${overlays.rangeKm.toInt()} km Range"
                                            overlays.yearRange != null -> if (overlays.yearRange.second != null) "${overlays.yearRange.first} → ${overlays.yearRange.second}" else "Year ${overlays.yearRange.first}"
                                            clauseFocusMode == CameraFocusMode.ZOOM_IN -> "${lastValid.placeName} • Close-Up Focus"
                                            clauseFocusMode == CameraFocusMode.ZOOM_OUT_RESET -> "World Overview • Reset View"
                                            else -> lastValid.subtitle
                                        },
                                        lat = lastValid.lat,
                                        lon = lastValid.lon,
                                        zoom = focusZoom,
                                        bearing = clauseBearing ?: if (clauseOrbit) 45f else lastValid.bearing,
                                        tiltDegrees = nextTilt,
                                        durationMs = focusDur,
                                        transitionMs = minOf(1_400L, focusDur / 2),
                                        transition = inferredTransition,
                                        easingCurve = inferredEasing,
                                        vehicleType = VehicleType.NONE,
                                        highlightCountry = if (clauseFocusMode == CameraFocusMode.ZOOM_OUT_RESET) null else (lastValid.highlightCountry ?: if (wantsBorder) lastValid.placeName else null),
                                        borderColorHex = if (overlays.calloutPair == null && overlays.rangeKm == null) (clauseColor ?: lastValid.borderColorHex) else lastValid.borderColorHex,
                                        extraHighlightCountries = if (clauseFocusMode == CameraFocusMode.ZOOM_OUT_RESET) emptyList() else lastValid.extraHighlightCountries,
                                        blocBadgeTitle = if (clauseFocusMode == CameraFocusMode.ZOOM_OUT_RESET) null else lastValid.blocBadgeTitle,
                                        impactCraterFire = lastValid.impactCraterFire && clauseFocusMode != CameraFocusMode.ZOOM_OUT_RESET,
                                        impactSmokeEnabled = lastValid.impactSmokeEnabled && clauseFocusMode != CameraFocusMode.ZOOM_OUT_RESET,
                                        dimSurroundings = if (clauseFocusMode == CameraFocusMode.ZOOM_OUT_RESET) false else (clauseDim || lastValid.dimSurroundings),
                                        followActionCamera = clauseFollow,
                                        cameraFocusMode = clauseFocusMode,
                                        highlightStyle = if (hasExplicitHighlightStyle) clauseHighlightStyle else lastValid.highlightStyle,
                                        borderWidthPx = if (hasExplicitBorderWidth) clauseBorderWidth else lastValid.borderWidthPx,
                                        pinCount = maxOf(lastValid.pinCount, clausePinCount),
                                        rangeRing = if (clauseFocusMode == CameraFocusMode.ZOOM_OUT_RESET) null else lastValid.rangeRing,
                                        startYear = lastValid.startYear,
                                        endYear = lastValid.endYear,
                                        mapStyleOverride = clauseStyle,
                                        accentColorHex = (clauseStyle ?: inferredStyle).accentHex
                                    ),
                                    overlays = overlays,
                                    calloutLat = lastValid.lat,
                                    calloutLon = lastValid.lon,
                                    ringName = lastValid.placeName,
                                    ringLat = lastValid.lat,
                                    ringLon = lastValid.lon,
                                    overlayColor = clauseColor,
                                    defaultAccent = (clauseStyle ?: inferredStyle).accentHex
                                )
                            )
                        }
                        addedNewContent = true
                        continue
                    } else if (hasOverlayIntent) {
                        val baseLat = 23.8103
                        val baseLon = 90.4125
                        val dur = (clauseDuration ?: 6_000L).coerceIn(1_000L, 3_600_000L)
                        builtScenes.add(
                            attachOverlays(
                                scene = AnimationScene(
                                    sceneType = SceneType.FLY_TO_PLACE,
                                    placeName = if (overlays.yearRange != null) {
                                        if (overlays.yearRange.second != null) "${overlays.yearRange.first}–${overlays.yearRange.second}" else "${overlays.yearRange.first}"
                                    } else "Geopolitics Brief",
                                    subtitle = overlays.lowerThird ?: overlays.hookTitle ?: "Timeline Era",
                                    lat = baseLat,
                                    lon = baseLon,
                                    zoom = overlays.rangeKm?.let { computeRangeRingZoom(baseLat, it) } ?: 2.8f,
                                    tiltDegrees = 10f,
                                    durationMs = dur,
                                    transitionMs = minOf(1_200L, dur / 2),
                                    vehicleType = VehicleType.NONE,
                                    mapStyleOverride = clauseStyle,
                                    accentColorHex = (clauseStyle ?: inferredStyle).accentHex
                                ),
                                overlays = overlays,
                                calloutLat = baseLat,
                                calloutLon = baseLon,
                                ringName = "Focus",
                                ringLat = baseLat,
                                ringLon = baseLon,
                                overlayColor = clauseColor,
                                defaultAccent = (clauseStyle ?: inferredStyle).accentHex
                            )
                        )
                        addedNewContent = true
                        continue
                    }
                }

                if (clausePlaces.isNotEmpty() || isEmergeMarch) {
                    val baseClauseDur = clauseDuration ?: if (isEmergeMarch) 6_000L else (clausePlaces.size.coerceAtLeast(1) * 4_500L)
                    val speedAdjustedDur = if (clauseDuration == null) {
                        when (clauseSpeed) {
                            ActionSpeed.SLOW -> (baseClauseDur * 1.35f).toLong()
                            ActionSpeed.FAST -> (baseClauseDur * 0.72f).toLong()
                            ActionSpeed.NORMAL -> baseClauseDur
                        }
                    } else baseClauseDur
                    val requestedClauseDur = speedAdjustedDur.coerceIn(1_000L, 3_600_000L)
                    val clauseTilt = if (clauseFocusMode == CameraFocusMode.ZOOM_OUT_RESET) 0f else inferTiltDegrees(cLower, inferredTilt)
                    val isExplicitRouteLine = isRouteLineClause(cLower, learnedRules)
                    val isNegatedCountryBorder = hasNegatedBorder(cLower)
                    val isDrawCountry = isDrawBorderClause(cLower, learnedRules)
                    val wantsCountryBorder = !isNegatedCountryBorder && (isDrawCountry || overlays.popOut3D || clauseColor != null)
                    val isOrbit = clauseOrbit
                    val marchVeh = inferExplicitVehicle(cLower, learnedRules)
                        ?: allPriorScenes.lastOrNull { it.vehicleType == VehicleType.ARMY || it.vehicleType == VehicleType.PEOPLE }?.vehicleType
                        ?: VehicleType.ARMY

                    if (isEmergeMarch && clausePlaces.size <= 1) {
                        // Contextual 1-country or zero-country marching ("এবার আমেরিকার থেকে সেনাবাহিনী উঠে হাঁটতে থাকবে")
                        val catalog = extraPlaces + WorldPlaces.allPlaces
                        val existingTail = (baseScenesSeed + builtScenes).lastOrNull { it.sceneType != SceneType.BLANK_PAUSE }
                        val originPlace = clausePlaces.firstOrNull() ?: existingTail?.let { tail ->
                            catalog.firstOrNull { it.nameEn.equals(tail.placeName, ignoreCase = true) }
                                ?: PlaceEntry(tail.placeName, tail.placeName, "Country", tail.lat, tail.lon, tail.zoom, "Country")
                        }
                        val counterScene = allPriorScenes.lastOrNull {
                            it.sceneType != SceneType.BLANK_PAUSE &&
                                it.sceneType != SceneType.TEXT_TITLE_CARD &&
                                originPlace != null &&
                                !it.placeName.equals(originPlace.nameEn, ignoreCase = true) &&
                                !it.placeName.contains("&") &&
                                !it.placeName.contains("⚔")
                        }
                        if (originPlace != null && counterScene != null) {
                            val counterPlace = catalog.firstOrNull { it.nameEn.equals(counterScene.placeName, ignoreCase = true) }
                                ?: PlaceEntry(counterScene.placeName, counterScene.placeName, "Country", counterScene.lat, counterScene.lon, counterScene.zoom, "Country")

                            // Ensure origin scene exists right before the march leg so MapCanvasRenderer marches from origin -> counter
                            val priorOriginHighlight = allPriorScenes.any {
                                it.highlightCountry?.equals(originPlace.nameEn, ignoreCase = true) == true ||
                                    (it.sceneType == SceneType.COUNTRY_HIGHLIGHT && it.placeName.equals(originPlace.nameEn, ignoreCase = true))
                            }
                            val keepOriginBorder = !isNegatedCountryBorder && (wantsCountryBorder || priorOriginHighlight) &&
                                WorldAtlasData.findCountryHighlight(originPlace.nameEn) != null
                            if (existingTail == null || !existingTail.placeName.equals(originPlace.nameEn, ignoreCase = true)) {
                                builtScenes.add(
                                    AnimationScene(
                                        sceneType = if (keepOriginBorder) SceneType.COUNTRY_HIGHLIGHT else SceneType.FLY_TO_PLACE,
                                        placeName = originPlace.nameEn,
                                        subtitle = originPlace.nameBn,
                                        lat = originPlace.lat,
                                        lon = originPlace.lon,
                                        zoom = originPlace.defaultZoom,
                                        tiltDegrees = clauseTilt,
                                        durationMs = 2_000L,
                                        transitionMs = 800L,
                                        highlightCountry = if (keepOriginBorder) originPlace.nameEn else null,
                                        borderColorHex = if (keepOriginBorder) (clauseColor ?: distinctCountryColor(allPriorScenes.size)) else null,
                                        borderWidthPx = clauseBorderWidth,
                                        highlightStyle = clauseHighlightStyle,
                                        dimSurroundings = clauseDim,
                                        accentColorHex = (clauseStyle ?: inferredStyle).accentHex
                                    )
                                )
                            }
                            val priorLayers = collectHighlightedLayersForCompare(
                                baseScenesSeed + builtScenes,
                                listOf(originPlace, counterPlace),
                                null,
                                inferredStyle
                            )
                            val originColor = priorLayers.firstOrNull { it.countryName.equals(originPlace.nameEn, ignoreCase = true) }?.colorHex
                                ?: clauseColor
                                ?: distinctCountryColor(allPriorScenes.size)
                            builtScenes.add(
                                AnimationScene(
                                    sceneType = SceneType.ROUTE_JOURNEY,
                                    placeName = counterPlace.nameEn,
                                    subtitle = "${originPlace.nameEn} Forces → ${counterPlace.nameEn}",
                                    lat = counterPlace.lat,
                                    lon = counterPlace.lon,
                                    zoom = counterPlace.defaultZoom,
                                    tiltDegrees = maxOf(22f, clauseTilt),
                                    durationMs = requestedClauseDur,
                                    transitionMs = minOf(requestedClauseDur - 200L, (requestedClauseDur * 0.85f).toLong()).coerceAtLeast(800L),
                                    transition = inferredTransition,
                                    easingCurve = inferredEasing,
                                    markerStyle = MarkerStyle.entries[(allPriorScenes.size + 1) % MarkerStyle.entries.size],
                                    vehicleType = marchVeh,
                                    emergeOriginFromMap = true,
                                    highlightCountry = if (keepOriginBorder) originPlace.nameEn else null,
                                    borderColorHex = if (keepOriginBorder || priorLayers.isNotEmpty()) originColor else null,
                                    extraHighlightCountries = priorLayers,
                                    trailLineStyle = clauseTrailStyle,
                                    trailDirection = clauseTrailDir,
                                    actionSpeed = clauseSpeed,
                                    followActionCamera = clauseFollow,
                                    dimSurroundings = clauseDim,
                                    cameraFocusMode = clauseFocusMode,
                                    borderWidthPx = clauseBorderWidth,
                                    highlightStyle = clauseHighlightStyle,
                                    mapStyleOverride = clauseStyle,
                                    accentColorHex = (clauseStyle ?: inferredStyle).accentHex
                                )
                            )
                            addedNewContent = true
                            continue
                        } else if (originPlace != null) {
                            val drawSingleOrigin = wantsCountryBorder && WorldAtlasData.findCountryHighlight(originPlace.nameEn) != null
                            builtScenes.add(
                                AnimationScene(
                                    sceneType = if (drawSingleOrigin) SceneType.COUNTRY_HIGHLIGHT else SceneType.FLY_TO_PLACE,
                                    placeName = originPlace.nameEn,
                                    subtitle = originPlace.nameBn,
                                    lat = originPlace.lat,
                                    lon = originPlace.lon,
                                    zoom = if (clauseFocusMode == CameraFocusMode.ZOOM_IN) (originPlace.defaultZoom + 2.2f).coerceIn(5.5f, 14.5f) else originPlace.defaultZoom,
                                    tiltDegrees = clauseTilt,
                                    durationMs = requestedClauseDur,
                                    transitionMs = minOf(1_500L, requestedClauseDur / 2),
                                    vehicleType = marchVeh,
                                    emergeOriginFromMap = true,
                                    highlightCountry = if (drawSingleOrigin) originPlace.nameEn else null,
                                    borderColorHex = if (drawSingleOrigin) (clauseColor ?: distinctCountryColor(allPriorScenes.size)) else null,
                                    borderWidthPx = clauseBorderWidth,
                                    highlightStyle = clauseHighlightStyle,
                                    pinCount = clausePinCount,
                                    dimSurroundings = clauseDim,
                                    followActionCamera = clauseFollow,
                                    cameraFocusMode = clauseFocusMode,
                                    actionSpeed = clauseSpeed,
                                    mapStyleOverride = clauseStyle,
                                    accentColorHex = (clauseStyle ?: inferredStyle).accentHex
                                )
                            )
                            addedNewContent = true
                            continue
                        }
                    }

                    if ((isExplicitRouteLine || isEmergeMarch) && clausePlaces.size >= 2) {
                        // Direct A -> B route or marching squad animation keeping prior country colors!
                        val fromPlace = clausePlaces.first()
                        val priorLayers = collectHighlightedLayersForCompare(allPriorScenes, clausePlaces, clauseColor, inferredStyle)

                        val existingTail = (baseScenesSeed + builtScenes).lastOrNull { it.sceneType != SceneType.BLANK_PAUSE }
                        val needStartStop = existingTail == null || !existingTail.placeName.equals(fromPlace.nameEn, ignoreCase = true)
                        val stopsToEmit = if (needStartStop && !shouldAppendToExisting) clausePlaces else clausePlaces.drop(if (needStartStop) 0 else 1)
                        val count = stopsToEmit.size.coerceAtLeast(1)
                        val baseDur = (requestedClauseDur / count).coerceIn(1_000L, 3_600_000L)
                        val remainderMs = (requestedClauseDur - baseDur * count).coerceAtLeast(0L)

                        stopsToEmit.forEachIndexed { idx, place ->
                            val stopDur = if (idx == stopsToEmit.lastIndex) (baseDur + remainderMs).coerceIn(1_000L, 3_600_000L) else baseDur
                            val prevStop = (baseScenesSeed + builtScenes).lastOrNull { it.sceneType != SceneType.BLANK_PAUSE }
                            val vehicle = if (isEmergeMarch) marchVeh else inferVehicleForLeg(cLower, prevStop?.lat, prevStop?.lon, place, learnedRules)
                            val type = if (idx == 0 && prevStop == null) SceneType.FLY_TO_PLACE else SceneType.ROUTE_JOURNEY
                            val forceColor = priorLayers.firstOrNull { it.countryName.equals(fromPlace.nameEn, ignoreCase = true) }?.colorHex
                                ?: clauseColor
                            val zoomVal = when (clauseFocusMode) {
                                CameraFocusMode.ZOOM_IN -> (place.defaultZoom + 2.0f).coerceIn(5.5f, 14.5f)
                                CameraFocusMode.ZOOM_OUT_RESET -> 2.4f
                                else -> place.defaultZoom
                            }
                            builtScenes.add(
                                attachOverlays(
                                    scene = AnimationScene(
                                        sceneType = type,
                                        placeName = place.nameEn,
                                        subtitle = if (isEmergeMarch) "${fromPlace.nameEn} Forces → ${place.nameEn}" else if (place.nameBn != place.nameEn) "${place.nameBn} • ${place.country}" else place.country,
                                        lat = place.lat,
                                        lon = place.lon,
                                        zoom = zoomVal,
                                        tiltDegrees = clauseTilt,
                                        durationMs = stopDur,
                                        transitionMs = if (isEmergeMarch) minOf(stopDur - 200L, (stopDur * 0.85f).toLong()).coerceAtLeast(800L) else minOf(1_600L, stopDur / 2),
                                        transition = inferredTransition,
                                        easingCurve = inferredEasing,
                                        markerStyle = MarkerStyle.entries[(allPriorScenes.size + idx) % MarkerStyle.entries.size],
                                        vehicleType = if (overlays.rangeKm != null && !isEmergeMarch) VehicleType.NONE else vehicle,
                                        emergeOriginFromMap = isEmergeMarch,
                                        highlightCountry = if (wantsCountryBorder && WorldAtlasData.findCountryHighlight(place.nameEn) != null) place.nameEn else null,
                                        borderColorHex = if (isNegatedCountryBorder) null else forceColor,
                                        extraHighlightCountries = if (isEmergeMarch) priorLayers else emptyList(),
                                        trailLineStyle = clauseTrailStyle,
                                        trailDirection = clauseTrailDir,
                                        actionSpeed = clauseSpeed,
                                        followActionCamera = clauseFollow,
                                        dimSurroundings = clauseDim,
                                        cameraFocusMode = clauseFocusMode,
                                        borderWidthPx = clauseBorderWidth,
                                        highlightStyle = clauseHighlightStyle,
                                        pinCount = if (idx == stopsToEmit.lastIndex) clausePinCount else 1,
                                        mapStyleOverride = clauseStyle,
                                        accentColorHex = (clauseStyle ?: inferredStyle).accentHex
                                    ),
                                    overlays = overlays,
                                    calloutLat = clausePlaces.last().lat,
                                    calloutLon = clausePlaces.last().lon,
                                    ringName = fromPlace.nameEn,
                                    ringLat = fromPlace.lat,
                                    ringLon = fromPlace.lon,
                                    overlayColor = clauseColor,
                                    defaultAccent = (clauseStyle ?: inferredStyle).accentHex,
                                    attachRing = idx == 0,
                                    attachCallout = idx == stopsToEmit.lastIndex
                                )
                            )
                        }
                        addedNewContent = true
                    } else if (BrainLexicon.isEducationalTradeCorridorClause(cLower)) {
                        val tradeScenes = buildEducationalTradeCorridorScenes(
                            rawClause = clause,
                            clauseLower = cLower,
                            explicitPlaces = clausePlaces,
                            requestedDurationMs = clauseDuration,
                            clauseStyle = clauseStyle,
                            clauseColor = clauseColor,
                            clauseTilt = clauseTilt,
                            clauseSpeed = clauseSpeed,
                            clauseDim = clauseDim,
                            inferredStyle = inferredStyle,
                            inferredEasing = inferredEasing,
                            overlays = overlays,
                            extraPlaces = extraPlaces
                        )
                        builtScenes.addAll(tradeScenes)
                        addedNewContent = true
                    } else if (clausePlaces.isNotEmpty()) {
                        val baseDur = (requestedClauseDur / clausePlaces.size).coerceIn(1_000L, 3_600_000L)
                        val remainderMs = (requestedClauseDur - baseDur * clausePlaces.size).coerceAtLeast(0L)
                        clausePlaces.forEachIndexed { idx, place ->
                            val stopDur = if (idx == clausePlaces.lastIndex) (baseDur + remainderMs).coerceIn(1_000L, 3_600_000L) else baseDur
                            val hasBorder = WorldAtlasData.findCountryHighlight(place.nameEn) != null
                            val type = when {
                                isOrbit -> SceneType.ORBIT_360
                                wantsCountryBorder && hasBorder -> SceneType.COUNTRY_HIGHLIGHT
                                idx > 0 || (baseScenesSeed + builtScenes).isNotEmpty() -> SceneType.ROUTE_JOURNEY
                                else -> SceneType.FLY_TO_PLACE
                            }
                            val prevStop = (baseScenesSeed + builtScenes).lastOrNull { it.sceneType != SceneType.BLANK_PAUSE }
                            val vehicle = if (overlays.rangeKm != null) VehicleType.NONE else inferVehicleForLeg(cLower, prevStop?.lat, prevStop?.lon, place, learnedRules)
                            val assignedColor = if (isNegatedCountryBorder) null else (
                                clauseColor ?: if (type == SceneType.COUNTRY_HIGHLIGHT) distinctCountryColor((baseScenesSeed + builtScenes).size) else null
                            )
                            val ringCenter = clausePlaces.first()
                            val calloutTarget = clausePlaces.last()
                            val baseZoomVal = when (clauseFocusMode) {
                                CameraFocusMode.ZOOM_IN -> (place.defaultZoom + 2.2f).coerceIn(5.5f, 14.5f)
                                CameraFocusMode.ZOOM_OUT_RESET -> 2.4f
                                else -> place.defaultZoom
                            }
                            val zoomVal = if (idx == 0 && overlays.rangeKm != null) {
                                computeRangeRingZoom(place.lat, overlays.rangeKm)
                            } else {
                                baseZoomVal
                            }
                            builtScenes.add(
                                attachOverlays(
                                    scene = AnimationScene(
                                        sceneType = type,
                                        placeName = place.nameEn,
                                        subtitle = if (place.nameBn != place.nameEn) "${place.nameBn} • ${place.country}" else place.country,
                                        lat = place.lat,
                                        lon = place.lon,
                                        zoom = zoomVal,
                                        bearing = clauseBearing ?: if (isOrbit) 45f else 0f,
                                        tiltDegrees = if (isOrbit) maxOf(34f, clauseTilt) else clauseTilt,
                                        durationMs = stopDur,
                                        transitionMs = minOf(1_500L, stopDur / 2),
                                        transition = inferredTransition,
                                        easingCurve = inferredEasing,
                                        markerStyle = MarkerStyle.entries[(allPriorScenes.size + idx) % MarkerStyle.entries.size],
                                        vehicleType = vehicle,
                                        mapStyleOverride = clauseStyle,
                                        highlightCountry = if (type == SceneType.COUNTRY_HIGHLIGHT) place.nameEn else null,
                                        borderColorHex = assignedColor,
                                        borderDrawSpeedSlow = if (isNegatedCountryBorder) false else (clauseSlowDraw || clauseSpeed == ActionSpeed.SLOW),
                                        borderWidthPx = clauseBorderWidth,
                                        highlightStyle = clauseHighlightStyle,
                                        pinCount = clausePinCount,
                                        dimSurroundings = clauseDim,
                                        followActionCamera = clauseFollow,
                                        cameraFocusMode = clauseFocusMode,
                                        trailLineStyle = clauseTrailStyle,
                                        trailDirection = clauseTrailDir,
                                        actionSpeed = clauseSpeed,
                                        accentColorHex = (clauseStyle ?: inferredStyle).accentHex
                                    ),
                                    overlays = overlays,
                                    calloutLat = calloutTarget.lat,
                                    calloutLon = calloutTarget.lon,
                                    ringName = ringCenter.nameEn,
                                    ringLat = ringCenter.lat,
                                    ringLon = ringCenter.lon,
                                    overlayColor = clauseColor,
                                    defaultAccent = (clauseStyle ?: inferredStyle).accentHex,
                                    attachRing = idx == 0,
                                    attachCallout = idx == clausePlaces.lastIndex
                                )
                            )
                        }
                        addedNewContent = true
                    }
                } else if (BrainLexicon.isEducationalTradeCorridorClause(cLower)) {
                    val tradeScenes = buildEducationalTradeCorridorScenes(
                        rawClause = clause,
                        clauseLower = cLower,
                        explicitPlaces = emptyList(),
                        requestedDurationMs = clauseDuration,
                        clauseStyle = clauseStyle,
                        clauseColor = clauseColor,
                        clauseTilt = if (clauseFocusMode == CameraFocusMode.ZOOM_OUT_RESET) 0f else inferTiltDegrees(cLower, inferredTilt),
                        clauseSpeed = clauseSpeed,
                        clauseDim = clauseDim,
                        inferredStyle = inferredStyle,
                        inferredEasing = inferredEasing,
                        overlays = overlays,
                        extraPlaces = extraPlaces
                    )
                    builtScenes.addAll(tradeScenes)
                    addedNewContent = true
                }
            }
        }

        // Single-clause non-append fallback
        if (builtScenes.isEmpty() && !addedNewContent) {
            val singleClause = clauses.firstOrNull() ?: normalized
            val singleOverlays = parseClauseOverlays(singleClause, lower)
            val explicitDurationMs = extractDurationMs(lower)
            val rawExtracted = extractOrderedPlacesSmart(singleClause, corrections, extraPlaces)
            val capitalResolved = resolveCapitalIfRequested(lower, rawExtracted, extraPlaces)
            val extractedStops = orderOriginWaypointTarget(lower, capitalResolved)
            val singleColor = inferColorHex(lower, learnedRules)
            val singleSlow = isSlowDrawClause(lower, learnedRules)
            val singleNegatedBorder = hasNegatedBorder(lower)
            val singleDraw = isDrawBorderClause(lower, learnedRules)
            val singleWantsBorder = !singleNegatedBorder && (singleDraw || singleOverlays.popOut3D || (singleColor != null && singleOverlays.calloutPair == null && singleOverlays.rangeKm == null && singleOverlays.statCounter == null))
            val singleMissile = isMissileClause(lower, learnedRules)
            val singleEmergeMarch = !singleMissile && isEmergeMarchClause(lower, learnedRules)
            val singleFocusMode = BrainLexicon.inferCameraFocusMode(lower)
            val singleDim = BrainLexicon.isDimSurroundingsRequested(lower)
            val singleFollow = BrainLexicon.isFollowCameraRequested(lower) || singleFocusMode == CameraFocusMode.FOLLOW_ACTION
            val singleHighlightStyle = BrainLexicon.inferHighlightStyle(lower)
            val singleBorderWidth = BrainLexicon.inferBorderWidthPx(lower)
            val singlePinCount = BrainLexicon.extractPinCount(lower)
            val singleTrailStyle = BrainLexicon.inferTrailLineStyle(lower)
            val singleTrailDir = BrainLexicon.inferTrailDirection(lower)
            val singleSpeed = BrainLexicon.inferActionSpeed(lower)
            val singleOrbit = BrainLexicon.isOrbitRequested(lower)
            val singleBearing = BrainLexicon.inferCameraBearingOrNull(lower)
            val singleTilt = when {
                singleFocusMode == CameraFocusMode.ZOOM_OUT_RESET -> 0f
                singleOrbit -> maxOf(34f, inferredTilt)
                else -> inferredTilt
            }
            val matchedSingleBlocs = GeopoliticalBlocsCatalog.findMatchingBlocs(lower)
            val hasGenericSingleAlliance = matchedSingleBlocs.isEmpty() && GeopoliticalBlocsCatalog.hasGenericAllianceIntent(lower)
            val singleBlocs = if (matchedSingleBlocs.isNotEmpty()) {
                matchedSingleBlocs
            } else if (hasGenericSingleAlliance && extractedStops.size < 2) {
                listOf(GeopoliticalBlocsCatalog.allBlocs.first { it.id == "NATO" })
            } else {
                emptyList()
            }
            val singleCountryMatches = extractedStops.filter { WorldAtlasData.findCountryHighlight(it.nameEn) != null }
            val singleMultiCountryMark = singleBlocs.isEmpty() &&
                singleCountryMatches.size >= 2 &&
                !isRouteLineClause(lower, learnedRules) &&
                !singleMissile &&
                !singleEmergeMarch &&
                !singleNegatedBorder &&
                (singleDraw || singleDim || hasGenericSingleAlliance || BrainLexicon.extractSelectionLimitOrNull(lower) != null)

            if (isBlankClause(lower, learnedRules) && extractedStops.isEmpty() && singleBlocs.isEmpty()) {
                builtScenes.add(
                    AnimationScene(
                        sceneType = SceneType.BLANK_PAUSE,
                        placeName = "Pause / Blank",
                        subtitle = "Clean Black Screen",
                        lat = 23.8103,
                        lon = 90.4125,
                        zoom = 6f,
                        durationMs = (explicitDurationMs ?: 3_000L).coerceIn(1_000L, 3_600_000L),
                        transitionMs = 300L
                    )
                )
            } else if ((isTitleClause(lower) || singleOverlays.hookTitle != null) &&
                extractedStops.isEmpty() &&
                singleBlocs.isEmpty() &&
                singleOverlays.rangeKm == null &&
                singleOverlays.calloutPair == null &&
                singleOverlays.yearRange == null &&
                !singleEmergeMarch
            ) {
                val titleStr = singleOverlays.hookTitle ?: singleClause.take(60)
                builtScenes.add(
                    AnimationScene(
                        sceneType = SceneType.TEXT_TITLE_CARD,
                        placeName = titleStr,
                        subtitle = singleOverlays.lowerThird ?: "Documentary Title Card",
                        lat = 23.8103,
                        lon = 90.4125,
                        zoom = 3.2f,
                        tiltDegrees = 0f,
                        durationMs = (explicitDurationMs ?: 4_500L).coerceIn(1_000L, 3_600_000L),
                        transitionMs = 600L,
                        vehicleType = VehicleType.NONE,
                        hookTitleText = titleStr,
                        lowerThirdText = singleOverlays.lowerThird,
                        accentColorHex = inferredStyle.accentHex
                    )
                )
            } else if (isComparisonStatsClause(lower, learnedRules) && extractedStops.isNotEmpty()) {
                val targetCountries = resolveCountryNamesForComparison(extractedStops, emptyList())
                if (targetCountries.isNotEmpty()) {
                    val compScene = buildComparisonScene(
                        countryNames = targetCountries,
                        clauseLower = lower,
                        requestedDurationMs = explicitDurationMs,
                        clauseStyle = null,
                        clauseColor = singleColor,
                        inferredStyle = inferredStyle,
                        inferredEasing = inferredEasing,
                        extraPlaces = extraPlaces
                    )
                    builtScenes.add(
                        attachOverlays(
                            scene = compScene,
                            overlays = singleOverlays,
                            calloutLat = compScene.lat,
                            calloutLon = compScene.lon,
                            ringName = compScene.placeName,
                            ringLat = compScene.lat,
                            ringLon = compScene.lon,
                            overlayColor = singleColor,
                            defaultAccent = compScene.accentColorHex
                        )
                    )
                }
            } else if (singleBlocs.isNotEmpty()) {
                builtScenes.add(
                    buildBlocScene(
                        blocs = singleBlocs,
                        clauseLower = lower,
                        explicitSubsetPlaces = extractedStops,
                        requestedDurationMs = explicitDurationMs,
                        clauseStyle = null,
                        clauseColor = singleColor,
                        clauseSlowDraw = singleSlow,
                        clauseHighlightStyle = singleHighlightStyle,
                        clauseBorderWidth = singleBorderWidth,
                        clauseDim = singleDim,
                        clauseBearing = singleBearing ?: if (singleOrbit) 45f else null,
                        clauseOrbit = singleOrbit,
                        inferredStyle = inferredStyle,
                        inferredEasing = inferredEasing,
                        overlays = singleOverlays,
                        extraPlaces = extraPlaces,
                        learnedRules = learnedRules
                    )
                )
            } else if (singleMultiCountryMark) {
                val selectionLimit = BrainLexicon.extractSelectionLimitOrNull(lower)
                val layers = collectHighlightedLayersForCompare(
                    priorScenes = emptyList(),
                    explicitInClause = extractedStops,
                    overrideColor = singleColor,
                    style = inferredStyle,
                    selectionLimit = selectionLimit,
                    forceDistinctColors = singleColor == null || BrainLexicon.wantsDistinctMultiColors(lower)
                )
                val (fitLat, fitLon, fitZoom) = computeBoundingCamera(layers, extraPlaces)
                val dur = (explicitDurationMs ?: 5_500L).coerceIn(1_000L, 3_600_000L)
                builtScenes.add(
                    attachOverlays(
                        scene = AnimationScene(
                            sceneType = if (singleOrbit) SceneType.ORBIT_360 else SceneType.COUNTRY_HIGHLIGHT,
                            placeName = layers.joinToString(" & ") { it.countryName },
                            subtitle = if (singleDim) "Spotlight Focus • ${layers.size} Countries" else "Highlighted Countries • ${layers.size}",
                            lat = fitLat,
                            lon = fitLon,
                            zoom = fitZoom,
                            bearing = singleBearing ?: if (singleOrbit) 45f else 0f,
                            tiltDegrees = singleTilt,
                            durationMs = dur,
                            transitionMs = minOf(1_400L, dur / 2),
                            easingCurve = inferredEasing,
                            vehicleType = VehicleType.NONE,
                            borderDrawSpeedSlow = singleSlow || singleSpeed == ActionSpeed.SLOW,
                            borderWidthPx = singleBorderWidth,
                            highlightStyle = singleHighlightStyle,
                            dimSurroundings = singleDim,
                            highlightCountry = layers.firstOrNull()?.countryName,
                            borderColorHex = layers.firstOrNull()?.colorHex,
                            extraHighlightCountries = layers,
                            accentColorHex = inferredStyle.accentHex
                        ),
                        overlays = singleOverlays,
                        calloutLat = fitLat,
                        calloutLon = fitLon,
                        ringName = layers.firstOrNull()?.countryName ?: "Focus",
                        ringLat = fitLat,
                        ringLon = fitLon,
                        overlayColor = singleColor,
                        defaultAccent = inferredStyle.accentHex
                    )
                )
            } else if (singleMissile && extractedStops.isNotEmpty()) {
                val missileCount = BrainLexicon.extractMissileCount(lower)
                val missilePattern = BrainLexicon.inferLaunchPattern(lower, missileCount)
                val missileSmoke = BrainLexicon.impactSmokeStems.any { lower.contains(it) } ||
                    BrainLexicon.impactFireStems.any { lower.contains(it) } ||
                    missileCount >= 3
                val missileShake = BrainLexicon.impactShakeStems.any { lower.contains(it) } || missileCount >= 2
                builtScenes.addAll(
                    buildMissileScenes(
                        places = extractedStops,
                        allPriorScenes = emptyList(),
                        requestedDurationMs = explicitDurationMs,
                        clauseTilt = singleTilt,
                        clauseColor = singleColor,
                        clauseStyle = null,
                        inferredStyle = inferredStyle,
                        inferredTransition = inferredTransition,
                        inferredEasing = inferredEasing,
                        drawBorder = singleWantsBorder,
                        missileCount = missileCount,
                        launchPattern = missilePattern,
                        impactSmoke = missileSmoke,
                        impactShake = missileShake,
                        followCamera = singleFollow,
                        dimSurroundings = singleDim,
                        actionSpeed = singleSpeed
                    ).mapIndexed { mIdx, ms ->
                        if (mIdx == 0) ms.copy(startYear = singleOverlays.yearRange?.first ?: ms.startYear, endYear = singleOverlays.yearRange?.second ?: ms.endYear)
                        else attachOverlays(ms, singleOverlays, ms.lat, ms.lon, ms.placeName, ms.lat, ms.lon, singleColor, ms.accentColorHex)
                    }
                )
            } else if (extractedStops.isEmpty() && singleOverlays.hasAny()) {
                val baseLat = 23.8103
                val baseLon = 90.4125
                val dur = (explicitDurationMs ?: 7_000L).coerceIn(1_000L, 3_600_000L)
                builtScenes.add(
                    attachOverlays(
                        scene = AnimationScene(
                            sceneType = SceneType.FLY_TO_PLACE,
                            placeName = if (singleOverlays.yearRange != null) {
                                if (singleOverlays.yearRange.second != null) "${singleOverlays.yearRange.first}–${singleOverlays.yearRange.second}" else "${singleOverlays.yearRange.first}"
                            } else "Geopolitics Brief",
                            subtitle = singleOverlays.lowerThird ?: singleOverlays.hookTitle ?: "Timeline Era",
                            lat = baseLat,
                            lon = baseLon,
                            zoom = singleOverlays.rangeKm?.let { computeRangeRingZoom(baseLat, it) } ?: 2.8f,
                            tiltDegrees = singleTilt.coerceAtMost(16f),
                            durationMs = dur,
                            transitionMs = minOf(1_200L, dur / 2),
                            vehicleType = VehicleType.NONE,
                            accentColorHex = inferredStyle.accentHex
                        ),
                        overlays = singleOverlays,
                        calloutLat = baseLat,
                        calloutLon = baseLon,
                        ringName = "Focus",
                        ringLat = baseLat,
                        ringLon = baseLon,
                        overlayColor = singleColor,
                        defaultAccent = inferredStyle.accentHex
                    )
                )
            } else if (BrainLexicon.isEducationalTradeCorridorClause(lower)) {
                builtScenes.addAll(
                    buildEducationalTradeCorridorScenes(
                        rawClause = singleClause,
                        clauseLower = lower,
                        explicitPlaces = extractedStops,
                        requestedDurationMs = explicitDurationMs,
                        clauseStyle = null,
                        clauseColor = singleColor,
                        clauseTilt = singleTilt,
                        clauseSpeed = singleSpeed,
                        clauseDim = singleDim,
                        inferredStyle = inferredStyle,
                        inferredEasing = inferredEasing,
                        overlays = singleOverlays,
                        extraPlaces = extraPlaces
                    )
                )
            } else {
                val finalStops = when {
                    extractedStops.size >= 2 -> extractedStops
                    extractedStops.size == 1 -> {
                        val target = extractedStops.first()
                        if (target.category == "Country" && !lower.contains("only") &&
                            (lower.contains("ভ্রমণ") || lower.contains("tour") || lower.contains("trip"))
                        ) {
                            corrections.add("Expanded ${target.nameEn} into scenic multi-stop expedition")
                            curatedFallbackRoute(lower)
                        } else {
                            listOf(target)
                        }
                    }
                    singleFocusMode == CameraFocusMode.ZOOM_OUT_RESET -> {
                        listOf(
                            PlaceEntry("World Overview", "পুরো ম্যাপ", "Global", 20.0, 20.0, 2.2f, "World")
                        )
                    }
                    else -> {
                        corrections.add("Curated Iconic Expedition selected")
                        curatedFallbackRoute(lower)
                    }
                }

                val defaultDur = explicitDurationMs
                    ?: audioTrack?.durationMs?.coerceIn(8_000L, 3_600_000L)
                    ?: (finalStops.size * 4_500L).coerceIn(4_000L, 60_000L)
                val totalDur = if (explicitDurationMs == null) {
                    when (singleSpeed) {
                        ActionSpeed.SLOW -> (defaultDur * 1.35f).toLong().coerceIn(4_000L, 3_600_000L)
                        ActionSpeed.FAST -> (defaultDur * 0.72f).toLong().coerceIn(2_500L, 3_600_000L)
                        ActionSpeed.NORMAL -> defaultDur
                    }
                } else defaultDur

                val baseDur = (totalDur / finalStops.size.coerceAtLeast(1)).coerceIn(1_000L, 3_600_000L)
                val remainderMs = (totalDur - baseDur * finalStops.size).coerceAtLeast(0L)
                val ringCenter = finalStops.first()
                val calloutTarget = finalStops.last()
                finalStops.forEachIndexed { idx, place ->
                    val stopDur = if (idx == finalStops.lastIndex) (baseDur + remainderMs).coerceIn(1_000L, 3_600_000L) else baseDur
                    val hasBorder = WorldAtlasData.findCountryHighlight(place.nameEn) != null
                    val type = when {
                        singleOrbit -> SceneType.ORBIT_360
                        singleEmergeMarch && idx > 0 -> SceneType.ROUTE_JOURNEY
                        singleWantsBorder && hasBorder -> SceneType.COUNTRY_HIGHLIGHT
                        idx == 0 -> SceneType.FLY_TO_PLACE
                        else -> SceneType.ROUTE_JOURNEY
                    }
                    val prevStop = finalStops.getOrNull(idx - 1)
                    val vehicle = if (singleOverlays.rangeKm != null) VehicleType.NONE else inferVehicleForLeg(lower, prevStop?.lat, prevStop?.lon, place, learnedRules)
                    val baseZoomVal = when (singleFocusMode) {
                        CameraFocusMode.ZOOM_IN -> (place.defaultZoom + 2.2f).coerceIn(5.5f, 14.5f)
                        CameraFocusMode.ZOOM_OUT_RESET -> 2.4f
                        else -> place.defaultZoom
                    }
                    val zoomVal = if (idx == 0 && singleOverlays.rangeKm != null) {
                        computeRangeRingZoom(place.lat, singleOverlays.rangeKm)
                    } else {
                        baseZoomVal
                    }
                    builtScenes.add(
                        attachOverlays(
                            scene = AnimationScene(
                                sceneType = type,
                                placeName = place.nameEn,
                                subtitle = if (place.nameBn != place.nameEn) "${place.nameBn} • ${place.country}" else place.country,
                                lat = place.lat,
                                lon = place.lon,
                                zoom = zoomVal,
                                bearing = singleBearing ?: if (singleOrbit || inferredTransition == TransitionStyle.ORBIT_SWEEP) ((idx * 30f) + 25f) else 0f,
                                tiltDegrees = singleTilt,
                                durationMs = stopDur,
                                transitionMs = if (singleEmergeMarch && type == SceneType.ROUTE_JOURNEY) {
                                    minOf(stopDur - 200L, (stopDur * 0.85f).toLong()).coerceAtLeast(800L)
                                } else {
                                    minOf(1_600L, stopDur / 2)
                                },
                                transition = inferredTransition,
                                easingCurve = inferredEasing,
                                markerStyle = MarkerStyle.entries[idx % MarkerStyle.entries.size],
                                vehicleType = vehicle,
                                emergeOriginFromMap = singleEmergeMarch && type == SceneType.ROUTE_JOURNEY,
                                highlightCountry = if (type == SceneType.COUNTRY_HIGHLIGHT) place.nameEn else null,
                                borderColorHex = if (singleNegatedBorder) null else (
                                    singleColor ?: if (type == SceneType.COUNTRY_HIGHLIGHT) distinctCountryColor(idx) else null
                                ),
                                borderDrawSpeedSlow = if (singleNegatedBorder) false else (singleSlow || singleSpeed == ActionSpeed.SLOW),
                                borderWidthPx = singleBorderWidth,
                                highlightStyle = singleHighlightStyle,
                                pinCount = if (idx == finalStops.lastIndex || finalStops.size == 1) singlePinCount else 1,
                                dimSurroundings = singleDim,
                                followActionCamera = singleFollow,
                                cameraFocusMode = singleFocusMode,
                                trailLineStyle = singleTrailStyle,
                                trailDirection = singleTrailDir,
                                actionSpeed = singleSpeed,
                                accentColorHex = inferredStyle.accentHex
                            ),
                            overlays = singleOverlays,
                            calloutLat = calloutTarget.lat,
                            calloutLon = calloutTarget.lon,
                            ringName = ringCenter.nameEn,
                            ringLat = ringCenter.lat,
                            ringLon = ringCenter.lon,
                            overlayColor = singleColor,
                            defaultAccent = inferredStyle.accentHex,
                            attachRing = idx == 0,
                            attachCallout = idx == finalStops.lastIndex
                        )
                    )
                }
            }
        }

        val combinedScenes = baseScenesSeed + builtScenes
        val cappedScenes = enforceOneHourCap(combinedScenes)
        val syncedScenes = if ((beatSyncRequested || currentProject.beatSyncEnabled) && audioTrack != null) {
            snapScenesToBeats(cappedScenes, audioTrack.beatTimestampsMs)
        } else {
            cappedScenes
        }

        val routeTitle = syncedScenes
            .filter { it.sceneType != SceneType.BLANK_PAUSE }
            .joinToString(" → ") { it.placeName }
            .ifBlank { "GeoMotion Sequence" }

        val inferredProjectRouteStyle = when {
            syncedScenes.size < 2 -> RouteStyle.NONE
            syncedScenes.any { it.trailLineStyle == TrailLineStyle.DASHED } -> RouteStyle.DASHED_TELEMETRY
            syncedScenes.any { it.trailLineStyle == TrailLineStyle.GLOWING } -> RouteStyle.GLOWING_TRAIL
            else -> RouteStyle.GREAT_CIRCLE_ARC
        }

        val updatedProject = currentProject.copy(
            title = routeTitle.take(42),
            mapStyle = inferredStyle,
            aspectRatio = inferredAspect,
            routeStyle = inferredProjectRouteStyle,
            beatSyncEnabled = beatSyncRequested || currentProject.beatSyncEnabled,
            scenes = syncedScenes,
            audioTrack = audioTrack,
            lastModifiedMs = System.currentTimeMillis()
        )

        val report = DecisionReport(
            originalPrompt = rawPrompt,
            understoodSummary = "${syncedScenes.size} scenes • ${com.example.model.formatDurationHms(updatedProject.totalDurationMs)} • ${inferredStyle.displayName}",
            correctionsApplied = corrections.distinct(),
            detectedMood = moodLabel,
            stopCount = syncedScenes.size
        )

        return GenerationResult(updatedProject, report)
    }

    private fun splitPromptClauses(normalized: String): List<String> {
        val primary = normalized
            .split(Regex("""(?i)\s*(?:যাওয়ার পরে|যাওয়ার পর|যাওয়ার পরে|যাওয়ার পর|তারপরে|তারপর|এরপর|\bthen\b|;|।)\s*|\s+(?=এবার\b|এখন\b|শেষে\b|অবশেষে\b|সবশেষে\b|finally\b)"""))
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val out = mutableListOf<String>()
        val conjRegex = Regex("""(?i)\s+(?:এবং|আর|ও|and)\s+""")
        for (chunk in primary) {
            val chunkLower = chunk.lowercase()
            var splitDone = false
            val colonIdx = chunk.indexOfFirst { it == ':' || it == 'ঃ' }
            val multiBlocsInSameSentence = GeopoliticalBlocsCatalog.findMatchingBlocs(chunkLower).size >= 2
            if (!isCompareCountriesClause(chunkLower, emptyList()) &&
                !isDualPreparationClause(chunkLower, emptyList()) &&
                !multiBlocsInSameSentence
            ) {
                for (m in conjRegex.findAll(chunk)) {
                    // Never split inside custom colon payload text (e.g. "শিরোনাম দাও: বাংলাদেশ ও ভারতের ভবিষ্যৎ")
                    if (colonIdx >= 0 && m.range.first > colonIdx) continue
                    val left = chunk.substring(0, m.range.first).trim()
                    val right = chunk.substring(m.range.last + 1).trim()
                    val leftLower = left.lowercase()
                    val rightLower = right.lowercase()
                    val isDirectionalPair = (leftLower.endsWith("পূর্ব") || leftLower.endsWith("প্রাচ্য") || leftLower.endsWith("east")) &&
                        (rightLower.startsWith("পশ্চিম") || rightLower.startsWith("পাশ্চাত্য") || rightLower.startsWith("west"))
                    val keepComparisonIntact = isComparisonStatsClause(chunkLower, emptyList()) &&
                        (extractOrderedPlacesSmart(right, mutableListOf(), emptyList()).isEmpty() ||
                            !isComparisonStatsClause(leftLower, emptyList()) ||
                            !isComparisonStatsClause(rightLower, emptyList()))
                    val rightCmdHead = rightLower.substringBefore(':').substringBefore('ঃ')
                    val rightHasPlacesOrBlocs = extractOrderedPlacesSmart(right, mutableListOf(), emptyList()).isNotEmpty() ||
                        GeopoliticalBlocsCatalog.findMatchingBlocs(rightLower).isNotEmpty()
                    val rightHasCameraChange = BrainLexicon.inferCameraFocusMode(rightCmdHead) != CameraFocusMode.AUTO ||
                        isMissileClause(rightCmdHead, emptyList())
                    val isOverlayAttachmentOnSameScene = !rightHasPlacesOrBlocs &&
                        !rightHasCameraChange &&
                        parseClauseOverlays(right, rightLower).hasAny()
                    val splitForAction = !isDirectionalPair &&
                        !keepComparisonIntact &&
                        !isOverlayAttachmentOnSameScene &&
                        left.isNotBlank() &&
                        right.isNotBlank() &&
                        BrainLexicon.isIndependentActionClause(rightLower) &&
                        BrainLexicon.isIndependentActionClause(leftLower)
                    if (splitForAction) {
                        out.addAll(splitPromptClauses(left))
                        out.addAll(splitPromptClauses(right))
                        splitDone = true
                        break
                    }
                }
            }
            if (!splitDone) {
                out.add(chunk)
            }
        }
        return out
    }

    private fun isFollowUpAppendPrompt(
        lower: String,
        learnedRules: List<AdaptivePreferenceEngine.LearnedRule>
    ): Boolean {
        if (isDualPreparationClause(lower, learnedRules)) return true
        if (isCompareCountriesClause(lower, learnedRules)) return true
        return listOf("এবার", "এখন", "তারপর", "তারপরে", "এরপর", "শেষে", "অবশেষে", "সবশেষে", "আরও", "next ", "now ", "also ", "finally ")
            .any { lower.startsWith(it) }
    }

    private fun isFollowUpModificationClause(lower: String): Boolean {
        return listOf(
            "এটা", "এটার", "এইটার", "আগের", "একে ", "এটার ", "এখানে", "এই দৃশ্যে", "কালার", "রঙ", "রং",
            "থাকবে", "দেখাবা", "আস্তে", "ধীরে", "বর্ডার", "বডার", "সীমানা",
            "অন্ধকার", "কালো", "ঝাপসা", "ডিম", "স্পটলাইট", "ফলো", "অনুসরণ",
            "বাকিগুলো", "বাকিরা", "অন্যগুলো", "শুধু এই", "একেক", "ভিন্ন", "বিভিন্ন", "আলাদা",
            "মোটা", "চিকন", "গ্লো", "পালস", "সলিড", "ডটেড", "ড্যাশ", "পিন", "রিসেট",
            "তুলনাটা", "আগে দেখাও", "সবগুলো দেখাও", "থামো"
        ).any { lower.contains(it) } ||
            BrainLexicon.zoomInFocusStems.any { lower.contains(it) } ||
            BrainLexicon.zoomOutResetStems.any { lower.contains(it) } ||
            BrainLexicon.hasCameraAngleCommand(lower) ||
            BrainLexicon.isDimSurroundingsRequested(lower) ||
            BrainLexicon.isMarkCountryClause(lower) ||
            BrainLexicon.isCountryPopOut3DRequested(lower) ||
            BrainLexicon.isCinematicFrameRequested(lower) ||
            BrainLexicon.isKenBurnsDriftRequested(lower) ||
            BrainLexicon.trailFlowArrowStems.any { lower.contains(it) } ||
            BrainLexicon.extractStatCounter(lower, lower) != null ||
            BrainLexicon.inferVehicleOrNull(lower) != null ||
            BrainLexicon.extractYearRange(lower) != null ||
            BrainLexicon.extractRangeRadiusKm(lower) != null ||
            BrainLexicon.calloutAlertStems.any { lower.contains(it) } ||
            BrainLexicon.calloutWriteStems.any { lower.contains(it) } ||
            BrainLexicon.lowerThirdStems.any { lower.contains(it) }
    }

    private fun collectHighlightedLayersForCompare(
        priorScenes: List<AnimationScene>,
        explicitInClause: List<PlaceEntry>,
        overrideColor: Int?,
        style: MapStyle,
        selectionLimit: Int? = null,
        forceDistinctColors: Boolean = false
    ): List<HighlightedCountryLayer> {
        val map = linkedMapOf<String, HighlightedCountryLayer>()
        // Include countries highlighted in prior scenes preserving their colors unless distinct recolor is requested
        priorScenes.forEach { s ->
            s.extraHighlightCountries.forEach { layer ->
                if (WorldAtlasData.findCountryHighlight(layer.countryName) != null) {
                    val col = if (forceDistinctColors) distinctCountryColor(map.size) else layer.colorHex
                    map[layer.countryName] = layer.copy(colorHex = col)
                }
            }
            val cName = s.highlightCountry ?: if (WorldAtlasData.findCountryHighlight(s.placeName) != null) s.placeName else null
            if (cName != null && WorldAtlasData.findCountryHighlight(cName) != null && !map.containsKey(cName)) {
                val col = if (forceDistinctColors) distinctCountryColor(map.size) else (s.borderColorHex ?: s.accentColorHex)
                map[cName] = HighlightedCountryLayer(cName, col)
            }
        }
        // Add any countries explicitly named in the compare/mark clause itself
        explicitInClause.forEach { p ->
            if (WorldAtlasData.findCountryHighlight(p.nameEn) != null && !map.containsKey(p.nameEn)) {
                val col = overrideColor ?: distinctCountryColor(map.size)
                map[p.nameEn] = HighlightedCountryLayer(p.nameEn, col)
            }
        }
        val list = map.values.toList()
        return if (selectionLimit != null && list.size > selectionLimit) {
            list.takeLast(selectionLimit)
        } else if (list.size > 40) {
            list.takeLast(40)
        } else {
            list
        }
    }

    private fun collectColorsForCountries(
        priorScenes: List<AnimationScene>,
        places: List<PlaceEntry>,
        clauseColor: Int?
    ): List<HighlightedCountryLayer> {
        val colorByCountry = mutableMapOf<String, Int>()
        priorScenes.forEach { s ->
            s.extraHighlightCountries.forEach { colorByCountry[it.countryName] = it.colorHex }
            val cName = s.highlightCountry ?: s.placeName
            if (WorldAtlasData.findCountryHighlight(cName) != null && s.borderColorHex != null) {
                colorByCountry[cName] = s.borderColorHex
            }
        }
        return places.mapNotNull { p ->
            if (WorldAtlasData.findCountryHighlight(p.nameEn) == null) null
            else HighlightedCountryLayer(p.nameEn, colorByCountry[p.nameEn] ?: clauseColor ?: 0xFF00E5FF.toInt())
        }
    }

    private fun distinctCountryColor(idx: Int): Int {
        val palette = listOf(
            0xFFFF3B30.toInt(), // Red
            0xFF2979FF.toInt(), // Electric Blue
            0xFF00E676.toInt(), // Emerald Green
            0xFFFFD600.toInt(), // Vivid Yellow
            0xFFFF4081.toInt(), // Neon Pink
            0xFF00E5FF.toInt(), // Cyan
            0xFFFF9100.toInt(), // Vibrant Orange
            0xFFAA00FF.toInt(), // Purple
            0xFF76FF03.toInt(), // Lime
            0xFF1DE9B6.toInt(), // Teal Mint
            0xFFFF6D00.toInt(), // Deep Amber
            0xFFE040FB.toInt(), // Magenta
            0xFF40C4FF.toInt(), // Sky Blue
            0xFFFFEA00.toInt()  // Gold
        )
        return palette[((idx % palette.size) + palette.size) % palette.size]
    }

    private fun collectDualMarchUnits(
        priorScenes: List<AnimationScene>,
        layers: List<HighlightedCountryLayer>,
        defaultVehicle: VehicleType,
        extraPlaces: List<PlaceEntry>
    ): List<MarchingUnitLayer> {
        val out = mutableListOf<MarchingUnitLayer>()
        val catalog = extraPlaces + WorldPlaces.allPlaces
        val colorByCountry = layers.associate { it.countryName.lowercase() to it.colorHex }

        // Extract actual ROUTE_JOURNEY legs from prior scenes
        for (i in priorScenes.indices) {
            val s = priorScenes[i]
            if (s.sceneType == SceneType.ROUTE_JOURNEY &&
                (s.emergeOriginFromMap || s.vehicleType == VehicleType.ARMY || s.vehicleType == VehicleType.PEOPLE)
            ) {
                val prev = priorScenes.subList(0, i)
                    .lastOrNull { it.sceneType != SceneType.BLANK_PAUSE && it.sceneType != SceneType.TEXT_TITLE_CARD }
                if (prev != null && !prev.placeName.equals(s.placeName, ignoreCase = true)) {
                    val col = s.borderColorHex ?: colorByCountry[prev.placeName.lowercase()] ?: distinctCountryColor(out.size)
                    if (out.none { it.originName.equals(prev.placeName, true) && it.targetName.equals(s.placeName, true) }) {
                        out.add(
                            MarchingUnitLayer(
                                originName = prev.placeName,
                                originLat = prev.lat,
                                originLon = prev.lon,
                                targetName = s.placeName,
                                targetLat = s.lat,
                                targetLon = s.lon,
                                vehicleType = s.vehicleType,
                                colorHex = col,
                                emergeFromMap = true
                            )
                        )
                    }
                }
            }
        }

        // If fewer than 2 units and we have 2+ highlighted countries, synthesize opposing marching forces!
        if (out.size < 2 && layers.size >= 2) {
            val a = layers[0]
            val b = layers[1]
            val pA = catalog.firstOrNull { it.nameEn.equals(a.countryName, ignoreCase = true) }
            val pB = catalog.firstOrNull { it.nameEn.equals(b.countryName, ignoreCase = true) }
            if (pA != null && pB != null) {
                if (out.none { it.originName.equals(pA.nameEn, true) }) {
                    out.add(
                        MarchingUnitLayer(
                            originName = pA.nameEn,
                            originLat = pA.lat,
                            originLon = pA.lon,
                            targetName = pB.nameEn,
                            targetLat = pB.lat,
                            targetLon = pB.lon,
                            vehicleType = defaultVehicle,
                            colorHex = a.colorHex,
                            emergeFromMap = true
                        )
                    )
                }
                if (out.none { it.originName.equals(pB.nameEn, true) }) {
                    out.add(
                        MarchingUnitLayer(
                            originName = pB.nameEn,
                            originLat = pB.lat,
                            originLon = pB.lon,
                            targetName = pA.nameEn,
                            targetLat = pA.lat,
                            targetLon = pA.lon,
                            vehicleType = defaultVehicle,
                            colorHex = b.colorHex,
                            emergeFromMap = true
                        )
                    )
                }
            }
        }
        return out
    }

    private fun computeBoundingCamera(
        layers: List<HighlightedCountryLayer>,
        extraPlaces: List<PlaceEntry>
    ): Triple<Double, Double, Float> {
        val catalog = extraPlaces + WorldPlaces.allPlaces
        val coords = layers.mapNotNull { layer ->
            catalog.firstOrNull { it.nameEn.equals(layer.countryName, ignoreCase = true) }
        }
        if (coords.isEmpty()) return Triple(25.0, 60.0, 3.0f)

        val minLat = coords.minOf { it.lat }
        val maxLat = coords.maxOf { it.lat }
        val minLon = coords.minOf { it.lon }
        val maxLon = coords.maxOf { it.lon }

        val midLat = (minLat + maxLat) * 0.5
        val rawLonSpan = maxLon - minLon
        val (midLon, lonSpan) = if (rawLonSpan > 180.0 && coords.size == 2) {
            // Wrap across the Pacific for shorter distance
            var m = (minLon + 360.0 + maxLon) * 0.5
            while (m > 180.0) m -= 360.0
            m to (360.0 - rawLonSpan)
        } else {
            ((minLon + maxLon) * 0.5) to rawLonSpan
        }
        val span = maxOf(abs(maxLat - minLat), lonSpan).coerceAtLeast(8.0)

        val fitZoom = when {
            span > 130.0 -> 1.45f
            span > 95.0 -> 1.85f
            span > 65.0 -> 2.35f
            span > 40.0 -> 2.95f
            span > 22.0 -> 3.7f
            else -> 4.5f
        }
        return Triple(midLat, midLon, fitZoom)
    }

    private fun enforceOneHourCap(scenes: List<AnimationScene>): List<AnimationScene> {
        var remaining = 3_600_000L
        val out = mutableListOf<AnimationScene>()
        for (s in scenes) {
            if (remaining < 1_000L) break
            val dur = s.durationMs.coerceIn(1_000L, remaining)
            out.add(s.copy(durationMs = dur))
            remaining -= dur
        }
        return out
    }

    private fun hasLearnedRule(lower: String, rules: List<AdaptivePreferenceEngine.LearnedRule>, tag: String): Boolean =
        rules.any { it.intentTag == tag && lower.contains(it.phrase) }

    private fun isBlankClause(lower: String, rules: List<AdaptivePreferenceEngine.LearnedRule>): Boolean =
        hasLearnedRule(lower, rules, "BLANK_PAUSE") ||
            listOf("কিছু দেখাবে না", "কিছুই দেখাবে না", "ফাঁকা", "blank", "black screen", "nothing", "pause")
                .any { lower.contains(it) }

    private fun isTitleClause(lower: String): Boolean =
        listOf("টাইটেল", "লেখা দেখাও", "title", "chapter", "text card")
            .any { lower.contains(it) }

    private fun isMissileClause(lower: String, rules: List<AdaptivePreferenceEngine.LearnedRule>): Boolean {
        if (BrainLexicon.isRangeRadarClause(lower)) return false
        val hasLabelColon = (lower.contains(':') || lower.contains('ঃ')) &&
            (BrainLexicon.calloutWriteStems.any { lower.contains(it) } ||
                BrainLexicon.calloutAlertStems.any { lower.contains(it) } ||
                BrainLexicon.hookTitleStems.any { lower.contains(it) } ||
                BrainLexicon.lowerThirdStems.any { lower.contains(it) })
        val effective = if (hasLabelColon) lower.substringBefore(':').substringBefore('ঃ') else lower
        return hasLearnedRule(effective, rules, "VEHICLE_MISSILE") ||
            hasLearnedRule(effective, rules, "MISSILE_IMPACT") ||
            BrainLexicon.isMissileStrikeClause(effective) ||
            listOf("গর্ত", "বিস্ফোরণ", "crater", "explosion", "detonate").any { effective.contains(it) }
    }

    private fun isDualPreparationClause(lower: String, rules: List<AdaptivePreferenceEngine.LearnedRule>): Boolean =
        hasLearnedRule(lower, rules, "DUAL_PREPARATION_CAM") ||
            listOf(
                "প্রস্তুতি", "দুজনের", "দুই দৃশ্য", "দৃশ্যরহাটা", "দুই দেশ", "তারা কি করছে", "তারা কী করছে",
                "মুখোমুখি", "ক্যামেরা এমন", "ক্যামেরা সব", "ক্যামেরাগুলো",
                "preparation", "preparing", "both forces", "both sides", "face off", "showdown", "wide camera", "overview"
            ).any { lower.contains(it) }

    private fun isEmergeMarchClause(lower: String, rules: List<AdaptivePreferenceEngine.LearnedRule>): Boolean =
        hasLearnedRule(lower, rules, "EMERGE_FROM_MAP") ||
            hasLearnedRule(lower, rules, "VEHICLE_ARMY") ||
            hasLearnedRule(lower, rules, "VEHICLE_PEOPLE") ||
            BrainLexicon.emergeWalkStems.any { lower.contains(it) }

    private fun isCompareCountriesClause(lower: String, rules: List<AdaptivePreferenceEngine.LearnedRule>): Boolean =
        hasLearnedRule(lower, rules, "COMPARE_BOTH") ||
            listOf(
                "এই দুটো", "দুটো মানচিত্র", "দুটি মানচিত্র", "দুটো দেশ", "দুটি দেশ",
                "একসাথে দেখাও", "সবগুলো দেখাও", "এক স্ক্রিনে", "একই স্ক্রিনে",
                "show both", "both maps", "both countries", "compare"
            ).any { lower.contains(it) }

    private fun isComparisonStatsClause(
        lower: String,
        rules: List<AdaptivePreferenceEngine.LearnedRule>
    ): Boolean {
        if (isDualPreparationClause(lower, rules)) return false
        val hasCompIntent = BrainLexicon.hasComparisonIntent(lower)
        if (BrainLexicon.extractStatCounter(lower, lower) != null && !hasCompIntent) return false
        val hasQueryIntent = BrainLexicon.hasStatsQueryIntent(lower)
        val activeCombatOrTravel = listOf(
            "হাঁট", "উঠে", "উঠবে", "উঠছে", "টুক টুক", "দলবল",
            "যাব", "যাবে", "যাচ্ছি", "যাচ্ছে", "পড়বে", "পড়ে", "পড়লো",
            "পাঠা", "ফ্লো অ্যারো", "তীর পথ", "flow arrow",
            "গর্ত", "আগুন", "জ্বলবে", "জ্বলে", "বিস্ফোরণ",
            "মেরে", "মার", "হামলা", "আক্রমণ", "ছোঁড়", "ছোড়", "নিক্ষেপ",
            "বৃষ্টি", "ঝাঁক", "ঝাক", "একঝাঁক", "আকাশপথে", "আকাশ পথ",
            "walk", "march", "emerge", "crater", "explosion", "strike", "attack", "bomb", "swarm", "salvo"
        ).any { lower.contains(it) }

        if (activeCombatOrTravel && !hasCompIntent) return false
        if (hasCompIntent) return true

        val metrics = BrainLexicon.extractOrderedStatMetrics(lower)
        if (metrics.isEmpty()) return false

        // Single-metric guard so missile strikes ("ইন্ডিয়ায় বাংলাদেশ থেকে ৫টা মিসাইল"),
        // tank convoys ("ঢাকা থেকে চট্টগ্রাম ট্যাংক"), or troop marches don't falsely trigger stats cards
        if (metrics.size == 1 && !hasQueryIntent) {
            val only = metrics.first()
            if (only == StatMetric.MISSILES &&
                (lower.contains("থেকে") || lower.contains("from ") ||
                    Regex("""\d+\s*(?:টা|টি|খানা)?\s*(?:মিসাইল|রকেট|missiles?|rockets?)""").containsMatchIn(lower))
            ) {
                return false
            }
            if ((only == StatMetric.TROOPS || only == StatMetric.POPULATION || only == StatMetric.WEAPONS) &&
                (lower.contains("থেকে") || lower.contains("from ") || lower.contains("দিকে") || lower.contains("towards"))
            ) {
                return false
            }
        }
        return true
    }

    private fun resolveCountryNamesForComparison(
        explicitPlaces: List<PlaceEntry>,
        priorScenes: List<AnimationScene>
    ): List<String> {
        val explicitCountries = explicitPlaces.mapNotNull { place ->
            when {
                place.category == "Country" -> place.nameEn
                place.country != "Custom Coordinate" && place.country != "Learned Place" && place.country != "Global" -> place.country
                else -> null
            }
        }.distinct()
        if (explicitCountries.isNotEmpty()) {
            return explicitCountries.take(4)
        }
        val priorComparison = priorScenes.lastOrNull {
            it.sceneType == SceneType.COUNTRY_COMPARISON && it.comparisonCountries.isNotEmpty()
        }
        if (priorComparison != null) {
            return priorComparison.comparisonCountries.take(4)
        }
        val priorHighlighted = priorScenes.flatMap { s ->
            val list = mutableListOf<String>()
            s.highlightCountry?.let { list.add(it) }
            s.extraHighlightCountries.forEach { list.add(it.countryName) }
            if (WorldAtlasData.findCountryHighlight(s.placeName) != null) list.add(s.placeName)
            list
        }.distinct()
        return priorHighlighted.takeLast(4)
    }

    private fun buildComparisonScene(
        countryNames: List<String>,
        clauseLower: String,
        requestedDurationMs: Long?,
        clauseStyle: MapStyle?,
        clauseColor: Int?,
        inferredStyle: MapStyle,
        inferredEasing: EasingCurve,
        extraPlaces: List<PlaceEntry>
    ): AnimationScene {
        val orderedMetrics = BrainLexicon.extractOrderedStatMetrics(clauseLower)
            .ifEmpty { StatMetric.entries.toList() }
        val layers = countryNames.mapIndexed { idx, name ->
            val color = if (countryNames.size == 1 && clauseColor != null) clauseColor else distinctCountryColor(idx)
            HighlightedCountryLayer(countryName = name, colorHex = color)
        }
        val (fitLat, fitLon, rawZoom) = computeBoundingCamera(layers, extraPlaces)
        val framedZoom = if (countryNames.size >= 2) {
            (rawZoom - 0.35f).coerceIn(1.35f, 4.2f)
        } else {
            val singleEntry = (extraPlaces + WorldPlaces.allPlaces).firstOrNull {
                it.nameEn.equals(countryNames.first(), ignoreCase = true)
            }
            (singleEntry?.defaultZoom ?: rawZoom).coerceIn(2.6f, 6.5f)
        }
        val speed = BrainLexicon.inferActionSpeed(clauseLower)
        // Unhurried default pacing: ~4.5s per metric (min 6.5s) unless user explicitly set exact time
        val baseDur = requestedDurationMs ?: (orderedMetrics.size * 4_500L).coerceIn(6_500L, 45_000L)
        val adjustedDur = if (requestedDurationMs == null) {
            when (speed) {
                ActionSpeed.SLOW -> (baseDur * 1.3f).toLong()
                ActionSpeed.FAST -> (baseDur * 0.78f).toLong()
                ActionSpeed.NORMAL -> baseDur
            }
        } else baseDur
        val finalDur = adjustedDur.coerceIn(2_000L, 3_600_000L)

        val bnTitle = countryNames.joinToString(" vs ") { CountryStatsCatalog.getProfile(it).countryNameBn }
        val subtitleText = orderedMetrics.joinToString(" • ") { it.displayBn }

        return AnimationScene(
            sceneType = SceneType.COUNTRY_COMPARISON,
            placeName = if (countryNames.size >= 2) countryNames.joinToString(" vs ") else countryNames.first(),
            subtitle = "$bnTitle ($subtitleText)".take(72),
            lat = fitLat,
            lon = fitLon,
            zoom = framedZoom,
            tiltDegrees = inferTiltDegrees(clauseLower, 12f),
            durationMs = finalDur,
            transitionMs = minOf(1_400L, (finalDur * 0.25f).toLong().coerceAtLeast(600L)),
            transition = TransitionStyle.SMOOTH_GLIDE,
            easingCurve = inferredEasing,
            vehicleType = VehicleType.NONE,
            borderDrawSpeedSlow = true,
            highlightCountry = countryNames.firstOrNull(),
            borderColorHex = layers.firstOrNull()?.colorHex,
            extraHighlightCountries = layers,
            actionSpeed = speed,
            comparisonCountries = countryNames,
            comparisonMetrics = orderedMetrics,
            mapStyleOverride = clauseStyle,
            accentColorHex = (clauseStyle ?: inferredStyle).accentHex
        )
    }

    private data class ClauseOverlays(
        val yearRange: Pair<Int, Int?>? = null,
        val calloutPair: Pair<String, Boolean>? = null,
        val rangeKm: Double? = null,
        val hookTitle: String? = null,
        val lowerThird: String? = null,
        val popOut3D: Boolean = false,
        val kenBurnsDrift: Boolean = false,
        val cinematicFrame: Boolean = false,
        val statCounter: StatCounterOverlay? = null
    ) {
        fun hasAny(): Boolean =
            yearRange != null || calloutPair != null || rangeKm != null || hookTitle != null ||
                lowerThird != null || popOut3D || kenBurnsDrift || cinematicFrame || statCounter != null
    }

    private fun parseClauseOverlays(rawClause: String, lower: String): ClauseOverlays {
        val yearRange = BrainLexicon.extractYearRange(lower)
        val rangeKm = BrainLexicon.extractRangeRadiusKm(lower)
        val hookTitle = BrainLexicon.extractHookTitle(rawClause)
        val lowerThird = BrainLexicon.extractLowerThirdText(rawClause)
        val statCounter = BrainLexicon.extractStatCounter(rawClause, lower)
        val calloutPair = if (hookTitle == null && lowerThird == null && statCounter == null) {
            BrainLexicon.extractCalloutTextAndAlert(rawClause, lower)
        } else {
            // If hook/lowerThird also exists alongside a callout line, still allow explicit alert/callout extraction
            BrainLexicon.extractCalloutTextAndAlert(rawClause, lower)?.takeIf { (txt, _) ->
                txt != hookTitle && txt != lowerThird
            }
        }
        return ClauseOverlays(
            yearRange = yearRange,
            calloutPair = calloutPair,
            rangeKm = rangeKm,
            hookTitle = hookTitle,
            lowerThird = lowerThird,
            popOut3D = BrainLexicon.isCountryPopOut3DRequested(lower),
            kenBurnsDrift = BrainLexicon.isKenBurnsDriftRequested(lower),
            cinematicFrame = BrainLexicon.isCinematicFrameRequested(lower),
            statCounter = statCounter
        )
    }

    private fun extractOrderedPlacesSmart(
        clause: String,
        corrections: MutableList<String>,
        extraPlaces: List<PlaceEntry>
    ): List<PlaceEntry> {
        val lower = clause.lowercase()
        val hasHook = BrainLexicon.extractHookTitle(clause) != null
        val hasLowerThird = BrainLexicon.extractLowerThirdText(clause) != null
        val hasStatCounter = BrainLexicon.extractStatCounter(clause, lower) != null
        if (!hasHook && !hasLowerThird && !hasStatCounter) {
            return extractOrderedPlaces(clause, corrections, extraPlaces)
        }
        val stripped = clause
            .replace(Regex("""(?i)(?:শিরোনাম|ইন্ট্রো|হুক|হেডলাইন|টাইটেল|hook|intro|headline|title)\s*(?:দাও|দেখাও|লেখো|লিখো|বানাও)?\s*[:ঃ\-]\s*.+$"""), "")
            .replace(Regex("""(?i)(?:নিচে\s*)?(?:সাবটাইটেল|ক্যাপশন|নিউজ\s*বার|নিউজ\s*ব্যানার|লোয়ার\s*থার্ড|লোয়ার\s*থার্ড|ব্রেকিং|ব্যানার|subtitle|caption|lower\s*third|breaking|ticker)\s*(?:দাও|দেখাও|লেখো|লিখো|করো)?\s*[:ঃ\-]\s*.+$"""), "")
            .replace(Regex("""(?i)(?:লাইভ\s*)?(?:কাউন্টার|মিটার|গণনা|live\s*counter|stat\s*counter|counter|kpi)\s*(?:দাও|দেখাও|করো|লেখো|লিখো|বানাও)?\s*[:ঃ\-]?.+$"""), "")
            .replace(Regex("""[“"][^”"]{4,64}[”"]"""), "")
            .trim()
        if (stripped.isBlank()) return emptyList()
        return extractOrderedPlaces(stripped, corrections, extraPlaces)
    }

    private fun computeRangeRingZoom(centerLat: Double, radiusKm: Double): Float {
        val cosLat = cos(Math.toRadians(centerLat.coerceIn(-75.0, 75.0))).coerceAtLeast(0.25)
        val visibleKmAtZ1 = 40075.0 * 0.85 * cosLat
        val neededKm = (radiusKm * 2.0 * 1.45).coerceAtLeast(100.0)
        val zoom = (ln(visibleKmAtZ1 / neededKm) / ln(2.0)) + 1.0
        return zoom.toFloat().coerceIn(1.6f, 10.5f)
    }

    private fun inferExplicitColorNearBlocOrNull(
        lower: String,
        bloc: GeopoliticalBloc,
        learnedRules: List<AdaptivePreferenceEngine.LearnedRule>
    ): Int? {
        val boundaryRegex = Regex("""\s+(?:এবং|আর|ও|and)\s+|,|;""")
        for (kw in bloc.keywords) {
            val idx = lower.indexOf(kw)
            if (idx >= 0) {
                val rawAfter = lower.substring((idx + kw.length).coerceAtMost(lower.length), (idx + kw.length + 28).coerceAtMost(lower.length))
                val suffix = boundaryRegex.split(rawAfter).firstOrNull().orEmpty()
                inferColorHex(suffix, learnedRules)?.let { return it }

                val rawBefore = lower.substring((idx - 22).coerceAtLeast(0), idx)
                val prefix = boundaryRegex.split(rawBefore).lastOrNull().orEmpty()
                inferColorHex(prefix, learnedRules)?.let { return it }
            }
        }
        return null
    }

    private fun computeBlocCamera(
        blocs: List<GeopoliticalBloc>,
        layers: List<HighlightedCountryLayer>,
        extraPlaces: List<PlaceEntry>
    ): Triple<Double, Double, Float> {
        val ids = blocs.map { it.id }.toSet()
        return when {
            blocs.size >= 2 && (ids.contains("NATO") || ids.contains("BRICS") || ids.contains("G20") || ids.contains("OIC") || ids.contains("QUAD")) ->
                Triple(22.0, 22.0, 1.32f)
            ids == setOf("NATO") -> Triple(47.0, -28.0, 1.52f)
            ids == setOf("G7") || ids == setOf("AUKUS") -> Triple(34.0, -18.0, 1.40f)
            ids == setOf("BRICS") || ids == setOf("G20") || ids == setOf("QUAD") -> Triple(18.0, 36.0, 1.35f)
            ids == setOf("OIC") -> Triple(22.0, 44.0, 1.75f)
            ids == setOf("EU") || ids == setOf("EUROPE_BLOC") -> Triple(50.5, 13.0, 3.05f)
            ids == setOf("NORDIC") -> Triple(63.5, 14.0, 3.45f)
            ids == setOf("SAARC") || ids == setOf("SOUTH_ASIA") -> Triple(22.5, 78.5, 3.65f)
            ids == setOf("MIDDLE_EAST") || ids == setOf("GCC") -> Triple(26.5, 46.5, 3.55f)
            ids == setOf("ARAB_LEAGUE") -> Triple(23.5, 28.0, 2.35f)
            ids == setOf("ASEAN") || ids == setOf("SOUTHEAST_ASIA") -> Triple(7.5, 108.5, 3.25f)
            ids == setOf("EAST_ASIA") -> Triple(35.0, 114.0, 3.10f)
            ids == setOf("CENTRAL_ASIA") -> Triple(43.5, 65.0, 3.45f)
            ids == setOf("SCO") -> Triple(39.0, 74.0, 1.95f)
            ids == setOf("AFRICA_BLOC") -> Triple(2.0, 20.0, 2.25f)
            ids == setOf("SOUTH_AMERICA_BLOC") -> Triple(-16.0, -60.0, 2.40f)
            else -> {
                val (lat, lon, z) = computeBoundingCamera(layers, extraPlaces)
                Triple(lat, lon, (z - 0.25f).coerceIn(1.35f, 4.4f))
            }
        }
    }

    private fun buildBlocScene(
        blocs: List<GeopoliticalBloc>,
        clauseLower: String,
        explicitSubsetPlaces: List<PlaceEntry> = emptyList(),
        requestedDurationMs: Long?,
        clauseStyle: MapStyle?,
        clauseColor: Int?,
        clauseSlowDraw: Boolean,
        clauseHighlightStyle: HighlightStyle,
        clauseBorderWidth: Float,
        clauseDim: Boolean,
        clauseBearing: Float? = null,
        clauseOrbit: Boolean = false,
        inferredStyle: MapStyle,
        inferredEasing: EasingCurve,
        overlays: ClauseOverlays,
        extraPlaces: List<PlaceEntry>,
        learnedRules: List<AdaptivePreferenceEngine.LearnedRule>
    ): AnimationScene {
        val wantsMulti = BrainLexicon.wantsDistinctMultiColors(clauseLower)
        val layerMap = linkedMapOf<String, HighlightedCountryLayer>()
        var globalIdx = 0

        if (blocs.size == 1) {
            val bloc = blocs.first()
            val explicitSingleCol = inferExplicitColorNearBlocOrNull(clauseLower, bloc, learnedRules) ?: clauseColor
            val useUniformSingleColor = explicitSingleCol != null && !wantsMulti
            bloc.members.forEach { member ->
                val col = if (useUniformSingleColor) explicitSingleCol!! else distinctCountryColor(globalIdx++)
                layerMap[member] = HighlightedCountryLayer(countryName = member, colorHex = col)
            }
        } else {
            blocs.forEach { bloc ->
                val explicitBlocCol = inferExplicitColorNearBlocOrNull(clauseLower, bloc, learnedRules)
                bloc.members.forEach { member ->
                    if (!layerMap.containsKey(member)) {
                        val col = if (explicitBlocCol != null && !wantsMulti) explicitBlocCol else distinctCountryColor(globalIdx++)
                        layerMap[member] = HighlightedCountryLayer(countryName = member, colorHex = col)
                    }
                }
            }
        }

        val allLayers = layerMap.values.toList()
        val explicitCountries = explicitSubsetPlaces
            .map { it.nameEn }
            .filter { WorldAtlasData.findCountryHighlight(it) != null }
            .distinct()
        val subsetCount = BrainLexicon.extractSubsetCountryCountOrNull(clauseLower)
        val finalLayers = when {
            explicitCountries.isNotEmpty() -> {
                val selected = explicitCountries.mapIndexed { idx, name ->
                    val existing = layerMap[name]
                    if (existing != null) existing else HighlightedCountryLayer(name, distinctCountryColor(idx))
                }.toMutableList()
                if (subsetCount != null && selected.size < subsetCount) {
                    for (layer in allLayers) {
                        if (selected.size >= subsetCount) break
                        if (selected.none { it.countryName.equals(layer.countryName, ignoreCase = true) }) {
                            selected.add(layer)
                        }
                    }
                }
                selected.toList()
            }
            subsetCount != null && subsetCount < allLayers.size -> allLayers.take(subsetCount)
            else -> allLayers
        }

        val isSubset = finalLayers.size < allLayers.size || explicitCountries.isNotEmpty()
        val (fitLat, fitLon, fitZoom) = if (isSubset) {
            computeBoundingCamera(finalLayers, extraPlaces)
        } else {
            computeBlocCamera(blocs, finalLayers, extraPlaces)
        }

        val badgeTitle = if (blocs.size == 1) {
            val b = blocs.first()
            "${b.displayNameBn} • ${finalLayers.size}টি দেশ"
        } else {
            "${blocs.joinToString(" vs ") { it.displayNameEn }} • ${finalLayers.size} Countries"
        }
        val dur = (requestedDurationMs ?: 7_000L).coerceIn(1_500L, 3_600_000L)
        val targetTilt = if (clauseOrbit) {
            maxOf(34f, inferTiltDegrees(clauseLower, 16f))
        } else {
            inferTiltDegrees(clauseLower, 8f)
        }
        val baseScene = AnimationScene(
            sceneType = if (clauseOrbit) SceneType.ORBIT_360 else SceneType.COUNTRY_HIGHLIGHT,
            placeName = if (isSubset && explicitCountries.isNotEmpty()) finalLayers.joinToString(" & ") { it.countryName } else blocs.joinToString(" & ") { it.displayNameEn },
            subtitle = badgeTitle,
            lat = fitLat,
            lon = fitLon,
            zoom = fitZoom,
            bearing = clauseBearing ?: if (clauseOrbit) 45f else 0f,
            tiltDegrees = targetTilt,
            durationMs = dur,
            transitionMs = minOf(1_500L, dur / 3),
            transition = TransitionStyle.SMOOTH_GLIDE,
            easingCurve = inferredEasing,
            vehicleType = VehicleType.NONE,
            highlightCountry = finalLayers.firstOrNull()?.countryName,
            borderColorHex = finalLayers.firstOrNull()?.colorHex,
            extraHighlightCountries = finalLayers,
            borderDrawSpeedSlow = clauseSlowDraw,
            borderWidthPx = clauseBorderWidth,
            highlightStyle = clauseHighlightStyle,
            dimSurroundings = clauseDim,
            blocBadgeTitle = badgeTitle,
            mapStyleOverride = clauseStyle,
            accentColorHex = (clauseStyle ?: inferredStyle).accentHex
        )
        return attachOverlays(
            scene = baseScene,
            overlays = overlays,
            calloutLat = fitLat,
            calloutLon = fitLon,
            ringName = blocs.first().displayNameEn,
            ringLat = fitLat,
            ringLon = fitLon,
            overlayColor = clauseColor,
            defaultAccent = (clauseStyle ?: inferredStyle).accentHex
        )
    }

    private fun buildEducationalTradeCorridorScenes(
        rawClause: String,
        clauseLower: String,
        explicitPlaces: List<PlaceEntry>,
        requestedDurationMs: Long?,
        clauseStyle: MapStyle?,
        clauseColor: Int?,
        clauseTilt: Float,
        clauseSpeed: ActionSpeed,
        clauseDim: Boolean,
        inferredStyle: MapStyle,
        inferredEasing: EasingCurve,
        overlays: ClauseOverlays,
        extraPlaces: List<PlaceEntry>
    ): List<AnimationScene> {
        val catalog = extraPlaces + WorldPlaces.allPlaces
        fun findPlace(name: String): PlaceEntry? =
            catalog.firstOrNull { it.nameEn.equals(name, ignoreCase = true) }

        val isSilkRoad = BrainLexicon.silkRoadStems.any { clauseLower.contains(it) }
        val isRedSeaFocus = explicitPlaces.any {
            it.nameEn in setOf("Red Sea", "Suez Canal", "Bab el-Mandeb", "Jeddah", "Aden", "Egypt", "Saudi Arabia")
        } || clauseLower.contains("লোহিত সাগর") || clauseLower.contains("red sea") ||
            BrainLexicon.eastWestJunctionStems.any { clauseLower.contains(it) }
        val isBayOfBengalFocus = explicitPlaces.any {
            it.nameEn in setOf("Bay of Bengal", "Chattogram", "Bangladesh", "Kolkata", "Sonargaon", "Strait of Malacca")
        }

        val corridorStops: List<PlaceEntry> = when {
            isSilkRoad && explicitPlaces.size < 3 -> listOfNotNull(
                findPlace("Xi'an"),
                findPlace("Samarkand"),
                findPlace("Tehran"),
                findPlace("Istanbul"),
                findPlace("Venice")
            )
            explicitPlaces.size >= 2 -> explicitPlaces
            isBayOfBengalFocus && explicitPlaces.size <= 1 -> listOfNotNull(
                findPlace("Chattogram"),
                findPlace("Bay of Bengal"),
                findPlace("Calicut"),
                findPlace("Strait of Malacca")
            )
            isRedSeaFocus -> listOfNotNull(
                findPlace("Arabian Sea"),
                findPlace("Bab el-Mandeb"),
                findPlace("Red Sea"),
                findPlace("Suez Canal"),
                findPlace("Alexandria")
            )
            explicitPlaces.size == 1 -> {
                val p = explicitPlaces.first()
                listOfNotNull(p, findPlace("Red Sea"), findPlace("Suez Canal")).distinctBy { it.nameEn }
            }
            else -> listOfNotNull(
                findPlace("Mumbai"),
                findPlace("Bab el-Mandeb"),
                findPlace("Red Sea"),
                findPlace("Suez Canal"),
                findPlace("Mediterranean Sea")
            )
        }.ifEmpty {
            listOf(PlaceEntry("Red Sea", "লোহিত সাগর", "Middle East", 20.2802, 38.5126, 5.5f, "Sea"))
        }

        val vehicle = BrainLexicon.inferVehicleOrNull(clauseLower) ?: when {
            isSilkRoad -> VehicleType.PEOPLE
            BrainLexicon.isMaritimeTradeClause(clauseLower) || corridorStops.any { it.category in setOf("Sea", "Chokepoint", "Port") } -> VehicleType.SHIP
            else -> VehicleType.SHIP
        }
        val trailStyle = when {
            BrainLexicon.trailDashedStems.any { clauseLower.contains(it) } -> TrailLineStyle.DASHED
            BrainLexicon.trailGlowStems.any { clauseLower.contains(it) } -> TrailLineStyle.GLOWING
            else -> TrailLineStyle.FLOW_ARROW
        }
        val trailDir = if (BrainLexicon.eastWestJunctionStems.any { clauseLower.contains(it) } ||
            BrainLexicon.directionRoundTripStems.any { clauseLower.contains(it) }
        ) {
            TrailDirection.ROUND_TRIP
        } else {
            TrailDirection.FORWARD
        }

        val documentaryCaption = overlays.lowerThird ?: BrainLexicon.extractDocumentaryCaption(rawClause)
        val focalStop = corridorStops.firstOrNull { it.nameEn == "Red Sea" }
            ?: corridorStops[corridorStops.size / 2]
        val defaultTotalDur = requestedDurationMs ?: (corridorStops.size * 3_200L).coerceIn(9_000L, 24_000L)
        val perDur = (defaultTotalDur / corridorStops.size.coerceAtLeast(1)).coerceIn(1_800L, 3_600_000L)
        val remainder = (defaultTotalDur - perDur * corridorStops.size).coerceAtLeast(0L)
        val accentCol = clauseColor ?: 0xFFFFB300.toInt()
        val effectiveTilt = maxOf(18f, clauseTilt)
        val resolvedStyle = clauseStyle ?: inferredStyle

        return corridorStops.mapIndexed { idx, stop ->
            val dur = if (idx == corridorStops.lastIndex) perDur + remainder else perDur
            val sceneType = if (idx == 0) SceneType.FLY_TO_PLACE else SceneType.ROUTE_JOURNEY
            val isFocal = stop.nameEn == focalStop.nameEn
            val baseScene = AnimationScene(
                sceneType = sceneType,
                placeName = stop.nameEn,
                subtitle = if (stop.nameBn != stop.nameEn) "${stop.nameBn} • বাণিজ্য ও ইতিহাস" else stop.country,
                lat = stop.lat,
                lon = stop.lon,
                zoom = if (isFocal) minOf(stop.defaultZoom, 5.2f) else minOf(stop.defaultZoom, 6.2f),
                bearing = if (idx % 2 == 1) 12f else -8f,
                tiltDegrees = effectiveTilt,
                durationMs = dur,
                transitionMs = minOf(1_600L, (dur * 0.55f).toLong().coerceAtLeast(700L)),
                transition = TransitionStyle.SMOOTH_GLIDE,
                easingCurve = inferredEasing,
                markerStyle = if (isFocal) MarkerStyle.RADAR_RING else MarkerStyle.BADGE_FLAG,
                vehicleType = vehicle,
                trailLineStyle = trailStyle,
                trailDirection = trailDir,
                actionSpeed = clauseSpeed,
                dimSurroundings = clauseDim,
                borderColorHex = accentCol,
                kenBurnsDrift = true,
                cinematicFrame = overlays.cinematicFrame || true,
                lowerThirdText = documentaryCaption,
                hookTitleText = if (idx == 0) (overlays.hookTitle ?: "${focalStop.nameBn} • East-West Trade Corridor") else overlays.hookTitle,
                calloutOverlay = if (isFocal && overlays.calloutPair == null) {
                    MapCalloutOverlay(
                        text = if (isSilkRoad) "ঐতিহাসিক রেশম পথ" else "পূর্ব–পশ্চিম বাণিজ্য সংযোগস্থল",
                        targetLat = stop.lat,
                        targetLon = stop.lon,
                        isAlert = false,
                        colorHex = accentCol
                    )
                } else null,
                mapStyleOverride = clauseStyle,
                accentColorHex = resolvedStyle.accentHex
            )
            attachOverlays(
                scene = baseScene,
                overlays = overlays,
                calloutLat = stop.lat,
                calloutLon = stop.lon,
                ringName = focalStop.nameEn,
                ringLat = focalStop.lat,
                ringLon = focalStop.lon,
                overlayColor = clauseColor,
                defaultAccent = resolvedStyle.accentHex,
                attachRing = isFocal,
                attachCallout = isFocal
            )
        }
    }

    private fun attachOverlays(
        scene: AnimationScene,
        overlays: ClauseOverlays,
        calloutLat: Double,
        calloutLon: Double,
        ringName: String,
        ringLat: Double,
        ringLon: Double,
        overlayColor: Int?,
        defaultAccent: Int,
        attachRing: Boolean = true,
        attachCallout: Boolean = true
    ): AnimationScene {
        val newCallout = if (attachCallout && overlays.calloutPair != null) {
            MapCalloutOverlay(
                text = overlays.calloutPair.first,
                targetLat = calloutLat,
                targetLon = calloutLon,
                isAlert = overlays.calloutPair.second,
                colorHex = overlayColor ?: if (overlays.calloutPair.second) 0xFFFF3B30.toInt() else defaultAccent
            )
        } else {
            scene.calloutOverlay
        }
        val newRing = if (attachRing && overlays.rangeKm != null) {
            RangeRingOverlay(
                centerName = ringName,
                centerLat = ringLat,
                centerLon = ringLon,
                radiusKm = overlays.rangeKm,
                colorHex = overlayColor ?: 0xFFFF3B30.toInt(),
                showRadarSweep = true
            )
        } else {
            scene.rangeRing
        }
        val resolvedCounter = overlays.statCounter?.copy(
            colorHex = overlayColor ?: defaultAccent
        ) ?: scene.statCounter
        return scene.copy(
            startYear = overlays.yearRange?.first ?: scene.startYear,
            endYear = if (overlays.yearRange != null) overlays.yearRange.second else scene.endYear,
            calloutOverlay = newCallout,
            rangeRing = newRing,
            hookTitleText = overlays.hookTitle ?: scene.hookTitleText,
            lowerThirdText = overlays.lowerThird ?: scene.lowerThirdText,
            countryPopOut3D = scene.countryPopOut3D || overlays.popOut3D,
            kenBurnsDrift = scene.kenBurnsDrift || overlays.kenBurnsDrift,
            cinematicFrame = scene.cinematicFrame || overlays.cinematicFrame,
            statCounter = resolvedCounter
        )
    }

    private fun containsWord(lower: String, word: String): Boolean =
        Regex("""(?<!\p{L})${Regex.escape(word)}(?!\p{L})""").containsMatchIn(lower)

    private fun hasNegatedBorder(lower: String): Boolean {
        val cleaned = lower.replace(Regex("""(?:বাকিগুলো|বাকিরা|বাকি|অন্যগুলো|অন্যরা)\s*(?:সব\s*)?(?:হাইলাইট\s*)?(?:না|নাই|নেই|বাদে?)"""), " ")
        if (BrainLexicon.borderNegationPhrases.any { cleaned.contains(it) }) return true
        return Regex("""(?:বর্ডার|বডার|সীমানা|হাইলাইট)\s+(?:টানবে|আঁকবে|আঁকতে|দিবে|দেবে|লাগবে|দরকার|চাই|ছাড়া|ছাড়া)?\s*(?:না|নাই|নেই|বলিনি)""")
            .containsMatchIn(cleaned)
    }

    private fun isDrawBorderClause(lower: String, rules: List<AdaptivePreferenceEngine.LearnedRule>): Boolean {
        if (hasNegatedBorder(lower)) return false
        if (hasLearnedRule(lower, rules, "DRAW_COUNTRY")) return true
        return BrainLexicon.isMarkCountryClause(lower)
    }

    private fun isSlowDrawClause(lower: String, rules: List<AdaptivePreferenceEngine.LearnedRule>): Boolean =
        hasLearnedRule(lower, rules, "DRAW_SLOW") ||
            BrainLexicon.slowSpeedStems.any { lower.contains(it) }

    private fun isRouteLineClause(lower: String, rules: List<AdaptivePreferenceEngine.LearnedRule>): Boolean =
        BrainLexicon.trailPathStems.any { lower.contains(it) } ||
            inferExplicitVehicle(lower, rules) != null ||
            (lower.contains("থেকে") && (lower.contains("যা") || lower.contains("line") || lower.contains("route") || lower.contains("->")))

    private fun inferColorHex(lower: String, rules: List<AdaptivePreferenceEngine.LearnedRule>): Int? {
        val ruleColor = rules.firstOrNull { lower.contains(it.phrase) && it.intentTag.startsWith("COLOR_") }?.intentTag
        if (ruleColor != null) {
            return when (ruleColor) {
                "COLOR_RED" -> 0xFFFF3B30.toInt()
                "COLOR_BLUE" -> 0xFF2979FF.toInt()
                "COLOR_GREEN" -> 0xFF00E676.toInt()
                "COLOR_YELLOW" -> 0xFFFFD600.toInt()
                "COLOR_PINK" -> 0xFFFF4081.toInt()
                "COLOR_ORANGE" -> 0xFFFF9100.toInt()
                "COLOR_PURPLE" -> 0xFFAA00FF.toInt()
                "COLOR_WHITE" -> 0xFFFFFFFF.toInt()
                else -> null
            }
        }
        return BrainLexicon.colorKeywordTable.firstOrNull { (keys, _) ->
            keys.any { k ->
                if (k == "কালো" || k == "black") {
                    containsWord(lower, k) &&
                        !BrainLexicon.isDimSurroundingsRequested(lower) &&
                        !lower.contains("কালো হয়ে") &&
                        !lower.contains("কালো হয়ে") &&
                        !lower.contains("কালো করে") &&
                        !Regex("""(?:বাকি|অন্য).{0,16}কালো""").containsMatchIn(lower)
                } else {
                    lower.contains(k)
                }
            }
        }?.second
    }

    fun snapScenesToBeats(
        scenes: List<AnimationScene>,
        beatsMs: List<Long>
    ): List<AnimationScene> {
        if (scenes.size <= 1 || beatsMs.isEmpty()) return scenes
        val result = mutableListOf<AnimationScene>()
        var runningTime = 0L
        for (scene in scenes) {
            if (scene.durationMs > 30_000L) {
                result.add(scene)
                runningTime += scene.durationMs
                continue
            }
            val targetEnd = runningTime + scene.durationMs
            val nearestEnd = beatsMs
                .filter { it in (runningTime + 900L)..(targetEnd + 900L) }
                .minByOrNull { abs(it - targetEnd) }
            val newDur = if (nearestEnd != null) (nearestEnd - runningTime).coerceAtLeast(1_000L) else scene.durationMs
            result.add(scene.copy(durationMs = newDur))
            runningTime += newDur
        }
        return result
    }

    private fun extractOrderedPlaces(
        input: String,
        corrections: MutableList<String>,
        extraPlaces: List<PlaceEntry> = emptyList()
    ): List<PlaceEntry> {
        val found = mutableListOf<PlaceEntry>()
        val coordRegex = Regex("""(-?\d{1,2}\.\d{2,6})\s*[, ]\s*(-?\d{1,3}\.\d{2,6})""")
        coordRegex.findAll(input).forEachIndexed { idx, match ->
            val lat = match.groupValues[1].toDoubleOrNull()
            val lon = match.groupValues[2].toDoubleOrNull()
            if (lat != null && lon != null && lat in -85.0..85.0 && lon in -180.0..180.0) {
                found.add(
                    PlaceEntry(
                        nameEn = "Pin ${idx + 1} (${"%.2f".format(lat)}, ${"%.2f".format(lon)})",
                        nameBn = "পিন ${idx + 1}",
                        country = "Custom Coordinate",
                        lat = lat,
                        lon = lon,
                        defaultZoom = 12f,
                        category = "Custom"
                    )
                )
            }
        }

        val cleaned = input
            .replace("->", " , ")
            .replace("→", " , ")
            .replace("–", " , ")
            .replace("-", " ")
            .replace("|", " , ")
            .replace("।", " , ")
            .replace(";", " , ")

        val rawTokens = cleaned
            .split(Regex("""[\s,]+"""))
            .map { it.trim().trim('.', '!', '?', '"', '\'', '(', ')') }
            .filter { it.isNotEmpty() }

        val multiPlaceTokens = multiWordPlaceTokens
        val extraMultiTokens = if (extraPlaces.isEmpty()) emptySet() else extraPlaces
            .flatMap { listOf(it.nameEn, it.nameBn) + it.aliases }
            .map { normalizeBengaliNukta(it.trim().lowercase()) }
            .filter { it.contains(' ') || it.contains('-') }
            .flatMap { it.split(Regex("""[\s-]+""")) }
            .filter { it.length >= 2 && it !in stopConnectors }
            .toSet()

        val filteredTokens = rawTokens.filter { tok ->
            val lower = normalizeBengaliNukta(tok.lowercase())
            !lower.matches(Regex("""^\d+(?:\.\d+)?[smh]?$""")) &&
                (lower !in noiseWords || lower in multiPlaceTokens || lower in extraMultiTokens)
        }

        var i = 0
        while (i < filteredTokens.size) {
            val tokLower = filteredTokens[i].lowercase()
            if (tokLower in stopConnectors) {
                i++
                continue
            }

            var matched = false
            for (windowSize in listOf(3, 2, 1)) {
                if (i + windowSize <= filteredTokens.size) {
                    val slice = filteredTokens.subList(i, i + windowSize)
                    if (slice.any { it.lowercase() in stopConnectors }) continue
                    val rawPhrase = slice.joinToString(" ")
                    val phraseCandidates = if (windowSize == 1) {
                        bengaliWordCandidates(rawPhrase)
                    } else {
                        val prefix = slice.dropLast(1).joinToString(" ")
                        bengaliWordCandidates(slice.last()).map { "$prefix $it" }
                    }
                    var matchResult: Pair<PlaceEntry, Boolean>? = null
                    for (candPhrase in phraseCandidates) {
                        matchResult = matchBestPlace(
                            phrase = candPhrase,
                            allowFuzzy = false,
                            extraPlaces = extraPlaces
                        )
                        if (matchResult != null) break
                    }
                    if (matchResult == null) {
                        for (candPhrase in phraseCandidates) {
                            matchResult = matchBestPlace(
                                phrase = candPhrase,
                                allowFuzzy = windowSize == 1 || candPhrase.length >= 4,
                                extraPlaces = extraPlaces
                            )
                            if (matchResult != null) break
                        }
                    }
                    if (matchResult != null) {
                        val (place, wasCorrected) = matchResult
                        if (found.lastOrNull()?.nameEn != place.nameEn) {
                            found.add(place)
                            if (wasCorrected) {
                                corrections.add("“$rawPhrase” → ${place.nameEn}")
                            }
                        }
                        i += windowSize
                        matched = true
                        break
                    }
                }
            }
            if (!matched) i++
        }

        return found
    }

    private fun resolveCapitalIfRequested(
        clauseLower: String,
        places: List<PlaceEntry>,
        extraPlaces: List<PlaceEntry>
    ): List<PlaceEntry> {
        if (!clauseLower.contains("রাজধানী") && !clauseLower.contains("capital")) return places
        val catalog = extraPlaces + WorldPlaces.allPlaces
        return places.map { place ->
            if (place.category == "Country") {
                val capName = countryCapitalNames[place.nameEn]
                val capEntry = if (capName != null) {
                    catalog.firstOrNull { it.nameEn.equals(capName, ignoreCase = true) }
                } else {
                    catalog.firstOrNull { it.country.equals(place.nameEn, ignoreCase = true) && it.category == "Capital" }
                }
                capEntry ?: place
            } else {
                place
            }
        }
    }

    private fun orderOriginWaypointTarget(clauseLower: String, places: List<PlaceEntry>): List<PlaceEntry> {
        if (places.size != 2) return places
        fun isFollowedByFrom(p: PlaceEntry): Boolean {
            val forms = (listOf(p.nameEn, p.nameBn) + p.aliases)
                .map { normalizeBengaliNukta(it.trim().lowercase()) }
                .filter { it.length >= 2 }
                .distinct()
            return forms.any { f ->
                Regex("""(?i)${Regex.escape(f)}(?:ের|ে|র|তে|য়|য়)?\s+(?:থেকে|হতে)""").containsMatchIn(clauseLower) ||
                    Regex("""(?i)\bfrom\s+${Regex.escape(f)}\b""").containsMatchIn(clauseLower)
            }
        }
        val firstIsFrom = isFollowedByFrom(places[0])
        val secondIsFrom = isFollowedByFrom(places[1])
        return if (!firstIsFrom && secondIsFrom) listOf(places[1], places[0]) else places
    }

    private fun buildMissileScenes(
        places: List<PlaceEntry>,
        allPriorScenes: List<AnimationScene>,
        requestedDurationMs: Long?,
        clauseTilt: Float,
        clauseColor: Int?,
        clauseStyle: MapStyle?,
        inferredStyle: MapStyle,
        inferredTransition: TransitionStyle,
        inferredEasing: EasingCurve,
        drawBorder: Boolean = false,
        missileCount: Int = 1,
        launchPattern: LaunchPattern = LaunchPattern.SEQUENTIAL,
        impactSmoke: Boolean = true,
        impactShake: Boolean = true,
        followCamera: Boolean = false,
        dimSurroundings: Boolean = false,
        actionSpeed: ActionSpeed = ActionSpeed.NORMAL
    ): List<AnimationScene> {
        val out = mutableListOf<AnimationScene>()
        val existingTail = allPriorScenes.lastOrNull {
            it.sceneType != SceneType.BLANK_PAUSE && it.sceneType != SceneType.TEXT_TITLE_CARD
        }

        val defaultSalvoDur = if (missileCount >= 4) 10_500L else 8_500L
        val speedDefaultDur = when (actionSpeed) {
            ActionSpeed.SLOW -> (defaultSalvoDur * 1.3f).toLong()
            ActionSpeed.FAST -> (defaultSalvoDur * 0.72f).toLong()
            ActionSpeed.NORMAL -> defaultSalvoDur
        }

        if (places.size >= 2) {
            val origin = places.first()
            val waypoint = if (places.size >= 3) places[1] else null
            val target = places.last()

            val totalDur = (requestedDurationMs ?: speedDefaultDur).coerceIn(2_000L, 3_600_000L)
            val needOriginScene = existingTail == null || !existingTail.placeName.equals(origin.nameEn, ignoreCase = true)
            val originDur = if (needOriginScene) (totalDur * 0.24f).toLong().coerceIn(1_000L, 3_000L) else 0L
            val impactDur = (totalDur - originDur).coerceAtLeast(1_000L)

            if (needOriginScene) {
                val hasOriginBorder = drawBorder && WorldAtlasData.findCountryHighlight(origin.nameEn) != null
                out.add(
                    AnimationScene(
                        sceneType = if (hasOriginBorder) SceneType.COUNTRY_HIGHLIGHT else SceneType.FLY_TO_PLACE,
                        placeName = origin.nameEn,
                        subtitle = "${origin.nameBn} • Launch Site",
                        lat = origin.lat,
                        lon = origin.lon,
                        zoom = origin.defaultZoom,
                        tiltDegrees = maxOf(20f, clauseTilt),
                        durationMs = originDur,
                        transitionMs = minOf(800L, originDur / 2),
                        highlightCountry = if (hasOriginBorder) origin.nameEn else null,
                        borderColorHex = if (hasOriginBorder) (clauseColor ?: distinctCountryColor(allPriorScenes.size)) else null,
                        mapStyleOverride = clauseStyle,
                        accentColorHex = (clauseStyle ?: inferredStyle).accentHex
                    )
                )
            }

            val layers = if (drawBorder) {
                collectColorsForCountries(
                    priorScenes = allPriorScenes + out,
                    places = listOfNotNull(origin, target),
                    clauseColor = clauseColor
                )
            } else {
                allPriorScenes.flatMap { s ->
                    val own = s.highlightCountry?.let { c ->
                        listOf(HighlightedCountryLayer(c, s.borderColorHex ?: s.accentColorHex))
                    } ?: emptyList()
                    s.extraHighlightCountries + own
                }.distinctBy { it.countryName }
            }
            val hasTargetBorder = drawBorder && WorldAtlasData.findCountryHighlight(target.nameEn) != null
            val countTag = if (missileCount > 1) "${missileCount}x " else ""
            val subtitleText = if (waypoint != null) {
                "${countTag}Missile: ${origin.nameEn} ✈ ${waypoint.nameEn} → ${target.nameEn}"
            } else {
                "${countTag}Missile: ${origin.nameEn} → ${target.nameEn}"
            }

            out.add(
                AnimationScene(
                    sceneType = SceneType.ROUTE_JOURNEY,
                    placeName = target.nameEn,
                    subtitle = subtitleText,
                    lat = target.lat,
                    lon = target.lon,
                    zoom = target.defaultZoom,
                    tiltDegrees = maxOf(28f, clauseTilt),
                    durationMs = impactDur,
                    transitionMs = (impactDur * 0.80f).toLong().coerceIn(1_000L, 8_000L),
                    transition = inferredTransition,
                    easingCurve = inferredEasing,
                    markerStyle = MarkerStyle.TARGET_RETICLE,
                    vehicleType = VehicleType.MISSILE,
                    impactCraterFire = true,
                    waypointLat = waypoint?.lat,
                    waypointLon = waypoint?.lon,
                    highlightCountry = if (hasTargetBorder) target.nameEn else null,
                    borderColorHex = clauseColor ?: 0xFFFF6D00.toInt(),
                    extraHighlightCountries = layers,
                    missileCount = missileCount,
                    launchPattern = launchPattern,
                    impactSmokeEnabled = impactSmoke,
                    impactCameraShake = impactShake,
                    followActionCamera = followCamera,
                    dimSurroundings = dimSurroundings,
                    actionSpeed = actionSpeed,
                    mapStyleOverride = clauseStyle,
                    accentColorHex = (clauseStyle ?: inferredStyle).accentHex
                )
            )
        } else if (places.size == 1) {
            val target = places.first()
            val dur = (requestedDurationMs ?: if (missileCount > 1) 7_500L else 6_000L).coerceIn(1_000L, 3_600_000L)
            val hasTargetBorder = drawBorder && WorldAtlasData.findCountryHighlight(target.nameEn) != null
            val hasPriorOrigin = existingTail != null && !existingTail.placeName.equals(target.nameEn, ignoreCase = true)
            val countTag = if (missileCount > 1) "${missileCount}x " else ""
            out.add(
                AnimationScene(
                    sceneType = if (hasPriorOrigin) SceneType.ROUTE_JOURNEY else if (hasTargetBorder) SceneType.COUNTRY_HIGHLIGHT else SceneType.FLY_TO_PLACE,
                    placeName = target.nameEn,
                    subtitle = if (hasPriorOrigin) "${countTag}Missile: ${existingTail!!.placeName} → ${target.nameEn}" else "${countTag}Missile Strike • ${target.nameBn}",
                    lat = target.lat,
                    lon = target.lon,
                    zoom = target.defaultZoom,
                    tiltDegrees = maxOf(28f, clauseTilt),
                    durationMs = dur,
                    transitionMs = (dur * 0.78f).toLong().coerceIn(1_000L, 6_500L),
                    transition = inferredTransition,
                    easingCurve = inferredEasing,
                    markerStyle = MarkerStyle.TARGET_RETICLE,
                    vehicleType = VehicleType.MISSILE,
                    impactCraterFire = true,
                    highlightCountry = if (hasTargetBorder) target.nameEn else null,
                    borderColorHex = clauseColor ?: 0xFFFF6D00.toInt(),
                    missileCount = missileCount,
                    launchPattern = launchPattern,
                    impactSmokeEnabled = impactSmoke,
                    impactCameraShake = impactShake,
                    followActionCamera = followCamera,
                    dimSurroundings = dimSurroundings,
                    actionSpeed = actionSpeed,
                    mapStyleOverride = clauseStyle,
                    accentColorHex = (clauseStyle ?: inferredStyle).accentHex
                )
            )
        }
        return out
    }

    /**
     * Generates exact & inflection-stripped Bengali candidates (checking single-char endings like "ে"
     * before "তে" so "কুয়েতে" -> "কুয়েত" and "ভারতে" -> "ভারত" match cleanly).
     */
    private fun bengaliWordCandidates(word: String): List<String> {
        val norm = normalizeBengaliNukta(word)
        val candidates = linkedSetOf(norm)
        val suffixes = listOf("ের", "কে", "য়ে", "য়", "ে", "র", "তে", "টা", "টি", "গুলো", "গুলি", "দের")
        for (suf in suffixes) {
            if (norm.endsWith(suf) && norm.length - suf.length >= 3) {
                candidates.add(norm.removeSuffix(suf))
            }
        }
        return candidates.toList()
    }

    private fun matchBestPlace(
        phrase: String,
        allowFuzzy: Boolean,
        extraPlaces: List<PlaceEntry> = emptyList()
    ): Pair<PlaceEntry, Boolean>? {
        val q = normalizeBengaliNukta(phrase.trim().lowercase())
        if (q.length < 2 || q in noiseWords || q in stopConnectors) return null
        val catalog = if (extraPlaces.isEmpty()) WorldPlaces.allPlaces else (extraPlaces + WorldPlaces.allPlaces)

        BrainLexicon.placeSpellingAliases[q]?.let { canonicalName ->
            catalog.firstOrNull { it.nameEn.equals(canonicalName, ignoreCase = true) }?.let { place ->
                return place to false
            }
        }

        for (place in catalog) {
            val en = place.nameEn.lowercase()
            val bn = normalizeBengaliNukta(place.nameBn.lowercase())
            if (en == q || bn == q) {
                return place to false
            }
            if (place.aliases.any { normalizeBengaliNukta(it.lowercase()) == q }) {
                val isTypoLike = q != en && q != bn
                return place to isTypoLike
            }
        }

        if (!allowFuzzy || q.length < 3) return null

        val isAsciiQuery = q.all { it.code < 128 }
        val qPhonetic = if (isAsciiQuery) phoneticSkeleton(q) else ""
        var bestPlace: PlaceEntry? = null
        var bestScore = Int.MAX_VALUE

        for (place in catalog) {
            val candidates = listOf(place.nameEn.lowercase(), normalizeBengaliNukta(place.nameBn.lowercase())) +
                place.aliases.map { normalizeBengaliNukta(it.lowercase()) }

            for (cand in candidates) {
                if (cand.length < 3) continue
                val isAsciiCand = cand.all { it.code < 128 }
                if (isAsciiQuery != isAsciiCand) continue

                val dist = WorldPlaces.editDistance(q, cand)
                val maxAllowed = if (isAsciiQuery) {
                    when {
                        q.length <= 4 -> 1
                        q.length <= 8 -> 2
                        else -> 3
                    }
                } else {
                    // Strict fuzzy guard for Bengali/non-ASCII words so ordinary Bengali words never falsely match cities
                    if (q.length < 4 || cand.length < 4 || q[0] != cand[0]) 0
                    else if (q.length >= 7) 2 else 1
                }
                if (maxAllowed > 0 && dist <= maxAllowed && dist < bestScore) {
                    bestScore = dist
                    bestPlace = place
                } else if (isAsciiQuery && qPhonetic.length >= 3 && qPhonetic == phoneticSkeleton(cand)) {
                    if (1 < bestScore) {
                        bestScore = 1
                        bestPlace = place
                    }
                }
            }
        }

        return bestPlace?.let { it to true }
    }

    private fun phoneticSkeleton(input: String): String {
        val s = input.lowercase()
            .replace("'", "")
            .replace("ph", "f")
            .replace("sh", "s")
            .replace("ch", "c")
            .replace("ck", "k")
            .replace("q", "k")
            .replace("c", "k")
            .replace("z", "j")
            .replace("oo", "u")
            .replace("ee", "i")
            .replace("w", "v")
        val sb = StringBuilder()
        var prev = '\u0000'
        for (ch in s) {
            if (ch != prev && (sb.isEmpty() || ch !in "aeiou")) {
                sb.append(ch)
            }
            prev = ch
        }
        return sb.toString()
    }

    fun extractDurationMs(lower: String): Long? {
        var totalMs = 0L
        var matchedAny = false

        val hourRegex = Regex("""(\d+(?:\.\d+)?)\s*(?:hours?|hrs?|h|ঘন্টা(?:র|য়|য়)?|ঘণ্টা(?:র|য়|য়)?)(?=$|[\s.,!?;।])""")
        hourRegex.find(lower)?.let {
            val h = it.groupValues[1].toDoubleOrNull() ?: 0.0
            totalMs += (h * 3_600_000.0).toLong()
            matchedAny = true
        }

        val minRegex = Regex("""(\d+(?:\.\d+)?)\s*(?:minutes?|mins?|m|মিনিট(?:ের|ে)?)(?=$|[\s.,!?;।])""")
        minRegex.find(lower)?.let {
            val m = it.groupValues[1].toDoubleOrNull() ?: 0.0
            totalMs += (m * 60_000.0).toLong()
            matchedAny = true
        }

        val secRegex = Regex("""(\d+(?:\.\d+)?)\s*(?:seconds?|secs?|s|সেকেন্ড(?:ের|ে)?)(?=$|[\s.,!?;।])""")
        secRegex.find(lower)?.let {
            val s = it.groupValues[1].toDoubleOrNull() ?: 0.0
            totalMs += (s * 1_000.0).toLong()
            matchedAny = true
        }

        return if (matchedAny) totalMs.coerceIn(1_000L, 3_600_000L) else null
    }

    private fun inferMapStyleOrNull(lower: String): MapStyle? = when {
        listOf("satellite", "earth", "aerial", "স্যাটেলাইট", "রিয়েল", "রিয়েল")
            .any { lower.contains(it) } -> MapStyle.SATELLITE_HYBRID
        listOf("street", "road", "osm", "রাস্তা", "স্ট্রিট")
            .any { lower.contains(it) } -> MapStyle.REAL_STREET_OSM
        listOf("topo", "terrain", "hill", "mountain", "টপো", "পাহাড়", "পাহাড়")
            .any { lower.contains(it) } -> MapStyle.TERRAIN_TOPO
        listOf("atlas", "vintage", "editorial", "voyager", "অ্যাটলাস")
            .any { lower.contains(it) } -> MapStyle.VOYAGER_CLEAN
        listOf("dark", "night", "tactical", "black", "রাত", "ডার্ক")
            .any { lower.contains(it) } -> MapStyle.TACTICAL_DARK
        else -> null
    }

    private fun inferMapStyle(lower: String, fallback: MapStyle): MapStyle =
        inferMapStyleOrNull(lower) ?: fallback

    private fun inferAspectRatio(lower: String, fallback: AspectRatioPreset): AspectRatioPreset = when {
        listOf("reels", "reel", "shorts", "short", "tiktok", "vertical", "9:16", "রিলস", "শর্টস")
            .any { lower.contains(it) } -> AspectRatioPreset.VERTICAL_9_16
        listOf("square", "1:1", "instagram", "স্কয়ার")
            .any { lower.contains(it) } -> AspectRatioPreset.SQUARE_1_1
        listOf("youtube", "wide", "landscape", "16:9", "ইউটিউব")
            .any { lower.contains(it) } -> AspectRatioPreset.LANDSCAPE_16_9
        else -> fallback
    }

    private fun inferMoodAndMotion(lower: String): Triple<TransitionStyle, String, Boolean> {
        val beatSync = listOf("beat", "music", "audio", "rhythm", "sync", "রিলস", "বিট", "ছন্দ", "গান", "অডিও")
            .any { lower.contains(it) }
        return when {
            listOf("orbit", "3d", "rotate", "spin", "ঘোরাও", "অরবিট").any { lower.contains(it) } ->
                Triple(TransitionStyle.ORBIT_SWEEP, "Orbital Sweep", beatSync)
            listOf("fast", "snap", "beat", "quick", "দ্রুত", "বিট", "রিলস").any { lower.contains(it) } ->
                Triple(TransitionStyle.BEAT_SNAP, "Beat-Snapped Dynamic", true)
            listOf("slow", "smooth", "smoothly", "glide", "calm", "স্লো", "শান্ত", "স্মুথ", "স্মুথলি", "ইসমতলে", "ইসমুথলি", "সাবলীল", "ধীরে ধীরে").any { lower.contains(it) } ->
                Triple(TransitionStyle.SMOOTH_GLIDE, "Smooth Glide", beatSync)
            else ->
                Triple(TransitionStyle.CINEMATIC_ARC, "Cinematic Fly-Over", true)
        }
    }

    private fun inferTiltDegreesOrNull(lower: String): Float? =
        BrainLexicon.extractTiltDegreesOrNull(lower)

    private fun inferTiltDegrees(lower: String, defaultTilt: Float): Float =
        inferTiltDegreesOrNull(lower) ?: defaultTilt.coerceIn(0f, 55f)

    private fun inferEasingCurve(lower: String, defaultEasing: EasingCurve): EasingCurve = when {
        listOf("fast", "snap", "beat", "দ্রুত", "বিট").any { lower.contains(it) } -> EasingCurve.SLOW_IN_FAST_OUT
        listOf("slow", "smooth", "calm", "শান্ত", "স্লো").any { lower.contains(it) } -> EasingCurve.FAST_IN_SLOW_OUT
        listOf("linear", "constant", "সমান").any { lower.contains(it) } -> EasingCurve.LINEAR
        else -> defaultEasing
    }

    private fun inferExplicitVehicle(
        lower: String,
        rules: List<AdaptivePreferenceEngine.LearnedRule>
    ): VehicleType? {
        val ruleVeh = rules.firstOrNull { lower.contains(it.phrase) && it.intentTag.startsWith("VEHICLE_") }?.intentTag
        if (ruleVeh != null) {
            return when (ruleVeh) {
                "VEHICLE_CAR" -> VehicleType.CAR
                "VEHICLE_AIRPLANE" -> VehicleType.AIRPLANE
                "VEHICLE_SHIP" -> VehicleType.SHIP
                "VEHICLE_TRAIN" -> VehicleType.TRAIN
                "VEHICLE_DRONE" -> VehicleType.DRONE
                "VEHICLE_ARMY" -> VehicleType.ARMY
                "VEHICLE_PEOPLE" -> VehicleType.PEOPLE
                "VEHICLE_MISSILE" -> VehicleType.MISSILE
                "VEHICLE_TANK" -> VehicleType.TANK
                "VEHICLE_SUBMARINE" -> VehicleType.SUBMARINE
                "VEHICLE_SATELLITE" -> VehicleType.SATELLITE
                else -> null
            }
        }
        return BrainLexicon.inferVehicleOrNull(lower)
    }

    private fun inferVehicleForLeg(
        lower: String,
        prevLat: Double?,
        prevLon: Double?,
        target: PlaceEntry,
        rules: List<AdaptivePreferenceEngine.LearnedRule> = emptyList()
    ): VehicleType {
        inferExplicitVehicle(lower, rules)?.let { return it }
        if (target.category == "Island") return VehicleType.SHIP
        if (prevLat != null && prevLon != null) {
            val km = haversineKm(prevLat, prevLon, target.lat, target.lon)
            return if (km < 450.0) VehicleType.CAR else VehicleType.AIRPLANE
        }
        return VehicleType.AIRPLANE
    }

    private fun curatedFallbackRoute(lower: String): List<PlaceEntry> {
        val byName = { name: String -> WorldPlaces.allPlaces.first { it.nameEn == name } }
        return when {
            lower.contains("bangladesh") || lower.contains("বাংলাদেশ") || lower.contains("desh") ->
                listOf("Bangladesh", "Dhaka", "Sylhet", "Sajek Valley", "Cox's Bazar").map(byName)
            lower.contains("europe") || lower.contains("ইউরোপ") ->
                listOf("London", "Paris", "Swiss Alps", "Rome", "Santorini").map(byName)
            lower.contains("hajj") || lower.contains("umrah") || lower.contains("মক্কা") ->
                listOf("Dhaka", "Makkah", "Madinah").map(byName)
            else ->
                listOf("Dhaka", "Dubai", "Istanbul", "Paris", "Tokyo").map(byName)
        }
    }

    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    /**
     * Scores multiple SpeechRecognizer hypotheses and selects the transcript that cleanly resolves
     * to real geographic places, durations, vehicles, and explicit scene commands while respecting
     * SpeechRecognizer acoustic ordering on ties.
     */
    fun chooseBestVoiceTranscript(
        candidates: List<String>,
        extraPlaces: List<PlaceEntry> = emptyList(),
        learnedRules: List<AdaptivePreferenceEngine.LearnedRule> = emptyList()
    ): String {
        val cleanCandidates = candidates.map { it.trim() }.filter { it.isNotBlank() }
        if (cleanCandidates.isEmpty()) return ""
        if (cleanCandidates.size == 1) return cleanCandidates.first()

        var bestCandidate = cleanCandidates.first()
        var bestScore = Int.MIN_VALUE

        cleanCandidates.forEachIndexed { idx, raw ->
            val norm = normalizeBengaliInput(raw)
            val lower = norm.lowercase()
            val corrections = mutableListOf<String>()
            val places = extractOrderedPlaces(norm, corrections, extraPlaces)
            var score = -(idx * 3)

            if (places.isNotEmpty()) {
                val exactBonus = (places.size - corrections.size).coerceAtLeast(0) * 25
                val fuzzyBonus = corrections.size.coerceAtMost(places.size) * 12
                score += 15 + exactBonus + fuzzyBonus
            }
            if (extractDurationMs(lower) != null) score += 12
            if (BrainLexicon.extractYearRange(lower) != null) score += 10
            if (BrainLexicon.isRangeRadarClause(lower)) score += 10
            if (GeopoliticalBlocsCatalog.findMatchingBlocs(lower).isNotEmpty()) score += 14
            if (BrainLexicon.extractCalloutTextAndAlert(raw, lower) != null) score += 10
            if (BrainLexicon.extractHookTitle(raw) != null) score += 10
            if (BrainLexicon.extractLowerThirdText(raw) != null) score += 10
            if (inferExplicitVehicle(lower, learnedRules) != null) score += 10
            if (isMissileClause(lower, learnedRules)) score += 10
            if (isEmergeMarchClause(lower, learnedRules)) score += 10
            if (isDualPreparationClause(lower, learnedRules)) score += 10
            if (isComparisonStatsClause(lower, learnedRules)) score += 12
            if (isCompareCountriesClause(lower, learnedRules)) score += 10
            if (isDrawBorderClause(lower, learnedRules)) score += 10
            if (hasNegatedBorder(lower)) score += 8
            if (BrainLexicon.hasCameraAngleCommand(lower)) score += 10
            if (BrainLexicon.isDimSurroundingsRequested(lower)) score += 10
            if (GeopoliticalBlocsCatalog.hasGenericAllianceIntent(lower)) score += 10
            if (BrainLexicon.isMarkCountryClause(lower)) score += 8
            if (inferColorHex(lower, learnedRules) != null) score += 8
            if (inferMapStyleOrNull(lower) != null) score += 6
            if (BrainLexicon.isEducationalTradeCorridorClause(lower)) score += 12
            if (lower.contains("রাজধানী") || lower.contains("capital")) score += 8

            if (score > bestScore) {
                bestScore = score
                bestCandidate = raw
            }
        }
        return bestCandidate
    }

    private fun normalizeBengaliNukta(text: String): String = text
        .replace("\u09AF\u09BC", "\u09DF") // য + ় -> য়
        .replace("\u09A1\u09BC", "\u09DC") // ড + ় -> ড়
        .replace("\u09A2\u09BC", "\u09DD") // ঢ + ় -> ঢ়

    private fun convertSpokenBengaliNumbers(text: String): String {
        val numberWords = mapOf(
            "এক" to "1",
            "দুই" to "2", "দুটো" to "2", "দুটি" to "2",
            "তিন" to "3",
            "চার" to "4",
            "পাঁচ" to "5", "পাঁচটা" to "5",
            "ছয়" to "6", "ছয়" to "6",
            "সাত" to "7",
            "আট" to "8",
            "নয়" to "9", "নয়" to "9",
            "দশ" to "10",
            "এগারো" to "11",
            "বারো" to "12",
            "তেরো" to "13",
            "চৌদ্দ" to "14",
            "পনেরো" to "15", "পনের" to "15",
            "বিশ" to "20", "কুড়ি" to "20", "কুড়ি" to "20",
            "পঁচিশ" to "25",
            "ত্রিশ" to "30",
            "চল্লিশ" to "40",
            "পঞ্চাশ" to "50",
            "ষাট" to "60"
        )
        var out = text
            .replace(Regex("""(?:আড়াই|আড়াই)\s*(সেকেন্ড(?:ের|ে)?|মিনিট(?:ের|ে)?|ঘ[নণ]্টা(?:র|য়|য়)?)"""), "2.5 $1")
            .replace(Regex("""(?:দেড়|দেড়)\s*(সেকেন্ড(?:ের|ে)?|মিনিট(?:ের|ে)?|ঘ[নণ]্টা(?:র|য়|য়)?)"""), "1.5 $1")
            .replace(Regex("""(?:আধা|অর্ধেক)\s*(মিনিট(?:ের|ে)?)"""), "30 সেকেন্ড")
            .replace(Regex("""(?:আধা|অর্ধেক)\s*(ঘ[নণ]্টা(?:র|য়|য়)?)"""), "30 মিনিট")
        val wordsAlternation = numberWords.keys.joinToString("|") { Regex.escape(it) }
        val sareRegex = Regex("""(?:সাড়ে|সাড়ে)\s*(\d+|$wordsAlternation)\s*(সেকেন্ড(?:ের|ে)?|মিনিট(?:ের|ে)?|ঘ[নণ]্টা(?:র|য়|য়)?)""")
        out = sareRegex.replace(out) { m ->
            val rawNum = m.groupValues[1].lowercase()
            val baseInt = rawNum.toIntOrNull() ?: numberWords[rawNum]?.toIntOrNull() ?: 1
            "${baseInt}.5 ${m.groupValues[2]}"
        }
        val regex = Regex(
            """(?<!\p{L})($wordsAlternation)\s+(সেকেন্ড(?:ের|ে)?|মিনিট(?:ের|ে)?|ঘ[নণ]্টা(?:র|য়|য়)?|seconds?|secs?|minutes?|mins?|hours?|hrs?)(?!\p{L})""",
            RegexOption.IGNORE_CASE
        )
        out = regex.replace(out) { m ->
            val num = numberWords[m.groupValues[1].lowercase()] ?: m.groupValues[1]
            "$num ${m.groupValues[2]}"
        }
        return out
    }

    private fun normalizeBengaliInput(text: String): String {
        val nuktaFixed = normalizeBengaliNukta(text)
        val bnDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
        val sb = StringBuilder(nuktaFixed.length)
        for (ch in nuktaFixed) {
            val idx = bnDigits.indexOf(ch)
            if (idx >= 0) sb.append(('0'.code + idx).toChar()) else sb.append(ch)
        }
        return convertSpokenBengaliNumbers(sb.toString())
    }
}
