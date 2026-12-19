package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.audio.NeonAudioEngine
import com.example.data.ProgressRepository
import com.example.game.EngineEvent
import com.example.game.NeonFlapEngine
import com.example.haptics.NeonHaptics
import com.example.model.ArenaPalette
import com.example.model.BirdSkin
import com.example.model.GameHudState
import com.example.model.GameMode
import com.example.model.GamePhase
import com.example.model.RunRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class NeonFlapViewModel(application: Application) : AndroidViewModel(application) {

  private val repository = ProgressRepository(application)
  private val audioEngine = NeonAudioEngine()
  private val haptics = NeonHaptics(application)

  private val _hudState = MutableStateFlow(GameHudState())
  val hudState: StateFlow<GameHudState> = _hudState.asStateFlow()

  private val _frameTick = MutableStateFlow(0L)
  val frameTick: StateFlow<Long> = _frameTick.asStateFlow()

  val engine: NeonFlapEngine = NeonFlapEngine(onEvent = ::handleEngineEvent)

  init {
    val saved = repository.load()
    engine.setGameMode(saved.selectedMode)
    engine.skin = saved.selectedSkin
    engine.arena = saved.selectedArena
    audioEngine.enabled = saved.soundEnabled
    haptics.enabled = saved.hapticsEnabled
    _hudState.value = GameHudState(
      phase = GamePhase.MENU,
      bestForMode = saved.bestScores[saved.selectedMode] ?: 0,
      activeMode = saved.selectedMode,
      activeSkin = saved.selectedSkin,
      activeArena = saved.selectedArena,
      progress = saved,
    )
  }

  fun stepFrame(deltaSec: Float) {
    engine.step(deltaSec)
    _frameTick.value = _frameTick.value + 1L

    // Sync lightweight HUD counters only when values change
    val current = _hudState.value
    val slowMoRounded = if (engine.slowMoTimer > 0f) engine.slowMoTimer else 0f
    if (
      current.phase != engine.phase ||
      current.score != engine.score ||
      current.runShards != engine.runShards ||
      current.streak != engine.streak ||
      current.nearMisses != engine.nearMisses ||
      current.hasShield != engine.hasShield ||
      kotlin.math.abs(current.slowMoSecondsLeft - slowMoRounded) > 0.08f
    ) {
      _hudState.update {
        it.copy(
          phase = engine.phase,
          score = engine.score,
          runShards = engine.runShards,
          streak = engine.streak,
          nearMisses = engine.nearMisses,
          hasShield = engine.hasShield,
          slowMoSecondsLeft = slowMoRounded,
          speedMultiplier = engine.speedMultiplier,
        )
      }
    }
  }

  fun onPlayPressed() {
    val mode = _hudState.value.activeMode
    val best = _hudState.value.progress.bestScores[mode] ?: 0
    engine.prepareReady()
    _hudState.update {
      it.copy(
        phase = GamePhase.READY,
        score = 0,
        runShards = 0,
        streak = 0,
        nearMisses = 0,
        isNewBest = false,
        bestForMode = best,
        hasShield = false,
        slowMoSecondsLeft = 0f,
        showHangar = false,
      )
    }
  }

  fun onCanvasTap() {
    if (_hudState.value.showHangar) return
    when (engine.phase) {
      GamePhase.READY, GamePhase.PLAYING -> engine.flap()
      else -> Unit
    }
  }

  fun onTogglePause() {
    if (engine.phase == GamePhase.PLAYING || engine.phase == GamePhase.PAUSED) {
      engine.togglePause()
      _hudState.update { it.copy(phase = engine.phase) }
    }
  }

  fun onReturnToMenu() {
    engine.returnToMenu()
    val mode = _hudState.value.activeMode
    val best = _hudState.value.progress.bestScores[mode] ?: 0
    _hudState.update {
      it.copy(
        phase = GamePhase.MENU,
        isNewBest = false,
        bestForMode = best,
        hasShield = false,
        slowMoSecondsLeft = 0f,
        showHangar = false,
      )
    }
  }

  fun onSelectMode(mode: GameMode) {
    engine.setGameMode(mode)
    val updatedProgress = _hudState.value.progress.copy(selectedMode = mode)
    repository.save(updatedProgress)
    _hudState.update {
      it.copy(
        activeMode = mode,
        bestForMode = updatedProgress.bestScores[mode] ?: 0,
        progress = updatedProgress,
      )
    }
  }

  fun onSelectArena(arena: ArenaPalette) {
    engine.arena = arena
    val updatedProgress = _hudState.value.progress.copy(selectedArena = arena)
    repository.save(updatedProgress)
    _hudState.update {
      it.copy(
        activeArena = arena,
        progress = updatedProgress,
      )
    }
  }

  fun onSkinAction(skin: BirdSkin) {
    val progress = _hudState.value.progress
    if (progress.unlockedSkinIds.contains(skin.id)) {
      engine.skin = skin
      val updated = progress.copy(selectedSkin = skin)
      repository.save(updated)
      _hudState.update { it.copy(activeSkin = skin, progress = updated) }
      haptics.score()
    } else if (progress.totalShards >= skin.cost) {
      engine.skin = skin
      val updated = progress.copy(
        totalShards = progress.totalShards - skin.cost,
        unlockedSkinIds = progress.unlockedSkinIds + skin.id,
        selectedSkin = skin,
      )
      repository.save(updated)
      _hudState.update { it.copy(activeSkin = skin, progress = updated) }
      audioEngine.playUnlock()
      haptics.pickup()
    }
  }

  fun onSetHangarVisible(visible: Boolean) {
    _hudState.update { it.copy(showHangar = visible) }
  }

  fun onToggleSound() {
    val next = !_hudState.value.progress.soundEnabled
    audioEngine.enabled = next
    val updated = _hudState.value.progress.copy(soundEnabled = next)
    repository.save(updated)
    _hudState.update { it.copy(progress = updated) }
    if (next) audioEngine.playShard()
  }

  fun onToggleHaptics() {
    val next = !_hudState.value.progress.hapticsEnabled
    haptics.enabled = next
    val updated = _hudState.value.progress.copy(hapticsEnabled = next)
    repository.save(updated)
    _hudState.update { it.copy(progress = updated) }
    if (next) haptics.score()
  }

  fun onHostPaused() {
    if (engine.phase == GamePhase.PLAYING) {
      engine.togglePause()
      _hudState.update { it.copy(phase = GamePhase.PAUSED) }
    }
  }

  private fun handleEngineEvent(event: EngineEvent) {
    when (event) {
      EngineEvent.Flapped -> {
        audioEngine.playFlap()
        haptics.flap()
      }
      is EngineEvent.GateScored -> {
        audioEngine.playScore(event.streak)
        haptics.score()
      }
      EngineEvent.NearMiss -> {
        audioEngine.playNearMiss()
        haptics.pickup()
      }
      EngineEvent.ShardCollected -> {
        audioEngine.playShard()
        haptics.pickup()
      }
      EngineEvent.ShieldCollected -> {
        audioEngine.playShieldPickup()
        haptics.pickup()
      }
      EngineEvent.ShieldBroken -> {
        audioEngine.playShieldBreak()
        haptics.shieldBreak()
      }
      EngineEvent.SlowMoCollected -> {
        audioEngine.playSlowMo()
        haptics.pickup()
      }
      is EngineEvent.Crashed -> {
        audioEngine.playCrash()
        haptics.crash()
        recordCompletedRun(event.finalScore, event.runShards)
      }
    }
  }

  private fun recordCompletedRun(finalScore: Int, shardsEarned: Int) {
    val current = _hudState.value
    val prevProgress = current.progress
    val mode = current.activeMode
    val prevBest = prevProgress.bestScores[mode] ?: 0
    val isNewBest = finalScore > prevBest && finalScore > 0
    val newBestScores = prevProgress.bestScores.toMutableMap().apply {
      put(mode, maxOf(prevBest, finalScore))
    }
    val newTopRuns = if (finalScore > 0) {
      (prevProgress.topRuns + RunRecord(
        score = finalScore,
        modeId = mode.id,
        shardsEarned = shardsEarned,
        timestampMs = System.currentTimeMillis(),
      ))
        .sortedByDescending { it.score }
        .take(ProgressRepository.MAX_TOP_RUNS)
    } else {
      prevProgress.topRuns
    }

    val updatedProgress = prevProgress.copy(
      bestScores = newBestScores,
      totalShards = prevProgress.totalShards + shardsEarned,
      totalGames = prevProgress.totalGames + 1,
      topRuns = newTopRuns,
    )
    repository.save(updatedProgress)

    _hudState.update {
      it.copy(
        phase = GamePhase.GAME_OVER,
        score = finalScore,
        runShards = shardsEarned,
        bestForMode = newBestScores[mode] ?: 0,
        isNewBest = isNewBest,
        progress = updatedProgress,
      )
    }
  }

  override fun onCleared() {
    super.onCleared()
    audioEngine.release()
  }
}
