package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.audio.VoicePlayerManager
import com.example.data.model.DecryptedMessage
import com.example.data.model.MAX_VIDEO_DURATION_MS
import com.example.performance.LocalNovaPerf
import com.example.performance.NovaPerformanceOptimizer
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.NovaCyan
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VideoNoteBubbleContent(
  message: DecryptedMessage,
  isMine: Boolean,
  textColor: Color,
  onResolveMediaFile: suspend (DecryptedMessage) -> Result<File>,
  onOpenFullVideo: (File, String) -> Unit,
  onDownloadVideoNote: (() -> Unit)? = null,
  onLongPress: (() -> Unit)? = null,
) {
  val msg = message.raw
  val context = LocalContext.current
  var localVideoFile by remember(msg.id) { mutableStateOf<File?>(null) }
  var thumbBitmap by remember(msg.id) { mutableStateOf<Bitmap?>(null) }
  var isLoading by remember(msg.id) { mutableStateOf(true) }
  var loadError by remember(msg.id) { mutableStateOf<String?>(null) }
  var reloadTrigger by remember(msg.id) { mutableIntStateOf(0) }

  var isPlaying by remember(msg.id) { mutableStateOf(false) }
  var isMuted by remember(msg.id) { mutableStateOf(false) }
  var progress by remember(msg.id) { mutableFloatStateOf(0f) }

  LaunchedEffect(msg.id, reloadTrigger) {
    isLoading = true
    loadError = null
    val res = onResolveMediaFile(message)
    res.onSuccess { file ->
      localVideoFile = file
      thumbBitmap = withContext(NovaPerformanceOptimizer.mediaDispatcher) {
        extractVideoFrameThumbnail(file)
      }
    }.onFailure { err ->
      loadError = err.localizedMessage ?: "Не удалось загрузить кружок"
    }
    isLoading = false
  }

  Column(
    horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Box(
      modifier = Modifier
        .size(204.dp)
        .testTag("video_note_bubble_${msg.id}"),
      contentAlignment = Alignment.Center,
    ) {
      // Circular Ring + Progress Arc
      Canvas(modifier = Modifier.fillMaxSize()) {
        val strokePx = 4.dp.toPx()
        drawCircle(
          brush = Brush.linearGradient(listOf(NovaCyan.copy(alpha = 0.35f), ElectricIndigo.copy(alpha = 0.35f))),
          style = Stroke(width = strokePx),
        )
        if (progress > 0f) {
          drawArc(
            brush = Brush.sweepGradient(listOf(NovaCyan, ElectricIndigo, NovaCyan)),
            startAngle = -90f,
            sweepAngle = progress.coerceIn(0f, 1f) * 360f,
            useCenter = false,
            style = Stroke(width = strokePx, cap = StrokeCap.Round),
          )
        }
      }

      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(5.dp)
          .clip(CircleShape)
          .background(Color(0xFF0F172A))
          .combinedClickable(
            enabled = localVideoFile != null || loadError != null || onLongPress != null,
            onClick = {
              if (loadError != null) {
                reloadTrigger++
              } else if (localVideoFile != null) {
                isPlaying = !isPlaying
              }
            },
            onLongClick = onLongPress,
          ),
        contentAlignment = Alignment.Center,
      ) {
        val file = localVideoFile
        if (file != null && isPlaying) {
          CircularTextureVideoView(
            file = file,
            isPlaying = isPlaying,
            isMuted = isMuted,
            onProgress = { progress = it },
            onCompleted = {
              isPlaying = false
              progress = 0f
            },
            onError = {
              isPlaying = false
              onOpenFullVideo(file, "Видеокружок")
            },
          )
        } else if (thumbBitmap != null) {
          Image(
            bitmap = thumbBitmap!!.asImageBitmap(),
            contentDescription = "Видеокружок",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        }

        when {
          isLoading -> {
            CircularProgressIndicator(
              modifier = Modifier.size(32.dp),
              strokeWidth = 2.5.dp,
              color = NovaCyan,
            )
          }
          loadError != null -> {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Icon(
                Icons.Filled.Refresh,
                contentDescription = "Повторить",
                tint = Color.White,
                modifier = Modifier.size(30.dp),
              )
              Text(
                text = "Повторить",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
              )
            }
          }
          !isPlaying -> {
            Box(
              modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.48f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = "Воспроизвести кружок",
                tint = Color.White,
                modifier = Modifier.size(34.dp),
              )
            }
          }
        }

        // Mute / Expand bottom micro-controls when video file exists
        if (file != null) {
          Row(
            modifier = Modifier
              .align(Alignment.BottomCenter)
              .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              color = Color.Black.copy(alpha = 0.56f),
              shape = RoundedCornerShape(50),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                if (msg.encrypted) {
                  Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "E2EE",
                    tint = NovaCyan,
                    modifier = Modifier.size(10.dp),
                  )
                }
                Text(
                  text = VoicePlayerManager.formatDuration(msg.mediaDurationMs),
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
            if (isPlaying) {
              Surface(
                color = Color.Black.copy(alpha = 0.56f),
                shape = CircleShape,
                modifier = Modifier
                  .size(26.dp)
                  .clip(CircleShape)
                  .clickable { isMuted = !isMuted },
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Звук",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp),
                  )
                }
              }
            }
          }
        }
      }
    }

    if (localVideoFile != null) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = if (isPlaying) "Нажмите для паузы" else "⭕ Видеокружок",
          style = MaterialTheme.typography.labelSmall,
          color = if (isMine) Color.White.copy(alpha = 0.85f) else textColor.copy(alpha = 0.78f),
        )
        Text(
          text = "• Открыть",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.SemiBold,
          color = if (isMine) Color.White else NovaCyan,
          modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable { localVideoFile?.let { onOpenFullVideo(it, "Видеокружок") } }
            .padding(horizontal = 4.dp, vertical = 2.dp),
        )
        if (onDownloadVideoNote != null) {
          Text(
            text = "• Скачать",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (isMine) Color.White else NovaCyan,
            modifier = Modifier
              .clip(RoundedCornerShape(6.dp))
              .clickable { onDownloadVideoNote() }
              .padding(horizontal = 4.dp, vertical = 2.dp),
          )
        }
      }
    }
  }
}

private val videoCleanupExecutor = java.util.concurrent.Executors.newSingleThreadExecutor { runnable ->
  Thread(runnable, "nova-video-cleanup").apply { isDaemon = true }
}

/**
 * Detaches the surface immediately on the caller thread and tears down native
 * MediaPlayer resources on a background thread so UI/gestures never freeze.
 */
fun releaseMediaPlayerAsync(mp: MediaPlayer?) {
  if (mp == null) return
  runCatching { mp.setSurface(null) }
  videoCleanupExecutor.execute {
    runCatching { if (mp.isPlaying) mp.stop() }
    runCatching { mp.reset() }
    runCatching { mp.release() }
  }
}

@Composable
private fun CircularTextureVideoView(
  file: File,
  isPlaying: Boolean,
  isMuted: Boolean,
  onProgress: (Float) -> Unit,
  onCompleted: () -> Unit,
  onError: () -> Unit,
) {
  val playerHolder = remember(file.absolutePath) { mutableStateOf<MediaPlayer?>(null) }
  val disposedRef = remember(file.absolutePath) { java.util.concurrent.atomic.AtomicBoolean(false) }
  val perf = LocalNovaPerf.current

  LaunchedEffect(isPlaying, playerHolder.value) {
    val mp = playerHolder.value ?: return@LaunchedEffect
    runCatching {
      if (isPlaying && !mp.isPlaying) mp.start()
      else if (!isPlaying && mp.isPlaying) mp.pause()
    }
  }

  LaunchedEffect(isMuted, playerHolder.value) {
    val mp = playerHolder.value ?: return@LaunchedEffect
    runCatching {
      val vol = if (isMuted) 0f else 1f
      mp.setVolume(vol, vol)
    }
  }

  val pollDelayMs = if (perf.isEcoMode) 220L else 90L
  LaunchedEffect(isPlaying, playerHolder.value, pollDelayMs) {
    val mp = playerHolder.value ?: return@LaunchedEffect
    while (isPlaying) {
      runCatching {
        val dur = mp.duration.coerceAtLeast(1)
        val pos = mp.currentPosition.coerceIn(0, dur)
        onProgress(pos.toFloat() / dur.toFloat())
      }
      delay(pollDelayMs)
    }
  }

  DisposableEffect(file.absolutePath) {
    onDispose {
      disposedRef.set(true)
      val mp = playerHolder.value
      playerHolder.value = null
      releaseMediaPlayerAsync(mp)
    }
  }

  AndroidView(
    factory = { ctx ->
      TextureView(ctx).apply {
        val tv = this
        surfaceTextureListener = object : TextureView.SurfaceTextureListener {
          override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
            if (disposedRef.get()) return
            runCatching {
              val mp = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setSurface(Surface(st))
                isLooping = false
                setOnPreparedListener { prepared ->
                  if (disposedRef.get() || prepared !== playerHolder.value) {
                    releaseMediaPlayerAsync(prepared)
                    return@setOnPreparedListener
                  }
                  applyCenterCropMatrix(tv, prepared.videoWidth, prepared.videoHeight)
                  val vol = if (isMuted) 0f else 1f
                  prepared.setVolume(vol, vol)
                  if (isPlaying) prepared.start()
                }
                setOnCompletionListener { onCompleted() }
                setOnErrorListener { _, _, _ ->
                  onError()
                  true
                }
                prepareAsync()
              }
              playerHolder.value = mp
            }.onFailure { onError() }
          }

          override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) {}
          override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
            disposedRef.set(true)
            val mp = playerHolder.value
            playerHolder.value = null
            releaseMediaPlayerAsync(mp)
            return true
          }

          override fun onSurfaceTextureUpdated(st: SurfaceTexture) {}
        }
      }
    },
    modifier = Modifier.fillMaxSize(),
  )
}

@Composable
fun VideoNoteRecorderDialog(
  onDismiss: () -> Unit,
  onSendRecordedVideoNote: (File, Long) -> Unit,
  onPickGalleryVideoAsCircle: (Uri) -> Unit,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val perf = LocalNovaPerf.current

  var hasCameraAndAudio by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED,
    )
  }

  val permLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions(),
  ) { grants ->
    hasCameraAndAudio = grants[Manifest.permission.CAMERA] == true &&
      grants[Manifest.permission.RECORD_AUDIO] == true
  }

  val galleryCircleLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      onPickGalleryVideoAsCircle(uri)
      onDismiss()
    }
  }

  LaunchedEffect(Unit) {
    if (!hasCameraAndAudio) {
      permLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
    }
  }

  var useFrontCamera by remember { mutableStateOf(true) }
  var isRecording by remember { mutableStateOf(false) }
  var recordedElapsedMs by remember { mutableLongStateOf(0L) }
  var cameraError by remember { mutableStateOf<String?>(null) }

  var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
  var activeRecording by remember { mutableStateOf<Recording?>(null) }
  var pendingOutputFile by remember { mutableStateOf<File?>(null) }

  LaunchedEffect(isRecording) {
    val startMs = System.currentTimeMillis()
    while (isRecording) {
      recordedElapsedMs = System.currentTimeMillis() - startMs
      if (recordedElapsedMs >= MAX_VIDEO_DURATION_MS) {
        activeRecording?.stop()
        break
      }
      delay(100L)
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      runCatching { activeRecording?.stop() }
      activeRecording = null
    }
  }

  Dialog(
    onDismissRequest = {
      runCatching { activeRecording?.stop() }
      onDismiss()
    },
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      color = Color(0xEE050B18),
      modifier = Modifier
        .fillMaxSize()
        .testTag("video_note_recorder_dialog"),
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .systemBarsPadding()
          .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column {
            Text(
              text = "Видеокружок Notechat",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = Color.White,
            )
            Text(
              text = if (isRecording) "Идёт запись • до 1.5 мин 480p (${perf.videoNoteFrameRate} fps)"
              else "Запись до 1.5 мин (до 1 ГБ) • как в Telegram",
              style = MaterialTheme.typography.labelMedium,
              color = NovaCyan,
            )
          }
          Surface(
            color = Color.White.copy(alpha = 0.12f),
            shape = CircleShape,
            modifier = Modifier
              .size(48.dp)
              .clip(CircleShape)
              .testTag("video_note_close_button"),
          ) {
            IconButton(
              onClick = {
                runCatching { activeRecording?.stop() }
                onDismiss()
              },
              modifier = Modifier.fillMaxSize(),
            ) {
              Icon(Icons.Filled.Close, contentDescription = "Закрыть", tint = Color.White)
            }
          }
        }

        // Circular CameraX Viewfinder
        Box(
          modifier = Modifier.size(276.dp),
          contentAlignment = Alignment.Center,
        ) {
          val sweep = ((recordedElapsedMs % MAX_VIDEO_DURATION_MS) / MAX_VIDEO_DURATION_MS.toFloat()).coerceIn(0f, 1f) * 360f
          Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
              brush = Brush.linearGradient(listOf(NovaCyan, ElectricIndigo)),
              style = Stroke(width = 5.dp.toPx()),
            )
            if (isRecording) {
              drawArc(
                color = Color(0xFFEF4444),
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round),
              )
            }
          }

          Box(
            modifier = Modifier
              .fillMaxSize()
              .padding(8.dp)
              .clip(CircleShape)
              .background(Color(0xFF0F172A)),
            contentAlignment = Alignment.Center,
          ) {
            if (!hasCameraAndAudio) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(20.dp),
              ) {
                Icon(
                  Icons.Filled.Videocam,
                  contentDescription = null,
                  tint = NovaCyan,
                  modifier = Modifier.size(44.dp),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text = "Нужен доступ к камере и микрофону",
                  color = Color.White,
                  textAlign = TextAlign.Center,
                  style = MaterialTheme.typography.bodySmall,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                  onClick = {
                    permLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
                  },
                ) {
                  Text("Разрешить")
                }
              }
            } else if (cameraError != null) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(20.dp),
              ) {
                Icon(
                  Icons.Filled.Videocam,
                  contentDescription = null,
                  tint = Color(0xFFF59E0B),
                  modifier = Modifier.size(40.dp),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text = cameraError ?: "Камера недоступна",
                  color = Color.White,
                  textAlign = TextAlign.Center,
                  style = MaterialTheme.typography.bodySmall,
                )
              }
            } else {
              val previewView = remember(context) {
                PreviewView(context).apply {
                  implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                  scaleType = PreviewView.ScaleType.FILL_CENTER
                }
              }

              LaunchedEffect(useFrontCamera, hasCameraAndAudio) {
                val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                cameraProviderFuture.addListener(
                  {
                    runCatching {
                      val provider = cameraProviderFuture.get()
                      val selector = if (useFrontCamera && provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                      } else {
                        CameraSelector.DEFAULT_BACK_CAMERA
                      }
                      val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                      }
                      val qualitySelector = QualitySelector.fromOrderedList(
                        listOf(Quality.SD, Quality.LOWEST, Quality.HD),
                        FallbackStrategy.lowerQualityOrHigherThan(Quality.SD),
                      )
                      val recorder = Recorder.Builder()
                        .setQualitySelector(qualitySelector)
                        .setTargetVideoEncodingBitRate(perf.videoNoteBitrateBps)
                        .build()
                      val capture = VideoCapture.withOutput(recorder)
                      provider.unbindAll()
                      provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                      videoCapture = capture
                      cameraError = null
                    }.onFailure { err ->
                      cameraError = "Не удалось открыть камеру: ${err.localizedMessage}"
                    }
                  },
                  ContextCompat.getMainExecutor(context),
                )
              }

              AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize(),
              )
            }

            if (isRecording) {
              Surface(
                color = Color.Black.copy(alpha = 0.65f),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                  .align(Alignment.BottomCenter)
                  .padding(bottom = 14.dp),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Box(
                    modifier = Modifier
                      .size(8.dp)
                      .clip(CircleShape)
                      .background(Color(0xFFEF4444)),
                  )
                  Text(
                    text = VoicePlayerManager.formatDuration(recordedElapsedMs),
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }
          }
        }

        // Bottom Controls
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            IconButton(
              onClick = { if (!isRecording) useFrontCamera = !useFrontCamera },
              enabled = hasCameraAndAudio && !isRecording,
              modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.12f))
                .testTag("video_note_flip_camera"),
            ) {
              Icon(Icons.Filled.Cameraswitch, contentDescription = "Переключить камеру", tint = Color.White)
            }

            if (!isRecording) {
              Button(
                onClick = {
                  val capture = videoCapture ?: return@Button
                  val outDir = File(context.cacheDir, "video_notes_tmp").apply { mkdirs() }
                  val outFile = File(outDir, "circle_${System.currentTimeMillis()}.mp4")
                  pendingOutputFile = outFile
                  val outputOptions = FileOutputOptions.Builder(outFile).build()
                  runCatching {
                    val rec = capture.output
                      .prepareRecording(context, outputOptions)
                      .apply {
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                          withAudioEnabled()
                        }
                      }
                      .start(ContextCompat.getMainExecutor(context)) { event ->
                        when (event) {
                          is VideoRecordEvent.Start -> {
                            isRecording = true
                          }
                          is VideoRecordEvent.Finalize -> {
                            val finalDuration = recordedElapsedMs.coerceAtLeast(1000L)
                            isRecording = false
                            activeRecording = null
                            if (!event.hasError() && outFile.exists() && outFile.length() > 0L) {
                              onSendRecordedVideoNote(outFile, finalDuration)
                              onDismiss()
                            } else {
                              cameraError = "Ошибка сохранения записи (${event.error})"
                            }
                          }
                        }
                      }
                    activeRecording = rec
                  }.onFailure { err ->
                    cameraError = err.localizedMessage ?: "Не удалось начать запись"
                  }
                },
                enabled = hasCameraAndAudio && videoCapture != null,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                modifier = Modifier
                  .height(60.dp)
                  .testTag("video_note_start_rec"),
              ) {
                Icon(Icons.Filled.FiberManualRecord, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Записать кружок", color = Color.White, fontWeight = FontWeight.Bold)
              }
            } else {
              Button(
                onClick = { activeRecording?.stop() },
                colors = ButtonDefaults.buttonColors(containerColor = NovaCyan),
                modifier = Modifier
                  .height(60.dp)
                  .testTag("video_note_stop_send"),
              ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = Color(0xFF042F2E))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Остановить и отправить", color = Color(0xFF042F2E), fontWeight = FontWeight.Bold)
              }
            }

            IconButton(
              onClick = {
                galleryCircleLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly),
                )
              },
              enabled = !isRecording,
              modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.12f))
                .testTag("video_note_pick_gallery"),
            ) {
              Icon(Icons.Filled.VideoLibrary, contentDescription = "Выбрать видео как кружок", tint = Color.White)
            }
          }

          OutlinedButton(
            onClick = {
              galleryCircleLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly),
              )
            },
            enabled = !isRecording,
          ) {
            Icon(Icons.Filled.VideoLibrary, contentDescription = null, tint = NovaCyan, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Или выбрать видео из галереи как кружок", color = Color.White)
          }
        }
      }
    }
  }
}

fun extractVideoFrameThumbnail(file: File): Bitmap? {
  if (!file.exists() || file.length() <= 0L) return null
  com.example.performance.NovaMediaThumbCache.get(file)?.let { return it }
  val retriever = MediaMetadataRetriever()
  return try {
    retriever.setDataSource(file.absolutePath)
    val raw = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
      ?: retriever.frameAtTime
      ?: return null
    val lowMem = com.example.performance.NovaMediaThumbCache.preferRgb565Thumbs
    val maxDim = if (lowMem) 260 else 360
    val scale = minOf(maxDim.toFloat() / raw.width, maxDim.toFloat() / raw.height, 1f)
    val scaled = if (scale < 1f) {
      Bitmap.createScaledBitmap(
        raw,
        (raw.width * scale).toInt().coerceAtLeast(1),
        (raw.height * scale).toInt().coerceAtLeast(1),
        true,
      ).also { if (it !== raw) raw.recycle() }
    } else {
      raw
    }
    val finalBmp = if (lowMem && scaled.config != Bitmap.Config.RGB_565) {
      scaled.copy(Bitmap.Config.RGB_565, false)?.also { if (it !== scaled) scaled.recycle() } ?: scaled
    } else {
      scaled
    }
    com.example.performance.NovaMediaThumbCache.put(file, finalBmp)
    finalBmp
  } catch (_: Exception) {
    null
  } finally {
    runCatching { retriever.release() }
  }
}

fun applyCenterCropMatrix(textureView: TextureView, videoWidth: Int, videoHeight: Int) {
  if (videoWidth <= 0 || videoHeight <= 0) return
  val viewWidth = textureView.width.toFloat()
  val viewHeight = textureView.height.toFloat()
  if (viewWidth <= 0f || viewHeight <= 0f) return

  val scaleX: Float
  val scaleY: Float
  val videoAspect = videoWidth.toFloat() / videoHeight.toFloat()
  val viewAspect = viewWidth / viewHeight
  if (videoAspect > viewAspect) {
    scaleX = videoAspect / viewAspect
    scaleY = 1f
  } else {
    scaleX = 1f
    scaleY = viewAspect / videoAspect
  }
  val matrix = Matrix()
  matrix.setScale(scaleX, scaleY, viewWidth / 2f, viewHeight / 2f)
  textureView.setTransform(matrix)
}
