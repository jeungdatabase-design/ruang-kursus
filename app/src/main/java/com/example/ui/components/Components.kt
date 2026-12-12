package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Pembayaran
import com.example.data.repository.SyncStatus
import com.example.ui.theme.LocalExtendedColors
import com.example.util.CourseHelpers
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun PremiumCard(
  modifier: Modifier = Modifier,
  borderColor: Color = MaterialTheme.colorScheme.outline,
  containerColor: Color = MaterialTheme.colorScheme.surface,
  contentPadding: Dp = 18.dp,
  onClick: (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val ext = LocalExtendedColors.current
  val shape = RoundedCornerShape(20.dp)
  val cardModifier =
    if (onClick != null) {
      modifier.clip(shape).clickable(onClick = onClick)
    } else {
      modifier
    }
  Surface(
    modifier = cardModifier,
    shape = shape,
    color = containerColor,
    border = BorderStroke(1.dp, borderColor.copy(alpha = if (ext.isDark) 0.92f else 0.85f)),
    tonalElevation = if (ext.isDark) 2.dp else 0.dp,
    shadowElevation = if (ext.isDark) 0.dp else 1.5.dp,
  ) {
    Column(modifier = Modifier.padding(contentPadding), content = content)
  }
}

@Composable
fun ScreenHeader(
  eyebrow: String,
  title: String,
  subtitle: String? = null,
  modifier: Modifier = Modifier,
  trailing: (@Composable () -> Unit)? = null,
) {
  val ext = LocalExtendedColors.current
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.Bottom,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
      ) {
        Box(
          modifier =
            Modifier.width(18.dp)
              .height(2.5.dp)
              .clip(RoundedCornerShape(99.dp))
              .background(Brush.horizontalGradient(listOf(Color(0xFFF3DA8E), ext.goldAccent)))
        )
        Text(
          text = eyebrow.uppercase(),
          style = MaterialTheme.typography.labelSmall,
          letterSpacing = 1.25.sp,
          fontWeight = FontWeight.Bold,
          color = ext.goldText,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(Modifier.height(4.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
      if (!subtitle.isNullOrBlank()) {
        Spacer(Modifier.height(2.dp))
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    if (trailing != null) {
      Spacer(Modifier.width(12.dp))
      trailing()
    }
  }
}

@Composable
fun HeroCard(
  modifier: Modifier = Modifier,
  contentPadding: Dp = 20.dp,
  content: @Composable ColumnScope.() -> Unit,
) {
  val ext = LocalExtendedColors.current
  val shape = RoundedCornerShape(22.dp)
  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(shape)
        .background(
          Brush.linearGradient(
            colors = listOf(ext.heroEnd, ext.heroStart),
            start = Offset(1000f, 0f),
            end = Offset(0f, 500f),
          )
        )
        .border(
          1.dp,
          Brush.linearGradient(
            listOf(ext.heroAccent.copy(alpha = 0.62f), ext.heroAccent.copy(alpha = 0.16f))
          ),
          shape,
        )
  ) {
    Canvas(modifier = Modifier.matchParentSize()) {
      val topRight = Offset(size.width * 0.92f, size.height * 0.12f)
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(ext.heroAccent.copy(alpha = 0.17f), Color.Transparent),
          center = topRight,
          radius = size.minDimension * 0.92f,
        ),
        center = topRight,
        radius = size.minDimension * 0.92f,
      )
      drawCircle(
        color = ext.heroAccent.copy(alpha = 0.10f),
        center = topRight,
        radius = size.minDimension * 0.42f,
        style = Stroke(width = 1.dp.toPx()),
      )
      drawCircle(
        color = ext.heroAccent.copy(alpha = 0.06f),
        center = topRight,
        radius = size.minDimension * 0.66f,
        style = Stroke(width = 1.dp.toPx()),
      )
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(Color.White.copy(alpha = 0.05f), Color.Transparent),
          center = Offset(size.width * 0.1f, size.height * 0.95f),
          radius = size.minDimension * 0.7f,
        ),
        center = Offset(size.width * 0.1f, size.height * 0.95f),
        radius = size.minDimension * 0.7f,
      )
    }
    Column(modifier = Modifier.padding(contentPadding), content = content)
  }
}

@Composable
fun AnimatedBar(
  progress: Float,
  modifier: Modifier = Modifier,
  trackColor: Color = MaterialTheme.colorScheme.outline,
  fillColor: Color = LocalExtendedColors.current.goldAccent,
  height: Dp = 7.dp,
) {
  val clamped = progress.coerceIn(0f, 1f)
  val animated by
    animateFloatAsState(
      targetValue = clamped,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "bar_progress",
    )
  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .height(height)
        .clip(RoundedCornerShape(99.dp))
        .background(trackColor)
  ) {
    if (animated > 0f) {
      Box(
        modifier =
          Modifier.fillMaxWidth(animated)
            .height(height)
            .clip(RoundedCornerShape(99.dp))
            .background(fillColor)
      )
    }
  }
}

enum class TagTone {
  OK,
  WARN,
  BAD,
  MUTED,
  GOLD,
}

@Composable
fun StatusTag(
  text: String,
  tone: TagTone = TagTone.OK,
  modifier: Modifier = Modifier,
) {
  val ext = LocalExtendedColors.current
  val (bg, fg) =
    when (tone) {
      TagTone.OK -> ext.okBg to ext.okFg
      TagTone.WARN -> ext.warnBg to ext.warnFg
      TagTone.BAD -> ext.badBg to ext.badFg
      TagTone.MUTED -> MaterialTheme.colorScheme.background to MaterialTheme.colorScheme.onSurfaceVariant
      TagTone.GOLD -> ext.goldSoft to ext.goldText
    }
  val borderCol =
    if (tone == TagTone.MUTED) MaterialTheme.colorScheme.outline else fg.copy(alpha = 0.22f)
  Box(
    modifier =
      modifier
        .clip(RoundedCornerShape(99.dp))
        .background(bg)
        .border(0.75.dp, borderCol, RoundedCornerShape(99.dp))
        .padding(horizontal = 10.dp, vertical = 4.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelMedium,
      color = fg,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun InitialAvatar(
  name: String,
  size: Dp = 42.dp,
  modifier: Modifier = Modifier,
) {
  val ext = LocalExtendedColors.current
  Box(
    modifier =
      modifier
        .size(size)
        .clip(CircleShape)
        .background(ext.goldSoft)
        .border(1.dp, ext.goldAccent.copy(alpha = 0.28f), CircleShape),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = CourseHelpers.initials(name),
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.ExtraBold,
      color = ext.goldText,
    )
  }
}

@Composable
fun StatTile(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
) {
  val ext = LocalExtendedColors.current
  PremiumCard(modifier = modifier, contentPadding = 14.dp) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier.width(22.dp)
            .height(2.5.dp)
            .clip(RoundedCornerShape(99.dp))
            .background(ext.goldAccent.copy(alpha = 0.80f))
      )
      if (icon != null) {
        Box(
          modifier =
            Modifier.size(26.dp)
              .clip(RoundedCornerShape(8.dp))
              .background(ext.goldSoft),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ext.goldText,
            modifier = Modifier.size(14.dp),
          )
        }
      }
    }
    Spacer(Modifier.height(8.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Spacer(Modifier.height(2.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.headlineMedium,
      color = MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun EmptyStateBox(
  icon: ImageVector,
  title: String,
  subtitle: String,
  modifier: Modifier = Modifier,
) {
  PremiumCard(modifier = modifier.fillMaxWidth(), contentPadding = 24.dp) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      val ext = LocalExtendedColors.current
      Box(
        modifier =
          Modifier.size(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(ext.goldSoft),
        contentAlignment = Alignment.Center,
      ) {
        Icon(icon, contentDescription = null, tint = ext.goldAccent, modifier = Modifier.size(26.dp))
      }
      Spacer(Modifier.height(12.dp))
      Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
      if (subtitle.isNotBlank()) {
        Spacer(Modifier.height(4.dp))
        Text(
          subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
fun RevenueBarChart(
  payments: List<Pembayaran>,
  modifier: Modifier = Modifier,
) {
  val ext = LocalExtendedColors.current
  val months =
    remember {
      val list = mutableListOf<Pair<String, String>>()
      val idLocale = Locale.forLanguageTag("id-ID")
      val keyFmt = SimpleDateFormat("yyyy-MM", Locale.US)
      val lblFmt = SimpleDateFormat("MMM", idLocale)
      for (i in 5 downTo 0) {
        val cal = Calendar.getInstance().apply {
          set(Calendar.DAY_OF_MONTH, 15)
          add(Calendar.MONTH, -i)
        }
        list.add(keyFmt.format(cal.time) to lblFmt.format(cal.time))
      }
      list
    }
  val values =
    remember(payments) {
      months.map { (ym, _) -> payments.filter { it.tgl.startsWith(ym) }.sumOf { it.jumlah } }
    }
  val maxVal = (values.maxOrNull() ?: 0L).coerceAtLeast(1L)
  val animFactor by
    animateFloatAsState(
      targetValue = 1f,
      animationSpec = tween(durationMillis = 550),
      label = "chart_reveal",
    )

  val barActive = ext.goldAccent
  val barInactive = ext.goldAccent.copy(alpha = 0.40f)
  val textColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()

  Canvas(modifier = modifier.fillMaxWidth().height(175.dp)) {
    val count = months.size
    val slotW = size.width / count
    val barW = (slotW * 0.58f).coerceAtMost(44.dp.toPx())
    val bottomPadding = 26.dp.toPx()
    val topPadding = 24.dp.toPx()
    val maxBarH = (size.height - bottomPadding - topPadding).coerceAtLeast(10f)
    val paint =
      android.graphics.Paint().apply {
        isAntiAlias = true
        textAlign = android.graphics.Paint.Align.CENTER
        textSize = 11.sp.toPx()
        color = textColor
      }

    values.forEachIndexed { idx, amount ->
      val ratio = (amount.toFloat() / maxVal.toFloat()) * animFactor
      val barH = (ratio * maxBarH).coerceAtLeast(4.dp.toPx())
      val left = idx * slotW + (slotW - barW) / 2f
      val top = size.height - bottomPadding - barH
      drawRoundRect(
        color = if (idx == count - 1) barActive else barInactive,
        topLeft = Offset(left, top),
        size = Size(barW, barH),
        cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
      )
      val cx = left + barW / 2f
      drawContext.canvas.nativeCanvas.drawText(
        months[idx].second,
        cx,
        size.height - 6.dp.toPx(),
        paint,
      )
      if (amount > 0L) {
        val label =
          if (amount >= 1_000_000L) String.format(Locale.US, "%.1fjt", amount / 1_000_000.0)
          else "${Math.round(amount / 1000.0)}rb"
        drawContext.canvas.nativeCanvas.drawText(label, cx, top - 6.dp.toPx(), paint)
      }
    }
  }
}

@Composable
fun ThemeTogglePill(
  isDark: Boolean,
  onToggle: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val ext = LocalExtendedColors.current
  val thumbOffset by
    animateDpAsState(
      targetValue = if (isDark) 32.dp else 0.dp,
      animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
      label = "theme_thumb",
    )
  Box(
    modifier =
      modifier
        .testTag("theme_toggle_button")
        .defaultMinSize(minWidth = 66.dp, minHeight = 48.dp)
        .clickable(
          role = Role.Switch,
          onClickLabel = if (isDark) "Ganti ke tema terang" else "Ganti ke tema gelap",
          onClick = onToggle,
        ),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier =
        Modifier.width(66.dp)
          .height(34.dp)
          .clip(RoundedCornerShape(99.dp))
          .background(Color.White.copy(alpha = 0.10f))
          .border(1.dp, ext.heroAccent.copy(alpha = 0.45f), RoundedCornerShape(99.dp))
          .padding(horizontal = 4.dp),
      contentAlignment = Alignment.CenterStart,
    ) {
      Box(
        modifier =
          Modifier.offset(x = thumbOffset)
            .size(26.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(Color(0xFFF2D98C), Color(0xFFC9A23F))))
      )
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          Icons.Filled.LightMode,
          contentDescription = "Tema terang",
          tint = if (!isDark) Color(0xFF0A3A22) else ext.heroMuted,
          modifier = Modifier.size(16.dp),
        )
        Icon(
          Icons.Filled.DarkMode,
          contentDescription = "Tema gelap",
          tint = if (isDark) Color(0xFF0A3A22) else ext.heroMuted,
          modifier = Modifier.size(16.dp),
        )
      }
    }
  }
}

@Composable
fun HeaderNotificationButton(
  unreadCount: Int,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  testTag: String = "topbar_notification_button",
) {
  val ext = LocalExtendedColors.current
  val hasUnread = unreadCount > 0

  Box(
    modifier =
      modifier
        .testTag(testTag)
        .size(48.dp)
        .clip(CircleShape)
        .clickable(
          role = Role.Button,
          onClickLabel = "Buka notifikasi",
          onClick = onClick,
        ),
    contentAlignment = Alignment.Center,
  ) {
    Box(contentAlignment = Alignment.TopEnd) {
      Surface(
        modifier = Modifier.size(36.dp),
        shape = CircleShape,
        color = Color.White.copy(alpha = if (hasUnread) 0.14f else 0.08f),
        border =
          BorderStroke(
            1.dp,
            ext.heroAccent.copy(alpha = if (hasUnread) 0.65f else 0.30f),
          ),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = if (hasUnread) Icons.Filled.Notifications else Icons.Outlined.Notifications,
            contentDescription =
              if (hasUnread) "$unreadCount notifikasi belum dibaca" else "Notifikasi",
            tint = if (hasUnread) ext.heroAccent else Color.White.copy(alpha = 0.90f),
            modifier = Modifier.size(19.dp),
          )
        }
      }
      if (hasUnread) {
        Box(
          modifier =
            Modifier.offset(x = 3.dp, y = (-3).dp)
              .defaultMinSize(minWidth = 17.dp, minHeight = 17.dp)
              .clip(RoundedCornerShape(99.dp))
              .background(Brush.linearGradient(listOf(Color(0xFFF6DF95), ext.goldAccent)))
              .border(1.5.dp, ext.heroStart, RoundedCornerShape(99.dp))
              .padding(horizontal = 4.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = if (unreadCount > 9) "9+" else unreadCount.toString(),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, lineHeight = 11.sp),
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFF1B1407),
          )
        }
      }
    }
  }
}

@Composable
fun SyncStatusPill(
  status: SyncStatus,
  onSyncClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val (icon, label, tint) =
    when {
      status.isSyncing -> Triple(Icons.Filled.CloudSync, "Sinkron…", Color(0xFFE7C76A))
      !status.isOnline ->
        Triple(
          Icons.Filled.CloudOff,
          if (status.pendingCount > 0) "Offline (${status.pendingCount})" else "Offline",
          Color(0xFFF2877A),
        )
      status.pendingCount > 0 ->
        Triple(Icons.Filled.CloudSync, "Antre (${status.pendingCount})", Color(0xFFE8B55A))
      else -> Triple(Icons.Filled.CloudDone, "Tersinkron", Color(0xFF4FD08A))
    }

  val showText = status.isSyncing || !status.isOnline || status.pendingCount > 0

  Box(
    modifier =
      modifier
        .testTag("sync_status_pill")
        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
        .clip(if (showText) RoundedCornerShape(99.dp) else CircleShape)
        .clickable(onClick = onSyncClick),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = if (showText) RoundedCornerShape(99.dp) else CircleShape,
      color = Color.White.copy(alpha = 0.08f),
      border = BorderStroke(1.dp, tint.copy(alpha = if (showText) 0.45f else 0.28f)),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = if (showText) 10.dp else 9.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(16.dp))
        if (showText) {
          Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White)
        }
      }
    }
  }
}

val PremiumFieldShape = RoundedCornerShape(14.dp)

@Composable
fun premiumFieldColors(): TextFieldColors {
  val ext = LocalExtendedColors.current
  return OutlinedTextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.surface,
    unfocusedContainerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.60f),
    disabledContainerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.40f),
    focusedBorderColor = ext.goldAccent,
    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
    focusedLabelColor = ext.goldText,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    cursorColor = MaterialTheme.colorScheme.primary,
  )
}

@Composable
fun SheetHeader(
  title: String,
  subtitle: String? = null,
) {
  val ext = LocalExtendedColors.current
  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Box(
      modifier =
        Modifier.width(36.dp)
          .height(3.dp)
          .clip(RoundedCornerShape(99.dp))
          .background(Brush.horizontalGradient(listOf(Color(0xFFF3DA8E), ext.goldAccent)))
    )
    Spacer(Modifier.height(2.dp))
    Text(title, style = MaterialTheme.typography.headlineSmall)
    if (!subtitle.isNullOrBlank()) {
      Text(
        subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
fun PremiumSearchField(
  value: String,
  onValueChange: (String) -> Unit,
  placeholder: String,
  modifier: Modifier = Modifier,
  testTag: String = "search_input",
) {
  val ext = LocalExtendedColors.current
  var isFocused by remember { mutableStateOf(false) }
  val focusRequester = remember { FocusRequester() }
  val interactionSource = remember { MutableInteractionSource() }
  val borderColor by
    animateColorAsState(
      targetValue = if (isFocused) ext.goldAccent else MaterialTheme.colorScheme.outline,
      label = "search_border",
    )

  Surface(
    modifier =
      modifier
        .height(48.dp)
        .clickable(
          interactionSource = interactionSource,
          indication = null,
          onClick = { focusRequester.requestFocus() },
        ),
    shape = PremiumFieldShape,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(if (isFocused) 1.5.dp else 1.dp, borderColor),
    tonalElevation = if (ext.isDark) 1.dp else 0.dp,
    shadowElevation = if (ext.isDark) 0.dp else 1.dp,
  ) {
    Row(
      modifier =
        Modifier.fillMaxSize().padding(start = 12.dp, end = if (value.isNotEmpty()) 0.dp else 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Filled.Search,
        contentDescription = null,
        modifier = Modifier.size(18.dp),
        tint =
          if (isFocused || value.isNotEmpty()) ext.goldText
          else MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
        BasicTextField(
          value = value,
          onValueChange = onValueChange,
          singleLine = true,
          maxLines = 1,
          textStyle =
            MaterialTheme.typography.bodyMedium.copy(
              color = MaterialTheme.colorScheme.onSurface,
            ),
          cursorBrush = SolidColor(ext.goldAccent),
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
          modifier =
            Modifier.fillMaxWidth()
              .focusRequester(focusRequester)
              .onFocusChanged { isFocused = it.isFocused }
              .testTag(testTag),
          decorationBox = { innerTextField ->
            if (value.isEmpty()) {
              Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                softWrap = false,
              )
            }
            innerTextField()
          },
        )
      }
      if (value.isNotEmpty()) {
        Box(
          modifier =
            Modifier.size(48.dp)
              .clip(CircleShape)
              .clickable(
                role = Role.Button,
                onClickLabel = "Bersihkan pencarian",
                onClick = { onValueChange("") },
              ),
          contentAlignment = Alignment.Center,
        ) {
          Box(
            modifier =
              Modifier.size(20.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Bersihkan pencarian",
              modifier = Modifier.size(13.dp),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
fun CompactFilterDropdown(
  selectedKey: String,
  options: List<Pair<String, String>>,
  onSelect: (String) -> Unit,
  modifier: Modifier = Modifier,
  testTag: String = "compact_filter_dropdown",
) {
  val ext = LocalExtendedColors.current
  var expanded by remember { mutableStateOf(false) }
  val isFiltered = selectedKey.isNotBlank()
  val selectedLabel = options.firstOrNull { it.first == selectedKey }?.second ?: "Semua"
  val borderColor by
    animateColorAsState(
      targetValue =
        when {
          expanded -> ext.goldAccent
          isFiltered -> ext.goldAccent.copy(alpha = 0.75f)
          else -> MaterialTheme.colorScheme.outline
        },
      label = "filter_border",
    )
  val containerColor by
    animateColorAsState(
      targetValue =
        if (isFiltered) ext.goldSoft.copy(alpha = if (ext.isDark) 0.22f else 0.35f)
        else MaterialTheme.colorScheme.surface,
      label = "filter_bg",
    )

  Box(modifier = modifier) {
    Surface(
      modifier =
        Modifier.fillMaxWidth()
          .height(48.dp)
          .clip(PremiumFieldShape)
          .clickable { expanded = true }
          .testTag(testTag),
      shape = PremiumFieldShape,
      color = containerColor,
      border = BorderStroke(if (expanded) 1.5.dp else 1.dp, borderColor),
      tonalElevation = if (ext.isDark) 1.dp else 0.dp,
      shadowElevation = if (ext.isDark) 0.dp else 1.dp,
    ) {
      Row(
        modifier = Modifier.fillMaxSize().padding(start = 12.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = selectedLabel,
          style =
            MaterialTheme.typography.bodyMedium.copy(
              fontWeight = if (isFiltered) FontWeight.SemiBold else FontWeight.Normal,
            ),
          color = if (isFiltered) ext.goldText else MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          softWrap = false,
          modifier = Modifier.weight(1f),
        )
        Icon(
          imageVector = Icons.Filled.KeyboardArrowDown,
          contentDescription = "Buka pilihan",
          modifier = Modifier.size(18.dp),
          tint = if (isFiltered) ext.goldText else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
      options.forEach { (key, text) ->
        val selected = key == selectedKey
        DropdownMenuItem(
          text = {
            Text(
              text = text,
              style =
                MaterialTheme.typography.bodyMedium.copy(
                  fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                ),
              color = if (selected) ext.goldText else MaterialTheme.colorScheme.onSurface,
            )
          },
          trailingIcon =
            if (selected) {
              {
                Icon(
                  imageVector = Icons.Filled.Check,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                  tint = ext.goldAccent,
                )
              }
            } else {
              null
            },
          onClick = {
            expanded = false
            onSelect(key)
          },
        )
      }
    }
  }
}

@Composable
fun SelectDropdown(
  label: String,
  selectedKey: String,
  options: List<Pair<String, String>>,
  onSelect: (String) -> Unit,
  modifier: Modifier = Modifier,
  testTag: String = "dropdown_field",
) {
  var expanded by remember { mutableStateOf(false) }
  val selectedLabel = options.firstOrNull { it.first == selectedKey }?.second ?: "Pilih..."

  Box(modifier = modifier) {
    OutlinedTextField(
      value = selectedLabel,
      onValueChange = {},
      readOnly = true,
      label = if (label.isNotEmpty()) { { Text(label) } } else null,
      trailingIcon = {
        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Buka pilihan")
      },
      modifier = Modifier.fillMaxWidth().testTag(testTag),
      shape = PremiumFieldShape,
      colors = premiumFieldColors(),
      singleLine = true,
    )
    Box(
      modifier =
        Modifier.matchParentSize()
          .clip(PremiumFieldShape)
          .clickable { expanded = true }
    )
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
      options.forEach { (key, text) ->
        DropdownMenuItem(
          text = { Text(text, style = MaterialTheme.typography.bodyMedium) },
          onClick = {
            expanded = false
            onSelect(key)
          },
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerField(
  label: String,
  dateIso: String,
  onDateChange: (String) -> Unit,
  modifier: Modifier = Modifier,
  testTag: String = "date_picker_field",
) {
  var showDialog by remember { mutableStateOf(false) }

  Box(modifier = modifier) {
    OutlinedTextField(
      value = if (dateIso.isBlank()) "–" else "${CourseHelpers.tglID(dateIso)} ($dateIso)",
      onValueChange = {},
      readOnly = true,
      label = { Text(label) },
      trailingIcon = { Icon(Icons.Filled.CalendarMonth, contentDescription = "Pilih tanggal") },
      modifier = Modifier.fillMaxWidth().testTag(testTag),
      shape = PremiumFieldShape,
      colors = premiumFieldColors(),
      singleLine = true,
    )
    Box(
      modifier =
        Modifier.matchParentSize()
          .clip(PremiumFieldShape)
          .clickable { showDialog = true }
    )
  }

  if (showDialog) {
    val initialMillis =
      remember(dateIso) {
        CourseHelpers.parseIsoDate(dateIso)?.time ?: System.currentTimeMillis()
      }
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
      onDismissRequest = { showDialog = false },
      confirmButton = {
        TextButton(
          onClick = {
            val ms = pickerState.selectedDateMillis
            if (ms != null) {
              onDateChange(CourseHelpers.formatIsoDate(Date(ms)))
            }
            showDialog = false
          }
        ) {
          Text("Pilih")
        }
      },
      dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Batal") } },
    ) {
      DatePicker(state = pickerState)
    }
  }
}

@Composable
fun TwoStepDeleteButton(
  onDelete: () -> Unit,
  modifier: Modifier = Modifier,
  label: String = "Hapus",
  confirmLabel: String = "Yakin hapus?",
) {
  val ext = LocalExtendedColors.current
  var armed by remember { mutableStateOf(false) }
  val bg by animateColorAsState(if (armed) ext.badFg else ext.badBg, label = "del_bg")
  val fg by animateColorAsState(if (armed) Color.White else ext.badFg, label = "del_fg")

  Button(
    onClick = {
      if (armed) {
        armed = false
        onDelete()
      } else {
        armed = true
      }
    },
    modifier = modifier.defaultMinSize(minHeight = 48.dp).testTag("delete_button"),
    colors = ButtonDefaults.buttonColors(containerColor = bg, contentColor = fg),
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, ext.badFg.copy(alpha = if (armed) 0.8f else 0.25f)),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
  ) {
    Text(if (armed) confirmLabel else label, fontWeight = FontWeight.Bold)
  }
}

@Composable
fun PrimaryButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  testTag: String = "primary_button",
  leadingIcon: ImageVector? = null,
) {
  val ext = LocalExtendedColors.current
  val shape = RoundedCornerShape(14.dp)
  val bgBrush =
    if (enabled) {
      Brush.horizontalGradient(
        listOf(MaterialTheme.colorScheme.primary, if (ext.isDark) Color(0xFF1F9A58) else ext.heroStart)
      )
    } else {
      Brush.horizontalGradient(
        listOf(
          MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
          MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
        )
      )
    }
  val contentColor =
    if (enabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
  Surface(
    modifier =
      modifier
        .defaultMinSize(minHeight = 48.dp)
        .clip(shape)
        .background(bgBrush)
        .clickable(enabled = enabled, onClick = onClick)
        .testTag(testTag),
    shape = shape,
    color = Color.Transparent,
    border =
      BorderStroke(
        1.dp,
        if (enabled) ext.heroAccent.copy(alpha = 0.35f) else Color.Transparent,
      ),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (leadingIcon != null) {
        Icon(
          imageVector = leadingIcon,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
          tint = contentColor,
        )
        Spacer(Modifier.width(6.dp))
      }
      Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = contentColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun GhostButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  testTag: String = "ghost_button",
  leadingIcon: ImageVector? = null,
) {
  OutlinedButton(
    onClick = onClick,
    enabled = enabled,
    modifier = modifier.defaultMinSize(minHeight = 48.dp).testTag(testTag),
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    colors =
      ButtonDefaults.outlinedButtonColors(
        containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.55f),
        contentColor = MaterialTheme.colorScheme.onSurface,
      ),
    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
  ) {
    if (leadingIcon != null) {
      Icon(
        imageVector = leadingIcon,
        contentDescription = null,
        modifier = Modifier.size(16.dp),
        tint = MaterialTheme.colorScheme.primary,
      )
      Spacer(Modifier.width(6.dp))
    }
    Text(
      text,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.SemiBold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun GoldButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  testTag: String = "gold_button",
) {
  val ext = LocalExtendedColors.current
  val shape = RoundedCornerShape(14.dp)
  val goldBrush =
    if (enabled) {
      Brush.horizontalGradient(listOf(Color(0xFFF3DA8E), ext.goldAccent))
    } else {
      Brush.horizontalGradient(
        listOf(
          MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
          MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
        )
      )
    }
  Surface(
    modifier =
      modifier
        .defaultMinSize(minHeight = 48.dp)
        .clip(shape)
        .background(goldBrush)
        .clickable(enabled = enabled, onClick = onClick)
        .testTag(testTag),
    shape = shape,
    color = Color.Transparent,
    border =
      BorderStroke(
        1.dp,
        if (enabled) Color.White.copy(alpha = 0.45f) else Color.Transparent,
      ),
  ) {
    Box(
      modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.ExtraBold,
        color = if (enabled) Color(0xFF1B1407) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerField(
  label: String,
  time24: String,
  onTimeChange: (String) -> Unit,
  modifier: Modifier = Modifier,
  testTag: String = "time_picker_field",
) {
  var showDialog by remember { mutableStateOf(false) }

  Box(modifier = modifier) {
    OutlinedTextField(
      value = time24.ifBlank { "07:00" },
      onValueChange = {},
      readOnly = true,
      label = { Text(label) },
      trailingIcon = { Icon(Icons.Filled.AccessTime, contentDescription = "Pilih jam") },
      modifier = Modifier.fillMaxWidth().testTag(testTag),
      shape = PremiumFieldShape,
      colors = premiumFieldColors(),
      singleLine = true,
    )
    Box(
      modifier =
        Modifier.matchParentSize()
          .clip(PremiumFieldShape)
          .clickable { showDialog = true }
    )
  }

  if (showDialog) {
    val parts = time24.split(":")
    val initH = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 7
    val initM = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
    val pickerState = rememberTimePickerState(initialHour = initH, initialMinute = initM, is24Hour = true)
    AlertDialog(
      onDismissRequest = { showDialog = false },
      title = { Text(label, style = MaterialTheme.typography.titleLarge) },
      text = { TimePicker(state = pickerState) },
      confirmButton = {
        TextButton(
          onClick = {
            val formatted = String.format(Locale.US, "%02d:%02d", pickerState.hour, pickerState.minute)
            onTimeChange(formatted)
            showDialog = false
          }
        ) {
          Text("Pilih")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDialog = false }) { Text("Batal") }
      },
    )
  }
}
