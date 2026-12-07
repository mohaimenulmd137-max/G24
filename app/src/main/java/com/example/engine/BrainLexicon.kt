package com.example.engine

import com.example.data.GeopoliticalBlocsCatalog
import com.example.data.StatMetric
import com.example.model.ActionSpeed
import com.example.model.CameraFocusMode
import com.example.model.HighlightStyle
import com.example.model.LaunchPattern
import com.example.model.StatCounterOverlay
import com.example.model.TrailDirection
import com.example.model.TrailLineStyle
import com.example.model.VehicleType

/**
 * Centralized, easily extensible Bengali + English + Banglish dictionary & root-matching config
 * powering GeoMotion's 5 offline animation brain systems:
 *  1. Trail & Path Drawing (trail_path)
 *  2. Smooth Camera & Focus / Dimming / Follow (camera_focus)
 *  3. Country & Region Highlighting (highlight_region)
 *  4. Borders, Pin Counts & Character Walking (border_pin_walk)
 *  5. Missile Strikes, Salvo Counts & Impact FX (missile_strike)
 * Plus sequence connectors, clean/undo commands, number words, colors, and place spelling aliases.
 */
object BrainLexicon {

    // === EXTRA PLACE SPELLING & VOICE ALIAS OVERRIDES (normalized lowercase -> canonical nameEn) ===
    val placeSpellingAliases: Map<String, String> = mapOf(
        "বাংলা দেশ" to "Bangladesh",
        "বাংলার দেশ" to "Bangladesh",
        "ইন্ডিয়া" to "India",
        "ইন্ডিয়া" to "India",
        "হিন্দুস্তান" to "India",
        "ভারতবর্ষ" to "India",
        "আমেরিকা" to "United States",
        "যুক্তরাষ্ট্র" to "United States",
        "যুক্ত রাষ্ট্র" to "United States",
        "ইউএসএ" to "United States",
        "জাপান" to "Japan",
        "চায়না" to "China",
        "চিন" to "China",
        "পাকিস্তান" to "Pakistan",
        "পাকিস্থান" to "Pakistan",
        "ইংল্যান্ড" to "United Kingdom",
        "ব্রিটেন" to "United Kingdom",
        "ইউকে" to "United Kingdom",
        "রাশিয়া" to "Russia",
        "রাশিয়া" to "Russia",
        "তুরস্ক" to "Turkey",
        "টার্কি" to "Turkey",
        "সৌদি" to "Saudi Arabia",
        "সউদি" to "Saudi Arabia",
        "আরব আমিরাত" to "UAE",
        "দুবাই" to "Dubai",
        "মিশর" to "Egypt",
        "মিসর" to "Egypt",
        "ইজিপ্ট" to "Egypt",
        "আফগানিস্থান" to "Afghanistan",
        "আফগানিস্তান" to "Afghanistan",
        "কোরিয়া" to "South Korea",
        "কোরিয়া" to "South Korea",
        "কুরিয়া" to "South Korea",
        "কুরিয়া" to "South Korea",
        "সাউথ কোরিয়া" to "South Korea",
        "সাউথ কোরিয়া" to "South Korea",
        "ইজরায়েল" to "Israel",
        "ইসরায়েল" to "Israel",
        "ইসরায়েল" to "Israel",
        "ইসরাইল" to "Israel",
        "প্যালেস্টাইন" to "Palestine",
        "ফিলিস্তিন" to "Palestine",
        "ইউক্রেন" to "Ukraine"
    )

    // === SPOKEN & WRITTEN NUMBER DICTIONARY (Bangla words, Bangla digits, English words) ===
    val bengaliNumberWords: Map<String, Int> = mapOf(
        "এক" to 1, "একটা" to 1, "একটি" to 1, "one" to 1, "single" to 1,
        "দুই" to 2, "দুটো" to 2, "দুটি" to 2, "দুইটা" to 2, "two" to 2, "double" to 2,
        "তিন" to 3, "তিনটা" to 3, "তিনটি" to 3, "three" to 3,
        "চার" to 4, "চারটা" to 4, "চারটি" to 4, "four" to 4,
        "পাঁচ" to 5, "পাঁচটা" to 5, "পাঁচটি" to 5, "পাচ" to 5, "পাচটা" to 5, "five" to 5,
        "ছয়" to 6, "ছয়" to 6, "ছয়টা" to 6, "ছয়টা" to 6, "six" to 6,
        "সাত" to 7, "সাতটা" to 7, "seven" to 7,
        "আট" to 8, "আটটা" to 8, "eight" to 8,
        "নয়" to 9, "নয়" to 9, "নয়টা" to 9, "নয়টা" to 9, "nine" to 9,
        "দশ" to 10, "দশটা" to 10, "দশটি" to 10, "ten" to 10,
        "এগারো" to 11, "eleven" to 11,
        "বারো" to 12, "twelve" to 12, "ডজন" to 12,
        "তেরো" to 13, "thirteen" to 13,
        "চৌদ্দ" to 14, "fourteen" to 14,
        "পনেরো" to 15, "পনের" to 15, "পনেরোটা" to 15, "fifteen" to 15,
        "ষোল" to 16, "ষোলো" to 16, "sixteen" to 16,
        "সতেরো" to 17, "সতের" to 17, "seventeen" to 17,
        "আঠারো" to 18, "আঠার" to 18, "eighteen" to 18,
        "উনিশ" to 19, "nineteen" to 19,
        "বিশ" to 20, "বিশটা" to 20, "কুড়ি" to 20, "কুড়ি" to 20, "twenty" to 20,
        "পঁচিশ" to 25, "পঁচিশটা" to 25, "twenty five" to 25,
        "ত্রিশ" to 30, "ত্রিশটা" to 30, "thirty" to 30,
        "পঁয়ত্রিশ" to 35, "পঁয়ত্রিশ" to 35, "thirty five" to 35,
        "চল্লিশ" to 40, "forty" to 40,
        "পঁয়তাল্লিশ" to 45, "পঁয়তাল্লিশ" to 45, "forty five" to 45,
        "পঞ্চাশ" to 50, "fifty" to 50,
        "ষাট" to 60, "sixty" to 60,
        "সত্তর" to 70, "seventy" to 70,
        "আশি" to 80, "eighty" to 80,
        "নব্বই" to 90, "ninety" to 90,
        "একশ" to 100, "hundred" to 100
    )

    // === SYSTEM 1: TRAIL & PATH DRAWING (trail_path) ===
    val trailPathStems = listOf(
        "পথ", "রুট", "ট্রেইল", "সংযোগ", "সংযোগস্থল", "বাণিজ্যপথ", "বাণিজ্য পথ", "বাণিজ্যের পথ",
        "সমুদ্রপথ", "সমুদ্র পথ", "জলপথ", "স্থলপথ", "রেশম পথ", "সিল্ক রোড", "মসলা পথ",
        "যাতায়াত", "যাতায়াত", "চলাচল", "কানেক্ট", "রেখা টানো", "রেখা টান", "দাগ টানো",
        "লাইন টান", "উপর দিয়ে", "উপর দিয়ে", "উড়ে", "উড়ে", "যানবাহন", "ফ্লাইট",
        "flight path", "trade route", "silk road", "spice route", "maritime route",
        "sea lane", "trail", "route", "corridor", "connect", "link", "junction", "crossroads"
    )

    // === SYSTEM 1B: EDUCATIONAL / HISTORICAL / COASTAL / TRADE DOCUMENTARY ===
    val coastalGeographyStems = listOf(
        "উপকূল", "উপকূলে", "উপকূলীয়", "উপকূলীয়", "উপকূলবর্তী", "উপকূল ঘেঁষে", "ঘেঁষে",
        "তীর ঘেঁষে", "তীরে", "পাশ ঘেঁষে", "বন্দর", "প্রণালী", "প্রণালি", "উপসাগর", "মহাসাগর", "সাগর",
        "coast", "coastal", "shore", "shoreline", "along the coast", "waterfront", "strait", "harbor", "port"
    )
    val tradeCorridorStems = listOf(
        "বাণিজ্য", "বাণিজ্যিক", "বাণিজ্য পথ", "বাণিজ্যপথ", "বাণিজ্যের", "ব্যবসা", "ব্যবসা বাণিজ্য",
        "সওদাগরি", "নৌবাণিজ্য", "নৌ-বাণিজ্য", "সমুদ্রপথ", "সমুদ্র পথ", "জলপথ", "মসলা পথ",
        "রেশম পথ", "সিল্ক রোড", "পণ্য", "কার্গো", "রপ্তানি", "আমদানি",
        "trade", "commerce", "commercial", "merchant", "cargo", "maritime trade", "spice route", "silk road"
    )
    val eastWestJunctionStems = listOf(
        "সংযোগস্থল", "সংযোগ স্থল", "মিলনস্থল", "কেন্দ্রস্থল", "সেতুবন্ধন", "প্রবেশদ্বার", "মোহনা",
        "পূর্ব ও পশ্চিম", "পূর্ব-পশ্চিম", "পূর্ব পশ্চিম", "প্রাচ্য ও পাশ্চাত্য", "পূর্বের", "পশ্চিমের",
        "এশিয়া ও ইউরোপ", "এশিয়া ও ইউরোপ", "গুরুত্বপূর্ণ স্থান", "কৌশলগত অবস্থান",
        "junction", "crossroads", "hub", "gateway", "bridge", "east and west", "east-west", "east to west", "strategic hub"
    )
    val educationalDocumentaryStems = listOf(
        "গড়ে ওঠা", "গড়ে ওঠা", "গড়ে উঠেছিল", "গড়ে উঠেছিল", "অঞ্চল", "অঞ্চলটি",
        "ইতিহাস", "ঐতিহাসিক", "প্রাচীন", "সভ্যতা", "সাম্রাজ্য", "যুগ", "শতাব্দী",
        "শিক্ষামূলক", "এডুকেশন", "পাঠ", "জানুন", "জেনে নিন", "ভৌগোলিক", "ভূগোল",
        "ডকুমেন্টারি", "কাহিনী", "কাহিনি", "গল্প", "ব্যাখ্যা", "মানচিত্রের গল্প",
        "educational", "education", "history", "historical", "ancient", "civilization", "empire",
        "documentary", "geography", "explained", "story", "lesson", "region", "developed", "emerged"
    )
    val silkRoadStems = listOf("রেশম পথ", "সিল্ক রোড", "silk road")

    val trailFlowArrowStems = listOf(
        "ফ্লো অ্যারো", "ফ্লো এ্যারো", "তীর পথ", "তীরের পথ", "বড় তীর", "বড় তীর",
        "আক্রমণ তীর", "আক্রমণের তীর", "করিডোর তীর", "তীর অ্যানিমেশন", "তীর চিহ্নের পথ",
        "তীর দিয়ে পথ", "তীর দিয়ে পথ", "তীর দিয়ে রাস্তা", "তীরের মত", "তীরের মতো",
        "চওড়া তীর", "চওড়া তীর", "ভক্স অ্যারো", "ভক্স স্টাইল",
        "flow arrow", "battle arrow", "vox arrow", "animated arrow", "corridor arrow"
    )
    val trailSolidStems = listOf("সলিড", "সরল", "একটানা", "সোজা লাইন", "solid line", "solid path", "solid")
    val trailDashedStems = listOf("ডটেড", "ড্যাশ", "ড্যাশড", "ভাঙা", "কাটা কাটা", "বিন্দু বিন্দু", "dotted", "dashed", "dash")
    val trailGlowStems = listOf("গ্লো", "চকচকে", "জ্বলজ্বলে", "নিয়ন", "নিয়ন", "আলোকিত", "উজ্জ্বল লাইন", "glow", "glowing", "neon")
    val trailCurvedStems = listOf("কার্ভ", "বাঁকানো", "বাকা", "আর্ক", "ধনুক", "curve", "curved", "arc")

    val directionRoundTripStems = listOf(
        "উভয় দিক", "উভয় দিক", "দুই দিক", "দুই দিকে", "আসা যাওয়া", "আসা যাওয়া", "যাওয়া আসা", "যাওয়া আসা",
        "যাতায়াত", "যাতায়াত", "চলাচল", "round trip", "two way", "both ways", "back and forth"
    )
    val directionReturnStems = listOf("ফেরা", "ফিরে আস", "ফিরে যা", "রিটার্ন", "return", "fly back", "backwards")

    // === SPEED CONTROL ===
    val slowSpeedStems = listOf("আস্তে", "ধীরে", "ধীর", "স্লো", "ধীরগতি", "slow", "slowly", "gradual", "gentle")
    val fastSpeedStems = listOf("দ্রুত", "তাড়াতাড়ি", "তাড়াতাড়ি", "ঝড়ের", "জোরে", "স্পিড", "ক্ষিপ্র", "fast", "quick", "rapid", "snap")

    // === SYSTEM 2: CAMERA FOCUS, ZOOM, DIM & FOLLOW (camera_focus) ===
    val zoomInFocusStems = listOf(
        "জুম ইন", "জুম কর", "জুম করে", "কাছে নে", "কাছে আনো", "কাছে যা", "কাছে দেখাও",
        "বড় কর", "বড় কর", "বড় দেখাও", "বড় দেখাও", "ফোকাস", "ক্লোজ আপ", "ক্লোজআপ",
        "জায়গাটায় জুম", "জায়গাটায় জুম", "zoom in", "zoom", "focus", "close up", "closer"
    )
    val zoomOutResetStems = listOf(
        "জুম আউট", "দূরে যা", "দূরে নে", "দূরে সর", "পুরো ম্যাপ", "পুরা ম্যাপ", "সব দেখাও",
        "স্বাভাবিক অবস্থা", "স্বাভাবিক কর", "রিসেট ক্যামেরা", "পুরো বিশ্ব", "zoom out", "full map", "reset camera", "reset view", "wide view"
    )
    val surroundContextStems = listOf("বাকি", "অন্যসব", "অন্য সব", "অন্য দেশ", "অন্যগুলো", "অন্যগুলো", "বাকিরা", "চারপাশ", "পাশের", "আশপাশ", "পুরো বিশ্ব", "rest of", "surroundings", "around", "background", "others")
    val dimVisualStems = listOf("অন্ধকার", "কালো", "ঝাপসা", "ডিম", "আবছা", "অস্পষ্ট", "ছায়া", "হয়ে যাক", "হয়ে যাক", "হয়ে যাবে", "হয়ে যাবে", "dark", "darken", "dim", "blur", "fade", "black out")
    val directSpotlightStems = listOf(
        "স্পটলাইট", "বাকিটা অন্ধকার", "বাকি সব কালো", "বাকিগুলো কালো", "বাকিগুলো অন্ধকার",
        "বাকিগুলো না", "বাকি সব না", "বাকিগুলো বাদ", "বাকি সব বাদ", "অন্যগুলো না", "অন্য সব না", "বাকিরা না",
        "বাকি দেশ কালো", "অন্য দেশ কালো", "চারপাশ কালো", "চারপাশ অন্ধকার", "অন্যসব ঝাপসা",
        "শুধু এই দুটো", "শুধু এই তিনটা", "শুধু এগুলো", "only these", "not the rest", "black out the rest",
        "spotlight", "dim surroundings"
    )
    val followCameraStems = listOf("ফলো", "অনুসরণ", "সাথে সাথে", "পিছনে পিছনে", "ক্যামেরা সাথে", "ট্র্যাক কর", "follow", "chase", "track action")

    // === CAMERA ANGLES, TILT, BEARING & ORBIT ===
    val cameraAngleStems = listOf(
        "অ্যাঙ্গেল", "এঙ্গেল", "এ্যাঙ্গেল", "ডিগ্রি", "ডিগ্রী", "টিল্ট", "কাত কর", "হেলানো", "তির্যক",
        "উপর থেকে", "ওপর থেকে", "ফ্ল্যাট", "টপ ভিউ", "লো অ্যাঙ্গেল", "লো এঙ্গেল", "ড্রোন অ্যাঙ্গেল", "ড্রোন এঙ্গেল",
        "ডান দিক", "বাম দিক", "বাঁ দিক", "পিছন থেকে", "পেছন থেকে", "উল্টো দিক", "বিপরীত দিক",
        "যেকোনো দিক", "যেকোন দিক", "কোনাকুনি", "কৌণিক", "এক পাশ থেকে", "একপাশ থেকে",
        "ঘোরাও", "ঘুরিয়ে", "ঘুরিয়ে", "অরবিট", "angle", "tilt", "bearing", "orbit", "top-down", "top down", "overhead", "degree"
    )

    // === SYSTEM 3: REGION HIGHLIGHT & STYLE (highlight_region) ===
    val highlightRegionStems = listOf(
        "হাইলাইট", "হাই লাইট", "রঙ কর", "রং কর", "রঙ দাও", "রং দাও", "রঙিন কর", "চিহ্নিত", "ভরাট", "ফিল কর",
        "আলাদা কর", "আলাদা দেখাও", "আঁকো", "আঁকবো", "আঁকব", "আঁকতে", "এঁকে", "আন্ডারলাইন",
        "বর্ডার", "বডার", "সীমানা", "সীমান্ত", "কালি", "মানচিত্র", "ম্যাপটা", "মাঠ দেখাও", "মাঠটা",
        "মার্ক কর", "মার্ক করে", "মার্ক দাও", "মার্ক", "দাগ দাও",
        "highlight", "underline", "border", "outline", "fill", "shade", "color", "colour", "region"
    )
    val highlightWordStems = listOf("একে", "আঁক", "মার্ক", "রঙ", "রং", "draw", "mark")
    val distinctMultiColorStems = listOf(
        "এক এক কালার", "একেক কালার", "একেক রঙ", "এক এক রঙ", "এক এক রং",
        "আলাদা কালার", "আলাদা রঙ", "আলাদা রং", "ভিন্ন কালার", "ভিন্ন রঙ", "বিভিন্ন কালার", "বিভিন্ন রঙ",
        "different color", "each country color", "multicolor", "multi-color"
    )

    val highlightGlowStems = listOf("গ্লো", "জ্বলজ্বলে", "চকচকে", "নিয়ন", "নিয়ন", "আলোকিত", "glow", "glowing", "neon")
    val highlightPulseStems = listOf("পালস", "ধুকধুক", "ব্লিঙ্ক", "কম্পন", "স্পন্দন", "pulse", "pulsing", "blink")
    val highlightSolidStems = listOf("সলিড", "গাঢ়", "ভরাট", "ফিল", "solid", "opaque", "filled")

    val borderNegationPhrases = listOf(
        "বর্ডার না", "বর্ডার লাগবে না", "বর্ডার লাগবেনা", "বর্ডার ছাড়া", "বর্ডার ছাড়া", "বর্ডার ছাড়াই", "বর্ডার ছাড়াই",
        "বর্ডার দিবা না", "বর্ডার দিবে না", "বর্ডার দেবে না", "বর্ডার দেবা না", "বর্ডার দিও না",
        "বর্ডার আঁকবে না", "বর্ডার আঁকতে বলিনি", "বর্ডার চাই না", "বর্ডার চায় না",
        "বর্ডার দরকার নেই", "বর্ডার দরকার নাই", "বর্ডার নেই", "বর্ডার নাই", "কোনো বর্ডার না", "কোন বর্ডার না",
        "বডার না", "বডার লাগবে না", "বডার ছাড়া", "বডার ছাড়া",
        "সীমানা না", "সীমানা লাগবে না", "সীমানা ছাড়া", "সীমানা ছাড়া",
        "হাইলাইট না", "হাইলাইট ছাড়া", "হাইলাইট ছাড়া", "হাইলাইট লাগবে না",
        "আঁকতে বলিনি", "আঁকতে বলি নি", "আঁকবে না", "আঁকবা না", "আঁকতে হবে না",
        "no border", "without border", "don't draw", "do not draw", "no highlight", "no outline"
    )

    // === SYSTEM 4: BORDER THICKNESS, PIN COUNT & WALKING (border_pin_walk) ===
    val thickBorderStems = listOf("মোটা", "ভারী", "বড় বর্ডার", "গাঢ় বর্ডার", "thick", "bold", "heavy")
    val thinBorderStems = listOf("চিকন", "পাতলা", "সরু", "হালকা বর্ডার", "thin", "fine", "slim")
    val pinCommandStems = listOf("পিন", "লোকেশন চিহ্ন", "লোকেশন মার্ক", "মার্কার", "চিহ্ন দাও", "pin", "pins", "marker", "markers")

    val emergeWalkStems = listOf(
        "ম্যাপ থেকে", "মানচিত্র থেকে", "মাঠ থেকে", "থেকে উঠ", "উঠে", "উঠবে", "উঠছে",
        "হাঁটতে", "হাঁটবে", "হাঁটছে", "হেঁটে", "হাঁটা", "টুক টুক", "পায়ে", "পায়ে",
        "সেনাবাহিনী", "সৈন্য", "আর্মি", "ফৌজ", "মানুষজন", "মানুষ", "চরিত্র", "দলবল", "জনগণ", "যোদ্ধা", "ভেক্টর",
        "march", "walk", "walking", "troops", "army", "soldier", "people", "crowd", "character", "emerge", "rise"
    )

    // === SYSTEM 5: MISSILE STRIKE, SALVO COUNT & IMPACT FX (missile_strike) ===
    val missileStrikeStems = listOf(
        "মিসাইল", "রকেট", "ক্ষেপণাস্ত্র", "ক্ষেপনাস্ত্র", "বোমা",
        "হামলা", "আক্রমণ", "ছোঁড়া", "ছোড়া", "ছোঁড়", "ছোড়", "নিক্ষেপ",
        "missile", "missiles", "rocket", "rockets", "ballistic", "warhead", "icbm", "nuke", "bomb", "airstrike", "strike"
    )
    val attackVerbStems = listOf("মার", "মেরে", "হামলা", "আক্রমণ", "ছোঁড়", "ছোড়", "নিক্ষেপ", "বিস্ফোরণ", "ধ্বংস", "strike", "attack", "bomb", "hit")
    val swarmManyStems = listOf("অনেকগুলো", "অনেক গুলা", "অনেক", "ঝাঁক", "ঝাক", "বৃষ্টি", "অজস্র", "শত শত", "বৃষ্টির মত", "swarm", "barrage", "rain", "many", "lot of")
    val salvoFewStems = listOf("একঝাঁক", "কয়েকটা", "কয়েকটা", "কয়েকটি", "কয়েকটি", "কতিপয়", "salvo", "volley", "few", "several")
    val simultaneousLaunchStems = listOf("একসাথে", "একসঙ্গে", "একযোগে", "সমান্তরালে", "একবারে", "এক সাথে", "simultaneous", "together", "at once", "parallel", "all at once")
    val sequentialLaunchStems = listOf("পরপর", "ধারাবাহিক", "ধারাবাহিকভাবে", "একের পর এক", "বিরতি দিয়ে", "ধাপে ধাপে", "sequential", "one by one", "staggered", "wave")

    val impactFireStems = listOf("আগুন", "জ্বলে", "জ্বলবে", "পুড়ে", "পুড়ে", "বিস্ফোরণ", "গর্ত", "ধ্বংস", "fire", "flame", "burn", "explode", "explosion", "crater", "detonate", "blast", "destroy")
    val impactSmokeStems = listOf("ধোঁয়া", "ধোয়া", "ধোঁয়া", "আগুন", "জ্বলে", "বিস্ফোরণ", "smoke", "ash", "dust", "burn", "explosion")
    val impactShakeStems = listOf("শেক", "কাঁপ", "কম্পন", "ভূমিকম্প", "বিস্ফোরণ", "আঘাত", "ধ্বংস", "shake", "tremor", "quake", "explosion", "blast")

    // === TIMELINE UNDO / CLEAN / CLEAR COMMANDS ===
    val clearTimelineStems = listOf(
        "মুছে ফেল", "সব মুছ", "সব পরিষ্কার", "পরিষ্কার কর", "খালি কর", "সব বাদ",
        "clear all", "clean timeline", "delete all", "wipe all"
    )
    val undoTimelineStems = listOf(
        "আগের ধাপ বাতিল", "আগের কাজ বাতিল", "বাতিল কর", "আন্ডু", "শেষটা মুছ", "পিছনে যাও",
        "undo", "revert", "cancel last"
    )

    // === SYSTEM 6: COUNTRY COMPARISON & STATS (country_comparison) ===
    val comparisonIntentStems = listOf(
        "তুলনা", "তুলনামূলক", "পার্থক্য", "কম বেশি", "বেশি কম", "কার বেশি", "কে এগিয়ে", "কে এগিয়ে",
        "পাশাপাশি দেখাও", "পাশাপাশি তুলনা", "ভার্সেস", "versus", "vs", "compare", "comparison"
    )
    val statsQueryStems = listOf(
        "সংখ্যা", "অবস্থা", "তথ্য", "পরিসংখ্যান", "রিপোর্ট", "কতগুলো", "কতজন", "কত বড়", "কত বড়",
        "stats", "statistics", "report", "strength", "power", "ranking"
    )
    val allStatsStems = listOf(
        "সবগুলো", "সব তথ্য", "সব কিছু", "সবকিছু", "পুরো তথ্য", "সব বিষয়ে", "all stats", "everything"
    )
    val statMetricStems: Map<StatMetric, List<String>> = mapOf(
        StatMetric.TROOPS to listOf(
            "সেনাবাহিনী", "সেনা সংখ্যা", "সেনা", "সৈন্য", "সৈনিক", "আর্মি", "ফৌজ", "মিলিটারি", "সামরিক শক্তি",
            "troops", "army", "soldiers", "military personnel", "forces"
        ),
        StatMetric.WEAPONS to listOf(
            "বন্দুক", "রাইফেল", "অস্ত্র", "গোলাবারুদ", "যুদ্ধাস্ত্র", "ট্যাংক", "কামান", "হাতিয়ার", "হাতিয়ার",
            "gun", "guns", "rifle", "weapons", "arms", "artillery", "tank", "tanks"
        ),
        StatMetric.POPULATION to listOf(
            "জনসংখ্যা", "জনগণ", "মানুষ", "লোকসংখ্যা", "নাগরিক", "পপুলেশন", "কত মানুষ", "কোটি মানুষ",
            "population", "people count", "citizens"
        ),
        StatMetric.ECONOMY to listOf(
            "অর্থনৈতিক", "অর্থনীতি", "জিডিপি", "বাজেট", "রিজার্ভ", "ধনী", "ইকোনমি", "টাকা", "আর্থিক",
            "economy", "economic", "gdp", "wealth", "budget"
        ),
        StatMetric.MISSILES to listOf(
            "মিসাইল", "রকেট", "ক্ষেপণাস্ত্র", "ক্ষেপনাস্ত্র", "পরমাণু", "মিসাইল শক্তি",
            "missile", "missiles", "rocket", "rockets", "warhead"
        ),
        StatMetric.AREA to listOf(
            "আয়তন", "আয়তন", "বর্গ কিলোমিটার", "বর্গ কিমি", "এরিয়া", "এরিয়া", "জমি", "কত বড়", "কত বড়",
            "area", "size", "sq km", "territory size"
        )
    )

    // === SYSTEM 7–11: YOUTUBE PRO FEATURES (Year Ticker, Callout/Alert, Radar Ring, Blocs, Hook/Subtitle) ===
    val rangeRadarStems = listOf(
        "রেঞ্জ", "রাডার", "বৃত্ত", "সার্কেল", "আওতা", "দূরত্ব সীমা", "পাল্লা",
        "range", "radar", "radius", "circle", "coverage", "reach"
    )
    val calloutAlertStems = listOf(
        "সতর্কতা", "অ্যালার্ট", "বিপদ", "ওয়ার্নিং", "ব্লকেড", "অবরোধ",
        "alert", "warning", "blockade", "chokepoint"
    )
    val calloutWriteStems = listOf(
        "তীর দিয়ে লেখো", "তীর দিয়ে লিখো", "তীর দিয়ে", "লিখো", "লেখো", "লিখে দাও", "নোট দাও",
        "লেবেল", "কলআউট", "পয়েন্ট করো", "callout", "label", "annotate", "arrow"
    )
    val hookTitleStems = listOf(
        "শিরোনাম", "ইন্ট্রো", "হুক", "হেডলাইন", "টাইটেল", "hook", "intro", "headline", "title"
    )
    val lowerThirdStems = listOf(
        "সাবটাইটেল", "ক্যাপশন", "নিউজ বার", "নিউজ ব্যানার", "লোয়ার থার্ড", "লোয়ার থার্ড",
        "ব্রেকিং", "ব্যানার", "subtitle", "caption", "lower third", "breaking", "ticker"
    )

    // === SYSTEM 12: VOX / DOCUMENTARY POLISH & COUNTERS ===
    val countryPopOut3DStems = listOf(
        "থ্রিডি ম্যাপ", "3d ম্যাপ", "3d map", "থ্রিডি মানচিত্র", "থ্রিডি করে", "থ্রিডি স্টাইল", "থ্রিডি ভিউ",
        "থ্রিডি ভাসিয়ে", "থ্রিডি ভাসিয়ে", "থ্রিডি পপ", "উপরে তুলে", "উপরে ভাস", "ভেসে উঠ",
        "ভাসিয়ে দেখাও", "ভাসিয়ে দেখাও", "ভাসমান", "পপ আউট",
        "pop out", "pop-out", "extrude", "3d lift", "3d pop"
    )
    val cinematicFrameStems = listOf(
        "সিনেমা", "সিনেমা মোড", "সিনেমা বার", "সিনেমার মত", "সিনেমার মতো", "সিনেমা স্টাইল",
        "সিনেম্যাটিক ফ্রেম", "সিনেমাটিক ফ্রেম", "সিনেম্যাটিক", "সিনেমাটিক", "সিনেমা ফ্রেম",
        "মুভি মোড", "মুভি বার", "মুভির মত", "মুভির মতো", "ব্ল্যাক বার", "কালো বার",
        "ডকুমেন্টারি ফ্রেম", "হলিউড স্টাইল",
        "cinematic bar", "cinema bar", "cinema mode", "cinema", "letterbox", "cinema frame", "anamorphic", "movie bar"
    )
    val kenBurnsDriftStems = listOf(
        "ইসমতলে", "ইসমুথলি", "স্মুথলি", "স্মুদলি", "স্মুথ", "স্মুদ", "সাবলীল", "মাখনের মত", "মাখনের মতো",
        "ধীরে ধীরে ক্যামেরা", "ধীরে ধীরে জুম", "আস্তে আস্তে জুম", "ধীরে জুম", "আস্তে জুম",
        "জুম হতে থাকুক", "জুম হতে থাকবে", "স্লো জুম", "স্লো ড্রিফট", "ডকুমেন্টারি জুম",
        "ক্যামেরা ধীরে", "ধীরে কাছে", "আস্তে কাছে", "হালকা নড়তে থাকুক", "হালকা নড়তে থাকুক",
        "smoothly", "ken burns", "slow drift", "slow zoom", "camera drift", "gentle zoom"
    )
    val statCounterStems = listOf(
        "কাউন্টার", "মিটার", "গণনা", "বাড়তে থাকুক", "বাড়তে থাকুক", "বাড়তে থাকবে", "বাড়তে থাকবে",
        "লাইভ সংখ্যা", "লাইভ লাইভ সংখ্যা", "লাইভ ডাটা", "লাইভ ডেটা", "লাইভ গণনা", "লাইভ মিটার", "গুনতে থাকুক",
        "counter", "live counter", "live number", "live count", "live stat", "kpi", "stat counter"
    )

    // === COLOR PALETTE TABLE ===
    val colorKeywordTable: List<Pair<List<String>, Int>> = listOf(
        listOf("লাল", "রক্তবর্ণ", "red", "crimson") to 0xFFFF3B30.toInt(),
        listOf("নীল", "blue") to 0xFF2979FF.toInt(),
        listOf("সবুজ", "green", "emerald") to 0xFF00E676.toInt(),
        listOf("হলুদ", "সোনালি", "সোনালী", "yellow", "gold") to 0xFFFFD600.toInt(),
        listOf("গোলাপি", "গোলাপী", "pink", "magenta") to 0xFFFF4081.toInt(),
        listOf("কমলা", "orange") to 0xFFFF9100.toInt(),
        listOf("বেগুনি", "বেগুনী", "purple", "violet") to 0xFFAA00FF.toInt(),
        listOf("সাদা", "white") to 0xFFFFFFFF.toInt(),
        listOf("সায়ান", "আকাশি", "আকাশী", "cyan", "teal", "sky") to 0xFF00E5FF.toInt(),
        listOf("কালো", "black") to 0xFF1E293B.toInt()
    )

    // === HELPER PARSERS READING FROM CONFIG ABOVE ===

    fun inferActionSpeed(lower: String): ActionSpeed = when {
        slowSpeedStems.any { lower.contains(it) } -> ActionSpeed.SLOW
        fastSpeedStems.any { lower.contains(it) } -> ActionSpeed.FAST
        else -> ActionSpeed.NORMAL
    }

    fun inferTrailLineStyle(lower: String): TrailLineStyle = when {
        trailFlowArrowStems.any { lower.contains(it) } -> TrailLineStyle.FLOW_ARROW
        trailDashedStems.any { lower.contains(it) } -> TrailLineStyle.DASHED
        trailGlowStems.any { lower.contains(it) } -> TrailLineStyle.GLOWING
        trailSolidStems.any { lower.contains(it) } -> TrailLineStyle.SOLID
        trailCurvedStems.any { lower.contains(it) } -> TrailLineStyle.CURVED
        else -> TrailLineStyle.CURVED
    }

    fun inferTrailDirection(lower: String): TrailDirection = when {
        directionRoundTripStems.any { lower.contains(it) } -> TrailDirection.ROUND_TRIP
        directionReturnStems.any { lower.contains(it) } -> TrailDirection.RETURN
        else -> TrailDirection.FORWARD
    }

    fun inferHighlightStyle(lower: String): HighlightStyle = when {
        highlightGlowStems.any { lower.contains(it) } -> HighlightStyle.GLOW
        highlightPulseStems.any { lower.contains(it) } -> HighlightStyle.PULSE
        highlightSolidStems.any { lower.contains(it) } -> HighlightStyle.SOLID
        else -> HighlightStyle.PULSE
    }

    /**
     * Fuzzy & partial stem matcher resilient to minor Android SpeechRecognizer typos
     * (only runs edit-distance check for words >= 4 chars so short particles never false-match).
     */
    fun matchesAnyStemFuzzy(lower: String, stems: List<String>, allowFuzzy: Boolean = true): Boolean {
        if (stems.any { lower.contains(it) }) return true
        if (!allowFuzzy) return false
        val tokens = lower.split(Regex("""[\s,।;!?]+""")).filter { it.length >= 4 }
        if (tokens.isEmpty()) return false
        for (stem in stems) {
            if (stem.contains(' ') || stem.length < 4) continue
            val isAsciiStem = stem.all { it.code < 128 }
            for (tok in tokens) {
                if (tok.all { it.code < 128 } != isAsciiStem) continue
                if (!isAsciiStem && tok[0] != stem[0]) continue
                val maxDist = if (stem.length >= 7) 2 else 1
                if (kotlin.math.abs(tok.length - stem.length) <= maxDist &&
                    com.example.data.WorldPlaces.editDistance(tok, stem) <= maxDist
                ) {
                    return true
                }
            }
        }
        return false
    }

    fun wantsDistinctMultiColors(lower: String): Boolean =
        distinctMultiColorStems.any { lower.contains(it) }

    fun isMarkCountryClause(lower: String): Boolean {
        if (matchesAnyStemFuzzy(lower, highlightRegionStems)) return true
        if (highlightWordStems.any { w -> Regex("""(?<!\p{L})${Regex.escape(w)}(?!\p{L})""").containsMatchIn(lower) }) return true
        // STT frequently transcribes "মার্ক করতে/করো" as "মার করতে/করো/করে" when NOT talking about weapons/missiles
        if (!isMissileStrikeClause(lower) &&
            Regex("""(?:মার|মাখ)\s*(?:করতে|করো|কর|করে|দাও|পার)""").containsMatchIn(lower)
        ) {
            return true
        }
        return false
    }

    fun extractSubsetCountryCountOrNull(lower: String): Int? {
        Regex("""(\d+)\s*(?:টা|টি|খানা)?\s*(?:দেশ|দেশের|দেশকে|দেশগুলো|countries?)""")
            .find(lower)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let {
                return it.coerceIn(1, 35)
            }
        for ((word, count) in bengaliNumberWords) {
            if (Regex("""(?<!\p{L})${Regex.escape(word)}\s*(?:টা|টি|খানা)?\s*(?:দেশ|দেশের|দেশকে|countries?)""")
                    .containsMatchIn(lower)
            ) {
                return count.coerceIn(1, 35)
            }
        }
        return null
    }

    fun extractSelectionLimitOrNull(lower: String): Int? {
        extractSubsetCountryCountOrNull(lower)?.let { return it }
        if (listOf("এই দুটো", "এই দুটি", "শুধু দুটো", "শুধু দুটি", "only these two", "only two").any { lower.contains(it) }) return 2
        if (listOf("এই তিনটা", "এই তিনটি", "শুধু তিনটা", "শুধু তিনটি", "only these three", "only three").any { lower.contains(it) }) return 3
        if (listOf("এই চারটা", "এই চারটি", "শুধু চারটা", "only four").any { lower.contains(it) }) return 4
        return null
    }

    fun isDimSurroundingsRequested(lower: String): Boolean {
        if (directSpotlightStems.any { lower.contains(it) }) return true
        val hasSurround = surroundContextStems.any { lower.contains(it) }
        if (!hasSurround) return false
        val hasDim = dimVisualStems.any { lower.contains(it) } ||
            Regex("""(?:বাকিগুলো|বাকি\s*সব|অন্যগুলো|বাকিরা)\s*(?:হাইলাইট|রঙ|রং|দেখা(?:বে|ব|ও)?)?\s*না\b""").containsMatchIn(lower) ||
            lower.contains("বাদে বাকি") || lower.contains("ছাড়া বাকি") || lower.contains("ছাড়া বাকি")
        return hasDim
    }

    fun isFollowCameraRequested(lower: String): Boolean =
        followCameraStems.any { lower.contains(it) }

    fun isOrbitRequested(lower: String): Boolean =
        listOf("orbit", "অরবিট", "৩৬০", "360").any { lower.contains(it) } ||
            (listOf("ঘোরাও", "ঘুরিয়ে", "ঘুরিয়ে", "spin", "rotate").any { lower.contains(it) } &&
                !listOf("ডান", "বাম", "বাঁ", "right", "left").any { lower.contains(it) })

    private val bearingDegreeForwardRegex = Regex(
        """(?:ডান(?:\s*দিকে)?|বাম(?:\s*দিকে)?|বাঁ(?:\s*দিকে)?|ডানে|বামে|বাঁয়ে|ঘোরাও|ঘুরিয়ে|ঘুরিয়ে|bearing|rotate|left|right)\s+(?:প্রায়\s*)?(\d+(?:\.\d+)?)\s*(?:ডিগ্রি|ডিগ্রী|deg(?:ree)?s?)"""
    )
    private val bearingDegreeBackwardRegex = Regex(
        """(\d+(?:\.\d+)?)\s*(?:ডিগ্রি|ডিগ্রী|deg(?:ree)?s?)\s*(?:ডান|ডানে|ডানদিকে|বাম|বামে|বামদিকে|বাঁ|বাঁয়ে|ঘোরাও|ঘুরিয়ে|ঘুরিয়ে|rotate|left|right)"""
    )

    fun extractTiltDegreesOrNull(lower: String): Float? {
        val degRegex = Regex("""(\d+(?:\.\d+)?)\s*(?:ডিগ্রি|ডিগ্রী|deg(?:ree)?s?)""")
        val hasAdjacentBearing = bearingDegreeForwardRegex.containsMatchIn(lower) ||
            bearingDegreeBackwardRegex.containsMatchIn(lower)
        degRegex.find(lower)?.let { m ->
            val deg = m.groupValues[1].toFloatOrNull()
            val explicitTiltWord = listOf("অ্যাঙ্গেল", "এঙ্গেল", "এ্যাঙ্গেল", "angle", "tilt", "টিল্ট", "বাঁকা", "হেলানো")
                .any { lower.contains(it) }
            if (deg != null && deg in 0f..55f && (!hasAdjacentBearing || explicitTiltWord) && !lower.contains("360") && !lower.contains("৩৬০")) {
                return deg
            }
            if (deg != null && deg in 85f..95f && (lower.contains("উপর") || lower.contains("ওপর") || lower.contains("টপ") || lower.contains("top"))) {
                return 0f
            }
        }
        return when {
            listOf("2d", "flat", "top-down", "top down", "overhead", "ফ্ল্যাট", "উপর থেকে", "ওপর থেকে", "সোজা উপর", "টপ ভিউ")
                .any { lower.contains(it) } -> 0f
            listOf("লো অ্যাঙ্গেল", "লো এঙ্গেল", "low angle", "horizon view", "হরিজন")
                .any { lower.contains(it) } -> 50f
            listOf("3d", "drone", "orbit", "mountain", "পাহাড়", "পাহাড়", "থ্রিডি", "ড্রোন", "অরবিট", "বাঁকা করে", "হেলানো", "তির্যক", "কাত করে", "সাইড ভিউ", "সিনেম্যাটিক অ্যাঙ্গেল", "যেকোনো দিক", "যেকোন দিক", "কোনাকুনি", "কৌণিক")
                .any { lower.contains(it) } -> 42f
            listOf("অ্যাঙ্গেল", "এঙ্গেল", "এ্যাঙ্গেল", "angle", "tilt", "টিল্ট").any { lower.contains(it) } -> 38f
            else -> null
        }
    }

    fun inferCameraBearingOrNull(lower: String): Float? {
        val adjacentMatch = bearingDegreeForwardRegex.find(lower) ?: bearingDegreeBackwardRegex.find(lower)
        if (adjacentMatch != null) {
            val deg = adjacentMatch.groupValues[1].toFloatOrNull()
            if (deg != null && deg != 360f) {
                val matchText = adjacentMatch.value
                return if (listOf("বাম", "বাঁ", "left").any { matchText.contains(it) }) -(deg % 360f) else (deg % 360f)
            }
        }
        val degRegex = Regex("""(\d+(?:\.\d+)?)\s*(?:ডিগ্রি|ডিগ্রী|deg(?:ree)?s?)""")
        degRegex.find(lower)?.let { m ->
            val deg = m.groupValues[1].toFloatOrNull()
            if (deg != null && deg > 55f && deg != 360f) {
                if (deg !in 85f..95f || !lower.contains("উপর")) {
                    return if (listOf("বাম", "বাঁ", "left").any { lower.contains(it) }) -(deg % 360f) else (deg % 360f)
                }
            }
        }
        return when {
            listOf("সোজা সামনে", "সামনের দিক", "নর্থ আপ", "front view", "north up", "reset angle").any { lower.contains(it) } -> 0f
            listOf("ডান দিক", "ডান থেকে", "ডানদিকে", "from right", "right side").any { lower.contains(it) } -> 42f
            listOf("বাম দিক", "বাঁ দিক", "বাম থেকে", "বামদিকে", "বাঁ দিকে", "from left", "left side").any { lower.contains(it) } -> -42f
            listOf("পিছন থেকে", "পেছন থেকে", "উল্টো দিক", "বিপরীত দিক", "from behind", "reverse angle").any { lower.contains(it) } -> 180f
            listOf("যেকোনো দিক", "যেকোন দিক", "কোনাকুনি", "কৌণিক", "এক পাশ থেকে", "একপাশ থেকে").any { lower.contains(it) } -> 32f
            else -> null
        }
    }

    fun hasCameraAngleCommand(lower: String): Boolean =
        cameraAngleStems.any { lower.contains(it) } ||
            extractTiltDegreesOrNull(lower) != null ||
            inferCameraBearingOrNull(lower) != null ||
            isOrbitRequested(lower)

    fun inferCameraFocusMode(lower: String): CameraFocusMode = when {
        zoomOutResetStems.any { lower.contains(it) } -> CameraFocusMode.ZOOM_OUT_RESET
        isFollowCameraRequested(lower) -> CameraFocusMode.FOLLOW_ACTION
        zoomInFocusStems.any { lower.contains(it) } -> CameraFocusMode.ZOOM_IN
        else -> CameraFocusMode.AUTO
    }

    fun inferBorderWidthPx(lower: String): Float = when {
        thickBorderStems.any { lower.contains(it) } -> 8.6f
        thinBorderStems.any { lower.contains(it) } -> 2.6f
        else -> 4.6f
    }

    fun extractPinCount(lower: String): Int {
        if (pinCommandStems.none { lower.contains(it) }) return 1
        val digitMatch = Regex("""(\d+)\s*(?:টা|টি|খানা)?\s*(?:পিন|লোকেশন|মার্কার|pins?|markers?)""")
            .find(lower)
            ?: Regex("""(?:পিন|pins?|markers?)\s*(\d+)""").find(lower)
        digitMatch?.groupValues?.getOrNull(1)?.toIntOrNull()?.let {
            return it.coerceIn(1, 12)
        }
        for ((word, count) in bengaliNumberWords) {
            if (Regex("""(?<!\p{L})${Regex.escape(word)}\s*(?:টা|টি|খানা)?\s*(?:পিন|লোকেশন|মার্কার|pins?|markers?)""")
                    .containsMatchIn(lower)
            ) {
                return count.coerceIn(1, 12)
            }
        }
        return 1
    }

    fun extractMissileCount(lower: String): Int {
        val weaponPattern = """(?:টা|টি|খানা)?\s*(?:মিসাইল|রকেট|ক্ষেপণাস্ত্র|ক্ষেপনাস্ত্র|বোমা|ড্রোন|হামলা|আক্রমণ|missiles?|rockets?|bombs?|strikes?)"""
        Regex("""(\d+)\s*$weaponPattern""").find(lower)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let {
            return it.coerceIn(1, 30)
        }
        for ((word, num) in bengaliNumberWords) {
            if (Regex("""(?<!\p{L})${Regex.escape(word)}\s*$weaponPattern""").containsMatchIn(lower)) {
                return num.coerceIn(1, 30)
            }
        }
        if (swarmManyStems.any { lower.contains(it) }) return 12
        if (salvoFewStems.any { lower.contains(it) }) return 4
        if (lower.contains("মিসাইলগুলো") || lower.contains("রকেটগুলো") || lower.contains("missiles") || lower.contains("rockets")) return 3
        return 1
    }

    fun inferLaunchPattern(lower: String, count: Int): LaunchPattern = when {
        count <= 1 -> LaunchPattern.SINGLE
        simultaneousLaunchStems.any { lower.contains(it) } -> LaunchPattern.SIMULTANEOUS
        sequentialLaunchStems.any { lower.contains(it) } -> LaunchPattern.SEQUENTIAL
        else -> LaunchPattern.SEQUENTIAL
    }

    fun isMissileStrikeClause(lower: String): Boolean {
        if (missileStrikeStems.any { lower.contains(it) }) return true
        // Treat drone as strike weapon when paired with attack/strike/hit verbs
        val hasDrone = lower.contains("ড্রোন") || lower.contains("drone")
        val hasAttack = attackVerbStems.any { lower.contains(it) }
        return hasDrone && hasAttack
    }

    fun inferVehicleOrNull(lower: String): VehicleType? = when {
        isRangeRadarClause(lower) -> VehicleType.NONE
        isMissileStrikeClause(lower) -> VehicleType.MISSILE
        listOf(
            "ট্যাংক", "ট্যাঙ্ক", "ট্যাংকের", "ট্যাঙ্কগুলো", "ট্যাংকগুলো", "আর্মার্ড", "আর্মার",
            "সাঁজোয়া", "সাঁজোয়া", "যুদ্ধযান", "tank", "tanks", "armored", "panzer"
        ).any { lower.contains(it) } -> VehicleType.TANK
        listOf(
            "সাবমেরিন", "সাব মেরিন", "সাবমেরিনগুলো", "ডুবোজাহাজ", "ডুবো জাহাজ",
            "পানির নিচ", "সমুদ্রের নিচ", "submarine", "submarines", "u-boat", "underwater ship"
        ).any { lower.contains(it) } -> VehicleType.SUBMARINE
        listOf(
            "উপগ্রহ", "কৃত্রিম উপগ্রহ", "গোয়েন্দা স্যাটেলাইট", "গোয়েন্দা স্যাটেলাইট", "স্পাই স্যাটেলাইট",
            "নজরদারি স্যাটেলাইট", "অরবিট স্যাটেলাইট", "মহাকাশ থেকে", "নজরদারি",
            "স্যাটেলাইট যাক", "স্যাটেলাইট যাবে", "স্যাটেলাইট পাঠাও", "স্যাটেলাইট উড়বে", "স্যাটেলাইট উড়বে",
            "স্যাটেলাইট ঘুরবে", "স্যাটেলাইট দিয়ে", "স্যাটেলাইট দিয়ে",
            "spy satellite", "orbital satellite", "launch satellite", "recon satellite"
        ).any { lower.contains(it) } -> VehicleType.SATELLITE
        listOf("সেনাবাহিনী", "সৈন্য", "আর্মি", "ফৌজ", "যোদ্ধা", "army", "soldier", "troops", "military", "infantry")
            .any { lower.contains(it) } -> VehicleType.ARMY
        listOf("মানুষজন", "মানুষ", "চরিত্র", "দলবল", "জনগণ", "people", "crowd", "villagers", "marchers", "character")
            .any { lower.contains(it) } -> VehicleType.PEOPLE
        listOf("no vehicle", "none", "শুধু পিন", "শুধু লোকেশন").any { lower.contains(it) } -> VehicleType.NONE
        listOf("drone", "ড্রোন", "fpv", "হেলিকপ্টার", "helicopter", "চপার", "chopper").any { lower.contains(it) } -> VehicleType.DRONE
        listOf("train", "rail", "ট্রেন", "রেল", "মেট্রো").any { lower.contains(it) } -> VehicleType.TRAIN
        listOf("ship", "boat", "cruise", "জাহাজ", "নৌকা", "বোট", "লঞ্চ", "স্টিমার", "কার্গো", "cargo", "vessel", "fleet").any { lower.contains(it) } -> VehicleType.SHIP
        Regex("""\b(?:car|bus|drive|road)\b""").containsMatchIn(lower) ||
            Regex("""(?:^|[\s,।])বাস(?:ে|ের|টা|টি|গুলো)?(?=$|[\s,।])""").containsMatchIn(lower) ||
            listOf("গাড়ি", "গাড়ি", "ট্রাক", "বাইক").any { lower.contains(it) } -> VehicleType.CAR
        listOf("plane", "flight", "fly", "বিমান", "প্লেন", "ফ্লাইট", "উড়োজাহাজ", "উড়োজাহাজ").any { lower.contains(it) } -> VehicleType.AIRPLANE
        else -> null
    }

    fun hasComparisonIntent(lower: String): Boolean =
        comparisonIntentStems.any { lower.contains(it) }

    fun hasStatsQueryIntent(lower: String): Boolean =
        statsQueryStems.any { lower.contains(it) } || allStatsStems.any { lower.contains(it) }

    /**
     * Extracts all requested comparison/stat metrics in the EXACT left-to-right order
     * the user spoke or wrote them. If "সবগুলো"/comparison without explicit metrics is given,
     * defaults to all 6 metrics.
     */
    fun extractOrderedStatMetrics(lower: String): List<StatMetric> {
        val foundWithIndex = mutableListOf<Pair<Int, StatMetric>>()
        for ((metric, stems) in statMetricStems) {
            var earliest = Int.MAX_VALUE
            for (stem in stems) {
                val idx = lower.indexOf(stem)
                if (idx in 0 until earliest) {
                    earliest = idx
                }
            }
            if (earliest != Int.MAX_VALUE) {
                foundWithIndex.add(earliest to metric)
            }
        }
        if (foundWithIndex.isNotEmpty()) {
            return foundWithIndex.sortedBy { it.first }.map { it.second }.distinct()
        }
        return if (hasComparisonIntent(lower) || allStatsStems.any { lower.contains(it) }) {
            StatMetric.entries.toList()
        } else {
            emptyList()
        }
    }

    // === YOUTUBE PRO PARSERS ===

    fun extractYearRange(lower: String): Pair<Int, Int?>? {
        // Explicit range: e.g. "১৯৪৭ থেকে ২০২৫ সাল পর্যন্ত" -> normalized "1947 থেকে 2025 সাল পর্যন্ত"
        val rangeRegex = Regex("""(?<!\d)(1\d{3}|20\d{2}|2100)\s*(?:সাল|সালে|সালের)?\s*(?:থেকে|হতে|to|-|–|→)\s*(1\d{3}|20\d{2}|2100)\s*(?:সাল|সালে|সাল পর্যন্ত|পর্যন্ত)?(?!\d)""")
        rangeRegex.find(lower)?.let { m ->
            val y1 = m.groupValues[1].toIntOrNull()
            val y2 = m.groupValues[2].toIntOrNull()
            if (y1 != null && y2 != null && y1 in 1000..2100 && y2 in 1000..2100) {
                return y1 to y2
            }
        }
        // Single / Hold year: e.g. "১৯৭১ সালে থামো", "১৯৭১ সাল দেখাও", "year 1971"
        val singleRegex = Regex("""(?<!\d)(?:(1\d{3}|20\d{2}|2100)\s*(?:সালে?|সালের)|(?:সাল|year|era)\s*[:ঃ]?\s*(1\d{3}|20\d{2}|2100))(?!\d)""")
        singleRegex.find(lower)?.let { m ->
            val y = (m.groupValues[1].ifBlank { m.groupValues[2] }).toIntOrNull()
            if (y != null && y in 1000..2100) {
                return y to null
            }
        }
        return null
    }

    fun isRangeRadarClause(lower: String): Boolean {
        val hasRadarWord = rangeRadarStems.any { lower.contains(it) }
        if (!hasRadarWord) return false
        val hasActiveCombat = listOf("হামলা", "আক্রমণ", "মেরে", "পড়বে", "পড়ে", "গর্ত", "আগুন", "বিস্ফোরণ", "strike", "attack", "bomb", "crater")
            .any { lower.contains(it) }
        return !hasActiveCombat
    }

    fun extractRangeRadiusKm(lower: String): Double? {
        val kmRegex = Regex("""(\d+(?:\.\d+)?)\s*(?:কিলোমিটার|কিমি|কি\.মি\.|km|kilometers?|miles?|মাইল)""")
        val m = kmRegex.find(lower)
        if (m != null) {
            val raw = m.groupValues[1].toDoubleOrNull() ?: return null
            val unit = m.value.lowercase()
            val km = if (unit.contains("mile") || unit.contains("মাইল")) raw * 1.60934 else raw
            return km.coerceIn(50.0, 12_000.0)
        }
        return if (isRangeRadarClause(lower)) 2000.0 else null
    }

    private fun cleanExtractedOverlayLabel(raw: String): String {
        return raw
            .replace(Regex("""(?i)\s*\d+(?:\.\d+)?\s*(?:সেকেন্ডে?|মিনিটে?|ঘন্টা|ঘণ্টা|seconds?|secs?|minutes?|mins?|hours?|hrs?|s|m|h)\s*$"""), "")
            .trim()
            .trim(':', 'ঃ', '-', '"', '\'', '“', '”', '‘', '’', '।', ',')
            .take(64)
    }

    fun extractCalloutTextAndAlert(rawClause: String, lower: String): Pair<String, Boolean>? {
        val isAlert = calloutAlertStems.any { lower.contains(it) }
        val colonCmdRegex = Regex(
            """(?i)(?:লাল|হলুদ|নীল|কমলা|সবুজ)?\s*(?:এখানে\s*)?(?:তীর(?:\s*দিয়ে)?\s*)?(?:সতর্কতা\s*চিহ্ন|সতর্কতা|অ্যালার্ট|বিপদ|ওয়ার্নিং|ব্লকেড|অবরোধ|লিখো|লেখো|লিখে দাও|লেখ|নোট দাও|লেবেল(?:\s*দাও)?|কলআউট(?:\s*দাও)?|পয়েন্ট করো|alert|warning|callout|label|annotate)\s*(?:দাও|দেখাও|করো)?\s*[:ঃ\-]\s*(.+)$"""
        )
        colonCmdRegex.find(rawClause)?.let { m ->
            val cleaned = cleanExtractedOverlayLabel(m.groupValues[1])
            if (cleaned.isNotBlank()) return cleaned to isAlert
        }
        // Without colon after explicit "তীর দিয়ে লেখো X" or "সতর্কতা চিহ্ন X"
        val noColonRegex = Regex(
            """(?i)(?:তীর(?:\s*দিয়ে)?\s*(?:লিখো|লেখো|লিখে দাও|লেখ)|কলআউট\s*(?:দাও|দেখাও)|(?:সতর্কতা|অ্যালার্ট)\s*(?:চিহ্ন)?\s*(?:দাও|দেখাও))\s+(.+)$"""
        )
        noColonRegex.find(rawClause)?.let { m ->
            val cleaned = cleanExtractedOverlayLabel(m.groupValues[1])
            if (cleaned.isNotBlank()) return cleaned to isAlert
        }
        // Alert fallback with chokepoint/blockade phrase e.g. "লাল সতর্কতা চিহ্ন দাও হরমুজ প্রণালী অবরোধ"
        if (isAlert) {
            val cleaned = cleanExtractedOverlayLabel(
                rawClause.replace(Regex("""(?i)(?:লাল|হলুদ|নীল|কমলা)?\s*(?:সতর্কতা|অ্যালার্ট|ওয়ার্নিং|alert|warning)\s*(?:চিহ্ন)?\s*(?:দাও|দেখাও|করো)?"""), "")
            )
            if (cleaned.length >= 3) return cleaned to true
        }
        return null
    }

    fun extractHookTitle(rawClause: String): String? {
        val regex = Regex("""(?i)(?:শিরোনাম|ইন্ট্রো|হুক|হেডলাইন|টাইটেল|hook|intro|headline|title)\s*(?:দাও|দেখাও|লেখো|লিখো|বানাও)?\s*[:ঃ\-]\s*(.+)$""")
        regex.find(rawClause)?.let { m ->
            val cleaned = cleanExtractedOverlayLabel(m.groupValues[1])
            if (cleaned.isNotBlank()) return cleaned
        }
        val quoted = Regex("""[“"]([^”"]{4,64})[”"]""").find(rawClause)
        val lower = rawClause.lowercase()
        if (quoted != null && hookTitleStems.any { lower.contains(it) }) {
            return quoted.groupValues[1].trim()
        }
        return null
    }

    fun extractLowerThirdText(rawClause: String): String? {
        val regex = Regex("""(?i)(?:নিচে\s*)?(?:সাবটাইটেল|ক্যাপশন|নিউজ\s*বার|নিউজ\s*ব্যানার|লোয়ার\s*থার্ড|লোয়ার\s*থার্ড|ব্রেকিং|ব্যানার|subtitle|caption|lower\s*third|breaking|ticker)\s*(?:দাও|দেখাও|লেখো|লিখো|করো)?\s*[:ঃ\-]\s*(.+)$""")
        regex.find(rawClause)?.let { m ->
            val cleaned = cleanExtractedOverlayLabel(m.groupValues[1])
            if (cleaned.isNotBlank()) return cleaned
        }
        return null
    }

    fun isCountryPopOut3DRequested(lower: String): Boolean =
        countryPopOut3DStems.any { lower.contains(it) }

    fun isCinematicFrameRequested(lower: String): Boolean =
        cinematicFrameStems.any { lower.contains(it) }

    fun isKenBurnsDriftRequested(lower: String): Boolean =
        kenBurnsDriftStems.any { lower.contains(it) }

    private fun normalizeBengaliDigitsInline(text: String): String {
        val bn = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
        val sb = StringBuilder(text.length)
        for (ch in text) {
            val idx = bn.indexOf(ch)
            sb.append(if (idx >= 0) ('0' + idx) else ch)
        }
        return sb.toString()
    }

    fun extractStatCounter(rawClause: String, lower: String): StatCounterOverlay? {
        if (statCounterStems.none { lower.contains(it) }) return null
        val normalizedRaw = normalizeBengaliDigitsInline(rawClause)
        val rangeMatch = Regex(
            """(\d+(?:\.\d+)?)\s*(?:থেকে|হতে|to|-|–|→)\s*(\d+(?:\.\d+)?)\s*([%$৳+A-Za-z\u0980-\u09FF]{0,14})"""
        ).find(normalizedRaw)

        if (rangeMatch == null) {
            val fallbackLabel = normalizedRaw
                .substringAfter(':', normalizedRaw)
                .substringAfter('ঃ', normalizedRaw.substringAfter(':', normalizedRaw))
                .replace(
                    Regex("""(?i)(?:লাইভ\s*)?(?:লাইভ|সংখ্যা|কাউন্টার|মিটার|গণনা|ডাটা|ডেটা|বাড়তে থাকুক|বাড়তে থাকুক|live\s*counter|live\s*number|stat\s*counter|counter|kpi)\s*(?:দাও|দেখাও|করো|লেখো|লিখো|বানাও)?"""),
                    ""
                )
                .trim(' ', ':', 'ঃ', '-', '"', '\'', '“', '”')
                .take(36)
            return StatCounterOverlay(
                label = if (fallbackLabel.length in 2..36) fallbackLabel else "লাইভ সংখ্যা",
                startValue = 0.0,
                endValue = 100.0,
                suffix = "%"
            )
        }

        val startVal = rangeMatch.groupValues[1].toDoubleOrNull() ?: 0.0
        val endVal = rangeMatch.groupValues[2].toDoubleOrNull() ?: return null
        val suffixRaw = rangeMatch.groupValues[3]
            .replace(Regex("""(?i)^(?:সেকেন্ড|মিনিট|ঘন্টা|ঘণ্টা|sec|secs|min|mins)$"""), "")
            .trim()

        val beforeRange = normalizedRaw.substring(0, rangeMatch.range.first)
        val labelCandidate = beforeRange
            .substringAfter(':', beforeRange)
            .substringAfter('ঃ', beforeRange.substringAfter(':', beforeRange))
            .replace(Regex("""(?i)(?:লাইভ\s*)?(?:লাইভ\s*সংখ্যা|কাউন্টার|মিটার|গণনা|live\s*counter|live\s*number|stat\s*counter|counter|kpi)\s*(?:দাও|দেখাও|করো|লেখো|লিখো|বানাও)?"""), "")
            .trim(' ', ':', 'ঃ', '-', '"', '\'', '“', '”')
            .take(40)

        return StatCounterOverlay(
            label = labelCandidate.ifBlank { "Live Stat" },
            startValue = startVal,
            endValue = endVal,
            suffix = suffixRaw
        )
    }

    fun isEducationalTradeCorridorClause(lower: String): Boolean {
        val hasTrade = tradeCorridorStems.any { lower.contains(it) }
        val hasJunction = eastWestJunctionStems.any { lower.contains(it) }
        val hasCoast = coastalGeographyStems.any { lower.contains(it) }
        val hasEdu = educationalDocumentaryStems.any { lower.contains(it) }
        return hasTrade || hasJunction || (hasCoast && hasEdu)
    }

    fun isMaritimeTradeClause(lower: String): Boolean {
        if (silkRoadStems.any { lower.contains(it) }) return false
        return listOf(
            "সাগর", "মহাসাগর", "উপসাগর", "উপকূল", "সমুদ্র", "প্রণালী", "প্রণালি", "বন্দর", "জলপথ",
            "sea", "ocean", "coast", "coastal", "maritime", "strait", "canal", "port", "red sea", "bay of bengal"
        ).any { lower.contains(it) }
    }

    fun extractDocumentaryCaption(rawClause: String): String {
        val trimmed = rawClause
            .replace(Regex("""\s+"""), " ")
            .trim()
            .trim('।', '.', ',', ';', '-', '"', '\'')
        return if (trimmed.length <= 76) trimmed else trimmed.take(73).trimEnd() + "..."
    }

    fun isClearAllCommand(lower: String): Boolean =
        clearTimelineStems.any { lower.contains(it) }

    fun isUndoCommand(lower: String): Boolean =
        undoTimelineStems.any { lower.contains(it) }

    fun isIndependentActionClause(clauseLower: String): Boolean =
        matchesAnyStemFuzzy(clauseLower, zoomInFocusStems) ||
            matchesAnyStemFuzzy(clauseLower, zoomOutResetStems) ||
            isDimSurroundingsRequested(clauseLower) ||
            isFollowCameraRequested(clauseLower) ||
            hasCameraAngleCommand(clauseLower) ||
            isMissileStrikeClause(clauseLower) ||
            isRangeRadarClause(clauseLower) ||
            isCountryPopOut3DRequested(clauseLower) ||
            isCinematicFrameRequested(clauseLower) ||
            isKenBurnsDriftRequested(clauseLower) ||
            isEducationalTradeCorridorClause(clauseLower) ||
            trailFlowArrowStems.any { clauseLower.contains(it) } ||
            extractStatCounter(clauseLower, clauseLower) != null ||
            extractYearRange(clauseLower) != null ||
            GeopoliticalBlocsCatalog.findMatchingBlocs(clauseLower).isNotEmpty() ||
            GeopoliticalBlocsCatalog.hasGenericAllianceIntent(clauseLower) ||
            calloutAlertStems.any { clauseLower.contains(it) } ||
            calloutWriteStems.any { clauseLower.contains(it) } ||
            hookTitleStems.any { clauseLower.contains(it) } ||
            lowerThirdStems.any { clauseLower.contains(it) } ||
            hasComparisonIntent(clauseLower) ||
            extractOrderedStatMetrics(clauseLower).isNotEmpty() ||
            isMarkCountryClause(clauseLower) ||
            matchesAnyStemFuzzy(clauseLower, trailPathStems) ||
            matchesAnyStemFuzzy(clauseLower, emergeWalkStems) ||
            pinCommandStems.any { clauseLower.contains(it) }
}
