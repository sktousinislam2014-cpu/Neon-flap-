package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.model.ArenaPalette
import com.example.model.BirdSkin
import com.example.model.FloatingCallout
import com.example.model.GameMode
import com.example.model.GamePhase
import com.example.model.Particle
import com.example.model.PickupOrb
import com.example.model.PickupType
import com.example.model.PipeGate
import com.example.model.Shockwave
import com.example.model.StarDot
import com.example.model.TrailPoint
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ShardGold
import com.example.ui.theme.ShieldGold
import com.example.ui.theme.SlowMoBlue
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

sealed interface EngineEvent {
  data object Flapped : EngineEvent
  data class GateScored(val score: Int, val streak: Int) : EngineEvent
  data object NearMiss : EngineEvent
  data object ShardCollected : EngineEvent
  data object ShieldCollected : EngineEvent
  data object ShieldBroken : EngineEvent
  data object SlowMoCollected : EngineEvent
  data class Crashed(val finalScore: Int, val runShards: Int, val nearMisses: Int) : EngineEvent
}

class NeonFlapEngine(
  private val onEvent: (EngineEvent) -> Unit,
) {
  // Normalized vertical world coordinates so gameplay feels crisp on every device ratio.
  val worldHeight: Float = 1000f
  var worldWidth: Float = 562.5f
    private set

  val groundY: Float = worldHeight * 0.865f
  val birdVisualRadius: Float = 24f
  val birdHitRadius: Float = 17.5f
  val pipeWidth: Float = 74f

  var phase: GamePhase = GamePhase.MENU
    private set
  var mode: GameMode = GameMode.CLASSIC
    private set
  var skin: BirdSkin = BirdSkin.CYAN_PULSE
  var arena: ArenaPalette = ArenaPalette.CYBER_NIGHT

  var birdX: Float = 160f
    private set
  var birdY: Float = worldHeight * 0.42f
    private set
  var birdVelocityY: Float = 0f
    private set
  var birdPitchDeg: Float = 0f
    private set
  var wingPhase: Float = 0f
    private set
  var squashX: Float = 1f
    private set
  var squashY: Float = 1f
    private set

  var score: Int = 0
    private set
  var runShards: Int = 0
    private set
  var streak: Int = 0
    private set
  var nearMisses: Int = 0
    private set

  var hasShield: Boolean = false
    private set
  var slowMoTimer: Float = 0f
    private set
  var invulnTimer: Float = 0f
    private set
  var speedMultiplier: Float = 1f
    private set

  var scrollDistance: Float = 0f
    private set
  var elapsedTime: Float = 0f
    private set
  var shakeStrength: Float = 0f
    private set
  var flashAlpha: Float = 0f
    private set
  var flashColor: Color = Color.White
    private set
  var shieldGlowPulse: Float = 0f
    private set

  val pipes: MutableList<PipeGate> = mutableListOf()
  val pickups: MutableList<PickupOrb> = mutableListOf()
  val particles: MutableList<Particle> = mutableListOf()
  val shockwaves: MutableList<Shockwave> = mutableListOf()
  val trail: MutableList<TrailPoint> = mutableListOf()
  val callouts: MutableList<FloatingCallout> = mutableListOf()
  val stars: List<StarDot> = buildList {
    val rng = Random(4207)
    repeat(48) {
      add(
        StarDot(
          xNorm = rng.nextFloat(),
          yNorm = rng.nextFloat() * 0.68f,
          sizeDp = 1.2f + rng.nextFloat() * 2.4f,
          speed = 0.012f + rng.nextFloat() * 0.045f,
          twinklePhase = rng.nextFloat() * (2f * PI.toFloat()),
          alpha = 0.28f + rng.nextFloat() * 0.62f,
        ),
      )
    }
  }

  private var nextEntityId: Long = 1L
  private var trailEmitTimer: Float = 0f
  private var menuFlapCooldown: Float = 0f
  private var pipesSincePowerUp: Int = 0
  private var lastGapCenterY: Float = worldHeight * 0.44f
  private val rng = Random.Default

  fun setViewportAspect(aspectWidthOverHeight: Float) {
    val safeAspect = aspectWidthOverHeight.coerceIn(0.42f, 2.2f)
    worldWidth = worldHeight * safeAspect
    birdX = min(worldWidth * 0.27f, 235f)
  }

  fun setGameMode(newMode: GameMode) {
    mode = newMode
  }

  fun returnToMenu() {
    phase = GamePhase.MENU
    clearRunEntities()
    birdY = worldHeight * 0.42f
    birdVelocityY = 0f
    birdPitchDeg = 0f
    hasShield = false
    slowMoTimer = 0f
    invulnTimer = 0f
    score = 0
    runShards = 0
    streak = 0
    nearMisses = 0
  }

  fun prepareReady() {
    phase = GamePhase.READY
    clearRunEntities()
    score = 0
    runShards = 0
    streak = 0
    nearMisses = 0
    hasShield = false
    slowMoTimer = 0f
    invulnTimer = 0f
    speedMultiplier = 1f
    birdX = min(worldWidth * 0.27f, 235f)
    birdY = worldHeight * 0.43f
    birdVelocityY = 0f
    birdPitchDeg = 0f
    squashX = 1f
    squashY = 1f
    lastGapCenterY = worldHeight * 0.44f
    pipesSincePowerUp = 0
  }

  fun startPlayingWithFlap() {
    if (phase == GamePhase.READY) {
      phase = GamePhase.PLAYING
      spawnInitialPipes()
      performFlap()
    }
  }

  fun flap() {
    when (phase) {
      GamePhase.READY -> startPlayingWithFlap()
      GamePhase.PLAYING -> performFlap()
      else -> Unit
    }
  }

  fun togglePause() {
    phase = when (phase) {
      GamePhase.PLAYING -> GamePhase.PAUSED
      GamePhase.PAUSED -> GamePhase.PLAYING
      else -> phase
    }
  }

  fun step(rawDeltaSec: Float) {
    val dt = rawDeltaSec.coerceIn(0f, 0.045f)
    elapsedTime += dt
    shakeStrength = (shakeStrength - dt * 42f).coerceAtLeast(0f)
    flashAlpha = (flashAlpha - dt * 3.1f).coerceAtLeast(0f)
    shieldGlowPulse += dt * 4.5f

    // Recover squash & stretch smoothly
    squashX += (1f - squashX) * min(1f, dt * 14f)
    squashY += (1f - squashY) * min(1f, dt * 14f)

    if (phase == GamePhase.PAUSED) return

    val timeScale = if (slowMoTimer > 0f && phase == GamePhase.PLAYING) {
      slowMoTimer = (slowMoTimer - dt).coerceAtLeast(0f)
      0.62f
    } else {
      1f
    }

    if (invulnTimer > 0f) {
      invulnTimer = (invulnTimer - dt).coerceAtLeast(0f)
    }

    val scaledDt = dt * timeScale

    when (phase) {
      GamePhase.MENU -> stepMenuAutopilot(dt)
      GamePhase.READY -> stepReadyHover(dt)
      GamePhase.PLAYING -> stepPlaying(scaledDt, dt)
      GamePhase.GAME_OVER -> stepGameOverParticles(dt)
      GamePhase.PAUSED -> Unit
    }

    updateParticlesAndFx(dt)
  }

  private fun stepMenuAutopilot(dt: Float) {
    val ambientSpeed = mode.baseSpeed * 0.58f
    scrollDistance += ambientSpeed * dt
    wingPhase += dt * 10f

    // Gently float along a sine wave with occasional celebratory auto-flaps
    val targetY = worldHeight * 0.41f + sin(elapsedTime * 1.45f) * 62f
    val diff = targetY - birdY
    birdVelocityY += diff * 8f * dt
    birdVelocityY *= 0.90f
    birdY = (birdY + birdVelocityY * dt).coerceIn(130f, groundY - 120f)
    birdPitchDeg = (birdVelocityY * 0.055f).coerceIn(-18f, 20f)

    menuFlapCooldown -= dt
    if (menuFlapCooldown <= 0f && birdVelocityY < -10f) {
      emitTrail(dt, ambientSpeed)
      menuFlapCooldown = 0.02f
    } else {
      emitTrail(dt, ambientSpeed)
    }
  }

  private fun stepReadyHover(dt: Float) {
    val ambientSpeed = mode.baseSpeed * 0.65f
    scrollDistance += ambientSpeed * dt
    wingPhase += dt * 11f
    birdY = worldHeight * 0.43f + sin(elapsedTime * 3.1f) * 18f
    birdVelocityY = cos(elapsedTime * 3.1f) * 35f
    birdPitchDeg = (birdVelocityY * 0.09f).coerceIn(-12f, 12f)
    emitTrail(dt, ambientSpeed)
  }

  private fun stepPlaying(scaledDt: Float, realDt: Float) {
    val currentSpeed = min(
      mode.maxSpeed,
      mode.baseSpeed + score * mode.speedRampPerGate,
    )
    speedMultiplier = currentSpeed / mode.baseSpeed
    scrollDistance += currentSpeed * scaledDt

    // Bird physics
    birdVelocityY += mode.gravity * scaledDt
    birdVelocityY = birdVelocityY.coerceAtMost(980f)
    birdY += birdVelocityY * scaledDt

    // Pitch rotates sharply upward on flap, dips gracefully downward during fall
    val targetPitch = ((birdVelocityY + 120f) / 11f).coerceIn(-28f, 76f)
    birdPitchDeg += (targetPitch - birdPitchDeg) * min(1f, realDt * 14f)
    wingPhase += realDt * if (birdVelocityY < 0f) 22f else 9f

    emitTrail(realDt, currentSpeed)

    // Keep bird above ceiling softly (bonk instead of unfair instant ceiling death)
    val ceilingY = birdVisualRadius + 10f
    if (birdY < ceilingY) {
      birdY = ceilingY
      if (birdVelocityY < 0f) birdVelocityY = 40f
    }

    // Move & maintain pipes
    val spawnDist = min(worldWidth, 680f) * mode.spawnDistanceRatio
    val iterator = pipes.iterator()
    while (iterator.hasNext()) {
      val pipe = iterator.next()
      pipe.x -= currentSpeed * scaledDt
      if (pipe.isMoving) {
        pipe.gapCenterY = pipe.baseGapCenterY + sin(elapsedTime * pipe.moveSpeed + pipe.movePhase) * pipe.moveAmplitude
        val minCenter = pipe.gapHeight * 0.5f + 85f
        val maxCenter = groundY - pipe.gapHeight * 0.5f - 75f
        pipe.gapCenterY = pipe.gapCenterY.coerceIn(minCenter, maxCenter)
      }
      if (pipe.passFlash > 0f) {
        pipe.passFlash = (pipe.passFlash - realDt * 2.8f).coerceAtLeast(0f)
      }

      // Check score passing
      if (!pipe.passed && pipe.x + pipe.width < birdX - birdHitRadius) {
        pipe.passed = true
        pipe.passFlash = 1f
        score += 1
        streak += 1
        spawnScoreBurst(birdX + 18f, birdY, arena.pipePrimary)
        callouts.add(
          FloatingCallout(
            x = birdX + 10f,
            y = birdY - 38f,
            vy = -78f,
            text = if (streak >= 5 && streak % 5 == 0) "STREAK x$streak!" else "+1",
            color = if (streak >= 5 && streak % 5 == 0) NeonAmber else arena.pipePrimary,
            life = 0.72f,
            maxLife = 0.72f,
            scale = if (streak >= 5 && streak % 5 == 0) 1.25f else 1f,
          ),
        )
        onEvent(EngineEvent.GateScored(score, streak))

        // Near-miss bonus if bird cleared close to either lip
        val topLip = pipe.gapCenterY - pipe.gapHeight * 0.5f
        val botLip = pipe.gapCenterY + pipe.gapHeight * 0.5f
        val distTop = birdY - birdHitRadius - topLip
        val distBot = botLip - (birdY + birdHitRadius)
        if (!pipe.nearMissAwarded && (distTop in 0f..26f || distBot in 0f..26f)) {
          pipe.nearMissAwarded = true
          nearMisses += 1
          runShards += 1
          callouts.add(
            FloatingCallout(
              x = birdX,
              y = birdY - 64f,
              vy = -96f,
              text = "NEAR MISS +1◆",
              color = ShardGold,
              life = 0.92f,
              maxLife = 0.92f,
              scale = 1.08f,
            ),
          )
          onEvent(EngineEvent.NearMiss)
        }
      }

      if (pipe.x + pipe.width < -60f) {
        iterator.remove()
      }
    }

    val rightmostX = pipes.maxOfOrNull { it.x } ?: birdX
    if (rightmostX < worldWidth + spawnDist * 0.6f) {
      spawnPipe(rightmostX + spawnDist)
    }

    // Update & check pickup orbs
    val pickupIter = pickups.iterator()
    while (pickupIter.hasNext()) {
      val orb = pickupIter.next()
      orb.x -= currentSpeed * scaledDt
      orb.y = orb.baseY + sin(elapsedTime * 3.8f + orb.phase) * 11f

      if (!orb.collected) {
        val dx = orb.x - birdX
        val dy = orb.y - birdY
        val hitDist = orb.radius + birdVisualRadius + 6f
        if (dx * dx + dy * dy <= hitDist * hitDist) {
          orb.collected = true
          handlePickup(orb)
        }
      }
      if (orb.collected || orb.x < -50f) {
        pickupIter.remove()
      }
    }

    // Ground collision
    if (birdY + birdHitRadius >= groundY) {
      birdY = groundY - birdHitRadius
      if (hasShield) {
        consumeShield(bounceY = groundY - 90f)
        birdVelocityY = mode.flapImpulse * 0.85f
      } else {
        triggerCrash()
        return
      }
    }

    // Pipe collisions
    if (invulnTimer <= 0f) {
      for (pipe in pipes) {
        val inXRange = birdX + birdHitRadius > pipe.x && birdX - birdHitRadius < pipe.x + pipe.width
        if (!inXRange) continue
        val topLip = pipe.gapCenterY - pipe.gapHeight * 0.5f
        val botLip = pipe.gapCenterY + pipe.gapHeight * 0.5f
        val hitTop = birdY - birdHitRadius < topLip
        val hitBot = birdY + birdHitRadius > botLip
        if (hitTop || hitBot) {
          if (hasShield) {
            consumeShield(bounceY = pipe.gapCenterY)
            birdVelocityY = if (hitTop) 140f else -220f
          } else {
            triggerCrash()
          }
          return
        }
      }
    }
  }

  private fun stepGameOverParticles(dt: Float) {
    // Bird gently settles onto ground if it crashed mid-air
    if (birdY + birdVisualRadius < groundY) {
      birdVelocityY += 1500f * dt
      birdY = min(groundY - birdVisualRadius, birdY + birdVelocityY * dt)
      birdPitchDeg = min(90f, birdPitchDeg + 220f * dt)
    }
  }

  private fun performFlap() {
    birdVelocityY = mode.flapImpulse
    squashX = 0.84f
    squashY = 1.22f
    wingPhase = 0f

    // Flap thruster sparks & micro shockwave
    shockwaves.add(
      Shockwave(
        x = birdX - 8f,
        y = birdY + 10f,
        radius = 6f,
        maxRadius = 46f,
        life = 0.28f,
        maxLife = 0.28f,
        color = skin.primary.copy(alpha = 0.85f),
      ),
    )
    repeat(8) {
      val angle = PI.toFloat() * 0.65f + rng.nextFloat() * PI.toFloat() * 0.7f
      val speed = 70f + rng.nextFloat() * 140f
      particles.add(
        Particle(
          x = birdX - 6f + (rng.nextFloat() - 0.5f) * 14f,
          y = birdY + 12f,
          vx = cos(angle) * speed - 60f,
          vy = abs(sin(angle)) * speed + 40f,
          size = 2.8f + rng.nextFloat() * 3.8f,
          life = 0.28f + rng.nextFloat() * 0.22f,
          maxLife = 0.50f,
          color = if (rng.nextBoolean()) skin.primary else skin.secondary,
          gravityScale = 0.15f,
        ),
      )
    }
    onEvent(EngineEvent.Flapped)
  }

  private fun handlePickup(orb: PickupOrb) {
    val color = when (orb.type) {
      PickupType.SHARD -> ShardGold
      PickupType.SHIELD -> ShieldGold
      PickupType.SLOW_MO -> SlowMoBlue
    }
    shockwaves.add(
      Shockwave(
        x = orb.x,
        y = orb.y,
        radius = 10f,
        maxRadius = 68f,
        life = 0.36f,
        maxLife = 0.36f,
        color = color,
      ),
    )
    repeat(14) {
      val angle = rng.nextFloat() * 2f * PI.toFloat()
      val speed = 90f + rng.nextFloat() * 180f
      particles.add(
        Particle(
          x = orb.x,
          y = orb.y,
          vx = cos(angle) * speed,
          vy = sin(angle) * speed,
          size = 3f + rng.nextFloat() * 4f,
          life = 0.35f + rng.nextFloat() * 0.25f,
          maxLife = 0.6f,
          color = color,
          gravityScale = 0.1f,
        ),
      )
    }

    when (orb.type) {
      PickupType.SHARD -> {
        runShards += 1
        callouts.add(
          FloatingCallout(orb.x, orb.y - 18f, -80f, "+1 ◆", ShardGold, 0.7f, 0.7f, 1.05f),
        )
        onEvent(EngineEvent.ShardCollected)
      }
      PickupType.SHIELD -> {
        hasShield = true
        flashColor = ShieldGold
        flashAlpha = 0.20f
        callouts.add(
          FloatingCallout(orb.x, orb.y - 20f, -85f, "SHIELD!", ShieldGold, 0.85f, 0.85f, 1.15f),
        )
        onEvent(EngineEvent.ShieldCollected)
      }
      PickupType.SLOW_MO -> {
        slowMoTimer = 5.5f
        flashColor = SlowMoBlue
        flashAlpha = 0.22f
        callouts.add(
          FloatingCallout(orb.x, orb.y - 20f, -85f, "SLOW-MO!", SlowMoBlue, 0.9f, 0.9f, 1.15f),
        )
        onEvent(EngineEvent.SlowMoCollected)
      }
    }
  }

  private fun consumeShield(bounceY: Float) {
    hasShield = false
    invulnTimer = 0.75f
    birdY = bounceY
    shakeStrength = 14f
    flashColor = ShieldGold
    flashAlpha = 0.42f
    shockwaves.add(
      Shockwave(birdX, birdY, 16f, 125f, 0.42f, 0.42f, ShieldGold),
    )
    repeat(22) {
      val angle = rng.nextFloat() * 2f * PI.toFloat()
      val speed = 130f + rng.nextFloat() * 280f
      particles.add(
        Particle(
          x = birdX,
          y = birdY,
          vx = cos(angle) * speed,
          vy = sin(angle) * speed,
          size = 3.5f + rng.nextFloat() * 5.2f,
          life = 0.42f + rng.nextFloat() * 0.28f,
          maxLife = 0.70f,
          color = if (rng.nextBoolean()) ShieldGold else Color.White,
          gravityScale = 0.35f,
        ),
      )
    }
    callouts.add(
      FloatingCallout(birdX, birdY - 34f, -86f, "SHIELD BREAK", ShieldGold, 0.82f, 0.82f, 1.05f),
    )
    onEvent(EngineEvent.ShieldBroken)
  }

  private fun triggerCrash() {
    phase = GamePhase.GAME_OVER
    shakeStrength = 24f
    flashColor = NeonCoral
    flashAlpha = 0.55f
    shockwaves.add(Shockwave(birdX, birdY, 14f, 145f, 0.48f, 0.48f, skin.secondary))
    shockwaves.add(Shockwave(birdX, birdY, 8f, 100f, 0.35f, 0.35f, Color.White))
    repeat(34) {
      val angle = rng.nextFloat() * 2f * PI.toFloat()
      val speed = 90f + rng.nextFloat() * 380f
      particles.add(
        Particle(
          x = birdX,
          y = birdY,
          vx = cos(angle) * speed,
          vy = sin(angle) * speed - 60f,
          size = 3.2f + rng.nextFloat() * 6.0f,
          life = 0.45f + rng.nextFloat() * 0.55f,
          maxLife = 1.0f,
          color = when (it % 3) {
            0 -> skin.primary
            1 -> skin.secondary
            else -> Color.White
          },
          gravityScale = 0.55f,
        ),
      )
    }
    onEvent(EngineEvent.Crashed(score, runShards, nearMisses))
  }

  private fun spawnInitialPipes() {
    val startX = worldWidth + 130f
    val spacing = min(worldWidth, 680f) * mode.spawnDistanceRatio
    spawnPipe(startX)
    spawnPipe(startX + spacing)
  }

  private fun spawnPipe(xPos: Float) {
    val gapRatioNow = (mode.gapRatio - score * 0.0014f).coerceAtLeast(mode.minGapRatio)
    val gapHeight = worldHeight * gapRatioNow
    val marginTop = gapHeight * 0.5f + 92f
    val marginBottom = groundY - gapHeight * 0.5f - 82f

    // Smooth step variance so consecutive gaps are always fair & reachable
    val maxDelta = worldHeight * 0.24f
    val rawCenter = lastGapCenterY + (rng.nextFloat() * 2f - 1f) * maxDelta
    val gapCenterY = rawCenter.coerceIn(marginTop, marginBottom)
    lastGapCenterY = gapCenterY

    val isMoving = score >= mode.movingGateStartScore && rng.nextFloat() < mode.movingGateChance
    val moveAmp = if (isMoving) worldHeight * mode.movingGateAmpRatio else 0f
    val moveSpeed = if (isMoving) 1.35f + rng.nextFloat() * 0.9f else 0f

    pipes.add(
      PipeGate(
        id = nextEntityId++,
        x = xPos,
        baseGapCenterY = gapCenterY,
        gapCenterY = gapCenterY,
        gapHeight = gapHeight,
        width = pipeWidth,
        isMoving = isMoving,
        moveAmplitude = moveAmp,
        moveSpeed = moveSpeed,
        movePhase = rng.nextFloat() * 2f * PI.toFloat(),
      ),
    )

    // Spawn a pickup orb either inside the gate gap or right after it
    pipesSincePowerUp += 1
    val spawnInGap = rng.nextFloat() < 0.72f
    if (spawnInGap) {
      val pickupType = when {
        pipesSincePowerUp >= 9 && !hasShield && rng.nextFloat() < 0.48f -> {
          pipesSincePowerUp = 0
          PickupType.SHIELD
        }
        pipesSincePowerUp >= 7 && score >= 5 && slowMoTimer <= 0f && rng.nextFloat() < 0.36f -> {
          pipesSincePowerUp = 0
          PickupType.SLOW_MO
        }
        else -> PickupType.SHARD
      }
      val offsetY = if (pickupType == PickupType.SHARD) {
        (rng.nextFloat() * 2f - 1f) * (gapHeight * 0.22f)
      } else {
        0f
      }
      pickups.add(
        PickupOrb(
          id = nextEntityId++,
          x = xPos + pipeWidth * 0.5f,
          baseY = (gapCenterY + offsetY).coerceIn(110f, groundY - 90f),
          y = gapCenterY + offsetY,
          type = pickupType,
          radius = if (pickupType == PickupType.SHARD) 15f else 19f,
          phase = rng.nextFloat() * 2f * PI.toFloat(),
        ),
      )
    }
  }

  private fun spawnScoreBurst(x: Float, y: Float, color: Color) {
    repeat(10) {
      val angle = (rng.nextFloat() * 2f - 1f) * PI.toFloat() * 0.5f
      val speed = 65f + rng.nextFloat() * 145f
      particles.add(
        Particle(
          x = x,
          y = y,
          vx = cos(angle) * speed,
          vy = sin(angle) * speed - 30f,
          size = 2.6f + rng.nextFloat() * 3.4f,
          life = 0.30f + rng.nextFloat() * 0.22f,
          maxLife = 0.52f,
          color = if (it % 2 == 0) color else NeonCyan,
          gravityScale = 0.1f,
        ),
      )
    }
  }

  private fun emitTrail(dt: Float, scrollSpeed: Float) {
    trailEmitTimer += dt
    if (trailEmitTimer >= 0.022f) {
      trailEmitTimer = 0f
      trail.add(TrailPoint(birdX - 16f, birdY, life = 0.32f, maxLife = 0.32f))
    }
    val iter = trail.iterator()
    while (iter.hasNext()) {
      val tp = iter.next()
      tp.x -= scrollSpeed * dt * 0.85f
      tp.life -= dt
      if (tp.life <= 0f) iter.remove()
    }
  }

  private fun updateParticlesAndFx(dt: Float) {
    val pIter = particles.iterator()
    while (pIter.hasNext()) {
      val p = pIter.next()
      p.vy += 620f * p.gravityScale * dt
      p.x += p.vx * dt
      p.y += p.vy * dt
      p.life -= dt
      if (p.life <= 0f) pIter.remove()
    }

    val sIter = shockwaves.iterator()
    while (sIter.hasNext()) {
      val s = sIter.next()
      s.life -= dt
      val progress = 1f - (s.life / s.maxLife).coerceIn(0f, 1f)
      s.radius = s.maxRadius * (0.15f + 0.85f * (1f - (1f - progress) * (1f - progress)))
      if (s.life <= 0f) sIter.remove()
    }

    val cIter = callouts.iterator()
    while (cIter.hasNext()) {
      val c = cIter.next()
      c.y += c.vy * dt
      c.vy *= 0.94f
      c.life -= dt
      if (c.life <= 0f) cIter.remove()
    }
  }

  private fun clearRunEntities() {
    pipes.clear()
    pickups.clear()
    particles.clear()
    shockwaves.clear()
    trail.clear()
    callouts.clear()
    shakeStrength = 0f
    flashAlpha = 0f
  }
}
