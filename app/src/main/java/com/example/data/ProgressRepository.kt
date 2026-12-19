package com.example.data

import android.content.Context
import com.example.model.ArenaPalette
import com.example.model.BirdSkin
import com.example.model.GameMode
import com.example.model.PersistedProgress
import com.example.model.RunRecord
import org.json.JSONArray
import org.json.JSONObject

class ProgressRepository(context: Context) {

  private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  fun load(): PersistedProgress {
    val bestScores = GameMode.entries.associateWith { mode ->
      prefs.getInt(KEY_BEST_PREFIX + mode.id, 0)
    }
    val totalShards = prefs.getInt(KEY_TOTAL_SHARDS, 0)
    val totalGames = prefs.getInt(KEY_TOTAL_GAMES, 0)
    val unlocked = prefs.getStringSet(KEY_UNLOCKED_SKINS, null)
      ?.toMutableSet()
      ?.apply { add(BirdSkin.CYAN_PULSE.id) }
      ?: setOf(BirdSkin.CYAN_PULSE.id)

    val selectedSkinId = prefs.getString(KEY_SELECTED_SKIN, BirdSkin.CYAN_PULSE.id)
    val selectedSkin = BirdSkin.entries.firstOrNull { it.id == selectedSkinId && unlocked.contains(it.id) }
      ?: BirdSkin.CYAN_PULSE

    val selectedArenaId = prefs.getString(KEY_SELECTED_ARENA, ArenaPalette.CYBER_NIGHT.id)
    val selectedArena = ArenaPalette.entries.firstOrNull { it.id == selectedArenaId }
      ?: ArenaPalette.CYBER_NIGHT

    val selectedModeId = prefs.getString(KEY_SELECTED_MODE, GameMode.CLASSIC.id)
    val selectedMode = GameMode.entries.firstOrNull { it.id == selectedModeId }
      ?: GameMode.CLASSIC

    val soundEnabled = prefs.getBoolean(KEY_SOUND_ENABLED, true)
    val hapticsEnabled = prefs.getBoolean(KEY_HAPTICS_ENABLED, true)
    val topRuns = decodeTopRuns(prefs.getString(KEY_TOP_RUNS, null))

    return PersistedProgress(
      bestScores = bestScores,
      totalShards = totalShards,
      totalGames = totalGames,
      unlockedSkinIds = unlocked,
      selectedSkin = selectedSkin,
      selectedArena = selectedArena,
      selectedMode = selectedMode,
      soundEnabled = soundEnabled,
      hapticsEnabled = hapticsEnabled,
      topRuns = topRuns,
    )
  }

  fun save(progress: PersistedProgress) {
    val editor = prefs.edit()
    progress.bestScores.forEach { (mode, score) ->
      editor.putInt(KEY_BEST_PREFIX + mode.id, score)
    }
    editor
      .putInt(KEY_TOTAL_SHARDS, progress.totalShards)
      .putInt(KEY_TOTAL_GAMES, progress.totalGames)
      .putStringSet(KEY_UNLOCKED_SKINS, progress.unlockedSkinIds)
      .putString(KEY_SELECTED_SKIN, progress.selectedSkin.id)
      .putString(KEY_SELECTED_ARENA, progress.selectedArena.id)
      .putString(KEY_SELECTED_MODE, progress.selectedMode.id)
      .putBoolean(KEY_SOUND_ENABLED, progress.soundEnabled)
      .putBoolean(KEY_HAPTICS_ENABLED, progress.hapticsEnabled)
      .putString(KEY_TOP_RUNS, encodeTopRuns(progress.topRuns))
      .apply()
  }

  private fun encodeTopRuns(runs: List<RunRecord>): String {
    val array = JSONArray()
    runs.take(MAX_TOP_RUNS).forEach { run ->
      val obj = JSONObject()
        .put("score", run.score)
        .put("modeId", run.modeId)
        .put("shardsEarned", run.shardsEarned)
        .put("timestampMs", run.timestampMs)
      array.put(obj)
    }
    return array.toString()
  }

  private fun decodeTopRuns(raw: String?): List<RunRecord> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
      val array = JSONArray(raw)
      buildList {
        for (i in 0 until array.length()) {
          val obj = array.getJSONObject(i)
          add(
            RunRecord(
              score = obj.optInt("score", 0),
              modeId = obj.optString("modeId", GameMode.CLASSIC.id),
              shardsEarned = obj.optInt("shardsEarned", 0),
              timestampMs = obj.optLong("timestampMs", 0L),
            ),
          )
        }
      }
    }.getOrDefault(emptyList())
  }

  companion object {
    private const val PREFS_NAME = "neon_flap_progress"
    private const val KEY_BEST_PREFIX = "best_score_"
    private const val KEY_TOTAL_SHARDS = "total_shards"
    private const val KEY_TOTAL_GAMES = "total_games"
    private const val KEY_UNLOCKED_SKINS = "unlocked_skins"
    private const val KEY_SELECTED_SKIN = "selected_skin"
    private const val KEY_SELECTED_ARENA = "selected_arena"
    private const val KEY_SELECTED_MODE = "selected_mode"
    private const val KEY_SOUND_ENABLED = "sound_enabled"
    private const val KEY_HAPTICS_ENABLED = "haptics_enabled"
    private const val KEY_TOP_RUNS = "top_runs"
    const val MAX_TOP_RUNS = 5
  }
}
