package com.example.ui.sheets

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.Base64
import android.webkit.WebView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.CourseState
import com.example.data.model.Modul
import com.example.data.model.ModuleType
import com.example.ui.components.GhostButton
import com.example.ui.components.GoldButton
import com.example.ui.components.PrimaryButton
import com.example.ui.components.StatusTag
import com.example.ui.components.TagTone
import com.example.ui.theme.LocalExtendedColors
import com.example.util.CourseHelpers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun ModuleViewerDialog(
  state: CourseState,
  modul: Modul,
  onDismiss: () -> Unit,
  onMarkDone: (String, Boolean) -> Unit,
  onOpenNext: (Modul) -> Unit,
) {
  val context = LocalContext.current
  val ext = LocalExtendedColors.current
  val isStudent = state.role == "siswa"
  val mods = remember(state.m, modul.k) { CourseHelpers.modulesOf(state, modul.k) }
  val modIndex = remember(mods, modul.id) { mods.indexOfFirst { it.id == modul.id } }
  val nextModul = if (modIndex >= 0) mods.getOrNull(modIndex + 1) else null
  val isDone = isStudent && CourseHelpers.isModuleDone(state, state.me, modul.id)
  val moduleType = ModuleType.fromKey(modul.tipe)

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier =
        Modifier.fillMaxWidth(0.95f)
          .widthIn(max = 760.dp)
          .fillMaxHeight(0.88f)
          .testTag("module_viewer_dialog"),
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, ext.goldAccent.copy(alpha = 0.35f)),
      tonalElevation = 4.dp,
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(3.dp)
              .background(Brush.horizontalGradient(listOf(ext.heroEnd, ext.goldAccent, ext.heroStart)))
        )
        // Header
        Row(
          modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 8.dp, top = 14.dp, bottom = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              StatusTag(moduleType.label, TagTone.GOLD)
              if (modIndex >= 0) {
                Text(
                  "Modul ${modIndex + 1} dari ${mods.size}",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Spacer(Modifier.height(4.dp))
            Text(
              modul.judul,
              style = MaterialTheme.typography.titleLarge,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(48.dp).testTag("close_module_viewer_button"),
          ) {
            Icon(Icons.Filled.Close, contentDescription = "Tutup materi")
          }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        // Body
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
          when (moduleType) {
            ModuleType.TEKS -> {
              Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
              ) {
                if (modul.isi.isNotBlank()) {
                  Text(
                    text = modul.isi,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                } else {
                  Text(
                    text = "Tidak ada teks materi.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (modul.link.isNotBlank()) {
                  GhostButton(
                    text = "Buka tautan materi",
                    onClick = { openExternalUrl(context, modul.link) },
                    testTag = "open_module_link_button",
                  )
                }
              }
            }

            ModuleType.HTML -> {
              val isDark = ext.isDark
              val htmlDoc = remember(modul.isi, isDark) { buildSanitizedHtmlDoc(modul.isi, isDark) }
              Column(modifier = Modifier.fillMaxSize()) {
                AndroidView(
                  factory = { ctx ->
                    WebView(ctx).apply {
                      settings.javaScriptEnabled = false
                      settings.allowFileAccess = false
                      settings.allowContentAccess = false
                      settings.setSupportZoom(true)
                      settings.builtInZoomControls = true
                      settings.displayZoomControls = false
                      setBackgroundColor(AndroidColor.TRANSPARENT)
                    }
                  },
                  update = { webView ->
                    webView.loadDataWithBaseURL(null, htmlDoc, "text/html", "UTF-8", null)
                  },
                  modifier = Modifier.weight(1f).fillMaxWidth(),
                )
                if (modul.link.isNotBlank()) {
                  HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                  Box(modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
                    GhostButton(
                      text = "Buka tautan materi",
                      onClick = { openExternalUrl(context, modul.link) },
                      testTag = "open_html_link_button",
                    )
                  }
                }
              }
            }

            ModuleType.PDF -> {
              PdfModuleContent(modul = modul)
            }

            ModuleType.VIDEO -> {
              VideoModuleContent(modul = modul)
            }
          }
        }

        // Student Completion Footer
        if (isStudent) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outline)
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            if (isDone) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Box(
                  modifier = Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(ext.okBg),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(Icons.Filled.Check, contentDescription = null, tint = ext.okFg, modifier = Modifier.size(18.dp))
                }
                Text(
                  "Sudah dipelajari",
                  style = MaterialTheme.typography.titleSmall,
                  color = ext.okFg,
                )
              }
              if (nextModul != null) {
                PrimaryButton(
                  text = "Lanjut modul ${modIndex + 2}",
                  onClick = { onOpenNext(nextModul) },
                  testTag = "next_module_button",
                )
              } else {
                GhostButton(text = "Tutup", onClick = onDismiss)
              }
            } else {
              Text(
                if (nextModul != null) "Tandai selesai untuk membuka modul berikutnya" else "Modul terakhir kelas",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f).padding(end = 10.dp),
              )
              PrimaryButton(
                text = if (nextModul != null) "Tandai selesai & lanjut" else "Tandai selesai",
                onClick = { onMarkDone(modul.id, nextModul != null) },
                testTag = "mark_module_done_button",
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PdfModuleContent(modul: Modul) {
  val context = LocalContext.current
  val ext = LocalExtendedColors.current
  var pages by remember(modul.id, modul.file) { mutableStateOf<List<Bitmap>>(emptyList()) }
  var isLoading by remember(modul.id, modul.file) { mutableStateOf(modul.file.isNotBlank()) }
  var errorMsg by remember(modul.id, modul.file) { mutableStateOf<String?>(null) }

  LaunchedEffect(modul.id, modul.file) {
    if (modul.file.isBlank()) {
      isLoading = false
      return@LaunchedEffect
    }
    isLoading = true
    errorMsg = null
    val result =
      withContext(Dispatchers.IO) {
        runCatching {
          val b64 = modul.file.substringAfter("base64,", modul.file)
          val bytes = Base64.decode(b64, Base64.DEFAULT)
          val pdfFile = File(context.cacheDir, "mod_${modul.id}.pdf")
          pdfFile.writeBytes(bytes)
          val rendered = mutableListOf<Bitmap>()
          ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
              val maxPages = minOf(renderer.pageCount, 30)
              for (i in 0 until maxPages) {
                renderer.openPage(i).use { page ->
                  val targetW = 1080
                  val scale = targetW.toFloat() / page.width.coerceAtLeast(1)
                  val targetH = (page.height * scale).toInt().coerceAtLeast(1)
                  val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                  bmp.eraseColor(AndroidColor.WHITE)
                  page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                  rendered.add(bmp)
                }
              }
            }
          }
          rendered.toList()
        }
      }
    result.fold(
      onSuccess = {
        pages = it
        isLoading = false
      },
      onFailure = {
        errorMsg = "Berkas PDF tidak dapat dirender langsung."
        isLoading = false
      },
    )
  }

  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    if (modul.fname.isNotBlank() || modul.link.isNotBlank()) {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = ext.goldSoft,
        border = BorderStroke(1.dp, ext.goldAccent.copy(alpha = 0.35f)),
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = ext.goldText)
          Column(modifier = Modifier.weight(1f)) {
            Text(
              modul.fname.ifBlank { "Materi PDF" },
              style = MaterialTheme.typography.titleSmall,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (pages.isNotEmpty()) {
              Text(
                "${pages.size} halaman",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          if (modul.link.isNotBlank()) {
            GhostButton(
              text = "Buka tautan",
              onClick = { openExternalUrl(context, modul.link) },
              testTag = "open_pdf_link_button",
            )
          }
        }
      }
    }

    if (modul.isi.isNotBlank()) {
      Text(modul.isi, style = MaterialTheme.typography.bodyMedium)
    }

    when {
      isLoading -> {
        Column(
          modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          CircularProgressIndicator(color = ext.goldAccent, modifier = Modifier.size(30.dp), strokeWidth = 2.5.dp)
          Text(
            "Menyiapkan halaman PDF…",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      errorMsg != null -> {
        Text(errorMsg.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = ext.badFg)
      }
      pages.isEmpty() && modul.link.isBlank() -> {
        Text(
          "Belum ada file PDF atau tautan.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      else -> {
        pages.forEachIndexed { idx, bmp ->
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shadowElevation = 2.dp,
          ) {
            Image(
              bitmap = bmp.asImageBitmap(),
              contentDescription = "Halaman PDF ${idx + 1}",
              modifier = Modifier.fillMaxWidth(),
              contentScale = ContentScale.FillWidth,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun VideoModuleContent(modul: Modul) {
  val context = LocalContext.current
  val ext = LocalExtendedColors.current
  val ytId = remember(modul.link) { CourseHelpers.youtubeId(modul.link) }

  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(18.dp),
      color = ext.heroStart,
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .background(Brush.linearGradient(listOf(ext.heroEnd, ext.heroStart)))
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier =
            Modifier.size(64.dp)
              .clip(RoundedCornerShape(18.dp))
              .background(ext.heroAccent.copy(alpha = 0.2f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            Icons.Filled.PlayArrow,
            contentDescription = null,
            tint = ext.heroAccent,
            modifier = Modifier.size(36.dp),
          )
        }
        Text(
          if (ytId != null) "Video YouTube ($ytId)" else "Materi Video",
          style = MaterialTheme.typography.titleMedium,
          color = Color.White,
        )
        if (modul.link.isNotBlank()) {
          GoldButton(
            text = "Putar video",
            onClick = { openExternalUrl(context, modul.link) },
            testTag = "open_video_button",
          )
        } else {
          Text(
            "Tautan video belum ditambahkan.",
            style = MaterialTheme.typography.bodySmall,
            color = ext.heroMuted,
          )
        }
      }
    }

    if (modul.isi.isNotBlank()) {
      Text("Catatan materi", style = MaterialTheme.typography.titleSmall)
      Text(modul.isi, style = MaterialTheme.typography.bodyLarge)
    }
  }
}

private fun openExternalUrl(context: android.content.Context, rawUrl: String) {
  val trimmed = rawUrl.trim()
  if (trimmed.isEmpty()) return
  val normalized =
    if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed else "https://$trimmed"
  runCatching {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
  }
}

private fun buildSanitizedHtmlDoc(body: String, isDark: Boolean): String {
  val bg = if (isDark) "#0E1C14" else "#FFFFFF"
  val ink = if (isDark) "#EFF5F1" else "#12241A"
  val accent = if (isDark) "#4FD08A" else "#00753A"
  val codeBg = if (isDark) "#15291E" else "#F4F6F5"
  return """
    <!DOCTYPE html>
    <html>
    <head>
      <meta name="viewport" content="width=device-width, initial-scale=1.0">
      <style>
        body {
          font-family: sans-serif;
          line-height: 1.68;
          color: $ink;
          background: $bg;
          padding: 16px;
          margin: 0;
          word-wrap: break-word;
        }
        h1, h2, h3 { color: $accent; margin-top: 16px; }
        pre, code {
          background: $codeBg;
          padding: 4px 7px;
          border-radius: 6px;
          font-family: monospace;
          overflow-x: auto;
        }
        pre { padding: 12px; }
        img { max-width: 100%; height: auto; border-radius: 10px; }
        table { border-collapse: collapse; width: 100%; margin: 10px 0; }
        th, td { border: 1px solid rgba(128,128,128,0.3); padding: 8px; text-align: left; }
        a { color: $accent; }
      </style>
    </head>
    <body>$body</body>
    </html>
  """.trimIndent()
}
