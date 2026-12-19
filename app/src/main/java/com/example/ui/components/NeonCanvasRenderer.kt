package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.game.NeonFlapEngine
import com.example.model.ArenaPalette
import com.example.model.BirdShape
import com.example.model.BirdSkin
import com.example.model.PickupOrb
import com.example.model.PickupType
import com.example.model.PipeGate
import com.example.ui.theme.ShardGold
import com.example.ui.theme.ShieldGold
import com.example.ui.theme.SlowMoBlue
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private val FAR_CITY_PROFILE = floatArrayOf(0.11f, 0.19f, 0.14f, 0.25f, 0.18f, 0.29f, 0.15f, 0.22f, 0.12f, 0.27f, 0.17f, 0.21f)
private val NEAR_CITY_PROFILE = floatArrayOf(0.07f, 0.12f, 0.09f, 0.16f, 0.08f, 0.14f, 0.11f, 0.18f, 0.09f, 0.13f, 0.06f, 0.15f)

@Composable
fun NeonGameCanvas(
  engine: NeonFlapEngine,
  frameTick: Long,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val orbitronTypeface = remember(context) {
    ResourcesCompat.getFont(context, R.font.orbitron) ?: Typeface.DEFAULT_BOLD
  }
  val calloutPaint = remember(orbitronTypeface) {
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      typeface = orbitronTypeface
      textAlign = Paint.Align.CENTER
      isFakeBoldText = true
    }
  }

  Canvas(modifier = modifier.fillMaxSize()) {
    // Reading frameTick forces 60fps redraw synced to engine.step()
    @Suppress("UNUSED_EXPRESSION")
    frameTick

    if (size.width <= 1f || size.height <= 1f) return@Canvas
    val aspect = size.width / size.height
    engine.setViewportAspect(aspect)

    val unitScale = size.height / engine.worldHeight
    val worldW = engine.worldWidth
    val worldH = engine.worldHeight
    val groundY = engine.groundY
    val palette = engine.arena

    val shakeX = if (engine.shakeStrength > 0.2f) {
      sin(engine.elapsedTime * 71f) * engine.shakeStrength * unitScale * 0.45f
    } else 0f
    val shakeY = if (engine.shakeStrength > 0.2f) {
      cos(engine.elapsedTime * 89f) * engine.shakeStrength * unitScale * 0.45f
    } else 0f

    translate(left = shakeX, top = shakeY) {
      // 1. Sky gradient + drifting starfield
      drawSky(palette, engine, size.width, size.height, groundY * unitScale)

      // 2. Retro synthwave sun with scanlines
      drawSynthSun(palette, size.width, groundY * unitScale, engine.elapsedTime)

      // 3. Parallax neon city silhouettes
      drawCityLayer(
        heights = FAR_CITY_PROFILE,
        canvasW = size.width,
        groundPx = groundY * unitScale,
        scrollPx = engine.scrollDistance * unitScale * 0.14f,
        bodyColor = palette.cityFar,
        windowColor = palette.cityWindow.copy(alpha = 0.20f),
        unitScale = unitScale,
        drawWindows = false,
      )
      drawCityLayer(
        heights = NEAR_CITY_PROFILE,
        canvasW = size.width,
        groundPx = groundY * unitScale,
        scrollPx = engine.scrollDistance * unitScale * 0.30f,
        bodyColor = palette.cityNear,
        windowColor = palette.cityWindow.copy(alpha = 0.35f),
        unitScale = unitScale,
        drawWindows = true,
      )

      // 4. Slow-mo atmospheric wash
      if (engine.slowMoTimer > 0f) {
        drawRect(
          color = SlowMoBlue.copy(alpha = 0.11f + 0.05f * sin(engine.elapsedTime * 6f)),
          size = size,
        )
      }

      // 5. Laser gates
      for (pipe in engine.pipes) {
        drawPipeGate(pipe, palette, unitScale, groundY, engine.elapsedTime)
      }

      // 6. Pickups (Shards, Shield, Slow-Mo)
      for (orb in engine.pickups) {
        drawPickupOrb(orb, unitScale, engine.elapsedTime)
      }

      // 7. Ribbon trail
      drawTrail(engine, unitScale)

      // 8. Shockwaves
      for (sw in engine.shockwaves) {
        val alpha = (sw.life / sw.maxLife).coerceIn(0f, 1f)
        drawCircle(
          color = sw.color.copy(alpha = alpha * 0.72f),
          radius = sw.radius * unitScale,
          center = Offset(sw.x * unitScale, sw.y * unitScale),
          style = Stroke(width = (3.5f * alpha + 1f) * unitScale),
        )
      }

      // 9. Cyber-bird avatar + shield bubble
      drawCyberBird(
        skin = engine.skin,
        centerX = engine.birdX * unitScale,
        centerY = engine.birdY * unitScale,
        radius = engine.birdVisualRadius * unitScale,
        pitchDeg = engine.birdPitchDeg,
        wingPhase = engine.wingPhase,
        squashX = engine.squashX,
        squashY = engine.squashY,
        hasShield = engine.hasShield,
        invulnFlash = engine.invulnTimer > 0f && ((engine.elapsedTime * 22f).toInt() % 2 == 0),
        pulsePhase = engine.shieldGlowPulse,
      )

      // 10. Particles
      for (p in engine.particles) {
        val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
        val px = p.x * unitScale
        val py = p.y * unitScale
        val r = p.size * unitScale * (0.4f + 0.6f * alpha)
        drawCircle(
          color = p.color.copy(alpha = alpha * 0.35f),
          radius = r * 2.1f,
          center = Offset(px, py),
        )
        drawCircle(
          color = p.color.copy(alpha = alpha),
          radius = r,
          center = Offset(px, py),
        )
      }

      // 11. Scrolling perspective neon laser ground grid
      drawPerspectiveGround(
        palette = palette,
        canvasW = size.width,
        canvasH = size.height,
        groundPx = groundY * unitScale,
        scrollDist = engine.scrollDistance,
        worldW = worldW,
        unitScale = unitScale,
      )

      // 12. Floating score/combo/near-miss callouts
      for (callout in engine.callouts) {
        val alpha = (callout.life / callout.maxLife).coerceIn(0f, 1f)
        calloutPaint.textSize = (20f * callout.scale * unitScale).coerceAtLeast(18f)
        calloutPaint.color = callout.color.copy(alpha = alpha).toArgb()
        calloutPaint.setShadowLayer(
          10f * unitScale,
          0f,
          0f,
          callout.color.copy(alpha = alpha * 0.9f).toArgb(),
        )
        drawContext.canvas.nativeCanvas.drawText(
          callout.text,
          callout.x * unitScale,
          callout.y * unitScale,
          calloutPaint,
        )
      }
      calloutPaint.clearShadowLayer()
    }

    // 13. Full-screen impact/power-up flash
    if (engine.flashAlpha > 0.01f) {
      drawRect(
        color = engine.flashColor.copy(alpha = engine.flashAlpha.coerceIn(0f, 0.7f)),
        size = size,
      )
    }

    // Suppress unused warning
    @Suppress("UNUSED_VARIABLE")
    val unusedH = worldH
  }
}

private fun DrawScope.drawSky(
  palette: ArenaPalette,
  engine: NeonFlapEngine,
  canvasW: Float,
  canvasH: Float,
  groundPx: Float,
) {
  drawRect(
    brush = Brush.verticalGradient(
      colors = listOf(palette.skyTop, palette.skyMid, palette.skyBottom),
      startY = 0f,
      endY = groundPx,
    ),
    size = Size(canvasW, canvasH),
  )

  // Subtle horizon bloom
  drawRect(
    brush = Brush.verticalGradient(
      colors = listOf(Color.Transparent, palette.horizonGlow.copy(alpha = 0.24f)),
      startY = groundPx * 0.62f,
      endY = groundPx,
    ),
    topLeft = Offset(0f, groundPx * 0.62f),
    size = Size(canvasW, groundPx * 0.38f),
  )

  // Twinkling starfield
  val drift = engine.scrollDistance * 0.00018f
  for (star in engine.stars) {
    val sx = (((star.xNorm - drift * star.speed * 10f) % 1f) + 1f) % 1f * canvasW
    val sy = star.yNorm * groundPx
    val twinkle = 0.55f + 0.45f * sin(engine.elapsedTime * 2.2f + star.twinklePhase)
    val a = (star.alpha * twinkle).coerceIn(0.08f, 0.95f)
    val r = star.sizeDp * density * 0.65f
    drawCircle(
      color = Color.White.copy(alpha = a),
      radius = r,
      center = Offset(sx, sy),
    )
  }
}

private fun DrawScope.drawSynthSun(
  palette: ArenaPalette,
  canvasW: Float,
  groundPx: Float,
  time: Float,
) {
  val sunRadius = min(canvasW, groundPx) * 0.23f
  val center = Offset(canvasW * 0.5f, groundPx * 0.72f)

  // Outer atmospheric halo
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(
        palette.sunBottom.copy(alpha = 0.28f + 0.04f * sin(time * 1.4f)),
        Color.Transparent,
      ),
      center = center,
      radius = sunRadius * 2.15f,
    ),
    radius = sunRadius * 2.15f,
    center = center,
  )

  // Main solar disc
  drawCircle(
    brush = Brush.verticalGradient(
      colors = listOf(palette.sunTop, palette.sunBottom),
      startY = center.y - sunRadius,
      endY = center.y + sunRadius,
    ),
    radius = sunRadius,
    center = center,
  )

  // Iconic horizontal scanline cutouts across lower half
  val bandCount = 6
  for (i in 0 until bandCount) {
    val frac = i.toFloat() / bandCount
    val y = center.y + sunRadius * (0.08f + frac * 0.85f)
    val h = sunRadius * (0.025f + frac * 0.055f)
    drawRect(
      color = palette.skyBottom.copy(alpha = 0.92f),
      topLeft = Offset(center.x - sunRadius - 4f, y),
      size = Size((sunRadius + 4f) * 2f, h),
    )
  }
}

private fun DrawScope.drawCityLayer(
  heights: FloatArray,
  canvasW: Float,
  groundPx: Float,
  scrollPx: Float,
  bodyColor: Color,
  windowColor: Color,
  unitScale: Float,
  drawWindows: Boolean,
) {
  val segWidth = max(62f * unitScale, canvasW / 8.5f)
  val offset = ((scrollPx % segWidth) + segWidth) % segWidth
  val startIdx = (scrollPx / segWidth).toInt()
  val count = (canvasW / segWidth).toInt() + 3

  for (i in -1 until count) {
    val profileIdx = (((startIdx + i) % heights.size) + heights.size) % heights.size
    val h = heights[profileIdx] * groundPx * 1.32f
    val x = i * segWidth - offset
    val top = groundPx - h

    drawRect(
      color = bodyColor,
      topLeft = Offset(x, top),
      size = Size(segWidth + 1.5f, h + 2f),
    )

    if (drawWindows) {
      drawLine(
        color = windowColor.copy(alpha = 0.4f),
        start = Offset(x, top),
        end = Offset(x + segWidth, top),
        strokeWidth = 1.6f * unitScale,
      )
      val cols = 3
      val rows = ((h / (18f * unitScale)).toInt()).coerceIn(1, 7)
      val padX = segWidth * 0.18f
      val cellW = (segWidth - padX * 2f) / (cols * 2f - 1f)
      for (r in 0 until rows) {
        val wy = top + 10f * unitScale + r * 16f * unitScale
        if (wy > groundPx - 12f * unitScale) break
        for (c in 0 until cols) {
          if ((profileIdx * 7 + r * 3 + c * 5) % 4 == 0) continue
          val wx = x + padX + c * cellW * 2f
          drawRect(
            color = windowColor,
            topLeft = Offset(wx, wy),
            size = Size(cellW, 5.5f * unitScale),
          )
        }
      }
    }
  }
}

private fun DrawScope.drawPerspectiveGround(
  palette: ArenaPalette,
  canvasW: Float,
  canvasH: Float,
  groundPx: Float,
  scrollDist: Float,
  worldW: Float,
  unitScale: Float,
) {
  val floorH = canvasH - groundPx
  drawRect(
    color = palette.groundFill,
    topLeft = Offset(0f, groundPx),
    size = Size(canvasW, floorH + 4f),
  )

  // Glowing horizon bar
  drawLine(
    color = palette.gridLine.copy(alpha = 0.35f),
    start = Offset(0f, groundPx),
    end = Offset(canvasW, groundPx),
    strokeWidth = 10f * unitScale,
  )
  drawLine(
    color = palette.gridLine,
    start = Offset(0f, groundPx),
    end = Offset(canvasW, groundPx),
    strokeWidth = 2.6f * unitScale,
  )

  // Horizontal perspective lines
  val hLines = 6
  for (i in 1..hLines) {
    val t = i.toFloat() / hLines
    val persp = t * t
    val y = groundPx + persp * floorH
    drawLine(
      color = palette.gridLine.copy(alpha = 0.18f + 0.42f * t),
      start = Offset(0f, y),
      end = Offset(canvasW, y),
      strokeWidth = (1.1f + 1.0f * t) * unitScale,
    )
  }

  // Scrolling slanted vertical grid rails
  val laneSpacing = 88f
  val scrollOffset = ((scrollDist % laneSpacing) + laneSpacing) % laneSpacing
  val centerX = canvasW * 0.5f
  val lanes = ((worldW / laneSpacing).toInt() + 6)
  for (i in -lanes / 2..lanes / 2) {
    val topX = centerX + (i * laneSpacing - scrollOffset) * unitScale * 0.58f
    val bottomX = centerX + (i * laneSpacing - scrollOffset) * unitScale * 1.65f
    drawLine(
      color = palette.gridLine.copy(alpha = 0.42f),
      start = Offset(topX, groundPx),
      end = Offset(bottomX, canvasH + 6f),
      strokeWidth = 1.4f * unitScale,
    )
  }
}

private fun DrawScope.drawPipeGate(
  pipe: PipeGate,
  palette: ArenaPalette,
  unitScale: Float,
  groundWorldY: Float,
  time: Float,
) {
  val x = pipe.x * unitScale
  val w = pipe.width * unitScale
  val topBottom = (pipe.gapCenterY - pipe.gapHeight * 0.5f) * unitScale
  val botTop = (pipe.gapCenterY + pipe.gapHeight * 0.5f) * unitScale
  val groundPx = groundWorldY * unitScale

  val rimColor = if (pipe.passFlash > 0.05f) {
    Color.White
  } else if (pipe.isMoving) {
    palette.pipeSecondary
  } else {
    palette.pipePrimary
  }

  val glowAlpha = (0.34f + pipe.passFlash * 0.4f).coerceIn(0f, 0.85f)

  // Draw top column
  if (topBottom > 0f) {
    drawEnergyColumn(
      x = x,
      y = -12f,
      w = w,
      h = topBottom + 12f,
      capAtBottom = true,
      palette = palette,
      rimColor = rimColor,
      glowAlpha = glowAlpha,
      unitScale = unitScale,
      time = time,
      isMoving = pipe.isMoving,
    )
  }

  // Draw bottom column
  if (botTop < groundPx) {
    drawEnergyColumn(
      x = x,
      y = botTop,
      w = w,
      h = groundPx - botTop,
      capAtBottom = false,
      palette = palette,
      rimColor = rimColor,
      glowAlpha = glowAlpha,
      unitScale = unitScale,
      time = time,
      isMoving = pipe.isMoving,
    )
  }
}

private fun DrawScope.drawEnergyColumn(
  x: Float,
  y: Float,
  w: Float,
  h: Float,
  capAtBottom: Boolean,
  palette: ArenaPalette,
  rimColor: Color,
  glowAlpha: Float,
  unitScale: Float,
  time: Float,
  isMoving: Boolean,
) {
  // Translucent neon body gradient
  drawRect(
    brush = Brush.horizontalGradient(
      colors = listOf(
        rimColor.copy(alpha = 0.34f),
        palette.pipeFill,
        palette.pipeFill,
        rimColor.copy(alpha = 0.28f),
      ),
      startX = x,
      endX = x + w,
    ),
    topLeft = Offset(x, y),
    size = Size(w, h),
  )

  // Inner subtle core energy beam
  val pulse = 0.20f + 0.10f * sin(time * 4.5f)
  drawRect(
    color = rimColor.copy(alpha = pulse),
    topLeft = Offset(x + w * 0.44f, y),
    size = Size(w * 0.12f, h),
  )

  // Outer soft glow edges
  drawRect(
    color = rimColor.copy(alpha = glowAlpha),
    topLeft = Offset(x, y),
    size = Size(w, h),
    style = Stroke(width = 7.5f * unitScale),
  )
  // Crisp neon inner rim
  drawRect(
    color = rimColor,
    topLeft = Offset(x, y),
    size = Size(w, h),
    style = Stroke(width = 2.4f * unitScale),
  )

  // Gate end-cap
  val capH = 22f * unitScale
  val capOverhang = 7f * unitScale
  val capY = if (capAtBottom) y + h - capH else y
  val capColor = if (isMoving) palette.pipeSecondary else palette.pipePrimary

  drawRoundRect(
    brush = Brush.verticalGradient(
      colors = listOf(
        Color(0xFF161332),
        capColor.copy(alpha = 0.38f),
      ),
      startY = capY,
      endY = capY + capH,
    ),
    topLeft = Offset(x - capOverhang, capY),
    size = Size(w + capOverhang * 2f, capH),
    cornerRadius = CornerRadius(6f * unitScale, 6f * unitScale),
  )
  drawRoundRect(
    color = rimColor,
    topLeft = Offset(x - capOverhang, capY),
    size = Size(w + capOverhang * 2f, capH),
    cornerRadius = CornerRadius(6f * unitScale, 6f * unitScale),
    style = Stroke(width = 2.6f * unitScale),
  )

  // Center neon stripe inside cap
  drawLine(
    color = Color.White.copy(alpha = 0.78f),
    start = Offset(x + 4f * unitScale, capY + capH * 0.5f),
    end = Offset(x + w - 4f * unitScale, capY + capH * 0.5f),
    strokeWidth = 2.2f * unitScale,
    cap = StrokeCap.Round,
  )
}

private fun DrawScope.drawPickupOrb(
  orb: PickupOrb,
  unitScale: Float,
  time: Float,
) {
  val cx = orb.x * unitScale
  val cy = orb.y * unitScale
  val r = orb.radius * unitScale
  val pulse = 1f + 0.12f * sin(time * 5.2f + orb.phase)

  val color = when (orb.type) {
    PickupType.SHARD -> ShardGold
    PickupType.SHIELD -> ShieldGold
    PickupType.SLOW_MO -> SlowMoBlue
  }

  // Soft outer glow halo
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(color.copy(alpha = 0.45f), Color.Transparent),
      center = Offset(cx, cy),
      radius = r * 2.2f * pulse,
    ),
    radius = r * 2.2f * pulse,
    center = Offset(cx, cy),
  )

  when (orb.type) {
    PickupType.SHARD -> {
      val diamond = Path().apply {
        moveTo(cx, cy - r * 1.15f * pulse)
        lineTo(cx + r * 0.85f * pulse, cy)
        lineTo(cx, cy + r * 1.15f * pulse)
        lineTo(cx - r * 0.85f * pulse, cy)
        close()
      }
      drawPath(diamond, color = color.copy(alpha = 0.85f))
      drawPath(diamond, color = Color.White, style = Stroke(width = 2.2f * unitScale))
    }

    PickupType.SHIELD -> {
      val hex = Path().apply {
        for (i in 0..5) {
          val angle = (i * 60f - 30f) * (PI / 180.0)
          val px = cx + (cos(angle) * r * pulse).toFloat()
          val py = cy + (sin(angle) * r * pulse).toFloat()
          if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
      }
      drawPath(hex, color = color.copy(alpha = 0.28f))
      drawPath(hex, color = color, style = Stroke(width = 3f * unitScale, join = StrokeJoin.Round))
      drawCircle(color = Color.White, radius = r * 0.34f, center = Offset(cx, cy))
    }

    PickupType.SLOW_MO -> {
      drawCircle(color = color.copy(alpha = 0.25f), radius = r * pulse, center = Offset(cx, cy))
      drawCircle(
        color = color,
        radius = r * pulse,
        center = Offset(cx, cy),
        style = Stroke(width = 2.8f * unitScale),
      )
      // Clock hands
      val handAngle = time * 2.2f
      drawLine(
        color = Color.White,
        start = Offset(cx, cy),
        end = Offset(cx + cos(handAngle) * r * 0.6f, cy + sin(handAngle) * r * 0.6f),
        strokeWidth = 2.4f * unitScale,
        cap = StrokeCap.Round,
      )
      drawLine(
        color = Color.White,
        start = Offset(cx, cy),
        end = Offset(cx, cy - r * 0.48f),
        strokeWidth = 2.4f * unitScale,
        cap = StrokeCap.Round,
      )
    }
  }
}

private fun DrawScope.drawTrail(
  engine: NeonFlapEngine,
  unitScale: Float,
) {
  val points = engine.trail
  if (points.size < 2) return
  for (i in 1 until points.size) {
    val prev = points[i - 1]
    val curr = points[i]
    val lifeRatio = (curr.life / curr.maxLife).coerceIn(0f, 1f)
    val width = (15f * lifeRatio + 1.5f) * unitScale
    drawLine(
      color = engine.skin.primary.copy(alpha = lifeRatio * 0.42f),
      start = Offset(prev.x * unitScale, prev.y * unitScale),
      end = Offset(curr.x * unitScale, curr.y * unitScale),
      strokeWidth = width,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = engine.skin.secondary.copy(alpha = lifeRatio * 0.65f),
      start = Offset(prev.x * unitScale, prev.y * unitScale),
      end = Offset(curr.x * unitScale, curr.y * unitScale),
      strokeWidth = width * 0.36f,
      cap = StrokeCap.Round,
    )
  }
}

private fun DrawScope.drawCyberBird(
  skin: BirdSkin,
  centerX: Float,
  centerY: Float,
  radius: Float,
  pitchDeg: Float,
  wingPhase: Float,
  squashX: Float,
  squashY: Float,
  hasShield: Boolean,
  invulnFlash: Boolean,
  pulsePhase: Float,
) {
  if (invulnFlash) return

  // Atmospheric glow around the cyber-bird
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(skin.primary.copy(alpha = 0.46f), Color.Transparent),
      center = Offset(centerX, centerY),
      radius = radius * 2.4f,
    ),
    radius = radius * 2.4f,
    center = Offset(centerX, centerY),
  )

  val wingOffset = sin(wingPhase) * radius * 0.68f

  translate(left = centerX, top = centerY) {
    rotate(degrees = pitchDeg, pivot = Offset.Zero) {
      scale(scaleX = squashX, scaleY = squashY, pivot = Offset.Zero) {
        when (skin.shape) {
          BirdShape.CYBER_WING, BirdShape.PHOENIX -> {
            // Swept tail plume
            val tail = Path().apply {
              moveTo(-radius * 0.7f, -radius * 0.1f)
              lineTo(-radius * 1.48f, -radius * 0.45f)
              lineTo(-radius * 1.15f, 0f)
              lineTo(-radius * 1.55f, radius * 0.38f)
              lineTo(-radius * 0.7f, radius * 0.25f)
              close()
            }
            drawPath(tail, color = skin.secondary.copy(alpha = 0.85f))

            // Main aerodynamic body
            val body = Path().apply {
              moveTo(radius * 1.18f, 0f)
              lineTo(radius * 0.38f, -radius * 0.78f)
              lineTo(-radius * 0.88f, -radius * 0.56f)
              lineTo(-radius * 1.02f, radius * 0.22f)
              lineTo(-radius * 0.45f, radius * 0.72f)
              lineTo(radius * 0.55f, radius * 0.58f)
              close()
            }
            drawPath(body, color = Color(0xFF0E0B26))
            drawPath(
              body,
              color = skin.primary,
              style = Stroke(width = radius * 0.16f, join = StrokeJoin.Round),
            )

            // Animated flapping neon wing
            val wing = Path().apply {
              moveTo(radius * 0.15f, -radius * 0.08f)
              lineTo(-radius * 0.78f, -radius * 0.82f + wingOffset)
              lineTo(-radius * 0.35f, radius * 0.12f + wingOffset * 0.45f)
              close()
            }
            drawPath(wing, color = skin.secondary.copy(alpha = 0.92f))
            drawPath(
              wing,
              color = skin.core,
              style = Stroke(width = radius * 0.09f, join = StrokeJoin.Round),
            )

            // Energy core & sharp visor eye
            drawCircle(color = skin.core, radius = radius * 0.22f, center = Offset(radius * 0.36f, -radius * 0.12f))
            drawCircle(color = skin.primary, radius = radius * 0.11f, center = Offset(radius * 0.42f, -radius * 0.12f))

            // Glowing beak tip
            val beak = Path().apply {
              moveTo(radius * 0.92f, -radius * 0.16f)
              lineTo(radius * 1.48f, radius * 0.05f)
              lineTo(radius * 0.85f, radius * 0.28f)
              close()
            }
            drawPath(beak, color = skin.secondary)
          }

          BirdShape.VIPER_JET -> {
            val hull = Path().apply {
              moveTo(radius * 1.45f, 0f)
              lineTo(-radius * 0.25f, -radius * 0.82f)
              lineTo(-radius * 1.1f, -radius * 0.45f)
              lineTo(-radius * 0.75f, 0f)
              lineTo(-radius * 1.1f, radius * 0.45f)
              lineTo(-radius * 0.25f, radius * 0.82f)
              close()
            }
            drawPath(hull, color = Color(0xFF071A10))
            drawPath(hull, color = skin.primary, style = Stroke(width = radius * 0.15f, join = StrokeJoin.Round))
            // Thruster pulse
            drawCircle(
              color = skin.secondary,
              radius = radius * (0.28f + 0.08f * abs(sin(wingPhase))),
              center = Offset(-radius * 1.0f, 0f),
            )
            // Cockpit canopy
            drawLine(
              color = skin.core,
              start = Offset(radius * 0.82f, 0f),
              end = Offset(-radius * 0.15f, 0f),
              strokeWidth = radius * 0.22f,
              cap = StrokeCap.Round,
            )
          }

          BirdShape.SOLAR_ORB, BirdShape.VOID_PRISM -> {
            val outer = Path().apply {
              moveTo(radius * 1.25f, 0f)
              lineTo(0f, -radius * 0.96f)
              lineTo(-radius * 1.12f, 0f)
              lineTo(0f, radius * 0.96f)
              close()
            }
            drawPath(outer, color = skin.primary.copy(alpha = 0.28f))
            drawPath(outer, color = skin.primary, style = Stroke(width = radius * 0.17f, join = StrokeJoin.Round))

            // Orbiting wing fins
            val finY = wingOffset * 0.55f
            drawLine(
              color = skin.secondary,
              start = Offset(-radius * 0.1f, -radius * 0.6f + finY),
              end = Offset(-radius * 0.95f, -radius * 1.05f + finY),
              strokeWidth = radius * 0.18f,
              cap = StrokeCap.Round,
            )
            drawLine(
              color = skin.secondary,
              start = Offset(-radius * 0.1f, radius * 0.6f - finY),
              end = Offset(-radius * 0.95f, radius * 1.05f - finY),
              strokeWidth = radius * 0.18f,
              cap = StrokeCap.Round,
            )
            drawCircle(color = skin.core, radius = radius * 0.34f, center = Offset.Zero)
          }
        }
      }
    }
  }

  // Protective Shield Energy Bubble
  if (hasShield) {
    val shieldR = radius * (1.62f + 0.08f * sin(pulsePhase))
    drawCircle(
      color = ShieldGold.copy(alpha = 0.14f),
      radius = shieldR,
      center = Offset(centerX, centerY),
    )
    drawCircle(
      color = ShieldGold.copy(alpha = 0.85f),
      radius = shieldR,
      center = Offset(centerX, centerY),
      style = Stroke(width = radius * 0.14f),
    )
    // Rotating accent arc
    val arcStart = (pulsePhase * 48f) % 360f
    drawArc(
      color = Color.White,
      startAngle = arcStart,
      sweepAngle = 70f,
      useCenter = false,
      topLeft = Offset(centerX - shieldR, centerY - shieldR),
      size = Size(shieldR * 2f, shieldR * 2f),
      style = Stroke(width = radius * 0.1f, cap = StrokeCap.Round),
    )
  }
}

@Composable
fun SkinPreviewBadge(
  skin: BirdSkin,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val r = min(size.width, size.height) * 0.32f
    drawCyberBird(
      skin = skin,
      centerX = size.width * 0.5f,
      centerY = size.height * 0.5f,
      radius = r,
      pitchDeg = -8f,
      wingPhase = 0.4f,
      squashX = 1f,
      squashY = 1f,
      hasShield = false,
      invulnFlash = false,
      pulsePhase = 0f,
    )
  }
}
