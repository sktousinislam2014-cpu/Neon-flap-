package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NightSurface
import com.example.ui.theme.ShardGold
import com.example.ui.theme.VoidBlack

@Composable
fun NeonPrimaryButton(
  text: String,
  accentColor: Color,
  secondaryColor: Color,
  icon: ImageVector? = null,
  testTag: String,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  val shape = RoundedCornerShape(18.dp)
  Box(
    modifier = modifier
      .heightIn(min = 56.dp)
      .shadow(elevation = 16.dp, shape = shape, ambientColor = accentColor, spotColor = accentColor)
      .clip(shape)
      .background(Brush.horizontalGradient(listOf(accentColor, secondaryColor)))
      .clickable(onClick = onClick)
      .testTag(testTag)
      .padding(horizontal = 28.dp, vertical = 14.dp),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = VoidBlack,
          modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(10.dp))
      }
      Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = VoidBlack,
        fontWeight = FontWeight.Black,
      )
    }
  }
}

@Composable
fun NeonSecondaryButton(
  text: String,
  borderColor: Color,
  icon: ImageVector? = null,
  testTag: String,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(16.dp),
    color = NightSurface.copy(alpha = 0.82f),
    border = BorderStroke(1.5.dp, borderColor.copy(alpha = 0.7f)),
    modifier = modifier
      .heightIn(min = 48.dp)
      .testTag(testTag),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = borderColor,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
      }
      Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = borderColor,
      )
    }
  }
}

@Composable
fun NeonIconCircleButton(
  icon: ImageVector,
  contentDescription: String,
  tint: Color,
  testTag: String,
  active: Boolean = true,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = CircleShape,
    color = NightSurface.copy(alpha = if (active) 0.76f else 0.48f),
    border = BorderStroke(1.2.dp, tint.copy(alpha = if (active) 0.65f else 0.25f)),
    modifier = Modifier
      .size(48.dp)
      .testTag(testTag),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = if (active) tint else tint.copy(alpha = 0.48f),
        modifier = Modifier.size(22.dp),
      )
    }
  }
}

@Composable
fun ShardCounterPill(
  count: Int,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(99.dp),
    color = NightSurface.copy(alpha = 0.80f),
    border = BorderStroke(1.2.dp, ShardGold.copy(alpha = 0.55f)),
    modifier = modifier.heightIn(min = 38.dp),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Text(
        text = "◆",
        style = MaterialTheme.typography.labelLarge,
        color = ShardGold,
      )
      Text(
        text = count.toString(),
        style = MaterialTheme.typography.labelLarge,
        color = Color.White,
      )
    }
  }
}

@Composable
fun StatusBadgePill(
  label: String,
  color: Color,
  icon: ImageVector,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(99.dp),
    color = color.copy(alpha = 0.18f),
    border = BorderStroke(1.2.dp, color.copy(alpha = 0.85f)),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = color,
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

@Composable
fun NeonGlassCard(
  borderColor: Color = NeonCyan,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(24.dp),
    color = Color(0xD90B091E),
    border = BorderStroke(1.6.dp, borderColor.copy(alpha = 0.65f)),
    shadowElevation = 20.dp,
    modifier = modifier,
  ) {
    content()
  }
}
