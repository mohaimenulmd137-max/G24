package com.example.engine

import android.content.Context
import com.example.data.PlaceEntry
import com.example.model.AnimationScene
import com.example.model.EasingCurve
import com.example.model.MapStyle
import com.example.model.VehicleType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * 100% On-Device Manual Knowledge Dictionary (Auto-Learning Disabled).
 * Stores ONLY places/aliases and command rules explicitly taught by the user,
 * and supports portable JSON Export/Import backup across phones.
 * Automatic preference learning from edits or runs is permanently disabled.
 */
class AdaptivePreferenceEngine(context: Context) {

    data class LearnedRule(
        val phrase: String,
        val intentTag: String
    )

    data class AdaptiveMemorySnapshot(
        val learnedPlaces: List<PlaceEntry> = emptyList(),
        val learnedRules: List<LearnedRule> = emptyList(),
        val preferredStyle: MapStyle = MapStyle.SATELLITE_HYBRID,
        val preferredVehicle: VehicleType = VehicleType.AIRPLANE,
        val preferredEasing: EasingCurve = EasingCurve.CINEMATIC_EASE,
        val preferredTiltDegrees: Float = 24f,
        val experienceCount: Int = 0
    )

    private val prefs = context.getSharedPreferences("geomotion_adaptive_memory", Context.MODE_PRIVATE)
    private val _snapshot = MutableStateFlow(loadSnapshot())
    val snapshot: StateFlow<AdaptiveMemorySnapshot> = _snapshot.asStateFlow()

    fun teachCustomPlace(
        nameEn: String,
        nameBn: String,
        aliasesCsv: String,
        lat: Double,
        lon: Double,
        defaultZoom: Float = 13f
    ) {
        val cleanEn = nameEn.trim().ifBlank { return }
        val cleanBn = nameBn.trim().ifBlank { cleanEn }
        val aliases = aliasesCsv
            .split(",", "।", ";")
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val entry = PlaceEntry(
            nameEn = cleanEn,
            nameBn = cleanBn,
            country = "Learned Place",
            lat = lat.coerceIn(-85.0, 85.0),
            lon = lon.coerceIn(-180.0, 180.0),
            defaultZoom = defaultZoom.coerceIn(2f, 17f),
            category = "Taught",
            aliases = aliases
        )

        val current = _snapshot.value.learnedPlaces
            .filterNot { it.nameEn.equals(cleanEn, ignoreCase = true) }
        val updated = listOf(entry) + current
        saveLearnedPlaces(updated.take(200))
        _snapshot.value = loadSnapshot()
    }

    fun deleteLearnedPlace(nameEn: String) {
        val updated = _snapshot.value.learnedPlaces.filterNot { it.nameEn == nameEn }
        saveLearnedPlaces(updated)
        _snapshot.value = loadSnapshot()
    }

    fun teachCustomRule(phrase: String, intentTag: String) {
        val clean = phrase.trim().lowercase().ifBlank { return }
        val current = _snapshot.value.learnedRules
            .filterNot { it.phrase.equals(clean, ignoreCase = true) }
        val updated = listOf(LearnedRule(clean, intentTag)) + current
        saveLearnedRules(updated.take(150))
        _snapshot.value = loadSnapshot()
    }

    fun deleteLearnedRule(phrase: String) {
        val updated = _snapshot.value.learnedRules.filterNot { it.phrase.equals(phrase, ignoreCase = true) }
        saveLearnedRules(updated)
        _snapshot.value = loadSnapshot()
    }

    fun recordStylePreference(style: MapStyle) {
        // Auto-learning disabled: do not alter future defaults automatically
    }

    fun recordSceneEditLearning(scene: AnimationScene) {
        // Auto-learning disabled: do not alter future defaults automatically
    }

    fun recordGenerationRun() {
        // Auto-learning disabled: do not track automatic experience runs
    }

    fun exportMemoryJson(): String {
        val snap = _snapshot.value
        val root = JSONObject()
        root.put("version", 2)
        root.put("preferredStyle", snap.preferredStyle.name)
        root.put("preferredVehicle", snap.preferredVehicle.name)
        root.put("preferredEasing", snap.preferredEasing.name)
        root.put("preferredTiltDegrees", snap.preferredTiltDegrees.toDouble())
        root.put("experienceCount", snap.experienceCount)
        root.put("learnedPlaces", JSONArray(prefs.getString("learned_places_json", "[]")))
        root.put("learnedRules", JSONArray(prefs.getString("learned_rules_json", "[]")))
        return root.toString(2)
    }

    fun importMemoryJson(rawJson: String): Boolean {
        return runCatching {
            val root = JSONObject(rawJson)
            val placesArr = root.optJSONArray("learnedPlaces") ?: JSONArray()
            val rulesArr = root.optJSONArray("learnedRules") ?: JSONArray()

            val existingPlaces = _snapshot.value.learnedPlaces.toMutableList()
            for (i in 0 until placesArr.length()) {
                val o = placesArr.getJSONObject(i)
                val aliasArr = o.optJSONArray("aliases") ?: JSONArray()
                val entry = PlaceEntry(
                    nameEn = o.getString("nameEn"),
                    nameBn = o.optString("nameBn", o.getString("nameEn")),
                    country = o.optString("country", "Learned Place"),
                    lat = o.getDouble("lat"),
                    lon = o.getDouble("lon"),
                    defaultZoom = o.optDouble("defaultZoom", 13.0).toFloat(),
                    category = o.optString("category", "Taught"),
                    aliases = (0 until aliasArr.length()).map { aliasArr.getString(it) }
                )
                existingPlaces.removeAll { it.nameEn.equals(entry.nameEn, ignoreCase = true) }
                existingPlaces.add(0, entry)
            }
            saveLearnedPlaces(existingPlaces.take(200))

            val existingRules = _snapshot.value.learnedRules.toMutableList()
            for (i in 0 until rulesArr.length()) {
                val o = rulesArr.getJSONObject(i)
                val rule = LearnedRule(o.getString("phrase"), o.getString("intentTag"))
                existingRules.removeAll { it.phrase.equals(rule.phrase, ignoreCase = true) }
                existingRules.add(0, rule)
            }
            saveLearnedRules(existingRules.take(150))

            _snapshot.value = loadSnapshot()
            true
        }.getOrElse { false }
    }

    fun clearAllMemory() {
        prefs.edit().clear().apply()
        _snapshot.value = loadSnapshot()
    }

    private fun saveLearnedPlaces(list: List<PlaceEntry>) {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(JSONObject().apply {
                put("nameEn", p.nameEn)
                put("nameBn", p.nameBn)
                put("country", p.country)
                put("lat", p.lat)
                put("lon", p.lon)
                put("defaultZoom", p.defaultZoom.toDouble())
                put("category", p.category)
                put("aliases", JSONArray(p.aliases))
            })
        }
        prefs.edit().putString("learned_places_json", arr.toString()).apply()
    }

    private fun saveLearnedRules(list: List<LearnedRule>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(JSONObject().apply {
                put("phrase", r.phrase)
                put("intentTag", r.intentTag)
            })
        }
        prefs.edit().putString("learned_rules_json", arr.toString()).apply()
    }

    private fun loadSnapshot(): AdaptiveMemorySnapshot {
        val placesJson = prefs.getString("learned_places_json", null)
        val places = mutableListOf<PlaceEntry>()
        if (!placesJson.isNullOrBlank()) {
            runCatching {
                val arr = JSONArray(placesJson)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val aliasArr = o.optJSONArray("aliases") ?: JSONArray()
                    val aliases = (0 until aliasArr.length()).map { aliasArr.getString(it) }
                    places.add(
                        PlaceEntry(
                            nameEn = o.getString("nameEn"),
                            nameBn = o.optString("nameBn", o.getString("nameEn")),
                            country = o.optString("country", "Learned Place"),
                            lat = o.getDouble("lat"),
                            lon = o.getDouble("lon"),
                            defaultZoom = o.optDouble("defaultZoom", 13.0).toFloat(),
                            category = o.optString("category", "Taught"),
                            aliases = aliases
                        )
                    )
                }
            }
        }

        val rulesJson = prefs.getString("learned_rules_json", null)
        val rules = mutableListOf<LearnedRule>()
        if (!rulesJson.isNullOrBlank()) {
            runCatching {
                val arr = JSONArray(rulesJson)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    rules.add(LearnedRule(o.getString("phrase"), o.getString("intentTag")))
                }
            }
        }

        // Clear any legacy auto-learned votes/preferences so the app never alters behavior on its own
        val cleanup = prefs.edit()
        var needsCleanup = false
        for (key in prefs.all.keys) {
            if (key.startsWith("style_votes_") ||
                key.startsWith("vehicle_votes_") ||
                key.startsWith("easing_votes_") ||
                key == "preferred_tilt" ||
                key == "experience_count"
            ) {
                cleanup.remove(key)
                needsCleanup = true
            }
        }
        if (needsCleanup) cleanup.apply()

        return AdaptiveMemorySnapshot(
            learnedPlaces = places,
            learnedRules = rules,
            preferredStyle = MapStyle.SATELLITE_HYBRID,
            preferredVehicle = VehicleType.AIRPLANE,
            preferredEasing = EasingCurve.CINEMATIC_EASE,
            preferredTiltDegrees = 24f,
            experienceCount = 0
        )
    }
}
