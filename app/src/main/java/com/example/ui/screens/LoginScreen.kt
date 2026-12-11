package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.LoginUiState
import com.example.ui.components.PremiumFieldShape
import com.example.ui.components.PrimaryButton
import com.example.ui.components.ThemeTogglePill
import com.example.ui.components.premiumFieldColors
import com.example.ui.theme.LocalExtendedColors

@Composable
fun LoginScreen(
  state: LoginUiState,
  isDark: Boolean,
  onRoleChange: (String) -> Unit,
  onUsernameChange: (String) -> Unit,
  onPasswordChange: (String) -> Unit,
  onSubmit: () -> Unit,
  onToggleTheme: () -> Unit,
) {
  val ext = LocalExtendedColors.current
  val focusManager = LocalFocusManager.current
  var showPassword by remember { mutableStateOf(false) }
  val isAdmin = state.role == "admin"

  Box(modifier = Modifier.fillMaxSize()) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              colors = listOf(ext.heroEnd, ext.heroStart, ext.heroStart)
            )
          )
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(ext.heroAccent.copy(alpha = 0.22f), Color.Transparent),
            center = Offset(size.width * 0.5f, size.height * 0.18f),
            radius = size.minDimension * 0.65f,
          ),
          center = Offset(size.width * 0.5f, size.height * 0.18f),
          radius = size.minDimension * 0.65f,
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.05f), Color.Transparent),
            center = Offset(size.width * 0.85f, size.height * 0.82f),
            radius = size.minDimension * 0.55f,
          ),
          center = Offset(size.width * 0.85f, size.height * 0.82f),
          radius = size.minDimension * 0.55f,
        )
      }
    }
    Box(
      modifier =
        Modifier.fillMaxSize()
          .safeDrawingPadding()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 28.dp),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Image(
          painter = painterResource(R.drawable.logo_ruang_kursus),
          contentDescription = "Logo Ruang Kursus",
          modifier = Modifier.size(96.dp),
          contentScale = ContentScale.Fit,
        )
        Spacer(Modifier.height(12.dp))
        Text(
          text = "Ruang Kursus",
          style = MaterialTheme.typography.displaySmall,
          color = Color.White,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          text = "Lembaga kursus komputer",
          style = MaterialTheme.typography.bodyLarge,
          color = ext.heroMuted,
        )
        Spacer(Modifier.height(24.dp))

        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(24.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, ext.goldAccent.copy(alpha = 0.25f)),
          tonalElevation = 4.dp,
          shadowElevation = 14.dp,
        ) {
          Column(modifier = Modifier.padding(22.dp)) {
            // Segmented role picker
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(14.dp))
                  .background(MaterialTheme.colorScheme.background)
                  .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                  .padding(4.dp),
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              listOf("admin" to "Instruktur", "siswa" to "Siswa").forEach { (roleKey, label) ->
                val selected = state.role == roleKey
                val bg by
                  animateColorAsState(
                    if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                    label = "role_bg",
                  )
                val fg by
                  animateColorAsState(
                    if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    label = "role_fg",
                  )
                Box(
                  modifier =
                    Modifier.weight(1f)
                      .height(44.dp)
                      .clip(RoundedCornerShape(11.dp))
                      .background(bg)
                      .then(
                        if (selected) {
                          Modifier.border(
                            1.dp,
                            ext.goldAccent.copy(alpha = 0.35f),
                            RoundedCornerShape(11.dp),
                          )
                        } else {
                          Modifier
                        }
                      )
                      .clickable(enabled = !state.isLoading) { onRoleChange(roleKey) }
                      .testTag("role_tab_$roleKey"),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = fg,
                  )
                }
              }
            }

            Spacer(Modifier.height(18.dp))

            OutlinedTextField(
              value = state.username,
              onValueChange = onUsernameChange,
              enabled = !state.isLoading,
              label = { Text(if (isAdmin) "Nama pengguna" else "Nomor WhatsApp") },
              placeholder = { Text(if (isAdmin) "Nama pengguna" else "08xxxxxxxxxx") },
              leadingIcon = {
                Icon(
                  imageVector =
                    if (isAdmin) Icons.Outlined.Person else Icons.Outlined.PhoneAndroid,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              },
              singleLine = true,
              keyboardOptions =
                KeyboardOptions(
                  capitalization = KeyboardCapitalization.None,
                  keyboardType = if (isAdmin) KeyboardType.Text else KeyboardType.Phone,
                  imeAction = ImeAction.Next,
                ),
              keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
              modifier = Modifier.fillMaxWidth().testTag("login_username_input"),
              shape = PremiumFieldShape,
              colors = premiumFieldColors(),
            )

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
              value = state.password,
              onValueChange = { next ->
                val filtered = if (!isAdmin) next.take(6) else next
                onPasswordChange(filtered)
              },
              enabled = !state.isLoading,
              label = { Text(if (isAdmin) "Kata sandi" else "PIN") },
              placeholder = {
                Text(if (isAdmin) "Kata sandi" else "4 digit terakhir nomor WA")
              },
              leadingIcon = {
                Icon(
                  imageVector = Icons.Outlined.Lock,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              },
              singleLine = true,
              visualTransformation =
                if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
              trailingIcon = {
                IconButton(onClick = { showPassword = !showPassword }) {
                  Icon(
                    imageVector =
                      if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = if (showPassword) "Sembunyikan sandi" else "Lihat sandi",
                  )
                }
              },
              keyboardOptions =
                KeyboardOptions(
                  keyboardType =
                    if (isAdmin) KeyboardType.Password else KeyboardType.NumberPassword,
                  imeAction = ImeAction.Done,
                ),
              keyboardActions = KeyboardActions(onDone = { onSubmit() }),
              modifier = Modifier.fillMaxWidth().testTag("login_password_input"),
              shape = PremiumFieldShape,
              colors = premiumFieldColors(),
            )

            AnimatedVisibility(visible = !state.error.isNullOrBlank()) {
              Text(
                text = state.error.orEmpty(),
                color = ext.badFg,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 10.dp).testTag("login_error_text"),
              )
            }

            Spacer(Modifier.height(18.dp))

            PrimaryButton(
              text = if (state.isLoading) "Memverifikasi…" else "Masuk",
              onClick = onSubmit,
              enabled = !state.isLoading,
              modifier = Modifier.fillMaxWidth(),
              testTag = "login_submit_button",
            )

            AnimatedVisibility(visible = !isAdmin) {
              Surface(
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                shape = RoundedCornerShape(16.dp),
                color = ext.goldSoft,
                border = BorderStroke(1.dp, ext.goldAccent.copy(alpha = 0.45f)),
              ) {
                Row(
                  modifier = Modifier.padding(14.dp),
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                  verticalAlignment = Alignment.Top,
                ) {
                  Box(
                    modifier =
                      Modifier.size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                          Brush.linearGradient(listOf(Color(0xFFF7DF93), Color(0xFFC49A32)))
                        ),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      Icons.Filled.Key,
                      contentDescription = null,
                      tint = Color(0xFF173A24),
                      modifier = Modifier.size(20.dp),
                    )
                  }
                  Column {
                    Text(
                      "Gunakan PIN dari instruktur",
                      style = MaterialTheme.typography.titleSmall,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                      "Belum diberi PIN? Masukkan 4 digit terakhir nomor WhatsApp Anda.",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }
          }
        }

        Spacer(Modifier.height(18.dp))
        ThemeTogglePill(isDark = isDark, onToggle = onToggleTheme)
      }
    }

    AnimatedVisibility(
      visible = state.isLoading,
      enter = fadeIn(tween(200)),
      exit = fadeOut(tween(180)),
    ) {
      LuxuryLoginLoadingOverlay(isAdmin = isAdmin)
    }
  }
}

@Composable
private fun LuxuryLoginLoadingOverlay(isAdmin: Boolean) {
  val ext = LocalExtendedColors.current
  val infinite = rememberInfiniteTransition(label = "login_loading")
  val rotation by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(tween(1900, easing = LinearEasing)),
    label = "login_ring_rot",
  )
  val pulse by infinite.animateFloat(
    initialValue = 0.55f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
    label = "login_ring_pulse",
  )

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(Color(0xFF061B10).copy(alpha = 0.72f))
        .clickable(enabled = false) {}
        .padding(24.dp)
        .testTag("login_loading_overlay"),
    contentAlignment = Alignment.Center,
  ) {
    AnimatedVisibility(
      visible = true,
      enter = scaleIn(initialScale = 0.94f) + fadeIn(),
      exit = scaleOut() + fadeOut(),
    ) {
      Surface(
        modifier = Modifier.widthIn(max = 320.dp).fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, ext.heroAccent.copy(alpha = 0.45f)),
        shadowElevation = 20.dp,
      ) {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .background(Brush.verticalGradient(listOf(ext.heroEnd, ext.heroStart)))
              .padding(horizontal = 24.dp, vertical = 28.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(modifier = Modifier.size(96.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
              drawCircle(
                color = ext.heroAccent.copy(alpha = 0.14f * pulse),
                radius = size.minDimension * 0.46f,
              )
              rotate(rotation) {
                drawArc(
                  brush = Brush.sweepGradient(
                    listOf(Color.Transparent, ext.heroAccent.copy(alpha = 0.25f), ext.heroAccent, Color.Transparent)
                  ),
                  startAngle = 0f,
                  sweepAngle = 250f,
                  useCenter = false,
                  style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                )
              }
            }
            Image(
              painter = painterResource(R.drawable.logo_ruang_kursus),
              contentDescription = null,
              modifier = Modifier.size(62.dp),
              contentScale = ContentScale.Fit,
            )
          }

          Text(
            text = "Memverifikasi Akses",
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
          )
          Text(
            text = if (isAdmin) "Menyiapkan panel instruktur dan data kursus…" else "Menyiapkan jadwal, modul, dan tagihan Anda…",
            style = MaterialTheme.typography.bodySmall,
            color = ext.heroMuted,
            textAlign = TextAlign.Center,
          )
          Spacer(Modifier.height(4.dp))
          LinearProgressIndicator(
            modifier = Modifier.width(176.dp).height(4.dp).clip(RoundedCornerShape(99.dp)),
            color = ext.heroAccent,
            trackColor = Color.White.copy(alpha = 0.14f),
          )
        }
      }
    }
  }
}
