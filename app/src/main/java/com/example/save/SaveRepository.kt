package com.example.save

import android.content.Context
import com.example.data.AuraId
import com.example.data.DamageNumberSize
import com.example.data.EndlessRecords
import com.example.data.GameConstants
import com.example.data.GameSaveState
import com.example.data.GameSettings
import com.example.data.HeroId
import com.example.data.QualityPreset
import com.example.data.StatId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class SaveRepository(private val context: Context) {
    private val mutex = Mutex()

    private val primaryFile: File get() = File(context.filesDir, "abyssal_save.json")
    private val tempFile: File get() = File(context.filesDir, "abyssal_save.tmp")
    private val backupFiles: List<File>
        get() = listOf(
            File(context.filesDir, "abyssal_save.bak1"),
            File(context.filesDir, "abyssal_save.bak2"),
            File(context.filesDir, "abyssal_save.bak3"),
        )

    suspend fun load(): GameSaveState = withContext(Dispatchers.IO) {
        mutex.withLock {
            val candidates = listOf(primaryFile) + backupFiles
            for (file in candidates) {
                if (file.exists() && file.length() > 0L) {
                    val parsed = runCatching { decodeJson(file.readText()) }.getOrNull()
                    if (parsed != null) return@withLock parsed
                }
            }
            GameSaveState()
        }
    }

    suspend fun save(state: GameSaveState) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val json = encodeJson(state)
            writeAtomicWithBackups(json)
        }
    }

    fun exportJson(state: GameSaveState): String = encodeJson(state)

    fun importJson(raw: String): Result<GameSaveState> = runCatching {
        decodeJson(raw)
    }

    private fun writeAtomicWithBackups(json: String) {
        // Rotate 3 backups before replacing primary
        if (primaryFile.exists() && primaryFile.length() > 0L) {
            val b3 = backupFiles[2]
            val b2 = backupFiles[1]
            val b1 = backupFiles[0]
            if (b2.exists()) b2.copyTo(b3, overwrite = true)
            if (b1.exists()) b1.copyTo(b2, overwrite = true)
            primaryFile.copyTo(b1, overwrite = true)
        }
        tempFile.writeText(json)
        if (!tempFile.renameTo(primaryFile)) {
            tempFile.copyTo(primaryFile, overwrite = true)
            tempFile.delete()
        }
    }

    private fun encodeJson(s: GameSaveState): String {
        val root = JSONObject().apply {
            put("version", s.version)
            put("selectedHero", s.selectedHero.name)
            put("souls", s.souls)
            put("level", s.level)
            put("unspentAttributePoints", s.unspentAttributePoints)
            put("healthPoints", s.healthPoints)
            put("staminaPoints", s.staminaPoints)
            put("magicPoints", s.magicPoints)
            put("koins", s.koins)
            put("unspentWardenTokens", s.unspentWardenTokens)
            put("sinnerStamps", s.sinnerStamps)
            put("whisperStat", s.whisperStat.name)
            put("highestGateCleared", s.highestGateCleared)
            put("totalKills", s.totalKills)
            put("totalRuns", s.totalRuns)
            put("totalWardensSlain", s.totalWardensSlain)
            if (s.fastestGate10Seconds != null) put("fastestGate10Seconds", s.fastestGate10Seconds)
            put("hasVisitedShop", s.hasVisitedShop)
            put("refundCount", s.refundCount)
            put("justBeatBossForShop", s.justBeatBossForShop)
            put("equippedAura", s.equippedAura?.name ?: JSONObject.NULL)

            val ranksObj = JSONObject()
            s.ranks.forEach { (k, v) -> ranksObj.put(k.name, v) }
            put("ranks", ranksObj)

            val tokensObj = JSONObject()
            s.tokenRanks.forEach { (k, v) -> tokensObj.put(k.name, v) }
            put("tokenRanks", tokensObj)

            val pinnedArr = JSONArray()
            s.pinnedStats.forEach { pinnedArr.put(it.name) }
            put("pinnedStats", pinnedArr)

            val aurasArr = JSONArray()
            s.ownedAuras.forEach { aurasArr.put(it.name) }
            put("ownedAuras", aurasArr)

            put("endlessRecords", JSONObject().apply {
                put("bestKills", s.endlessRecords.bestKills)
                put("bestWaves", s.endlessRecords.bestWaves)
                put("bestSeconds", s.endlessRecords.bestSeconds)
            })

            put("settings", JSONObject().apply {
                put("qualityPreset", s.settings.qualityPreset.name)
                put("shakeIntensity", s.settings.shakeIntensity.toDouble())
                put("showDamageNumbers", s.settings.showDamageNumbers)
                put("damageNumberSize", s.settings.damageNumberSize.name)
                put("hapticsEnabled", s.settings.hapticsEnabled)
                put("hapticsIntensity", s.settings.hapticsIntensity.toDouble())
                put("musicVolume", s.settings.musicVolume.toDouble())
                put("sfxVolume", s.settings.sfxVolume.toDouble())
                put("isMuted", s.settings.isMuted)
                put("leftHandMode", s.settings.leftHandMode)
                put("customMusicUri", s.settings.customMusicUri ?: JSONObject.NULL)
            })
        }
        return root.toString(2)
    }

    private fun decodeJson(raw: String): GameSaveState {
        val root = JSONObject(raw)
        val ranks = mutableMapOf<StatId, Int>()
        root.optJSONObject("ranks")?.let { obj ->
            obj.keys().forEach { key ->
                runCatching { StatId.valueOf(key) }.getOrNull()?.let { stat ->
                    ranks[stat] = obj.optInt(key, 0).coerceAtLeast(0)
                }
            }
        }
        val tokenRanks = mutableMapOf<StatId, Int>()
        root.optJSONObject("tokenRanks")?.let { obj ->
            obj.keys().forEach { key ->
                runCatching { StatId.valueOf(key) }.getOrNull()?.let { stat ->
                    tokenRanks[stat] = obj.optInt(key, 0).coerceAtLeast(0)
                }
            }
        }
        val pinned = mutableSetOf<StatId>()
        root.optJSONArray("pinnedStats")?.let { arr ->
            for (i in 0 until arr.length()) {
                runCatching { StatId.valueOf(arr.getString(i)) }.getOrNull()?.let { pinned.add(it) }
            }
        }
        val ownedAuras = mutableSetOf<AuraId>()
        root.optJSONArray("ownedAuras")?.let { arr ->
            for (i in 0 until arr.length()) {
                runCatching { AuraId.valueOf(arr.getString(i)) }.getOrNull()?.let { ownedAuras.add(it) }
            }
        }
        val endlessObj = root.optJSONObject("endlessRecords")
        val endless = EndlessRecords(
            bestKills = endlessObj?.optInt("bestKills", 0) ?: 0,
            bestWaves = endlessObj?.optInt("bestWaves", 0) ?: 0,
            bestSeconds = endlessObj?.optInt("bestSeconds", 0) ?: 0,
        )
        val setObj = root.optJSONObject("settings")
        val settings = GameSettings(
            qualityPreset = runCatching {
                QualityPreset.valueOf(setObj?.optString("qualityPreset", "HIGH") ?: "HIGH")
            }.getOrDefault(QualityPreset.HIGH),
            shakeIntensity = (setObj?.optDouble("shakeIntensity", 0.8) ?: 0.8).toFloat().coerceIn(0f, 1f),
            showDamageNumbers = setObj?.optBoolean("showDamageNumbers", true) ?: true,
            damageNumberSize = runCatching {
                DamageNumberSize.valueOf(setObj?.optString("damageNumberSize", "STANDARD") ?: "STANDARD")
            }.getOrDefault(DamageNumberSize.STANDARD),
            hapticsEnabled = setObj?.optBoolean("hapticsEnabled", true) ?: true,
            hapticsIntensity = (setObj?.optDouble("hapticsIntensity", 0.85) ?: 0.85).toFloat().coerceIn(0f, 1f),
            musicVolume = (setObj?.optDouble("musicVolume", 0.65) ?: 0.65).toFloat().coerceIn(0f, 1f),
            sfxVolume = (setObj?.optDouble("sfxVolume", 0.80) ?: 0.80).toFloat().coerceIn(0f, 1f),
            isMuted = setObj?.optBoolean("isMuted", false) ?: false,
            leftHandMode = setObj?.optBoolean("leftHandMode", false) ?: false,
            customMusicUri = setObj?.optString("customMusicUri", "")?.takeIf { it.isNotBlank() && it != "null" },
        )

        return GameSaveState(
            version = root.optInt("version", GameConstants.SAVE_VERSION),
            selectedHero = runCatching {
                HeroId.valueOf(root.optString("selectedHero", HeroId.INFERNO_MAGE.name))
            }.getOrDefault(HeroId.INFERNO_MAGE),
            souls = root.optLong("souls", 0L).coerceAtLeast(0L),
            level = root.optInt("level", 1).coerceAtLeast(1),
            unspentAttributePoints = root.optInt("unspentAttributePoints", 0).coerceAtLeast(0),
            healthPoints = root.optInt("healthPoints", 0).coerceAtLeast(0),
            staminaPoints = root.optInt("staminaPoints", 0).coerceAtLeast(0),
            magicPoints = root.optInt("magicPoints", 0).coerceAtLeast(0),
            koins = root.optLong("koins", 250L).coerceAtLeast(0L),
            unspentWardenTokens = root.optInt("unspentWardenTokens", 0).coerceAtLeast(0),
            sinnerStamps = root.optInt("sinnerStamps", 0).coerceIn(0, GameConstants.SINNER_CARD_STAMPS_REQUIRED),
            ranks = ranks,
            tokenRanks = tokenRanks,
            pinnedStats = pinned,
            ownedAuras = ownedAuras,
            equippedAura = root.optString("equippedAura", "").takeIf { it.isNotBlank() && it != "null" }?.let {
                runCatching { AuraId.valueOf(it) }.getOrNull()
            },
            whisperStat = runCatching {
                StatId.valueOf(root.optString("whisperStat", StatId.ATTACK.name))
            }.getOrDefault(StatId.ATTACK),
            highestGateCleared = root.optInt("highestGateCleared", 0).coerceAtLeast(0),
            totalKills = root.optLong("totalKills", 0L).coerceAtLeast(0L),
            totalRuns = root.optInt("totalRuns", 0).coerceAtLeast(0),
            totalWardensSlain = root.optInt("totalWardensSlain", 0).coerceAtLeast(0),
            fastestGate10Seconds = if (root.has("fastestGate10Seconds")) root.optInt("fastestGate10Seconds") else null,
            endlessRecords = endless,
            hasVisitedShop = root.optBoolean("hasVisitedShop", false),
            refundCount = root.optInt("refundCount", 0).coerceAtLeast(0),
            justBeatBossForShop = root.optBoolean("justBeatBossForShop", false),
            settings = settings,
        )
    }
}
