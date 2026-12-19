package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.GameHudState
import com.example.model.GameMode
import com.example.model.GamePhase
import com.example.model.MedalTier
import com.example.ui.components.HangarOverlay
import com.example.ui.components.NeonGameCanvas
import com.example.ui.components.NeonGlassCard
import com.example.ui.components.NeonIconCircleButton
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.NeonSecondaryButton
import com.example.ui.components.ShardCounterPill
import com.example.ui.components.StatusBadgePill
import com.example.ui.theme.MedalBronze
import com.example.ui.theme.MedalGold
import com.example.ui.theme.MedalPlatinum
import com.example.ui.theme.MedalSilver
import com.example.ui.theme.NeonMuted
import com.example.ui.theme.NeonWhite
import com.example.ui.theme.NightSurface
import com.example.ui.theme.ShardGold
import com.example.ui.theme.ShieldGold
import com.example.ui.theme.SlowMoBlue
import com.example.viewmodel.NeonFlapViewModel
import java.util.Locale

@Composable
fun NeonFlapScreen(viewModel: NeonFlapViewModel) {
  val hudState by viewModel.hudState.collectAsStateWithLifecycle()
  val frameTick by viewModel.frameTick.collectAsStateWithLifecycle()
  val lifecycleOwner = LocalLifecycleOwner.current

  // Fixed-capped 60+ fps frame loop driven by choreographer
  LaunchedEffect(Unit) {
    var lastFrameNanos = 0L
    while (true) {
      withFrameNanos { nowNanos ->
        val dt = if (lastFrameNanos == 0L) {
          0.016f
        } else {
          ((nowNanos - lastFrameNanos) / 1_000_000_000.0).toFloat()
        }
        lastFrameNanos = nowNanos
        viewModel.stepFrame(dt)
      }
    }
  }

  // Pause automatically if app goes to background
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_PAUSE) {
        viewModel.onHostPaused()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  // Back navigation handling for overlays & secondary game states
  BackHandler(enabled = hudState.showHangar || hudState.phase != GamePhase.MENU) {
    when {
      hudState.showHangar -> viewModel.onSetHangarVisible(false)
      hudState.phase == GamePhase.PLAYING -> viewModel.onTogglePause()
      hudState.phase == GamePhase.PAUSED -> viewModel.onReturnToMenu()
      hudState.phase == GamePhase.READY -> viewModel.onReturnToMenu()
      hudState.phase == GamePhase.GAME_OVER -> viewModel.onReturnToMenu()
    }
  }

  val palette = hudState.activeArena
  val canTapCanvas = !hudState.showHangar && (hudState.phase == GamePhase.READY || hudState.phase == GamePhase.PLAYING)

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(palette.skyTop),
  ) {
    // Full-bleed live animated arcade canvas with instant tap-on-down input beneath HUD controls
    NeonGameCanvas(
      engine = viewModel.engine,
      frameTick = frameTick,
      modifier = Modifier
        .fillMaxSize()
        .pointerInput(canTapCanvas) {
          if (!canTapCanvas) return@pointerInput
          awaitEachGesture {
            awaitFirstDown(requireUnconsumed = true)
            viewModel.onCanvasTap()
          }
        },
    )

    // Safe-area container for all HUD & overlay UI
    Box(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
      when (hudState.phase) {
        GamePhase.MENU -> MenuOverlay(
          hudState = hudState,
          onPlay = viewModel::onPlayPressed,
          onSelectMode = viewModel::onSelectMode,
          onOpenHangar = { viewModel.onSetHangarVisible(true) },
          onToggleSound = viewModel::onToggleSound,
          onToggleHaptics = viewModel::onToggleHaptics,
        )

        GamePhase.READY -> ReadyOverlay(hudState = hudState, onBackToMenu = viewModel::onReturnToMenu)

        GamePhase.PLAYING -> ActiveHudOverlay(
          hudState = hudState,
          onPause = viewModel::onTogglePause,
        )

        GamePhase.PAUSED -> PauseOverlay(
          hudState = hudState,
          onResume = viewModel::onTogglePause,
          onRestart = viewModel::onPlayPressed,
          onMenu = viewModel::onReturnToMenu,
          onToggleSound = viewModel::onToggleSound,
          onToggleHaptics = viewModel::onToggleHaptics,
        )

        GamePhase.GAME_OVER -> GameOverOverlay(
          hudState = hudState,
          onRetry = viewModel::onPlayPressed,
          onOpenHangar = { viewModel.onSetHangarVisible(true) },
          onMenu = viewModel::onReturnToMenu,
        )
      }
    }

    // Hangar modal overlay
    AnimatedVisibility(
      visible = hudState.showHangar,
      enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.94f, animationSpec = tween(220)),
      exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.95f, animationSpec = tween(160)),
    ) {
      HangarOverlay(
        hudState = hudState,
        onSelectSkin = viewModel::onSkinAction,
        onSelectArena = viewModel::onSelectArena,
        onClose = { viewModel.onSetHangarVisible(false) },
        modifier = Modifier
          .fillMaxSize()
          .windowInsetsPadding(WindowInsets.safeDrawing),
      )
    }
  }
}

@Composable
private fun MenuOverlay(
  hudState: GameHudState,
  onPlay: () -> Unit,
  onSelectMode: (GameMode) -> Unit,
  onOpenHangar: () -> Unit,
  onToggleSound: () -> Unit,
  onToggleHaptics: () -> Unit,
) {
  val palette = hudState.activeArena
  val progress = hudState.progress

  Column(
    modifier = Modifier.fillMaxSize(),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.SpaceBetween,
  ) {
    // Top bar: Shards & quick audio/haptic toggles
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      ShardCounterPill(count = progress.totalShards)
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        NeonIconCircleButton(
          icon = if (progress.soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
          contentDescription = if (progress.soundEnabled) "Mute sound" else "Enable sound",
          tint = palette.pipePrimary,
          active = progress.soundEnabled,
          testTag = "sound_toggle_button",
          onClick = onToggleSound,
        )
        NeonIconCircleButton(
          icon = Icons.Rounded.Vibration,
          contentDescription = if (progress.hapticsEnabled) "Disable haptics" else "Enable haptics",
          tint = palette.pipeSecondary,
          active = progress.hapticsEnabled,
          testTag = "haptics_toggle_button",
          onClick = onToggleHaptics,
        )
      }
    }

    // Center hero title
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.padding(top = 12.dp),
    ) {
      Text(
        text = "NEON",
        style = MaterialTheme.typography.displayLarge.copy(
          fontSize = 54.sp,
          letterSpacing = 6.sp,
          shadow = Shadow(
            color = palette.pipePrimary.copy(alpha = 0.9f),
            offset = Offset.Zero,
            blurRadius = 32f,
          ),
        ),
        color = palette.pipePrimary,
        textAlign = TextAlign.Center,
      )
      Text(
        text = "FLAP",
        style = MaterialTheme.typography.displayLarge.copy(
          fontSize = 48.sp,
          letterSpacing = 12.sp,
          shadow = Shadow(
            color = palette.pipeSecondary.copy(alpha = 0.9f),
            offset = Offset.Zero,
            blurRadius = 28f,
          ),
        ),
        color = palette.pipeSecondary,
        textAlign = TextAlign.Center,
      )
      Spacer(Modifier.height(10.dp))
      Surface(
        shape = RoundedCornerShape(99.dp),
        color = NightSurface.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, palette.pipePrimary.copy(alpha = 0.45f)),
      ) {
        Text(
          text = "BEST ${hudState.activeMode.label}: ${hudState.bestForMode}",
          style = MaterialTheme.typography.labelLarge,
          color = NeonWhite,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        )
      }
    }

    // Bottom action area: Mode selector + Play + Hangar
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 440.dp)
        .padding(bottom = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        GameMode.entries.forEach { mode ->
          val selected = mode == hudState.activeMode
          Surface(
            onClick = { onSelectMode(mode) },
            shape = RoundedCornerShape(14.dp),
            color = if (selected) palette.pipePrimary.copy(alpha = 0.22f) else NightSurface.copy(alpha = 0.65f),
            border = BorderStroke(
              width = if (selected) 1.8.dp else 1.dp,
              color = if (selected) palette.pipePrimary else Color.White.copy(alpha = 0.16f),
            ),
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("mode_${mode.id}_chip"),
          ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
              Text(
                text = mode.label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) palette.pipePrimary else NeonMuted,
                maxLines = 1,
              )
            }
          }
        }
      }

      Spacer(Modifier.height(8.dp))
      Text(
        text = hudState.activeMode.subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = NeonWhite.copy(alpha = 0.8f),
        textAlign = TextAlign.Center,
      )

      Spacer(Modifier.height(18.dp))

      NeonPrimaryButton(
        text = "PLAY",
        accentColor = palette.pipePrimary,
        secondaryColor = palette.pipeSecondary,
        icon = Icons.Rounded.PlayArrow,
        testTag = "play_button",
        modifier = Modifier.fillMaxWidth(),
        onClick = onPlay,
      )

      Spacer(Modifier.height(12.dp))

      NeonSecondaryButton(
        text = "HANGAR & THEMES",
        borderColor = palette.pipePrimary,
        icon = Icons.Rounded.RocketLaunch,
        testTag = "hangar_button",
        modifier = Modifier.fillMaxWidth(),
        onClick = onOpenHangar,
      )
    }
  }
}

@Composable
private fun ReadyOverlay(
  hudState: GameHudState,
  onBackToMenu: () -> Unit,
) {
  val palette = hudState.activeArena
  val pulse by rememberInfiniteTransition(label = "ready_pulse").animateFloat(
    initialValue = 0.45f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
    label = "ready_alpha",
  )

  Box(modifier = Modifier.fillMaxSize()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      NeonIconCircleButton(
        icon = Icons.Rounded.Home,
        contentDescription = "Back to menu",
        tint = NeonWhite,
        testTag = "ready_menu_button",
        onClick = onBackToMenu,
      )
      Surface(
        shape = RoundedCornerShape(99.dp),
        color = NightSurface.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, palette.pipePrimary.copy(alpha = 0.5f)),
      ) {
        Text(
          text = hudState.activeMode.label,
          style = MaterialTheme.typography.labelLarge,
          color = palette.pipePrimary,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )
      }
      ShardCounterPill(count = hudState.progress.totalShards)
    }

    Column(
      modifier = Modifier
        .align(Alignment.Center)
        .padding(top = 120.dp)
        .alpha(pulse),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Icon(
        imageVector = Icons.Rounded.TouchApp,
        contentDescription = "Tap to fly",
        tint = palette.pipePrimary,
        modifier = Modifier.size(44.dp),
      )
      Spacer(Modifier.height(10.dp))
      Text(
        text = "TAP TO FLY",
        style = MaterialTheme.typography.headlineLarge.copy(
          shadow = Shadow(
            color = palette.pipePrimary.copy(alpha = 0.9f),
            offset = Offset.Zero,
            blurRadius = 24f,
          ),
        ),
        color = NeonWhite,
      )
      Spacer(Modifier.height(4.dp))
      Text(
        text = "Dodge gates • Collect ◆ shards & shields",
        style = MaterialTheme.typography.bodyMedium,
        color = NeonMuted,
      )
    }
  }
}

@Composable
private fun ActiveHudOverlay(
  hudState: GameHudState,
  onPause: () -> Unit,
) {
  val palette = hudState.activeArena
  Box(modifier = Modifier.fillMaxSize()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.Top,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ShardCounterPill(count = hudState.progress.totalShards + hudState.runShards)
        if (hudState.hasShield) {
          StatusBadgePill(
            label = "SHIELD",
            color = ShieldGold,
            icon = Icons.Rounded.Shield,
          )
        }
        if (hudState.slowMoSecondsLeft > 0.1f) {
          StatusBadgePill(
            label = String.format(Locale.US, "SLOW %.1fs", hudState.slowMoSecondsLeft),
            color = SlowMoBlue,
            icon = Icons.Rounded.Schedule,
          )
        }
      }

      // Live centered score
      Text(
        text = hudState.score.toString(),
        style = MaterialTheme.typography.displayLarge.copy(
          fontSize = 52.sp,
          shadow = Shadow(
            color = palette.pipePrimary.copy(alpha = 0.85f),
            offset = Offset.Zero,
            blurRadius = 26f,
          ),
        ),
        color = NeonWhite,
        modifier = Modifier
          .padding(top = 4.dp)
          .testTag("hud_score_text"),
      )

      NeonIconCircleButton(
        icon = Icons.Rounded.Pause,
        contentDescription = "Pause game",
        tint = palette.pipePrimary,
        testTag = "pause_button",
        onClick = onPause,
      )
    }
  }
}

@Composable
private fun PauseOverlay(
  hudState: GameHudState,
  onResume: () -> Unit,
  onRestart: () -> Unit,
  onMenu: () -> Unit,
  onToggleSound: () -> Unit,
  onToggleHaptics: () -> Unit,
) {
  val palette = hudState.activeArena
  val progress = hudState.progress

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
    NeonGlassCard(
      borderColor = palette.pipePrimary,
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 360.dp),
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = "PAUSED",
          style = MaterialTheme.typography.headlineLarge,
          color = palette.pipePrimary,
        )
        Spacer(Modifier.height(6.dp))
        Text(
          text = "SCORE ${hudState.score} • BEST ${hudState.bestForMode}",
          style = MaterialTheme.typography.labelLarge,
          color = NeonMuted,
        )
        Spacer(Modifier.height(18.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
          NeonIconCircleButton(
            icon = if (progress.soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
            contentDescription = if (progress.soundEnabled) "Mute sound" else "Enable sound",
            tint = palette.pipePrimary,
            active = progress.soundEnabled,
            testTag = "pause_sound_button",
            onClick = onToggleSound,
          )
          NeonIconCircleButton(
            icon = Icons.Rounded.Vibration,
            contentDescription = if (progress.hapticsEnabled) "Disable haptics" else "Enable haptics",
            tint = palette.pipeSecondary,
            active = progress.hapticsEnabled,
            testTag = "pause_haptics_button",
            onClick = onToggleHaptics,
          )
        }

        Spacer(Modifier.height(22.dp))
        NeonPrimaryButton(
          text = "RESUME",
          accentColor = palette.pipePrimary,
          secondaryColor = palette.pipeSecondary,
          icon = Icons.Rounded.PlayArrow,
          testTag = "resume_button",
          modifier = Modifier.fillMaxWidth(),
          onClick = onResume,
        )
        Spacer(Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          NeonSecondaryButton(
            text = "RESTART",
            borderColor = palette.pipePrimary,
            icon = Icons.Rounded.Replay,
            testTag = "pause_restart_button",
            modifier = Modifier.weight(1f),
            onClick = onRestart,
          )
          NeonSecondaryButton(
            text = "MENU",
            borderColor = NeonWhite,
            icon = Icons.Rounded.Home,
            testTag = "pause_menu_button",
            modifier = Modifier.weight(1f),
            onClick = onMenu,
          )
        }
      }
    }
  }
}

@Composable
private fun GameOverOverlay(
  hudState: GameHudState,
  onRetry: () -> Unit,
  onOpenHangar: () -> Unit,
  onMenu: () -> Unit,
) {
  val palette = hudState.activeArena
  val medal = MedalTier.fromScore(hudState.score)
  val medalColor = when (medal) {
    MedalTier.PLATINUM -> MedalPlatinum
    MedalTier.GOLD -> MedalGold
    MedalTier.SILVER -> MedalSilver
    MedalTier.BRONZE -> MedalBronze
    MedalTier.NONE -> NeonMuted
  }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
    NeonGlassCard(
      borderColor = if (hudState.isNewBest) ShardGold else palette.pipeSecondary,
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 390.dp),
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        if (hudState.isNewBest) {
          StatusBadgePill(
            label = "NEW BEST!",
            color = ShardGold,
            icon = Icons.Rounded.AutoAwesome,
          )
          Spacer(Modifier.height(8.dp))
        }

        Text(
          text = "GAME OVER",
          style = MaterialTheme.typography.headlineLarge,
          color = palette.pipeSecondary,
        )

        Spacer(Modifier.height(16.dp))

        // Score & medal summary box
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = Color(0x99161332),
          border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.14f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column {
              Text(
                text = "SCORE",
                style = MaterialTheme.typography.labelSmall,
                color = NeonMuted,
              )
              Text(
                text = hudState.score.toString(),
                style = MaterialTheme.typography.displayMedium,
                color = NeonWhite,
                modifier = Modifier.testTag("gameover_score_text"),
              )
              Spacer(Modifier.height(6.dp))
              Text(
                text = "BEST ${hudState.bestForMode} (${hudState.activeMode.label})",
                style = MaterialTheme.typography.labelSmall,
                color = palette.pipePrimary,
              )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Icon(
                imageVector = Icons.Rounded.WorkspacePremium,
                contentDescription = medal.label,
                tint = medalColor,
                modifier = Modifier.size(46.dp),
              )
              Text(
                text = medal.label,
                style = MaterialTheme.typography.labelSmall,
                color = medalColor,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }

        Spacer(Modifier.height(12.dp))

        // Run stats row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          StatMiniBox(
            label = "SHARDS",
            value = "+${hudState.runShards} ◆",
            accent = ShardGold,
            modifier = Modifier.weight(1f),
          )
          StatMiniBox(
            label = "NEAR MISS",
            value = hudState.nearMisses.toString(),
            accent = palette.pipePrimary,
            modifier = Modifier.weight(1f),
          )
        }

        Spacer(Modifier.height(20.dp))

        NeonPrimaryButton(
          text = "FLY AGAIN",
          accentColor = palette.pipePrimary,
          secondaryColor = palette.pipeSecondary,
          icon = Icons.Rounded.Replay,
          testTag = "retry_button",
          modifier = Modifier.fillMaxWidth(),
          onClick = onRetry,
        )

        Spacer(Modifier.height(10.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          NeonSecondaryButton(
            text = "HANGAR",
            borderColor = palette.pipePrimary,
            icon = Icons.Rounded.RocketLaunch,
            testTag = "gameover_hangar_button",
            modifier = Modifier.weight(1f),
            onClick = onOpenHangar,
          )
          NeonSecondaryButton(
            text = "MENU",
            borderColor = NeonWhite,
            icon = Icons.Rounded.Home,
            testTag = "menu_button",
            modifier = Modifier.weight(1f),
            onClick = onMenu,
          )
        }
      }
    }
  }
}

@Composable
private fun StatMiniBox(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = Color(0x88161332),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = NeonMuted,
      )
      Spacer(Modifier.height(2.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        color = accent,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}
