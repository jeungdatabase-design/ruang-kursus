package com.example.ui.sheets

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.Base64
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import androidx.compose.runtime.DisposableEffect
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

private class PdfRenderSession(
  private val file: File,
  private val pfd: ParcelFileDescriptor,
  private val renderer: PdfRenderer,
) {
  val pageCount: Int = renderer.pageCount
  private val mutex = Mutex()
  @Volatile var isClosed: Boolean = false
    private set

  suspend fun renderPage(index: Int, targetWidth: Int = 1080): Bitmap? =
    mutex.withLock {
      if (isClosed || index < 0 || index >= pageCount) return@withLock null
      runCatching {
        renderer.openPage(index).use { page ->
          val pageW = page.width.coerceAtLeast(1)
          val pageH = page.height.coerceAtLeast(1)
          val scale = targetWidth.toFloat() / pageW.toFloat()
          val targetH = (pageH * scale).toInt().coerceIn(1, 4096)
          val bmp = Bitmap.createBitmap(targetWidth, targetH, Bitmap.Config.ARGB_8888)
          bmp.eraseColor(AndroidColor.WHITE)
          page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
          bmp
        }
      }.getOrNull()
    }

  suspend fun closeSafely() {
    mutex.withLock {
      if (isClosed) return@withLock
      isClosed = true
      runCatching { renderer.close() }
      runCatching { pfd.close() }
      runCatching { file.delete() }
    }
  }
}

@Composable
fun ModuleViewerDialog(
  state: CourseState,
  modul: Modul,
  onDismiss: () -> Unit,
  onMarkDone: (String, Boolean) -> Unit,
  onOpenNext: (Modul) -> Unit,
  onShowToast: (String) -> Unit = {},
  onCopyText: (String, String) -> Unit = { _, _ -> },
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
                    onClick = { openExternalUrl(context, modul.link, onShowToast) },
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
                      settings.domStorageEnabled = false
                      settings.setSupportZoom(true)
                      settings.builtInZoomControls = true
                      settings.displayZoomControls = false
                      setBackgroundColor(AndroidColor.TRANSPARENT)
                      webViewClient =
                        object : WebViewClient() {
                          override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?,
                          ): Boolean {
                            val url = request?.url?.toString().orEmpty()
                            if (url.startsWith("http://") || url.startsWith("https://")) {
                              openExternalUrl(ctx, url, onShowToast)
                            }
                            return true
                          }
                        }
                    }
                  },
                  update = { webView ->
                    webView.loadDataWithBaseURL(null, htmlDoc, "text/html", "UTF-8", null)
                  },
                  onRelease = { webView ->
                    webView.stopLoading()
                    webView.loadUrl("about:blank")
                    webView.clearHistory()
                    webView.removeAllViews()
                    webView.destroy()
                  },
                  modifier = Modifier.weight(1f).fillMaxWidth(),
                )
                if (modul.link.isNotBlank()) {
                  HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                  Box(modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
                    GhostButton(
                      text = "Buka tautan materi",
                      onClick = { openExternalUrl(context, modul.link, onShowToast) },
                      testTag = "open_html_link_button",
                    )
                  }
                }
              }
            }

            ModuleType.PDF -> {
              PdfModuleContent(modul = modul, onShowToast = onShowToast)
            }

            ModuleType.VIDEO -> {
              VideoModuleContent(
                modul = modul,
                onShowToast = onShowToast,
                onCopyText = onCopyText,
              )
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
private fun PdfModuleContent(
  modul: Modul,
  onShowToast: (String) -> Unit,
) {
  val context = LocalContext.current
  val ext = LocalExtendedColors.current
  var session by remember(modul.id, modul.file) { mutableStateOf<PdfRenderSession?>(null) }
  var isLoading by remember(modul.id, modul.file) { mutableStateOf(modul.file.isNotBlank()) }
  var errorMsg by remember(modul.id, modul.file) { mutableStateOf<String?>(null) }

  DisposableEffect(session) {
    val active = session
    onDispose {
      if (active != null) {
        CoroutineScope(Dispatchers.IO).launch { active.closeSafely() }
      }
    }
  }

  LaunchedEffect(modul.id, modul.file) {
    session = null
    if (modul.file.isBlank()) {
      isLoading = false
      return@LaunchedEffect
    }
    isLoading = true
    errorMsg = null
    val result =
      withContext(Dispatchers.IO) {
        var createdFile: File? = null
        var openedPfd: ParcelFileDescriptor? = null
        var openedRenderer: PdfRenderer? = null
        val outcome =
          runCatching {
            // Clean up legacy root mod_*.pdf files and previous cached PDFs
            context.cacheDir
              .listFiles { f -> f.isFile && f.name.startsWith("mod_") && f.name.endsWith(".pdf") }
              ?.forEach { it.delete() }
            val pdfDir = File(context.cacheDir, "pdf_cache").apply { mkdirs() }
            pdfDir.listFiles()?.forEach { it.delete() }

            val b64 = modul.file.substringAfter("base64,", modul.file)
            val bytes = Base64.decode(b64, Base64.DEFAULT)
            val safeId = modul.id.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "modul" }
            val pdfFile = File.createTempFile("mod_${safeId}_", ".pdf", pdfDir)
            createdFile = pdfFile
            pdfFile.writeBytes(bytes)
            val pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
            openedPfd = pfd
            val renderer = PdfRenderer(pfd)
            openedRenderer = renderer
            PdfRenderSession(file = pdfFile, pfd = pfd, renderer = renderer)
          }

        if (outcome.isFailure || !isActive) {
          withContext(NonCancellable) {
            runCatching { openedRenderer?.close() }
            runCatching { openedPfd?.close() }
            runCatching { createdFile?.delete() }
          }
        }
        outcome
      }

    if (!isActive) return@LaunchedEffect
    result.fold(
      onSuccess = {
        session = it
        isLoading = false
      },
      onFailure = {
        errorMsg = "Berkas PDF tidak dapat dirender langsung."
        isLoading = false
      },
    )
  }

  val activeSession = session
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(18.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    if (modul.fname.isNotBlank() || modul.link.isNotBlank()) {
      item(key = "pdf_header") {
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
              if (activeSession != null) {
                Text(
                  "${activeSession.pageCount} halaman",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            if (modul.link.isNotBlank()) {
              GhostButton(
                text = "Buka tautan",
                onClick = { openExternalUrl(context, modul.link, onShowToast) },
                testTag = "open_pdf_link_button",
              )
            }
          }
        }
      }
    }

    if (modul.isi.isNotBlank()) {
      item(key = "pdf_desc") {
        Text(modul.isi, style = MaterialTheme.typography.bodyMedium)
      }
    }

    when {
      isLoading -> {
        item(key = "pdf_loading") {
          Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            CircularProgressIndicator(color = ext.goldAccent, modifier = Modifier.size(30.dp), strokeWidth = 2.5.dp)
            Text(
              "Menyiapkan dokumen PDF…",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
      errorMsg != null -> {
        item(key = "pdf_error") {
          Text(errorMsg.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = ext.badFg)
        }
      }
      (activeSession == null || activeSession.pageCount == 0) && modul.link.isBlank() -> {
        item(key = "pdf_empty") {
          Text(
            "Belum ada file PDF atau tautan.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      activeSession != null && activeSession.pageCount > 0 -> {
        items(
          count = activeSession.pageCount,
          key = { idx -> "${modul.id}_page_$idx" },
        ) { idx ->
          PdfPageItem(session = activeSession, pageIndex = idx)
        }
      }
    }
  }
}

@Composable
private fun PdfPageItem(
  session: PdfRenderSession,
  pageIndex: Int,
) {
  val ext = LocalExtendedColors.current
  var bitmap by remember(session, pageIndex) { mutableStateOf<Bitmap?>(null) }
  var pageFailed by remember(session, pageIndex) { mutableStateOf(false) }

  DisposableEffect(session, pageIndex) {
    onDispose {
      val toRecycle = bitmap
      bitmap = null
      if (toRecycle != null && !toRecycle.isRecycled) {
        toRecycle.recycle()
      }
    }
  }

  LaunchedEffect(session, pageIndex) {
    pageFailed = false
    val rendered = withContext(Dispatchers.IO) { session.renderPage(pageIndex) }
    if (!isActive) {
      if (rendered != null && !rendered.isRecycled) rendered.recycle()
      return@LaunchedEffect
    }
    if (rendered != null) {
      val prev = bitmap
      bitmap = rendered
      if (prev != null && prev !== rendered && !prev.isRecycled) prev.recycle()
    } else if (!session.isClosed) {
      pageFailed = true
    }
  }

  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    shadowElevation = 2.dp,
  ) {
    val activeBitmap = bitmap
    when {
      activeBitmap != null && !activeBitmap.isRecycled -> {
        Image(
          bitmap = activeBitmap.asImageBitmap(),
          contentDescription = "Halaman PDF ${pageIndex + 1}",
          modifier = Modifier.fillMaxWidth(),
          contentScale = ContentScale.FillWidth,
        )
      }
      pageFailed -> {
        Box(
          modifier = Modifier.fillMaxWidth().padding(24.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            "Halaman ${pageIndex + 1} gagal dimuat.",
            style = MaterialTheme.typography.bodySmall,
            color = ext.badFg,
          )
        }
      }
      else -> {
        Box(
          modifier = Modifier.fillMaxWidth().aspectRatio(0.707f).background(Color.White),
          contentAlignment = Alignment.Center,
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            CircularProgressIndicator(color = ext.goldAccent, modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp)
            Text(
              "Memuat halaman ${pageIndex + 1}…",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

private const val VIDEO_PLAYER_BASE_URL = "https://ruang-kursus.app/"

@Composable
private fun VideoModuleContent(
  modul: Modul,
  onShowToast: (String) -> Unit,
  onCopyText: (String, String) -> Unit,
) {
  val context = LocalContext.current
  val ext = LocalExtendedColors.current
  val embedTarget = remember(modul.link) { CourseHelpers.resolveVideoEmbed(modul.link) }
  val embedHtml = remember(embedTarget) { embedTarget?.let { buildVideoEmbedHtml(it) } }
  var isPlayerLoading by remember(embedHtml) { mutableStateOf(embedHtml != null) }
  var playerError by remember(embedHtml) { mutableStateOf(false) }
  var reloadNonce by remember(embedHtml) { mutableStateOf(0) }
  var fullscreenView by remember(embedHtml) { mutableStateOf<View?>(null) }
  var fullscreenCallback by remember(embedHtml) { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

  val activeFsView = fullscreenView
  if (activeFsView != null) {
    Dialog(
      onDismissRequest = { fullscreenCallback?.onCustomViewHidden() },
      properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
      BackHandler {
        fullscreenCallback?.onCustomViewHidden()
      }
      Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
          factory = {
            (activeFsView.parent as? ViewGroup)?.removeView(activeFsView)
            activeFsView.apply {
              layoutParams =
                ViewGroup.LayoutParams(
                  ViewGroup.LayoutParams.MATCH_PARENT,
                  ViewGroup.LayoutParams.MATCH_PARENT,
                )
            }
          },
          modifier = Modifier.fillMaxSize(),
        )
      }
    }
  }

  Column(
    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    if (embedTarget != null && embedHtml != null) {
      Surface(
        modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).testTag("video_player_container"),
        shape = RoundedCornerShape(16.dp),
        color = Color.Black,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Box(modifier = Modifier.fillMaxSize()) {
          val loadKey = "$embedHtml#$reloadNonce"
          AndroidView(
            factory = { ctx ->
              WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                settings.loadWithOverviewMode = true
                settings.useWideViewPort = true
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                settings.setSupportZoom(false)
                settings.builtInZoomControls = false
                settings.displayZoomControls = false
                setBackgroundColor(AndroidColor.BLACK)
                webViewClient =
                  object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                      view: WebView?,
                      request: WebResourceRequest?,
                    ): Boolean {
                      val url = request?.url?.toString().orEmpty()
                      if (request?.isForMainFrame != true) {
                        return false
                      }
                      if (url.startsWith(VIDEO_PLAYER_BASE_URL)) {
                        return false
                      }
                      if (url.startsWith("http://") || url.startsWith("https://")) {
                        openExternalUrl(ctx, url, onShowToast)
                      }
                      return true
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                      isPlayerLoading = false
                    }

                    override fun onReceivedError(
                      view: WebView?,
                      request: WebResourceRequest?,
                      error: WebResourceError?,
                    ) {
                      if (request?.isForMainFrame == true) {
                        isPlayerLoading = false
                        playerError = true
                      }
                    }
                  }
                webChromeClient =
                  object : WebChromeClient() {
                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                      if (newProgress >= 85) {
                        isPlayerLoading = false
                      }
                    }

                    override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                      if (view == null) {
                        callback?.onCustomViewHidden()
                        return
                      }
                      if (fullscreenView != null) {
                        callback?.onCustomViewHidden()
                        return
                      }
                      fullscreenView = view
                      fullscreenCallback = callback
                    }

                    override fun onHideCustomView() {
                      val cb = fullscreenCallback
                      fullscreenView = null
                      fullscreenCallback = null
                      cb?.onCustomViewHidden()
                    }
                  }
              }
            },
            update = { webView ->
              if (webView.tag != loadKey) {
                webView.tag = loadKey
                webView.loadDataWithBaseURL(VIDEO_PLAYER_BASE_URL, embedHtml, "text/html", "UTF-8", null)
              }
            },
            onRelease = { webView ->
              val cb = fullscreenCallback
              fullscreenView = null
              fullscreenCallback = null
              cb?.onCustomViewHidden()
              webView.stopLoading()
              webView.loadUrl("about:blank")
              webView.onPause()
              webView.clearHistory()
              webView.removeAllViews()
              webView.destroy()
            },
            modifier = Modifier.fillMaxSize(),
          )

          if (isPlayerLoading && !playerError) {
            Box(
              modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.7f)),
              contentAlignment = Alignment.Center,
            ) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                CircularProgressIndicator(color = ext.goldAccent, modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                Text(
                  "Memuat pemutar video…",
                  style = MaterialTheme.typography.bodySmall,
                  color = Color.White,
                )
              }
            }
          }

          if (playerError) {
            Box(
              modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.88f)).padding(16.dp),
              contentAlignment = Alignment.Center,
            ) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Text(
                  "Pemutar video tidak dapat memuat tautan ini.",
                  style = MaterialTheme.typography.bodySmall,
                  color = Color.White,
                )
                GoldButton(
                  text = "Muat ulang",
                  onClick = {
                    playerError = false
                    isPlayerLoading = true
                    reloadNonce++
                  },
                )
              }
            }
          }
        }
      }

      if (modul.link.isNotBlank()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          GhostButton(
            text = "Buka di luar",
            onClick = { openExternalUrl(context, modul.link, onShowToast) },
            modifier = Modifier.weight(1f),
            testTag = "open_video_button",
          )
          GhostButton(
            text = "Salin tautan",
            onClick = { onCopyText(normalizeExternalUrl(modul.link), "Tautan video") },
            modifier = Modifier.weight(1f),
            testTag = "copy_video_link_button",
          )
        }
      }
    } else {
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
            "Materi Video",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
          )
          if (modul.link.isNotBlank()) {
            GoldButton(
              text = "Putar video",
              onClick = { openExternalUrl(context, modul.link, onShowToast) },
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

      if (modul.link.isNotBlank()) {
        GhostButton(
          text = "Salin tautan video",
          onClick = { onCopyText(normalizeExternalUrl(modul.link), "Tautan video") },
          modifier = Modifier.fillMaxWidth(),
          testTag = "copy_video_link_button",
        )
      }
    }

    if (modul.isi.isNotBlank()) {
      Text("Catatan materi", style = MaterialTheme.typography.titleSmall)
      Text(modul.isi, style = MaterialTheme.typography.bodyLarge)
    }
  }
}

private fun buildVideoEmbedHtml(target: CourseHelpers.VideoEmbedTarget): String {
  val playerTag =
    when (target) {
      is CourseHelpers.VideoEmbedTarget.Iframe -> {
        val safeSrc = CourseHelpers.htmlEscapeAttr(target.embedUrl)
        """
        <iframe
          src="$safeSrc"
          title="Video materi"
          referrerpolicy="strict-origin-when-cross-origin"
          allow="autoplay; encrypted-media; picture-in-picture; fullscreen"
          allowfullscreen
          style="position:fixed;inset:0;width:100%;height:100%;border:0;background:#000;">
        </iframe>
        """.trimIndent()
      }
      is CourseHelpers.VideoEmbedTarget.DirectVideo -> {
        val safeSrc = CourseHelpers.htmlEscapeAttr(target.mediaUrl)
        """
        <video
          controls
          playsinline
          preload="metadata"
          style="position:fixed;inset:0;width:100%;height:100%;background:#000;object-fit:contain;">
          <source src="$safeSrc">
        </video>
        """.trimIndent()
      }
    }

  return """
    <!DOCTYPE html>
    <html>
    <head>
      <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0">
      <meta name="referrer" content="strict-origin-when-cross-origin">
      <style>
        html, body {
          margin: 0;
          padding: 0;
          width: 100%;
          height: 100%;
          background: #000;
          overflow: hidden;
        }
      </style>
    </head>
    <body>
      $playerTag
    </body>
    </html>
  """.trimIndent()
}

private fun normalizeExternalUrl(rawUrl: String): String {
  val trimmed = rawUrl.trim()
  if (trimmed.isEmpty()) return ""
  return if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
    trimmed
  } else {
    "https://$trimmed"
  }
}

private fun openExternalUrl(
  context: Context,
  rawUrl: String,
  onError: (String) -> Unit,
) {
  val normalized = normalizeExternalUrl(rawUrl)
  if (normalized.isEmpty()) {
    onError("Tautan materi kosong")
    return
  }
  val uri = runCatching { Uri.parse(normalized) }.getOrNull()
  val scheme = uri?.scheme?.lowercase()
  if (uri == null || (scheme != "http" && scheme != "https")) {
    onError("Format tautan tidak valid")
    return
  }
  runCatching {
    val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
  }.onFailure {
    onError("Tidak ada aplikasi yang dapat membuka tautan ini")
  }
}

private fun buildSanitizedHtmlDoc(body: String, isDark: Boolean): String {
  val safeBody = CourseHelpers.sanitizeModuleHtml(body)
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
    <body>$safeBody</body>
    </html>
  """.trimIndent()
}
