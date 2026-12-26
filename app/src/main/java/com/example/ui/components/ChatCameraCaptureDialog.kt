package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.hardware.camera2.CameraCharacteristics
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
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
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashAuto
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridOff
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription as semanticsContentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.audio.VoicePlayerManager
import com.example.data.model.MAX_VIDEO_DURATION_MS
import com.example.data.model.MessageType
import com.example.ui.theme.NovaCyan
import java.io.File
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class ChatCameraMode {
  PHOTO,
  VIDEO,
}

private enum class CameraFlashSetting {
  OFF,
  AUTO,
  ON,
}

private enum class CameraTimerSetting(val seconds: Int, val label: String) {
  OFF(0, "Выкл"),
  THREE(3, "3с"),
  TEN(10, "10с"),
}

@Composable
fun ChatCameraCaptureDialog(
  initialMode: ChatCameraMode = ChatCameraMode.PHOTO,
  onDismiss: () -> Unit,
  onMediaCaptured: (Uri, MessageType, File) -> Unit,
  onPickFromStorage: (() -> Unit)? = null,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val haptic = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()
  val density = LocalDensity.current

  var hasCameraPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED,
    )
  }
  var hasAudioPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED,
    )
  }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions(),
  ) { grants ->
    hasCameraPermission = grants[Manifest.permission.CAMERA] == true ||
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    hasAudioPermission = grants[Manifest.permission.RECORD_AUDIO] == true ||
      ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
  }

  DisposableEffect(lifecycleOwner, context) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        val camGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        val audGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        hasCameraPermission = camGranted
        hasAudioPermission = audGranted
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  LaunchedEffect(Unit) {
    val missing = buildList {
      if (!hasCameraPermission) add(Manifest.permission.CAMERA)
      if (!hasAudioPermission) add(Manifest.permission.RECORD_AUDIO)
    }
    if (missing.isNotEmpty()) {
      permissionLauncher.launch(missing.toTypedArray())
    }
  }

  var mode by remember { mutableStateOf(initialMode) }
  var useFrontCamera by remember { mutableStateOf(false) }
  var flashSetting by remember { mutableStateOf(CameraFlashSetting.OFF) }
  var gridEnabled by remember { mutableStateOf(false) }
  var timerSetting by remember { mutableStateOf(CameraTimerSetting.OFF) }
  var countdownSecondsLeft by remember { mutableIntStateOf(0) }
  var showShutterFlash by remember { mutableStateOf(false) }

  var isCapturingPhoto by remember { mutableStateOf(false) }
  var isRecordingVideo by remember { mutableStateOf(false) }
  var recordedElapsedMs by remember { mutableLongStateOf(0L) }
  var cameraError by remember { mutableStateOf<String?>(null) }
  var bindRetryNonce by remember { mutableIntStateOf(0) }

  // Requested logical zoom (supports real optical 0.5x ultra-wide camera when available)
  var zoomRatio by remember { mutableFloatStateOf(1f) }
  var minZoomRatio by remember { mutableFloatStateOf(1f) }
  var maxZoomRatio by remember { mutableFloatStateOf(1f) }
  var activeLensIsDedicatedUltraWide by remember { mutableStateOf(false) }

  val hasHardwareUltraWide = minZoomRatio <= 0.65f || activeLensIsDedicatedUltraWide
  val wantsUltraWideLens = zoomRatio <= 0.65f
  val isSimulatedUltraWide = wantsUltraWideLens && !hasHardwareUltraWide
  val previewDigitalScale by animateFloatAsState(
    targetValue = when {
      activeLensIsDedicatedUltraWide -> 1f
      zoomRatio > maxZoomRatio + 0.05f -> (zoomRatio / maxZoomRatio.coerceAtLeast(1f)).coerceIn(1f, 2.5f)
      else -> 1f
    },
    animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
    label = "camera_preview_zoom_scale",
  )

  var focusPoint by remember { mutableStateOf<Offset?>(null) }
  var focusNonce by remember { mutableIntStateOf(0) }

  var boundCamera by remember { mutableStateOf<Camera?>(null) }
  var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
  var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
  var activeRecording by remember { mutableStateOf<Recording?>(null) }
  var activeVideoFile by remember { mutableStateOf<File?>(null) }
  var cancelledByDismiss by remember { mutableStateOf(false) }

  val flipRotation by animateFloatAsState(
    targetValue = if (useFrontCamera) 180f else 0f,
    animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
    label = "camera_flip_rotation",
  )

  fun performCaptureAction() {
    val outDir = File(context.cacheDir, "camera_capture").apply { mkdirs() }
    if (mode == ChatCameraMode.PHOTO) {
      val imgCap = imageCapture ?: return
      isCapturingPhoto = true
      showShutterFlash = true
      scope.launch {
        delay(120L)
        showShutterFlash = false
      }
      val photoFile = File(outDir, "photo_${System.currentTimeMillis()}.jpg")
      val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()
      imgCap.takePicture(
        outputOptions,
        ContextCompat.getMainExecutor(context),
        object : ImageCapture.OnImageSavedCallback {
          override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
            isCapturingPhoto = false
            val uri = outputFileResults.savedUri ?: runCatching {
              FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", photoFile)
            }.getOrElse { Uri.fromFile(photoFile) }
            onMediaCaptured(uri, MessageType.IMAGE, photoFile)
          }

          override fun onError(exception: ImageCaptureException) {
            isCapturingPhoto = false
            runCatching { photoFile.delete() }
            cameraError = "Не удалось сделать фото: ${exception.localizedMessage}"
          }
        },
      )
    } else {
      if (isRecordingVideo) {
        activeRecording?.stop()
      } else {
        val vidCap = videoCapture ?: return
        val videoFile = File(outDir, "video_${System.currentTimeMillis()}.mp4")
        activeVideoFile = videoFile
        val outputOptions = FileOutputOptions.Builder(videoFile).build()
        runCatching {
          val rec = vidCap.output
            .prepareRecording(context, outputOptions)
            .apply {
              if (hasAudioPermission || ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                withAudioEnabled()
              }
            }
            .start(ContextCompat.getMainExecutor(context)) { event ->
              when (event) {
                is VideoRecordEvent.Start -> {
                  isRecordingVideo = true
                }
                is VideoRecordEvent.Finalize -> {
                  isRecordingVideo = false
                  activeRecording = null
                  if (!cancelledByDismiss && !event.hasError() && videoFile.exists() && videoFile.length() > 0L) {
                    val uri = runCatching {
                      FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", videoFile)
                    }.getOrElse { Uri.fromFile(videoFile) }
                    onMediaCaptured(uri, MessageType.VIDEO, videoFile)
                  } else {
                    runCatching { videoFile.delete() }
                    if (!cancelledByDismiss && event.hasError()) {
                      cameraError = "Ошибка записи видео (${event.error})"
                    }
                  }
                }
              }
            }
          activeRecording = rec
        }.onFailure { err ->
          runCatching { videoFile.delete() }
          cameraError = "Не удалось начать запись видео: ${err.localizedMessage}"
        }
      }
    }
  }

  LaunchedEffect(isRecordingVideo) {
    val startedAt = System.currentTimeMillis()
    while (isRecordingVideo) {
      recordedElapsedMs = System.currentTimeMillis() - startedAt
      if (recordedElapsedMs >= MAX_VIDEO_DURATION_MS) {
        activeRecording?.stop()
        break
      }
      delay(100L)
    }
    if (!isRecordingVideo) {
      recordedElapsedMs = 0L
    }
  }

  LaunchedEffect(countdownSecondsLeft) {
    if (countdownSecondsLeft > 0) {
      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
      delay(1000L)
      if (countdownSecondsLeft == 1) {
        countdownSecondsLeft = 0
        if (!cancelledByDismiss && hasCameraPermission && cameraError == null) {
          performCaptureAction()
        }
      } else if (countdownSecondsLeft > 1) {
        countdownSecondsLeft -= 1
      }
    }
  }

  LaunchedEffect(focusNonce) {
    if (focusNonce > 0) {
      delay(1250L)
      focusPoint = null
    }
  }

  LaunchedEffect(flashSetting, mode, boundCamera) {
    val cam = boundCamera ?: return@LaunchedEffect
    runCatching {
      imageCapture?.flashMode = when (flashSetting) {
        CameraFlashSetting.OFF -> ImageCapture.FLASH_MODE_OFF
        CameraFlashSetting.AUTO -> ImageCapture.FLASH_MODE_AUTO
        CameraFlashSetting.ON -> ImageCapture.FLASH_MODE_ON
      }
      if (cam.cameraInfo.hasFlashUnit()) {
        cam.cameraControl.enableTorch(flashSetting == CameraFlashSetting.ON && mode == ChatCameraMode.VIDEO)
      }
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      cancelledByDismiss = true
      countdownSecondsLeft = 0
      runCatching { boundCamera?.cameraControl?.enableTorch(false) }
      runCatching { activeRecording?.stop() }
      activeRecording = null
    }
  }

  Dialog(
    onDismissRequest = {
      cancelledByDismiss = true
      countdownSecondsLeft = 0
      runCatching { activeRecording?.stop() }
      activeVideoFile?.let { runCatching { if (isRecordingVideo) it.delete() } }
      onDismiss()
    },
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(Color(0xFF04070D))
        .testTag("chat_camera_capture_dialog"),
    ) {
      // Full-bleed Viewfinder Layer
      Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
      ) {
        if (!hasCameraPermission) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
              .padding(horizontal = 32.dp)
              .testTag("camera_permission_state"),
          ) {
            Surface(
              color = NovaCyan.copy(alpha = 0.14f),
              shape = CircleShape,
              border = BorderStroke(1.dp, NovaCyan.copy(alpha = 0.38f)),
              modifier = Modifier.size(84.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Filled.PhotoCamera,
                  contentDescription = null,
                  tint = NovaCyan,
                  modifier = Modifier.size(38.dp),
                )
              }
            }
            Text(
              text = "Разрешите доступ к камере",
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Bold,
              color = Color.White,
              textAlign = TextAlign.Center,
            )
            Text(
              text = "Снимайте фото и видео прямо в чат. Все файлы шифруются (AES-256-GCM) перед отправкой.",
              style = MaterialTheme.typography.bodyMedium,
              color = Color.White.copy(alpha = 0.72f),
              textAlign = TextAlign.Center,
            )
            Button(
              onClick = {
                permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
              },
              colors = ButtonDefaults.buttonColors(containerColor = NovaCyan, contentColor = Color(0xFF042F2E)),
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("camera_grant_permission_button"),
            ) {
              Text("Включить камеру", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
              onClick = {
                runCatching {
                  val intent = Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null),
                  ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                  }
                  context.startActivity(intent)
                }
              },
              border = BorderStroke(1.dp, NovaCyan.copy(alpha = 0.5f)),
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("camera_open_settings_button"),
            ) {
              Icon(Icons.Filled.Settings, contentDescription = null, tint = NovaCyan, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text("Открыть настройки", color = NovaCyan, fontWeight = FontWeight.SemiBold)
            }
            if (onPickFromStorage != null) {
              OutlinedButton(
                onClick = {
                  onDismiss()
                  onPickFromStorage()
                },
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(50.dp)
                  .testTag("camera_fallback_storage_button"),
              ) {
                Text("Выбрать из памяти устройства", color = Color.White)
              }
            }
          }
        } else if (cameraError != null) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 32.dp),
          ) {
            Surface(
              color = Color(0xFFF59E0B).copy(alpha = 0.16f),
              shape = CircleShape,
              modifier = Modifier.size(72.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Filled.Videocam,
                  contentDescription = null,
                  tint = Color(0xFFF59E0B),
                  modifier = Modifier.size(34.dp),
                )
              }
            }
            Text(
              text = cameraError ?: "Камера временно недоступна",
              color = Color.White,
              textAlign = TextAlign.Center,
              style = MaterialTheme.typography.bodyMedium,
            )
            Button(
              onClick = {
                cameraError = null
                bindRetryNonce++
              },
              colors = ButtonDefaults.buttonColors(containerColor = NovaCyan, contentColor = Color(0xFF042F2E)),
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("camera_retry_button"),
            ) {
              Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Повторить", fontWeight = FontWeight.Bold)
            }
            if (onPickFromStorage != null) {
              OutlinedButton(
                onClick = {
                  onDismiss()
                  onPickFromStorage()
                },
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp),
              ) {
                Text("Выбрать фото или видео из памяти", color = Color.White)
              }
            }
          }
        } else {
          val previewView = remember(context) {
            PreviewView(context).apply {
              implementationMode = PreviewView.ImplementationMode.COMPATIBLE
              scaleType = PreviewView.ScaleType.FILL_CENTER
            }
          }

          LaunchedEffect(useFrontCamera, hasCameraPermission, mode, bindRetryNonce, wantsUltraWideLens) {
            var isBindingActive = true
            val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
            cameraProviderFuture.addListener(
              {
                if (!isBindingActive || cancelledByDismiss) return@addListener
                runCatching {
                  val provider = cameraProviderFuture.get()
                  val hasFront = runCatching { provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) }.getOrDefault(false)
                  val hasBack = runCatching { provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) }.getOrDefault(false)
                  val dedicatedUltraWide = if (!useFrontCamera && wantsUltraWideLens && hasBack) {
                    findUltraWideBackCameraSelector(provider)
                  } else {
                    null
                  }
                  val selector = when {
                    useFrontCamera && hasFront -> CameraSelector.DEFAULT_FRONT_CAMERA
                    dedicatedUltraWide != null -> dedicatedUltraWide
                    !useFrontCamera && hasBack -> CameraSelector.DEFAULT_BACK_CAMERA
                    hasFront -> CameraSelector.DEFAULT_FRONT_CAMERA
                    hasBack -> CameraSelector.DEFAULT_BACK_CAMERA
                    else -> throw IllegalStateException("На устройстве не найдена камера")
                  }
                  activeLensIsDedicatedUltraWide = dedicatedUltraWide != null
                  val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                  }
                  val imgCap = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .setFlashMode(
                      when (flashSetting) {
                        CameraFlashSetting.OFF -> ImageCapture.FLASH_MODE_OFF
                        CameraFlashSetting.AUTO -> ImageCapture.FLASH_MODE_AUTO
                        CameraFlashSetting.ON -> ImageCapture.FLASH_MODE_ON
                      },
                    )
                    .build()

                  val qualitySelector = QualitySelector.fromOrderedList(
                    listOf(Quality.HD, Quality.SD, Quality.LOWEST),
                    FallbackStrategy.lowerQualityOrHigherThan(Quality.SD),
                  )
                  val recorder = Recorder.Builder()
                    .setQualitySelector(qualitySelector)
                    .build()
                  val vidCap = VideoCapture.withOutput(recorder)

                  provider.unbindAll()
                  val camera = if (mode == ChatCameraMode.PHOTO) {
                    runCatching {
                      provider.bindToLifecycle(lifecycleOwner, selector, preview, imgCap)
                    }.getOrElse {
                      provider.unbindAll()
                      provider.bindToLifecycle(lifecycleOwner, selector, preview)
                    }
                  } else {
                    runCatching {
                      provider.bindToLifecycle(lifecycleOwner, selector, preview, vidCap)
                    }.getOrElse {
                      provider.unbindAll()
                      provider.bindToLifecycle(lifecycleOwner, selector, preview, imgCap)
                    }
                  }
                  boundCamera = camera
                  imageCapture = imgCap
                  videoCapture = vidCap
                  camera.cameraInfo.zoomState.observe(lifecycleOwner) { zs ->
                    if (zs != null) {
                      minZoomRatio = zs.minZoomRatio
                      maxZoomRatio = zs.maxZoomRatio
                    }
                  }
                  val zs = camera.cameraInfo.zoomState.value
                  minZoomRatio = zs?.minZoomRatio ?: 1f
                  maxZoomRatio = zs?.maxZoomRatio ?: 1f
                  val targetHwZoom = when {
                    dedicatedUltraWide != null -> minZoomRatio
                    wantsUltraWideLens && minZoomRatio <= 0.65f -> minZoomRatio
                    else -> zoomRatio.coerceIn(minZoomRatio, maxZoomRatio)
                  }
                  runCatching { camera.cameraControl.setZoomRatio(targetHwZoom) }
                  cameraError = null
                }.onFailure { err ->
                  cameraError = "Не удалось открыть камеру: ${err.localizedMessage ?: "устройство недоступно"}"
                }
              },
              ContextCompat.getMainExecutor(context),
            )
            // Keep isBindingActive scoped cleanly
            try {
              kotlinx.coroutines.awaitCancellation()
            } finally {
              isBindingActive = false
            }
          }

          Box(
            modifier = Modifier
              .fillMaxSize()
              .pointerInput(boundCamera, minZoomRatio, maxZoomRatio) {
                detectTransformGestures { _, _, zoomChange, _ ->
                  if (zoomChange != 1f) {
                    val maxVirtualZoom = maxOf(maxZoomRatio, 2.5f)
                    val next = (zoomRatio * zoomChange).coerceIn(0.5f, maxVirtualZoom)
                    zoomRatio = next
                    boundCamera?.let { cam ->
                      runCatching { cam.cameraControl.setZoomRatio(next.coerceIn(minZoomRatio, maxZoomRatio)) }
                    }
                  }
                }
              }
              .pointerInput(boundCamera) {
                detectTapGestures { tapOffset ->
                  focusPoint = tapOffset
                  focusNonce++
                  val cam = boundCamera ?: return@detectTapGestures
                  runCatching {
                    val factory = previewView.meteringPointFactory
                    val point = factory.createPoint(tapOffset.x, tapOffset.y)
                    val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE)
                      .setAutoCancelDuration(3, TimeUnit.SECONDS)
                      .build()
                    cam.cameraControl.startFocusAndMetering(action)
                  }
                }
              },
          ) {
            LaunchedEffect(isSimulatedUltraWide) {
              previewView.scaleType = if (isSimulatedUltraWide) {
                PreviewView.ScaleType.FIT_CENTER
              } else {
                PreviewView.ScaleType.FILL_CENTER
              }
            }
            Box(
              modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                  scaleX = previewDigitalScale
                  scaleY = previewDigitalScale
                },
            ) {
              AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize(),
              )
            }

            // Clean iPhone-style lens badge when 0.5x ultra-wide is active
            AnimatedVisibility(
              visible = wantsUltraWideLens,
              enter = fadeIn(tween(150)),
              exit = fadeOut(tween(120)),
              modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 64.dp),
            ) {
              Surface(
                color = Color.Black.copy(alpha = 0.48f),
                shape = RoundedCornerShape(50),
                modifier = Modifier.testTag("camera_ultrawide_badge"),
              ) {
                Text(
                  text = if (hasHardwareUltraWide) "0.5× • 13 мм" else "0.5× • Широкий угол",
                  color = Color.White,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                )
              }
            }

            // Optional 3x3 Rule-of-Thirds grid
            AnimatedVisibility(
              visible = gridEnabled,
              enter = fadeIn(tween(180)),
              exit = fadeOut(tween(140)),
            ) {
              Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeColor = Color.White.copy(alpha = 0.28f)
                val sw = 1.dp.toPx()
                drawLine(strokeColor, Offset(size.width / 3f, 0f), Offset(size.width / 3f, size.height), strokeWidth = sw)
                drawLine(strokeColor, Offset(size.width * 2f / 3f, 0f), Offset(size.width * 2f / 3f, size.height), strokeWidth = sw)
                drawLine(strokeColor, Offset(0f, size.height / 3f), Offset(size.width, size.height / 3f), strokeWidth = sw)
                drawLine(strokeColor, Offset(0f, size.height * 2f / 3f), Offset(size.width, size.height * 2f / 3f), strokeWidth = sw)
              }
            }

            // Tap-to-focus animated reticle
            focusPoint?.let { pt ->
              val ringPx = with(density) { 68.dp.roundToPx() }
              AnimatedVisibility(
                visible = true,
                enter = scaleIn(initialScale = 1.35f, animationSpec = tween(160)) + fadeIn(tween(120)),
                exit = fadeOut(tween(180)),
                modifier = Modifier.offset {
                  IntOffset(pt.x.roundToInt() - ringPx / 2, pt.y.roundToInt() - ringPx / 2)
                },
              ) {
                Box(
                  modifier = Modifier
                    .size(68.dp)
                    .border(1.75.dp, NovaCyan, CircleShape),
                )
              }
            }
          }
        }
      }

      // Subtle top & bottom gradient scrims so floating controls stay crisp over bright scenes
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(140.dp)
          .align(Alignment.TopCenter)
          .background(
            Brush.verticalGradient(
              listOf(Color.Black.copy(alpha = 0.68f), Color.Transparent),
            ),
          ),
      )
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(250.dp)
          .align(Alignment.BottomCenter)
          .background(
            Brush.verticalGradient(
              listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f)),
            ),
          ),
      )

      // Shutter flash overlay
      AnimatedVisibility(
        visible = showShutterFlash,
        enter = fadeIn(tween(35)),
        exit = fadeOut(tween(140)),
        modifier = Modifier.fillMaxSize(),
      ) {
        Box(modifier = Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.78f)))
      }

      // Self-timer countdown overlay
      AnimatedVisibility(
        visible = countdownSecondsLeft > 0,
        enter = fadeIn(tween(120)),
        exit = fadeOut(tween(120)),
        modifier = Modifier.align(Alignment.Center),
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          AnimatedContent(
            targetState = countdownSecondsLeft,
            transitionSpec = {
              (scaleIn(initialScale = 1.4f) + fadeIn(tween(140))) togetherWith fadeOut(tween(120))
            },
            label = "camera_countdown",
          ) { sec ->
            Text(
              text = sec.toString(),
              color = Color.White,
              fontSize = 86.sp,
              fontWeight = FontWeight.ExtraBold,
            )
          }
          Surface(
            color = Color.Black.copy(alpha = 0.56f),
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
            modifier = Modifier
              .clip(RoundedCornerShape(50))
              .clickable { countdownSecondsLeft = 0 }
              .testTag("camera_cancel_timer_button"),
          ) {
            Text(
              text = "Отменить",
              color = Color.White,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            )
          }
        }
      }

      // Top ergonomic bar
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .align(Alignment.TopCenter)
          .statusBarsPadding()
          .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        // Close on left for natural one-handed reach
        CameraCircleIconButton(
          onClick = {
            cancelledByDismiss = true
            countdownSecondsLeft = 0
            runCatching { activeRecording?.stop() }
            onDismiss()
          },
          contentDescription = "Закрыть камеру",
          testTag = "camera_close_button",
        ) {
          Icon(Icons.Filled.Close, contentDescription = null, tint = Color.White)
        }

        // Center pill: Recording Timer OR compact encryption indicator
        AnimatedContent(
          targetState = isRecordingVideo,
          transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
          label = "camera_top_pill",
        ) { recording ->
          if (recording) {
            Surface(
              color = Color(0xCC991B1B),
              shape = RoundedCornerShape(50),
              border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.7f)),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(Color.White),
                )
                Text(
                  text = "${VoicePlayerManager.formatDuration(recordedElapsedMs)} / 01:30",
                  color = Color.White,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          } else {
            Surface(
              color = Color.Black.copy(alpha = 0.36f),
              shape = RoundedCornerShape(50),
              border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Lock,
                  contentDescription = null,
                  tint = NovaCyan,
                  modifier = Modifier.size(13.dp),
                )
                Text(
                  text = "E2EE",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                )
              }
            }
          }
        }

        // Right quick controls: Timer, Grid, Flash
        Row(
          horizontalArrangement = Arrangement.spacedBy(4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          CameraCircleIconButton(
            onClick = {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              timerSetting = when (timerSetting) {
                CameraTimerSetting.OFF -> CameraTimerSetting.THREE
                CameraTimerSetting.THREE -> CameraTimerSetting.TEN
                CameraTimerSetting.TEN -> CameraTimerSetting.OFF
              }
            },
            enabled = hasCameraPermission && !isRecordingVideo && countdownSecondsLeft == 0,
            active = timerSetting != CameraTimerSetting.OFF,
            contentDescription = "Таймер: ${timerSetting.label}",
            testTag = "camera_timer_button",
          ) {
            if (timerSetting == CameraTimerSetting.OFF) {
              Icon(Icons.Filled.Timer, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            } else {
              Text(
                text = timerSetting.label,
                color = NovaCyan,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
              )
            }
          }

          CameraCircleIconButton(
            onClick = {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              gridEnabled = !gridEnabled
            },
            enabled = hasCameraPermission,
            active = gridEnabled,
            contentDescription = if (gridEnabled) "Скрыть сетку" else "Показать сетку 3×3",
            testTag = "camera_grid_button",
          ) {
            Icon(
              imageVector = if (gridEnabled) Icons.Filled.GridOn else Icons.Filled.GridOff,
              contentDescription = null,
              tint = if (gridEnabled) NovaCyan else Color.White,
              modifier = Modifier.size(20.dp),
            )
          }

          CameraCircleIconButton(
            onClick = {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              flashSetting = when (flashSetting) {
                CameraFlashSetting.OFF -> if (mode == ChatCameraMode.VIDEO) CameraFlashSetting.ON else CameraFlashSetting.AUTO
                CameraFlashSetting.AUTO -> CameraFlashSetting.ON
                CameraFlashSetting.ON -> CameraFlashSetting.OFF
              }
            },
            enabled = hasCameraPermission && !useFrontCamera,
            active = flashSetting != CameraFlashSetting.OFF,
            contentDescription = when (flashSetting) {
              CameraFlashSetting.OFF -> "Вспышка выключена"
              CameraFlashSetting.AUTO -> "Автовспышка"
              CameraFlashSetting.ON -> "Вспышка включена"
            },
            testTag = "camera_flash_button",
          ) {
            Icon(
              imageVector = when (flashSetting) {
                CameraFlashSetting.OFF -> Icons.Filled.FlashOff
                CameraFlashSetting.AUTO -> Icons.Filled.FlashAuto
                CameraFlashSetting.ON -> Icons.Filled.FlashOn
              },
              contentDescription = null,
              tint = if (flashSetting != CameraFlashSetting.OFF) NovaCyan else Color.White,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }

      // Capturing Photo Spinner
      if (isCapturingPhoto) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.25f)),
          contentAlignment = Alignment.Center,
        ) {
          CircularProgressIndicator(color = NovaCyan)
        }
      }

      // Ergonomic bottom dock
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .align(Alignment.BottomCenter)
          .navigationBarsPadding()
          .padding(horizontal = 20.dp, vertical = 14.dp),
      ) {
        // Always-available Zoom Pill (0.5x ultra-wide works even if hardware lacks ultra-wide lens)
        AnimatedVisibility(
          visible = cameraError == null,
          enter = fadeIn(tween(180)),
          exit = fadeOut(tween(120)),
        ) {
          val presets = remember(maxZoomRatio) {
            buildList {
              add(0.5f)
              add(1f)
              add(2f)
              if (maxZoomRatio >= 3f) add(3f)
            }
          }
          Surface(
            color = Color.Black.copy(alpha = 0.44f),
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            modifier = Modifier.testTag("camera_zoom_pill"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              horizontalArrangement = Arrangement.spacedBy(2.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              presets.forEach { target ->
                val isSelected = kotlin.math.abs(zoomRatio - target) < 0.25f
                val label = if (target < 1f) {
                  String.format(Locale.US, "%.1f×", target)
                } else {
                  "${target.roundToInt()}×"
                }
                val zoomTag = if (target < 1f) "camera_zoom_0_5x" else "camera_zoom_${target.roundToInt()}x"
                Box(
                  contentAlignment = Alignment.Center,
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) Color.White.copy(alpha = 0.24f) else Color.Transparent)
                    .clickable {
                      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                      zoomRatio = target
                      boundCamera?.let { cam ->
                        val hwTarget = if (target < minZoomRatio) minZoomRatio else target.coerceIn(minZoomRatio, maxZoomRatio)
                        runCatching { cam.cameraControl.setZoomRatio(hwTarget) }
                      }
                    }
                    .testTag(zoomTag),
                ) {
                  Text(
                    text = label,
                    color = if (isSelected) NovaCyan else Color.White.copy(alpha = 0.90f),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                  )
                }
              }
            }
          }
        }

        // Photo / Video segmented pill
        Surface(
          color = Color.Black.copy(alpha = 0.44f),
          shape = RoundedCornerShape(50),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        ) {
          Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            CameraModeChip(
              label = "Фото",
              selected = mode == ChatCameraMode.PHOTO,
              enabled = !isRecordingVideo && !isCapturingPhoto && countdownSecondsLeft == 0,
              testTag = "camera_mode_photo_tab",
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                mode = ChatCameraMode.PHOTO
              },
            )
            CameraModeChip(
              label = "Видео",
              selected = mode == ChatCameraMode.VIDEO,
              enabled = !isRecordingVideo && !isCapturingPhoto && countdownSecondsLeft == 0,
              testTag = "camera_mode_video_tab",
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                mode = ChatCameraMode.VIDEO
                if (flashSetting == CameraFlashSetting.AUTO) {
                  flashSetting = CameraFlashSetting.OFF
                }
              },
            )
          }
        }

        // Main shutter row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          // Left: Gallery / Device Storage
          if (onPickFromStorage != null) {
            CameraCircleIconButton(
              onClick = {
                cancelledByDismiss = true
                countdownSecondsLeft = 0
                onDismiss()
                onPickFromStorage()
              },
              enabled = !isRecordingVideo && !isCapturingPhoto && countdownSecondsLeft == 0,
              contentDescription = "Выбрать из памяти устройства",
              size = 54.dp,
              testTag = "camera_pick_storage_button",
            ) {
              Icon(
                imageVector = Icons.Filled.FolderOpen,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp),
              )
            }
          } else {
            Spacer(modifier = Modifier.size(54.dp))
          }

          // Center: Tactile Shutter Button with progress ring & morphing inner shape
          val shutterInteraction = remember { MutableInteractionSource() }
          val shutterPressed by shutterInteraction.collectIsPressedAsState()
          val shutterScale by animateFloatAsState(
            targetValue = if (shutterPressed) 0.91f else 1f,
            animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessHigh),
            label = "shutter_scale",
          )
          val innerSize by animateDpAsState(
            targetValue = if (isRecordingVideo) 30.dp else 62.dp,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
            label = "shutter_inner_size",
          )
          val innerRadius by animateDpAsState(
            targetValue = if (isRecordingVideo) 8.dp else 31.dp,
            animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium),
            label = "shutter_inner_radius",
          )
          val innerColor by animateColorAsState(
            targetValue = when {
              isRecordingVideo -> Color(0xFFEF4444)
              mode == ChatCameraMode.VIDEO -> Color(0xFFDC2626)
              else -> Color.White
            },
            label = "shutter_inner_color",
          )
          val recordProgress = if (isRecordingVideo) {
            (recordedElapsedMs / MAX_VIDEO_DURATION_MS.toFloat()).coerceIn(0f, 1f)
          } else {
            0f
          }

          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
              .size(82.dp)
              .graphicsLayer {
                scaleX = shutterScale
                scaleY = shutterScale
              }
              .clip(CircleShape)
              .clickable(
                interactionSource = shutterInteraction,
                indication = null,
                enabled = hasCameraPermission && cameraError == null && !isCapturingPhoto,
              ) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                if (countdownSecondsLeft > 0) {
                  countdownSecondsLeft = 0
                  return@clickable
                }
                if (!isRecordingVideo && timerSetting != CameraTimerSetting.OFF) {
                  countdownSecondsLeft = timerSetting.seconds
                } else {
                  performCaptureAction()
                }
              }
              .testTag("camera_shutter_button"),
          ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
              drawCircle(
                color = Color.White.copy(alpha = if (isRecordingVideo) 0.35f else 0.95f),
                style = Stroke(width = 4.dp.toPx()),
              )
              if (isRecordingVideo) {
                drawArc(
                  color = Color(0xFFEF4444),
                  startAngle = -90f,
                  sweepAngle = recordProgress * 360f,
                  useCenter = false,
                  style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round),
                )
              }
            }
            Box(
              modifier = Modifier
                .size(innerSize)
                .clip(RoundedCornerShape(innerRadius))
                .background(innerColor),
            )
          }

          // Right: Flip Camera with smooth 180° spin
          CameraCircleIconButton(
            onClick = {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              useFrontCamera = !useFrontCamera
              if (useFrontCamera) flashSetting = CameraFlashSetting.OFF
            },
            enabled = hasCameraPermission && !isRecordingVideo && !isCapturingPhoto && countdownSecondsLeft == 0,
            contentDescription = "Переключить камеру",
            size = 54.dp,
            testTag = "camera_flip_button",
          ) {
            Icon(
              imageVector = Icons.Filled.Cameraswitch,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier
                .size(24.dp)
                .rotate(flipRotation),
            )
          }
        }

        // Discreet mode hint
        Text(
          text = when {
            isRecordingVideo -> "Нажмите, чтобы остановить и отправить"
            mode == ChatCameraMode.VIDEO -> "До 1.5 мин • Щипок для зума"
            else -> "Касание — фокус • Щипок — зум"
          },
          color = Color.White.copy(alpha = 0.62f),
          style = MaterialTheme.typography.labelSmall,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}

@Composable
private fun CameraCircleIconButton(
  onClick: () -> Unit,
  contentDescription: String,
  testTag: String,
  enabled: Boolean = true,
  active: Boolean = false,
  size: androidx.compose.ui.unit.Dp = 48.dp,
  content: @Composable () -> Unit,
) {
  Surface(
    color = if (active) NovaCyan.copy(alpha = 0.24f) else Color.Black.copy(alpha = 0.38f),
    shape = CircleShape,
    border = BorderStroke(
      1.dp,
      if (active) NovaCyan.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.16f),
    ),
    modifier = Modifier
      .size(size)
      .clip(CircleShape)
      .testTag(testTag),
  ) {
    IconButton(
      onClick = onClick,
      enabled = enabled,
      modifier = Modifier
        .fillMaxSize()
        .semantics { semanticsContentDescription = contentDescription },
    ) {
      content()
    }
  }
}

@Composable
private fun CameraModeChip(
  label: String,
  selected: Boolean,
  enabled: Boolean,
  testTag: String,
  onClick: () -> Unit,
) {
  val bgColor by animateColorAsState(
    targetValue = if (selected) NovaCyan else Color.Transparent,
    label = "camera_mode_bg_$testTag",
  )
  val fgColor by animateColorAsState(
    targetValue = if (selected) Color(0xFF042F2E) else Color.White.copy(alpha = 0.88f),
    label = "camera_mode_fg_$testTag",
  )
  Surface(
    color = bgColor,
    shape = RoundedCornerShape(50),
    modifier = Modifier
      .clip(RoundedCornerShape(50))
      .clickable(enabled = enabled, onClick = onClick)
      .testTag(testTag),
  ) {
    Text(
      text = label,
      color = fgColor,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.padding(horizontal = 20.dp, vertical = 9.dp),
    )
  }
}

@OptIn(ExperimentalCamera2Interop::class)
private fun findUltraWideBackCameraSelector(provider: ProcessCameraProvider): CameraSelector? {
  return runCatching {
    val backInfos = provider.availableCameraInfos.mapNotNull { info ->
      val c2 = runCatching { Camera2CameraInfo.from(info) }.getOrNull() ?: return@mapNotNull null
      val facing = c2.getCameraCharacteristic(CameraCharacteristics.LENS_FACING)
      if (facing != CameraCharacteristics.LENS_FACING_BACK) return@mapNotNull null
      val focals = c2.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
      val minFocal = focals?.minOrNull() ?: return@mapNotNull null
      Triple(info, c2.cameraId, minFocal)
    }
    if (backInfos.size < 2) return@runCatching null
    val maxFocal = backInfos.maxOf { it.third }
    val widest = backInfos.minByOrNull { it.third } ?: return@runCatching null
    if (widest.third <= maxFocal * 0.78f) {
      CameraSelector.Builder()
        .addCameraFilter { infos ->
          infos.filter {
            runCatching { Camera2CameraInfo.from(it).cameraId }.getOrNull() == widest.second
          }
        }
        .build()
    } else {
      null
    }
  }.getOrNull()
}

