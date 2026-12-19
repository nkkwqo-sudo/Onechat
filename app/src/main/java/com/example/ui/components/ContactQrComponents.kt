package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.AvatarAnimationStyle
import com.example.data.model.DirectoryProfile
import com.example.data.model.UserStatus
import com.example.security.NovaQrContactCodec
import com.example.security.ParsedQrContact
import com.example.ui.theme.NovaCyan
import com.example.ui.theme.NovaMotion
import com.example.ui.theme.discordPressScale
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactQrShareAndScanDialog(
  currentUserId: String,
  myProfile: DirectoryProfile?,
  publicKeyBase64: String,
  animatedAvatarsEnabled: Boolean = true,
  initialScanTab: Boolean = false,
  initialRawQrPayload: String? = null,
  onResolveContact: suspend (ParsedQrContact) -> Result<DirectoryProfile?>,
  onConfirmAddContact: (ParsedQrContact, DirectoryProfile?) -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current
  val scope = rememberCoroutineScope()

  var selectedTab by remember(initialScanTab) {
    mutableIntStateOf(if (initialScanTab || !initialRawQrPayload.isNullOrBlank()) 1 else 0)
  }
  var copiedPayload by remember { mutableStateOf(false) }

  var parsedContact by remember { mutableStateOf<ParsedQrContact?>(null) }
  var resolvedPeer by remember { mutableStateOf<DirectoryProfile?>(null) }
  var isResolving by remember { mutableStateOf(false) }
  var resolveError by remember { mutableStateOf<String?>(null) }
  var manualInput by remember { mutableStateOf("") }

  fun handleScannedRawString(raw: String) {
    val parsed = NovaQrContactCodec.parse(raw)
    if (parsed == null) {
      resolveError = "QR-код не относится к контактам Notechat"
      parsedContact = null
      resolvedPeer = null
      return
    }
    parsedContact = parsed
    resolvedPeer = null
    resolveError = null
    isResolving = true
    scope.launch {
      val result = onResolveContact(parsed)
      isResolving = false
      result.onSuccess { found ->
        if (found == null) {
          resolveError = "Пользователь не найден в каталоге Notechat"
        } else {
          resolvedPeer = found
        }
      }.onFailure { err ->
        resolveError = err.localizedMessage ?: "Не удалось проверить контакт"
      }
    }
  }

  LaunchedEffect(initialRawQrPayload) {
    val raw = initialRawQrPayload?.trim().orEmpty()
    if (raw.isNotBlank()) {
      handleScannedRawString(raw)
    }
  }

  val effectivePk = publicKeyBase64.ifBlank { myProfile?.publicKey.orEmpty() }
  val myQrPayload = remember(
    currentUserId,
    myProfile?.novaId,
    myProfile?.username,
    myProfile?.displayName,
    effectivePk,
  ) {
    NovaQrContactCodec.buildContactQrPayload(
      uid = currentUserId,
      novaId = myProfile?.novaId.orEmpty(),
      username = myProfile?.username.orEmpty(),
      displayName = myProfile?.displayName.orEmpty(),
      publicKey = effectivePk,
    )
  }
  val myFingerprint = remember(effectivePk) {
    NovaQrContactCodec.computePublicKeyFingerprint(effectivePk)
  }
  val myQrBitmap = remember(myQrPayload) {
    NovaQrContactCodec.generateQrBitmap(
      content = myQrPayload,
      sizePx = 640,
      darkArgb = 0xFF0A1628.toInt(),
      lightArgb = 0xFFFFFFFF.toInt(),
    )
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      color = MaterialTheme.colorScheme.background,
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .testTag("contact_qr_dialog"),
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
          title = {
            Text(
              text = if (selectedTab == 0) "Мой QR-контакт" else "Сканер QR-контактов",
              fontWeight = FontWeight.Bold,
            )
          },
          navigationIcon = {
            IconButton(
              onClick = onDismiss,
              modifier = Modifier.testTag("contact_qr_close_button"),
            ) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Закрыть")
            }
          },
          colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
          ),
        )

        SingleChoiceSegmentedButtonRow(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
          SegmentedButton(
            selected = selectedTab == 0,
            onClick = { selectedTab = 0 },
            shape = SegmentedButtonDefaults.itemShape(0, 2),
            icon = { Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp)) },
            modifier = Modifier.testTag("qr_tab_my_code"),
          ) {
            Text("Мой QR-код")
          }
          SegmentedButton(
            selected = selectedTab == 1,
            onClick = { selectedTab = 1 },
            shape = SegmentedButtonDefaults.itemShape(1, 2),
            icon = { Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp)) },
            modifier = Modifier.testTag("qr_tab_scanner"),
          ) {
            Text("Сканировать")
          }
        }

        AnimatedContent(
          targetState = selectedTab,
          transitionSpec = {
            fadeIn(tween(NovaMotion.ENTER_DURATION_MS)) togetherWith fadeOut(tween(NovaMotion.EXIT_DURATION_MS))
          },
          label = "qr_dialog_tab",
          modifier = Modifier.weight(1f),
        ) { tab ->
          if (tab == 0) {
            MyQrContactTab(
              myProfile = myProfile,
              myQrBitmap = myQrBitmap,
              myQrPayload = myQrPayload,
              myFingerprint = myFingerprint,
              animatedAvatarsEnabled = animatedAvatarsEnabled,
              copiedPayload = copiedPayload,
              onCopy = {
                clipboardManager.setText(AnnotatedString(myQrPayload))
                copiedPayload = true
              },
              onShareImage = {
                scope.launch {
                  shareQrBitmapAndLink(
                    context = context,
                    bitmap = myQrBitmap,
                    displayName = myProfile?.displayName.orEmpty(),
                    qrPayload = myQrPayload,
                  )
                }
              },
              onSwitchToScanner = { selectedTab = 1 },
            )
          } else {
            ScanQrContactTab(
              currentUserId = currentUserId,
              parsedContact = parsedContact,
              resolvedPeer = resolvedPeer,
              isResolving = isResolving,
              resolveError = resolveError,
              manualInput = manualInput,
              onManualInputChange = { manualInput = it },
              onRawQrDetected = { raw -> handleScannedRawString(raw) },
              onResetScan = {
                parsedContact = null
                resolvedPeer = null
                resolveError = null
              },
              onConfirmAdd = { parsed, peer ->
                onConfirmAddContact(parsed, peer)
                onDismiss()
              },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun MyQrContactTab(
  myProfile: DirectoryProfile?,
  myQrBitmap: Bitmap,
  myQrPayload: String,
  myFingerprint: String,
  animatedAvatarsEnabled: Boolean,
  copiedPayload: Boolean,
  onCopy: () -> Unit,
  onShareImage: () -> Unit,
  onSwitchToScanner: () -> Unit,
) {
  val cardEnter = remember { Animatable(0f) }
  LaunchedEffect(Unit) {
    cardEnter.animateTo(1f, NovaMotion.messageSpring())
  }
  val qrCardInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 20.dp, vertical = 10.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Card(
      shape = RoundedCornerShape(26.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
      modifier = Modifier
        .fillMaxWidth()
        .graphicsLayer {
          val t = cardEnter.value
          alpha = t.coerceIn(0f, 1f)
          val s = (0.92f + 0.08f * t).coerceIn(0.90f, 1.03f)
          scaleX = s
          scaleY = s
          translationY = (1f - t) * 24f
        }
        .testTag("my_qr_card"),
    ) {
      Column(
        modifier = Modifier.padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        NovaAvatar(
          displayName = myProfile?.displayName ?: "Notechat",
          avatarUrl = myProfile?.avatarUrl.orEmpty(),
          avatarPreset = myProfile?.avatarPreset ?: "nova_cyan",
          avatarAnimation = if (animatedAvatarsEnabled) {
            myProfile?.parsedAvatarAnimation ?: AvatarAnimationStyle.NONE
          } else {
            AvatarAnimationStyle.NONE
          },
          status = myProfile?.parsedStatus ?: UserStatus.ONLINE,
          animatePulse = animatedAvatarsEnabled,
          size = 58.dp,
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = myProfile?.displayName?.ifBlank { "Пользователь Notechat" } ?: "Пользователь Notechat",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
          )
          val subtitle = buildString {
            if (myProfile?.username?.isNotBlank() == true) append("@${myProfile.username} • ")
            append(myProfile?.novaId?.ifBlank { "ID-NOTECHAT" } ?: "ID-NOTECHAT")
          }
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
          )
        }

        // High-contrast crisp white quiet zone so cameras always read the QR instantly
        Surface(
          color = Color.White,
          shape = RoundedCornerShape(22.dp),
          shadowElevation = 4.dp,
          modifier = Modifier
            .fillMaxWidth(0.76f)
            .aspectRatio(1f)
            .discordPressScale(qrCardInteraction, pressedScale = 0.96f)
            .clickable(
              interactionSource = qrCardInteraction,
              indication = null,
              onClick = onCopy,
            )
            .testTag("my_qr_bitmap_container"),
        ) {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .padding(14.dp),
            contentAlignment = Alignment.Center,
          ) {
            Image(
              bitmap = myQrBitmap.asImageBitmap(),
              contentDescription = "QR-код моего контакта Notechat",
              contentScale = ContentScale.Fit,
              modifier = Modifier
                .fillMaxSize()
                .testTag("my_qr_image"),
            )
          }
        }

        if (myFingerprint.isNotBlank()) {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            shape = RoundedCornerShape(50),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                Icons.Filled.VerifiedUser,
                contentDescription = null,
                tint = NovaCyan,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = "E2EE ключ: $myFingerprint",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }

        Text(
          text = "Друг может отсканировать этот код камерой Notechat, чтобы безопасно добавить вас в контакты и сверить ключ шифрования.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Button(
        onClick = onShareImage,
        modifier = Modifier
          .weight(1f)
          .height(50.dp)
          .testTag("my_qr_share_button"),
      ) {
        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Поделиться QR")
      }
      OutlinedButton(
        onClick = onCopy,
        modifier = Modifier
          .weight(1f)
          .height(50.dp)
          .testTag("my_qr_copy_button"),
      ) {
        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(if (copiedPayload) "Скопировано ✓" else "Копировать")
      }
    }

    FilledTonalButton(
      onClick = onSwitchToScanner,
      modifier = Modifier
        .fillMaxWidth()
        .height(48.dp)
        .testTag("switch_to_qr_scanner_button"),
    ) {
      Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(modifier = Modifier.width(8.dp))
      Text("Сканировать QR друга")
    }
  }
}

@Composable
private fun ScanQrContactTab(
  currentUserId: String,
  parsedContact: ParsedQrContact?,
  resolvedPeer: DirectoryProfile?,
  isResolving: Boolean,
  resolveError: String?,
  manualInput: String,
  onManualInputChange: (String) -> Unit,
  onRawQrDetected: (String) -> Unit,
  onResetScan: () -> Unit,
  onConfirmAdd: (ParsedQrContact, DirectoryProfile?) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var hasCameraPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED,
    )
  }
  var torchEnabled by remember { mutableStateOf(false) }
  var isDecodingImage by remember { mutableStateOf(false) }

  val cameraPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasCameraPermission = granted
  }

  val galleryQrLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      isDecodingImage = true
      scope.launch {
        val decoded = decodeQrFromUri(context, uri)
        isDecodingImage = false
        if (!decoded.isNullOrBlank()) {
          onRawQrDetected(decoded)
        } else {
          onRawQrDetected("__invalid_qr_image__")
        }
      }
    }
  }

  LaunchedEffect(Unit) {
    if (!hasCameraPermission) {
      cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 16.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    if (parsedContact == null) {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF060B14),
        modifier = Modifier
          .fillMaxWidth()
          .aspectRatio(1.05f)
          .clip(RoundedCornerShape(24.dp))
          .testTag("qr_camera_viewport"),
      ) {
        if (hasCameraPermission) {
          Box(modifier = Modifier.fillMaxSize()) {
            QrCameraPreviewScanner(
              torchEnabled = torchEnabled,
              onQrScanned = onRawQrDetected,
              modifier = Modifier.fillMaxSize(),
            )
            // Viewfinder reticle overlay with animated scan beam
            val scanBeamTransition = rememberInfiniteTransition(label = "qr_scan_beam")
            val scanBeamFraction by scanBeamTransition.animateFloat(
              initialValue = 0.08f,
              targetValue = 0.92f,
              animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1750, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
              ),
              label = "qr_scan_beam_y",
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
              val frameSize = size.minDimension * 0.64f
              val left = (size.width - frameSize) / 2f
              val top = (size.height - frameSize) / 2f
              drawRoundRect(
                brush = Brush.linearGradient(listOf(NovaCyan, Color(0xFF6366F1))),
                topLeft = Offset(left, top),
                size = androidx.compose.ui.geometry.Size(frameSize, frameSize),
                cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                style = Stroke(width = 3.dp.toPx()),
              )
              val beamY = top + frameSize * scanBeamFraction
              drawLine(
                brush = Brush.horizontalGradient(
                  listOf(Color.Transparent, NovaCyan, Color.Transparent),
                  startX = left + 12.dp.toPx(),
                  endX = left + frameSize - 12.dp.toPx(),
                ),
                start = Offset(left + 12.dp.toPx(), beamY),
                end = Offset(left + frameSize - 12.dp.toPx(), beamY),
                strokeWidth = 2.5.dp.toPx(),
              )
            }
            Row(
              modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.45f))
                .padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "Наведите камеру на QR-код друга",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
              )
              IconButton(
                onClick = { torchEnabled = !torchEnabled },
                modifier = Modifier
                  .size(40.dp)
                  .clip(CircleShape)
                  .background(Color.White.copy(alpha = 0.14f))
                  .testTag("qr_torch_toggle_button"),
              ) {
                Icon(
                  imageVector = if (torchEnabled) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                  contentDescription = "Фонарик",
                  tint = if (torchEnabled) Color(0xFFFDE047) else Color.White,
                )
              }
            }
          }
        } else {
          Column(
            modifier = Modifier
              .fillMaxSize()
              .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            Icon(
              Icons.Filled.QrCodeScanner,
              contentDescription = null,
              tint = NovaCyan,
              modifier = Modifier.size(46.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
              text = "Нужен доступ к камере для сканирования",
              style = MaterialTheme.typography.titleSmall,
              color = Color.White,
              fontWeight = FontWeight.Bold,
              textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "Вы также можете загрузить фото QR из галереи или вставить ссылку вручную.",
              style = MaterialTheme.typography.bodySmall,
              color = Color.White.copy(alpha = 0.72f),
              textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(
              onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
              modifier = Modifier.testTag("qr_request_camera_button"),
            ) {
              Text("Разрешить камеру")
            }
          }
        }
      }

      OutlinedButton(
        onClick = {
          galleryQrLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
          )
        },
        enabled = !isDecodingImage,
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("qr_pick_from_gallery_button"),
      ) {
        if (isDecodingImage) {
          CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
          Spacer(modifier = Modifier.width(8.dp))
          Text("Распознавание QR...")
        } else {
          Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Выбрать QR-фото из галереи")
        }
      }

      // Manual contact link / QR URI / Notechat ID fallback
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Filled.Link, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Text("Или введите ссылку / Notechat ID", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
          }
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedTextField(
              value = manualInput,
              onValueChange = onManualInputChange,
              placeholder = { Text("notechat://contact?..., @user или ID-...") },
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .weight(1f)
                .testTag("qr_manual_input"),
            )
            FilledTonalButton(
              onClick = { onRawQrDetected(manualInput) },
              enabled = manualInput.trim().length >= 3,
              modifier = Modifier
                .height(52.dp)
                .testTag("qr_manual_submit_button"),
            ) {
              Text("Найти")
            }
          }
        }
      }
    }

    AnimatedVisibility(visible = resolveError != null && parsedContact == null) {
      Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("qr_error_banner"),
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
          Text(
            text = resolveError.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
          )
        }
      }
    }

    if (parsedContact != null) {
      ScannedContactResultCard(
        currentUserId = currentUserId,
        parsed = parsedContact,
        resolvedPeer = resolvedPeer,
        isResolving = isResolving,
        resolveError = resolveError,
        onConfirmAdd = { onConfirmAdd(parsedContact, resolvedPeer) },
        onRescan = onResetScan,
      )
    }
  }
}

@Composable
private fun ScannedContactResultCard(
  currentUserId: String,
  parsed: ParsedQrContact,
  resolvedPeer: DirectoryProfile?,
  isResolving: Boolean,
  resolveError: String?,
  onConfirmAdd: () -> Unit,
  onRescan: () -> Unit,
) {
  val effectiveName = resolvedPeer?.displayName?.ifBlank { parsed.displayName } ?: parsed.displayName.ifBlank {
    parsed.novaId.ifBlank { "@${parsed.username}" }
  }
  val effectiveNovaId = resolvedPeer?.novaId?.ifBlank { parsed.novaId } ?: parsed.novaId
  val effectiveUsername = resolvedPeer?.username?.ifBlank { parsed.username } ?: parsed.username
  val isSelf = (resolvedPeer?.userId ?: parsed.uid) == currentUserId

  val dirKeyMatchesQr = when {
    parsed.publicKey.isBlank() -> parsed.isKeyVerified
    resolvedPeer == null || resolvedPeer.publicKey.isBlank() -> parsed.isKeyVerified
    else -> parsed.isKeyVerified && parsed.publicKey.equals(resolvedPeer.publicKey, ignoreCase = true)
  }

  val resultEnter = remember(parsed.rawPayload) { Animatable(0f) }
  LaunchedEffect(parsed.rawPayload) {
    resultEnter.animateTo(1f, NovaMotion.messageSpring())
  }

  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    border = BorderStroke(
      1.dp,
      if (dirKeyMatchesQr) NovaCyan.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
    ),
    modifier = Modifier
      .fillMaxWidth()
      .graphicsLayer {
        val t = resultEnter.value
        alpha = t.coerceIn(0f, 1f)
        val s = (0.91f + 0.09f * t).coerceIn(0.90f, 1.03f)
        scaleX = s
        scaleY = s
        translationY = (1f - t) * 20f
      }
      .testTag("qr_scanned_result_card"),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        NovaAvatar(
          displayName = effectiveName,
          avatarUrl = resolvedPeer?.avatarUrl.orEmpty(),
          avatarPreset = resolvedPeer?.avatarPreset ?: "nova_cyan",
          status = resolvedPeer?.parsedStatus ?: UserStatus.ONLINE,
          animatePulse = false,
          size = 54.dp,
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = effectiveName.ifBlank { "Контакт Notechat" },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          val idMeta = buildString {
            if (effectiveUsername.isNotBlank()) append("@$effectiveUsername")
            if (effectiveUsername.isNotBlank() && effectiveNovaId.isNotBlank()) append(" • ")
            if (effectiveNovaId.isNotBlank()) append(effectiveNovaId)
          }
          if (idMeta.isNotBlank()) {
            Text(
              text = idMeta,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      if (isResolving) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
          Text("Проверка профиля и ключей E2EE...", style = MaterialTheme.typography.bodySmall)
        }
      } else if (resolveError != null && resolvedPeer == null) {
        Surface(
          color = MaterialTheme.colorScheme.errorContainer,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = resolveError,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(10.dp),
          )
        }
      } else {
        Surface(
          color = if (dirKeyMatchesQr) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
          } else {
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f)
          },
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = if (dirKeyMatchesQr) Icons.Filled.CheckCircle else Icons.Filled.Warning,
              contentDescription = null,
              tint = if (dirKeyMatchesQr) NovaCyan else MaterialTheme.colorScheme.tertiary,
              modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = when {
                  isSelf -> "Это ваш собственный QR-контакт Notechat"
                  dirKeyMatchesQr -> "Ключ E2EE подтверждён"
                  parsed.publicKey.isBlank() -> "Контакт найден (без встроенного ключа E2EE)"
                  else -> "Отпечаток ключа отличается — проверьте собеседника"
                },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
              )
              val fpText = parsed.computedFingerprint.ifBlank {
                resolvedPeer?.publicKey?.takeIf { it.isNotBlank() }?.let {
                  NovaQrContactCodec.computePublicKeyFingerprint(it)
                }.orEmpty()
              }
              if (fpText.isNotBlank()) {
                Text(
                  text = "Отпечаток: $fpText",
                  style = MaterialTheme.typography.labelSmall,
                  fontFamily = FontFamily.Monospace,
                )
              }
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = onRescan,
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("qr_rescan_button"),
        ) {
          Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Ещё раз")
        }
        Button(
          onClick = onConfirmAdd,
          enabled = !isResolving && (resolvedPeer != null || parsed.hasDirectIdentity),
          modifier = Modifier
            .weight(1.3f)
            .height(48.dp)
            .testTag("qr_confirm_add_contact_button"),
        ) {
          Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(if (isSelf) "В Избранное" else "Добавить и написать")
        }
      }
    }
  }
}

@OptIn(ExperimentalGetImage::class)
@Composable
private fun QrCameraPreviewScanner(
  torchEnabled: Boolean,
  onQrScanned: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
  val scanner = remember {
    BarcodeScanning.getClient(
      BarcodeScannerOptions.Builder()
        .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
        .build(),
    )
  }
  val hasDispatchedResult = remember { AtomicBoolean(false) }
  var boundCamera by remember { mutableStateOf<Camera?>(null) }
  var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
  val previewView = remember {
    PreviewView(context).apply {
      scaleType = PreviewView.ScaleType.FILL_CENTER
      implementationMode = PreviewView.ImplementationMode.COMPATIBLE
    }
  }

  LaunchedEffect(torchEnabled, boundCamera) {
    runCatching {
      boundCamera?.cameraControl?.enableTorch(torchEnabled)
    }
  }

  DisposableEffect(lifecycleOwner, previewView) {
    val providerFuture = ProcessCameraProvider.getInstance(context)
    val mainExecutor = ContextCompat.getMainExecutor(context)
    providerFuture.addListener(
      {
        runCatching {
          val provider = providerFuture.get()
          cameraProvider = provider
          val preview = Preview.Builder().build().also {
            it.surfaceProvider = previewView.surfaceProvider
          }
          val imageAnalysis = ImageAnalysis.Builder()
            .setTargetResolution(Size(960, 720))
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()

          imageAnalysis.setAnalyzer(analysisExecutor) { imageProxy ->
            if (hasDispatchedResult.get()) {
              imageProxy.close()
              return@setAnalyzer
            }
            val mediaImage = imageProxy.image
            if (mediaImage != null) {
              val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
              scanner.process(inputImage)
                .addOnSuccessListener { barcodes ->
                  val mlkitText = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
                  val finalText = mlkitText ?: tryDecodeProxyWithZxing(imageProxy)
                  if (!finalText.isNullOrBlank() && hasDispatchedResult.compareAndSet(false, true)) {
                    mainExecutor.execute { onQrScanned(finalText) }
                  }
                }
                .addOnFailureListener {
                  val zxingFallback = tryDecodeProxyWithZxing(imageProxy)
                  if (!zxingFallback.isNullOrBlank() && hasDispatchedResult.compareAndSet(false, true)) {
                    mainExecutor.execute { onQrScanned(zxingFallback) }
                  }
                }
                .addOnCompleteListener {
                  imageProxy.close()
                }
            } else {
              val zxingText = tryDecodeProxyWithZxing(imageProxy)
              if (!zxingText.isNullOrBlank() && hasDispatchedResult.compareAndSet(false, true)) {
                mainExecutor.execute { onQrScanned(zxingText) }
              }
              imageProxy.close()
            }
          }

          provider.unbindAll()
          boundCamera = provider.bindToLifecycle(
            lifecycleOwner,
            CameraSelector.DEFAULT_BACK_CAMERA,
            preview,
            imageAnalysis,
          )
        }
      },
      mainExecutor,
    )

    onDispose {
      runCatching { cameraProvider?.unbindAll() }
      runCatching { scanner.close() }
      runCatching { analysisExecutor.shutdown() }
    }
  }

  AndroidView(
    factory = { previewView },
    modifier = modifier,
  )
}

private fun tryDecodeProxyWithZxing(imageProxy: ImageProxy): String? = runCatching {
  val plane = imageProxy.planes.firstOrNull() ?: return@runCatching null
  val width = imageProxy.width
  val height = imageProxy.height
  val buffer = plane.buffer
  val rowStride = plane.rowStride
  val lumaBytes = ByteArray(width * height)
  if (rowStride == width) {
    buffer.rewind()
    buffer.get(lumaBytes, 0, lumaBytes.size)
  } else {
    val rowBuffer = ByteArray(rowStride)
    buffer.rewind()
    for (row in 0 until height) {
      val remaining = buffer.remaining()
      if (remaining <= 0) break
      val toRead = minOf(rowStride, remaining)
      buffer.get(rowBuffer, 0, toRead)
      System.arraycopy(rowBuffer, 0, lumaBytes, row * width, minOf(width, toRead))
    }
  }
  NovaQrContactCodec.decodeQrFromYuv(lumaBytes, width, height)
}.getOrNull()

private suspend fun decodeQrFromUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
  val mlkitResult = runCatching {
    val inputImage = InputImage.fromFilePath(context, uri)
    val scanner = BarcodeScanning.getClient(
      BarcodeScannerOptions.Builder()
        .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
        .build(),
    )
    suspendCancellableCoroutine<String?> { cont ->
      scanner.process(inputImage)
        .addOnSuccessListener { list ->
          scanner.close()
          if (cont.isActive) cont.resume(list.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue)
        }
        .addOnFailureListener {
          scanner.close()
          if (cont.isActive) cont.resume(null)
        }
    }
  }.getOrNull()
  if (!mlkitResult.isNullOrBlank()) return@withContext mlkitResult

  runCatching {
    context.contentResolver.openInputStream(uri)?.use { stream ->
      val bmp = BitmapFactory.decodeStream(stream) ?: return@use null
      try {
        NovaQrContactCodec.decodeQrFromBitmap(bmp)
      } finally {
        bmp.recycle()
      }
    }
  }.getOrNull()
}

internal suspend fun shareQrBitmapAndLink(
  context: Context,
  bitmap: Bitmap,
  displayName: String,
  qrPayload: String,
) {
  val shareUri = withContext(Dispatchers.IO) {
    runCatching {
      val dir = File(context.cacheDir, "qr_share").apply { mkdirs() }
      val file = File(dir, "notechat_contact_qr.png")
      FileOutputStream(file).use { out ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        out.flush()
      }
      FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }.getOrNull()
  }
  val title = displayName.ifBlank { "Notechat" }
  val intent = if (shareUri != null) {
    Intent(Intent.ACTION_SEND).apply {
      type = "image/png"
      putExtra(Intent.EXTRA_STREAM, shareUri)
      putExtra(Intent.EXTRA_TEXT, "Мой QR-контакт Notechat ($title):\n$qrPayload")
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
  } else {
    Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_TEXT, "Мой контакт Notechat ($title):\n$qrPayload")
    }
  }
  runCatching {
    context.startActivity(Intent.createChooser(intent, "Поделиться QR-контактом"))
  }
}
