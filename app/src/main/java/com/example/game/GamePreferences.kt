package com.example.game

import android.content.Context

class GamePreferences(context: Context) {
    private val prefs = context.getSharedPreferences("nepali_royale_prefs", Context.MODE_PRIVATE)

    fun load(): PlayerProfile {
        val heroId = prefs.getString("hero", HeroClass.GORKHA.id)
        val hero = HeroClass.entries.firstOrNull { it.id == heroId } ?: HeroClass.GORKHA
        val graphicsName = prefs.getString("graphics", GraphicsQuality.BALANCED.name)
        val graphics = GraphicsQuality.entries.firstOrNull { it.name == graphicsName } ?: GraphicsQuality.BALANCED
        return PlayerProfile(
            callsign = prefs.getString("callsign", "GorkhaWarrior") ?: "GorkhaWarrior",
            selectedHero = hero,
            graphics = graphics,
            audioEnabled = prefs.getBoolean("audio", true),
            sensitivity = prefs.getFloat("sensitivity", 1.0f).coerceIn(0.4f, 2.2f),
            matchesPlayed = prefs.getInt("matches", 0),
            wins = prefs.getInt("wins", 0),
            totalKills = prefs.getInt("kills", 0),
        )
    }

    fun save(profile: PlayerProfile) {
        prefs.edit()
            .putString("callsign", profile.callsign.take(18))
            .putString("hero", profile.selectedHero.id)
            .putString("graphics", profile.graphics.name)
            .putBoolean("audio", profile.audioEnabled)
            .putFloat("sensitivity", profile.sensitivity)
            .putInt("matches", profile.matchesPlayed)
            .putInt("wins", profile.wins)
            .putInt("kills", profile.totalKills)
            .apply()
    }
}
