package com.example.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

enum class GamePhase {
  MENU,
  READY,
  PLAYING,
  PAUSED,
  GAME_OVER,
}

enum class GameMode(
  val id: String,
  val label: String,
  val subtitle: String,
  val gravity: Float,
  val flapImpulse: Float,
  val baseSpeed: Float,
  val maxSpeed: Float,
  val speedRampPerGate: Float,
  val gapRatio: Float,
  val minGapRatio: Float,
  val spawnDistanceRatio: Float,
  val movingGateStartScore: Int,
  val movingGateChance: Float,
  val movingGateAmpRatio: Float,
) {
  CLASSIC(
    id = "classic",
    label = "CLASSIC",
    subtitle = "Balanced speed & rising tempo",
    gravity = 1650f,
    flapImpulse = -540f,
    baseSpeed = 270f,
    maxSpeed = 430f,
    speedRampPerGate = 4.2f,
    gapRatio = 0.255f,
    minGapRatio = 0.195f,
    spawnDistanceRatio = 0.62f,
    movingGateStartScore = 8,
    movingGateChance = 0.35f,
    movingGateAmpRatio = 0.065f,
  ),
  ZEN(
    id = "zen",
    label = "ZEN",
    subtitle = "Wider gates & smooth glide",
    gravity = 1280f,
    flapImpulse = -475f,
    baseSpeed = 215f,
    maxSpeed = 300f,
    speedRampPerGate = 2.0f,
    gapRatio = 0.31f,
    minGapRatio = 0.255f,
    spawnDistanceRatio = 0.70f,
    movingGateStartScore = 18,
    movingGateChance = 0.18f,
    movingGateAmpRatio = 0.04f,
  ),
  HYPER(
    id = "hyper",
    label = "HYPER",
    subtitle = "Fast lanes & shifting gates",
    gravity = 1980f,
    flapImpulse = -600f,
    baseSpeed = 340f,
    maxSpeed = 520f,
    speedRampPerGate = 5.6f,
    gapRatio = 0.23f,
    minGapRatio = 0.175f,
    spawnDistanceRatio = 0.56f,
    movingGateStartScore = 3,
    movingGateChance = 0.62f,
    movingGateAmpRatio = 0.08f,
  ),
}

enum class BirdShape {
  CYBER_WING,
  PHOENIX,
  VIPER_JET,
  SOLAR_ORB,
  VOID_PRISM,
}

@Immutable
enum class BirdSkin(
  val id: String,
  val displayName: String,
  val cost: Int,
  val primary: Color,
  val secondary: Color,
  val core: Color,
  val shape: BirdShape,
) {
  CYAN_PULSE(
    id = "cyan_pulse",
    displayName = "Pulse",
    cost = 0,
    primary = Color(0xFF00F5FF),
    secondary = Color(0xFFFF2E93),
    core = Color(0xFFFFFFFF),
    shape = BirdShape.CYBER_WING,
  ),
  SYNTH_PHOENIX(
    id = "synth_phoenix",
    displayName = "Phoenix",
    cost = 15,
    primary = Color(0xFFFF2E93),
    secondary = Color(0xFFFFB800),
    core = Color(0xFFFFF1C9),
    shape = BirdShape.PHOENIX,
  ),
  EMERALD_VIPER(
    id = "emerald_viper",
    displayName = "Viper",
    cost = 30,
    primary = Color(0xFF39FF14),
    secondary = Color(0xFF00E5A3),
    core = Color(0xFFE7FFE1),
    shape = BirdShape.VIPER_JET,
  ),
  SOLAR_NOVA(
    id = "solar_nova",
    displayName = "Nova",
    cost = 50,
    primary = Color(0xFFFFB800),
    secondary = Color(0xFFFF5E5B),
    core = Color(0xFFFFFFFF),
    shape = BirdShape.SOLAR_ORB,
  ),
  VOID_PRISM(
    id = "void_prism",
    displayName = "Prism",
    cost = 75,
    primary = Color(0xFFA855F7),
    secondary = Color(0xFF00F5FF),
    core = Color(0xFFF3E8FF),
    shape = BirdShape.VOID_PRISM,
  ),
}

@Immutable
enum class ArenaPalette(
  val id: String,
  val displayName: String,
  val skyTop: Color,
  val skyMid: Color,
  val skyBottom: Color,
  val horizonGlow: Color,
  val sunTop: Color,
  val sunBottom: Color,
  val gridLine: Color,
  val groundFill: Color,
  val pipePrimary: Color,
  val pipeSecondary: Color,
  val pipeFill: Color,
  val cityFar: Color,
  val cityNear: Color,
  val cityWindow: Color,
) {
  CYBER_NIGHT(
    id = "cyber_night",
    displayName = "Cyber Night",
    skyTop = Color(0xFF050512),
    skyMid = Color(0xFF100B2C),
    skyBottom = Color(0xFF1F0E3D),
    horizonGlow = Color(0xFFFF2E93),
    sunTop = Color(0xFFFFD84D),
    sunBottom = Color(0xFFFF2E93),
    gridLine = Color(0xFF00F5FF),
    groundFill = Color(0xFF070516),
    pipePrimary = Color(0xFF00F5FF),
    pipeSecondary = Color(0xFFFF2E93),
    pipeFill = Color(0x40052A3C),
    cityFar = Color(0xFF0E0B26),
    cityNear = Color(0xFF09071C),
    cityWindow = Color(0xFF00F5FF),
  ),
  OUTRUN_SUNSET(
    id = "outrun_sunset",
    displayName = "Outrun",
    skyTop = Color(0xFF120521),
    skyMid = Color(0xFF2B0A3D),
    skyBottom = Color(0xFF6B1D4A),
    horizonGlow = Color(0xFFFF8800),
    sunTop = Color(0xFFFFE566),
    sunBottom = Color(0xFFFF3366),
    gridLine = Color(0xFFFF2E93),
    groundFill = Color(0xFF14041A),
    pipePrimary = Color(0xFFFF9F1C),
    pipeSecondary = Color(0xFFFF2E93),
    pipeFill = Color(0x403D1120),
    cityFar = Color(0xFF210A30),
    cityNear = Color(0xFF150520),
    cityWindow = Color(0xFFFFD166),
  ),
  MATRIX_GRID(
    id = "matrix_grid",
    displayName = "Matrix",
    skyTop = Color(0xFF020C08),
    skyMid = Color(0xFF051C14),
    skyBottom = Color(0xFF0A2E20),
    horizonGlow = Color(0xFF39FF14),
    sunTop = Color(0xFF8CFFB3),
    sunBottom = Color(0xFF00B87C),
    gridLine = Color(0xFF39FF14),
    groundFill = Color(0xFF020A06),
    pipePrimary = Color(0xFF39FF14),
    pipeSecondary = Color(0xFF00E5FF),
    pipeFill = Color(0x40062E18),
    cityFar = Color(0xFF04170E),
    cityNear = Color(0xFF02100A),
    cityWindow = Color(0xFF39FF14),
  ),
}

enum class PickupType {
  SHARD,
  SHIELD,
  SLOW_MO,
}

data class PipeGate(
  val id: Long,
  var x: Float,
  var baseGapCenterY: Float,
  var gapCenterY: Float,
  val gapHeight: Float,
  val width: Float,
  var passed: Boolean = false,
  var nearMissAwarded: Boolean = false,
  val isMoving: Boolean = false,
  val moveAmplitude: Float = 0f,
  val moveSpeed: Float = 0f,
  val movePhase: Float = 0f,
  var passFlash: Float = 0f,
)

data class PickupOrb(
  val id: Long,
  var x: Float,
  val baseY: Float,
  var y: Float,
  val type: PickupType,
  val radius: Float,
  val phase: Float,
  var collected: Boolean = false,
)

data class Particle(
  var x: Float,
  var y: Float,
  var vx: Float,
  var vy: Float,
  var size: Float,
  var life: Float,
  val maxLife: Float,
  val color: Color,
  val gravityScale: Float = 0.25f,
)

data class Shockwave(
  val x: Float,
  val y: Float,
  var radius: Float,
  val maxRadius: Float,
  var life: Float,
  val maxLife: Float,
  val color: Color,
)

data class TrailPoint(
  var x: Float,
  var y: Float,
  var life: Float,
  val maxLife: Float,
)

data class FloatingCallout(
  var x: Float,
  var y: Float,
  var vy: Float,
  val text: String,
  val color: Color,
  var life: Float,
  val maxLife: Float,
  val scale: Float = 1f,
)

data class StarDot(
  val xNorm: Float,
  val yNorm: Float,
  val sizeDp: Float,
  val speed: Float,
  val twinklePhase: Float,
  val alpha: Float,
)

@Immutable
data class RunRecord(
  val score: Int,
  val modeId: String,
  val shardsEarned: Int,
  val timestampMs: Long,
)

@Immutable
data class PersistedProgress(
  val bestScores: Map<GameMode, Int> = emptyMap(),
  val totalShards: Int = 0,
  val totalGames: Int = 0,
  val unlockedSkinIds: Set<String> = setOf(BirdSkin.CYAN_PULSE.id),
  val selectedSkin: BirdSkin = BirdSkin.CYAN_PULSE,
  val selectedArena: ArenaPalette = ArenaPalette.CYBER_NIGHT,
  val selectedMode: GameMode = GameMode.CLASSIC,
  val soundEnabled: Boolean = true,
  val hapticsEnabled: Boolean = true,
  val topRuns: List<RunRecord> = emptyList(),
)

@Immutable
data class GameHudState(
  val phase: GamePhase = GamePhase.MENU,
  val score: Int = 0,
  val bestForMode: Int = 0,
  val isNewBest: Boolean = false,
  val runShards: Int = 0,
  val streak: Int = 0,
  val nearMisses: Int = 0,
  val hasShield: Boolean = false,
  val slowMoSecondsLeft: Float = 0f,
  val speedMultiplier: Float = 1f,
  val activeMode: GameMode = GameMode.CLASSIC,
  val activeSkin: BirdSkin = BirdSkin.CYAN_PULSE,
  val activeArena: ArenaPalette = ArenaPalette.CYBER_NIGHT,
  val showHangar: Boolean = false,
  val progress: PersistedProgress = PersistedProgress(),
)

enum class MedalTier(val label: String, val minScore: Int) {
  NONE("INITIATE", 0),
  BRONZE("BRONZE", 5),
  SILVER("SILVER", 15),
  GOLD("GOLD", 30),
  PLATINUM("CYBER", 50);

  companion object {
    fun fromScore(score: Int): MedalTier = when {
      score >= PLATINUM.minScore -> PLATINUM
      score >= GOLD.minScore -> GOLD
      score >= SILVER.minScore -> SILVER
      score >= BRONZE.minScore -> BRONZE
      else -> NONE
    }
  }
}
