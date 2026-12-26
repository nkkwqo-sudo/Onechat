package com.example.ui.components

import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CustomStickerItem
import com.example.data.model.CustomStickerPack
import com.example.ui.theme.NovaCyan
import kotlinx.coroutines.launch

/**
 * Maximum Base64 length allowed for inline Lottie sticker payloads inside Firestore messages
 * (matches `firestore.rules` mediaInlineBase64 limit of 524,288 bytes with safety margin).
 */
const val MAX_CHAT_LOTTIE_INLINE_BASE64_LENGTH = 500_000

/**
 * Built-in library of real vector Lottie (v5.7.4) JSON animations that can be previewed and sent
 * straight into any Notechat conversation with zero extra permissions or large file uploads.
 */
object BuiltInLottieStickers {

  data class Preset(
    val id: String,
    val label: String,
    val emoji: String,
    val rawJson: String,
  ) {
    fun toCustomStickerItem(): CustomStickerItem {
      val b64 = Base64.encodeToString(rawJson.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
      return CustomStickerItem(
        id = id,
        label = label,
        emoji = emoji,
        inlineBase64 = "$LOTTIE_DATA_URI_PREFIX$b64",
        isAnimated = true,
      )
    }
  }

  private const val PULSE_RING_JSON = """{"v":"5.7.4","fr":30,"ip":0,"op":60,"w":256,"h":256,"nm":"Pulse","layers":[{"ddd":0,"ind":1,"ty":4,"nm":"RingOuter","ip":0,"op":60,"st":0,"ks":{"o":{"a":1,"k":[{"t":0,"s":[90]},{"t":60,"s":[0]}]},"r":{"a":0,"k":[0]},"p":{"a":0,"k":[128,128,0]},"a":{"a":0,"k":[0,0,0]},"s":{"a":1,"k":[{"t":0,"s":[42,42,100]},{"t":60,"s":[112,112,100]}]}},"shapes":[{"ty":"gr","it":[{"ty":"el","p":{"a":0,"k":[0,0]},"s":{"a":0,"k":[170,170]}},{"ty":"st","c":{"a":0,"k":[0.02,0.71,0.83,1]},"o":{"a":0,"k":100},"w":{"a":0,"k":16}},{"ty":"tr","p":{"a":0,"k":[0,0]},"a":{"a":0,"k":[0,0]},"s":{"a":0,"k":[100,100]},"r":{"a":0,"k":0},"o":{"a":0,"k":100}}]}]},{"ddd":0,"ind":2,"ty":4,"nm":"Core","ip":0,"op":60,"st":0,"ks":{"o":{"a":0,"k":100},"r":{"a":0,"k":[0]},"p":{"a":0,"k":[128,128,0]},"a":{"a":0,"k":[0,0,0]},"s":{"a":1,"k":[{"t":0,"s":[92,92,100]},{"t":30,"s":[112,112,100]},{"t":60,"s":[92,92,100]}]}},"shapes":[{"ty":"gr","it":[{"ty":"el","p":{"a":0,"k":[0,0]},"s":{"a":0,"k":[88,88]}},{"ty":"fl","c":{"a":0,"k":[0.13,0.83,0.93,1]},"o":{"a":0,"k":100}},{"ty":"tr","p":{"a":0,"k":[0,0]},"a":{"a":0,"k":[0,0]},"s":{"a":0,"k":[100,100]},"r":{"a":0,"k":0},"o":{"a":0,"k":100}}]}]}]}"""

  private const val SPIN_STAR_JSON = """{"v":"5.7.4","fr":30,"ip":0,"op":60,"w":256,"h":256,"nm":"Star","layers":[{"ddd":0,"ind":1,"ty":4,"nm":"StarShape","ip":0,"op":60,"st":0,"ks":{"o":{"a":0,"k":100},"r":{"a":1,"k":[{"t":0,"s":[0]},{"t":60,"s":[360]}]},"p":{"a":0,"k":[128,128,0]},"a":{"a":0,"k":[0,0,0]},"s":{"a":1,"k":[{"t":0,"s":[94,94,100]},{"t":30,"s":[112,112,100]},{"t":60,"s":[94,94,100]}]}},"shapes":[{"ty":"gr","it":[{"ty":"sr","sy":1,"pt":{"a":0,"k":5},"p":{"a":0,"k":[0,0]},"r":{"a":0,"k":0},"ir":{"a":0,"k":44},"is":{"a":0,"k":0},"or":{"a":0,"k":96},"os":{"a":0,"k":0}},{"ty":"fl","c":{"a":0,"k":[0.98,0.78,0.12,1]},"o":{"a":0,"k":100}},{"ty":"st","c":{"a":0,"k":[1,0.92,0.55,1]},"o":{"a":0,"k":90},"w":{"a":0,"k":6}},{"ty":"tr","p":{"a":0,"k":[0,0]},"a":{"a":0,"k":[0,0]},"s":{"a":0,"k":[100,100]},"r":{"a":0,"k":0},"o":{"a":0,"k":100}}]}]}]}"""

  private const val NEON_HEART_JSON = """{"v":"5.7.4","fr":30,"ip":0,"op":48,"w":256,"h":256,"nm":"Heart","layers":[{"ddd":0,"ind":1,"ty":4,"nm":"Glow","ip":0,"op":48,"st":0,"ks":{"o":{"a":1,"k":[{"t":0,"s":[28]},{"t":14,"s":[60]},{"t":48,"s":[28]}]},"r":{"a":0,"k":[0]},"p":{"a":0,"k":[128,128,0]},"a":{"a":0,"k":[0,0,0]},"s":{"a":1,"k":[{"t":0,"s":[88,88,100]},{"t":14,"s":[122,122,100]},{"t":48,"s":[88,88,100]}]}},"shapes":[{"ty":"gr","it":[{"ty":"el","p":{"a":0,"k":[0,0]},"s":{"a":0,"k":[150,150]}},{"ty":"fl","c":{"a":0,"k":[0.95,0.28,0.54,1]},"o":{"a":0,"k":100}},{"ty":"tr","p":{"a":0,"k":[0,0]},"a":{"a":0,"k":[0,0]},"s":{"a":0,"k":[100,100]},"r":{"a":0,"k":0},"o":{"a":0,"k":100}}]}]},{"ddd":0,"ind":2,"ty":4,"nm":"Heart","ip":0,"op":48,"st":0,"ks":{"o":{"a":0,"k":100},"r":{"a":0,"k":[0]},"p":{"a":0,"k":[128,136,0]},"a":{"a":0,"k":[0,0,0]},"s":{"a":1,"k":[{"t":0,"s":[92,92,100]},{"t":12,"s":[116,116,100]},{"t":22,"s":[96,96,100]},{"t":32,"s":[110,110,100]},{"t":48,"s":[92,92,100]}]}},"shapes":[{"ty":"gr","it":[{"ty":"sh","ks":{"a":0,"k":{"c":true,"v":[[0,62],[-70,-8],[-44,-64],[0,-28],[44,-64],[70,-8]],"i":[[30,-22],[8,34],[-34,-4],[-18,-22],[-18,-22],[30,-30]],"o":[[-30,-22],[-30,-30],[18,-22],[18,-22],[34,-4],[-8,34]]}}},{"ty":"fl","c":{"a":0,"k":[0.96,0.25,0.45,1]},"o":{"a":0,"k":100}},{"ty":"tr","p":{"a":0,"k":[0,0]},"a":{"a":0,"k":[0,0]},"s":{"a":0,"k":[100,100]},"r":{"a":0,"k":0},"o":{"a":0,"k":100}}]}]}]}"""

  private const val SPARKLE_TWIN_JSON = """{"v":"5.7.4","fr":30,"ip":0,"op":60,"w":256,"h":256,"nm":"Sparkle","layers":[{"ddd":0,"ind":1,"ty":4,"nm":"BigSpark","ip":0,"op":60,"st":0,"ks":{"o":{"a":1,"k":[{"t":0,"s":[60]},{"t":30,"s":[100]},{"t":60,"s":[60]}]},"r":{"a":1,"k":[{"t":0,"s":[0]},{"t":60,"s":[90]}]},"p":{"a":0,"k":[118,128,0]},"a":{"a":0,"k":[0,0,0]},"s":{"a":1,"k":[{"t":0,"s":[72,72,100]},{"t":30,"s":[112,112,100]},{"t":60,"s":[72,72,100]}]}},"shapes":[{"ty":"gr","it":[{"ty":"sr","sy":1,"pt":{"a":0,"k":4},"p":{"a":0,"k":[0,0]},"r":{"a":0,"k":0},"ir":{"a":0,"k":20},"is":{"a":0,"k":0},"or":{"a":0,"k":86},"os":{"a":0,"k":0}},{"ty":"fl","c":{"a":0,"k":[0.66,0.42,0.98,1]},"o":{"a":0,"k":100}},{"ty":"tr","p":{"a":0,"k":[0,0]},"a":{"a":0,"k":[0,0]},"s":{"a":0,"k":[100,100]},"r":{"a":0,"k":0},"o":{"a":0,"k":100}}]}]},{"ddd":0,"ind":2,"ty":4,"nm":"MiniSpark","ip":0,"op":60,"st":0,"ks":{"o":{"a":1,"k":[{"t":0,"s":[100]},{"t":30,"s":[45]},{"t":60,"s":[100]}]},"r":{"a":1,"k":[{"t":0,"s":[45]},{"t":60,"s":[-45]}]},"p":{"a":0,"k":[188,68,0]},"a":{"a":0,"k":[0,0,0]},"s":{"a":1,"k":[{"t":0,"s":[98,98,100]},{"t":30,"s":[54,54,100]},{"t":60,"s":[98,98,100]}]}},"shapes":[{"ty":"gr","it":[{"ty":"sr","sy":1,"pt":{"a":0,"k":4},"p":{"a":0,"k":[0,0]},"r":{"a":0,"k":0},"ir":{"a":0,"k":10},"is":{"a":0,"k":0},"or":{"a":0,"k":40},"os":{"a":0,"k":0}},{"ty":"fl","c":{"a":0,"k":[0.22,0.88,0.96,1]},"o":{"a":0,"k":100}},{"ty":"tr","p":{"a":0,"k":[0,0]},"a":{"a":0,"k":[0,0]},"s":{"a":0,"k":[100,100]},"r":{"a":0,"k":0},"o":{"a":0,"k":100}}]}]}]}"""

  private const val ORBIT_WAVE_JSON = """{"v":"5.7.4","fr":30,"ip":0,"op":60,"w":256,"h":256,"nm":"Orbit","layers":[{"ddd":0,"ind":1,"ty":4,"nm":"Ring","ip":0,"op":60,"st":0,"ks":{"o":{"a":0,"k":45},"r":{"a":0,"k":[0]},"p":{"a":0,"k":[128,128,0]},"a":{"a":0,"k":[0,0,0]},"s":{"a":0,"k":[100,100,100]}},"shapes":[{"ty":"gr","it":[{"ty":"el","p":{"a":0,"k":[0,0]},"s":{"a":0,"k":[156,156]}},{"ty":"st","c":{"a":0,"k":[0.45,0.58,0.98,1]},"o":{"a":0,"k":100},"w":{"a":0,"k":8}},{"ty":"tr","p":{"a":0,"k":[0,0]},"a":{"a":0,"k":[0,0]},"s":{"a":0,"k":[100,100]},"r":{"a":0,"k":0},"o":{"a":0,"k":100}}]}]},{"ddd":0,"ind":2,"ty":4,"nm":"PlanetOrbit","ip":0,"op":60,"st":0,"ks":{"o":{"a":0,"k":100},"r":{"a":1,"k":[{"t":0,"s":[0]},{"t":60,"s":[360]}]},"p":{"a":0,"k":[128,128,0]},"a":{"a":0,"k":[0,0,0]},"s":{"a":0,"k":[100,100,100]}},"shapes":[{"ty":"gr","it":[{"ty":"el","p":{"a":0,"k":[78,0]},"s":{"a":0,"k":[42,42]}},{"ty":"fl","c":{"a":0,"k":[0.16,0.90,0.72,1]},"o":{"a":0,"k":100}},{"ty":"tr","p":{"a":0,"k":[0,0]},"a":{"a":0,"k":[0,0]},"s":{"a":0,"k":[100,100]},"r":{"a":0,"k":0},"o":{"a":0,"k":100}}]},{"ty":"gr","it":[{"ty":"el","p":{"a":0,"k":[-78,0]},"s":{"a":0,"k":[30,30]}},{"ty":"fl","c":{"a":0,"k":[0.98,0.45,0.82,1]},"o":{"a":0,"k":100}},{"ty":"tr","p":{"a":0,"k":[0,0]},"a":{"a":0,"k":[0,0]},"s":{"a":0,"k":[100,100]},"r":{"a":0,"k":0},"o":{"a":0,"k":100}}]}]}]}"""

  private const val FLAME_EMBER_JSON = """{"v":"5.7.4","fr":30,"ip":0,"op":48,"w":256,"h":256,"nm":"Ember","layers":[{"ddd":0,"ind":1,"ty":4,"nm":"OuterFlame","ip":0,"op":48,"st":0,"ks":{"o":{"a":0,"k":100},"r":{"a":1,"k":[{"t":0,"s":[-6]},{"t":24,"s":[6]},{"t":48,"s":[-6]}]},"p":{"a":0,"k":[128,138,0]},"a":{"a":0,"k":[0,50,0]},"s":{"a":1,"k":[{"t":0,"s":[96,90,100]},{"t":24,"s":[106,112,100]},{"t":48,"s":[96,90,100]}]}},"shapes":[{"ty":"gr","it":[{"ty":"sh","ks":{"a":0,"k":{"c":true,"v":[[0,-90],[64,12],[0,68],[-64,12]],"i":[[-20,40],[0,-40],[38,0],[0,38]],"o":[[20,40],[0,38],[-38,0],[0,-40]]}}},{"ty":"fl","c":{"a":0,"k":[0.98,0.44,0.12,1]},"o":{"a":0,"k":100}},{"ty":"tr","p":{"a":0,"k":[0,0]},"a":{"a":0,"k":[0,0]},"s":{"a":0,"k":[100,100]},"r":{"a":0,"k":0},"o":{"a":0,"k":100}}]}]},{"ddd":0,"ind":2,"ty":4,"nm":"InnerCore","ip":0,"op":48,"st":0,"ks":{"o":{"a":0,"k":100},"r":{"a":0,"k":[0]},"p":{"a":0,"k":[128,154,0]},"a":{"a":0,"k":[0,30,0]},"s":{"a":1,"k":[{"t":0,"s":[86,88,100]},{"t":24,"s":[108,116,100]},{"t":48,"s":[86,88,100]}]}},"shapes":[{"ty":"gr","it":[{"ty":"el","p":{"a":0,"k":[0,0]},"s":{"a":0,"k":[62,82]}},{"ty":"fl","c":{"a":0,"k":[1.0,0.85,0.22,1]},"o":{"a":0,"k":100}},{"ty":"tr","p":{"a":0,"k":[0,0]},"a":{"a":0,"k":[0,0]},"s":{"a":0,"k":[100,100]},"r":{"a":0,"k":0},"o":{"a":0,"k":100}}]}]}]}"""

  val all: List<Preset> = listOf(
    Preset("lottie_preset_heart", "Сердце", "❤️", NEON_HEART_JSON),
    Preset("lottie_preset_star", "Звезда", "⭐", SPIN_STAR_JSON),
    Preset("lottie_preset_spark", "Искра", "✨", SPARKLE_TWIN_JSON),
    Preset("lottie_preset_pulse", "Импульс", "💠", PULSE_RING_JSON),
    Preset("lottie_preset_orbit", "Орбита", "🪐", ORBIT_WAVE_JSON),
    Preset("lottie_preset_ember", "Огонёк", "🔥", FLAME_EMBER_JSON),
  )

  fun asCustomStickerItems(): List<CustomStickerItem> = all.map { it.toCustomStickerItem() }
}

private val CHAT_LOTTIE_SPEEDS = listOf(0.5f, 1.0f, 1.5f, 2.0f)

/**
 * Interactive Lottie sticker tab rendered inside the chat room's sticker picker sheet.
 * Lets users send built-in or saved Lottie stickers in one tap, or import a `.json` file /
 * paste raw Lottie JSON and send it straight into the active chat window.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatLottiePickerSection(
  customStickerPacks: List<CustomStickerPack>,
  favoriteCustomStickers: List<CustomStickerItem>,
  gridHeight: Dp,
  onSendLottieSticker: (CustomStickerItem) -> Unit,
  onSaveLottieToPack: ((CustomStickerItem) -> Unit)? = null,
  onOpenStickerManager: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var isLoading by remember { mutableStateOf(false) }
  var errorText by remember { mutableStateOf<String?>(null) }
  var previewJson by remember { mutableStateOf<String?>(null) }
  var previewMeta by remember { mutableStateOf<LottieStickerMetadata?>(null) }
  var previewLabel by remember { mutableStateOf("") }
  var previewPlaying by remember { mutableStateOf(true) }
  var previewSpeed by remember { mutableFloatStateOf(1.0f) }
  var alsoSaveToPack by remember { mutableStateOf(true) }
  var showPasteDialog by remember { mutableStateOf(false) }
  var pasteInput by remember { mutableStateOf("") }

  val openJsonLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) {
      errorText = null
      isLoading = true
      scope.launch {
        StickerLottieValidator.readAndValidateUri(context, uri)
          .onSuccess { (json, meta) ->
            val candidate = StickerLottieValidator.buildStickerItem(json, meta, meta.name)
            if (candidate.inlineBase64.length > MAX_CHAT_LOTTIE_INLINE_BASE64_LENGTH) {
              errorText = "Анимация слишком большая для сообщения чата (макс. ~370 КБ JSON)."
            } else {
              previewJson = json
              previewMeta = meta
              previewLabel = meta.name.ifBlank { "Lottie стикер" }
              previewPlaying = true
              previewSpeed = 1.0f
            }
          }
          .onFailure { err ->
            errorText = err.localizedMessage ?: "Не удалось открыть Lottie .json"
          }
        isLoading = false
      }
    }
  }

  val userLottieStickers = remember(customStickerPacks, favoriteCustomStickers) {
    (favoriteCustomStickers + customStickerPacks.flatMap { it.stickers })
      .filter { StickerLottieValidator.isLottieInlineBase64(it.inlineBase64) }
      .distinctBy { it.id }
  }
  val builtInItems = remember { BuiltInLottieStickers.asCustomStickerItems() }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 12.dp)
      .testTag("chat_lottie_picker_section"),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      OutlinedButton(
        onClick = { openJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
        enabled = !isLoading,
        modifier = Modifier
          .weight(1f)
          .heightIn(min = 48.dp)
          .testTag("chat_lottie_pick_json_button"),
      ) {
        if (isLoading) {
          CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
        } else {
          Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Загрузить .json", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }
      OutlinedButton(
        onClick = {
          errorText = null
          showPasteDialog = true
        },
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("chat_lottie_paste_json_button"),
      ) {
        Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("JSON")
      }
    }

    if (!errorText.isNullOrBlank()) {
      Text(
        text = errorText!!,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.testTag("chat_lottie_error_text"),
      )
    }

    val activeJson = previewJson
    val activeMeta = previewMeta
    if (activeJson != null && activeMeta != null) {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
        modifier = Modifier
          .fillMaxWidth()
          .border(0.8.dp, NovaCyan.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
          .testTag("chat_lottie_preview_card"),
      ) {
        Column(
          modifier = Modifier.padding(10.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            NovaLottieStickerArtwork(
              rawJson = activeJson,
              label = previewLabel,
              size = 86.dp,
              isPlaying = previewPlaying,
              speed = previewSpeed,
              showBadge = true,
              neonBorderHex = 0xFF06B6D4L,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Text(
                text = previewLabel.ifBlank { "Lottie стикер" },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "${activeMeta.widthPx}×${activeMeta.heightPx} • ${activeMeta.fps.toInt()} FPS • ${activeMeta.formattedSize}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                  onClick = { previewPlaying = !previewPlaying },
                  modifier = Modifier.testTag("chat_lottie_toggle_play"),
                ) {
                  Icon(
                    imageVector = if (previewPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (previewPlaying) "Пауза" else "Воспроизвести",
                    tint = NovaCyan,
                  )
                }
                IconButton(
                  onClick = {
                    previewJson = null
                    previewMeta = null
                  },
                  modifier = Modifier.testTag("chat_lottie_clear_preview"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Закрыть предпросмотр",
                  )
                }
              }
            }
          }

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            CHAT_LOTTIE_SPEEDS.forEach { spd ->
              FilterChip(
                selected = previewSpeed == spd,
                onClick = { previewSpeed = spd },
                label = { Text(if (spd == spd.toInt().toFloat()) "${spd.toInt()}×" else "${spd}×") },
              )
            }
          }

          if (onSaveLottieToPack != null) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { alsoSaveToPack = !alsoSaveToPack },
            ) {
              Checkbox(
                checked = alsoSaveToPack,
                onCheckedChange = { alsoSaveToPack = it },
              )
              Text(
                text = "Сохранить в мой набор «Lottie»",
                style = MaterialTheme.typography.bodySmall,
              )
            }
          }

          Button(
            onClick = {
              val item = StickerLottieValidator.buildStickerItem(
                rawJson = activeJson,
                meta = activeMeta,
                label = previewLabel,
              )
              if (item.inlineBase64.length > MAX_CHAT_LOTTIE_INLINE_BASE64_LENGTH) {
                errorText = "Файл слишком большой для отправки в чат (макс. ~370 КБ JSON)."
                return@Button
              }
              if (alsoSaveToPack) {
                onSaveLottieToPack?.invoke(item)
              }
              onSendLottieSticker(item)
              previewJson = null
              previewMeta = null
            },
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .testTag("chat_lottie_send_preview_button"),
          ) {
            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Отправить Lottie в чат")
          }
        }
      }
    }

    LazyVerticalGrid(
      columns = GridCells.Adaptive(minSize = 96.dp),
      contentPadding = PaddingValues(vertical = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier
        .fillMaxWidth()
        .height(gridHeight),
    ) {
      if (userLottieStickers.isNotEmpty()) {
        items(userLottieStickers, key = { "user_lottie_${it.id}" }) { stk ->
          val rawJson = remember(stk.inlineBase64) {
            StickerLottieValidator.decodeLottieJson(stk.inlineBase64)
          }
          if (rawJson != null) {
            LottieStickerGridTile(
              rawJson = rawJson,
              label = stk.label,
              tag = "chat_lottie_item_${stk.id}",
              onClick = { onSendLottieSticker(stk) },
            )
          }
        }
      }

      items(builtInItems, key = { "builtin_${it.id}" }) { stk ->
        val rawJson = remember(stk.inlineBase64) {
          StickerLottieValidator.decodeLottieJson(stk.inlineBase64)
        }
        if (rawJson != null) {
          LottieStickerGridTile(
            rawJson = rawJson,
            label = stk.label,
            tag = "chat_lottie_preset_${stk.id}",
            onClick = { onSendLottieSticker(stk) },
          )
        }
      }

      item(key = "lottie_open_market_tile") {
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier
            .heightIn(min = 108.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onOpenStickerManager() }
            .testTag("chat_lottie_open_market_button"),
        ) {
          Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            Icon(Icons.Filled.Animation, contentDescription = null, tint = NovaCyan, modifier = Modifier.size(26.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "Маркет",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
            )
          }
        }
      }
    }
  }

  if (showPasteDialog) {
    AlertDialog(
      onDismissRequest = { showPasteDialog = false },
      title = { Text("Вставить Lottie JSON для отправки") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Вставьте содержимое .json файла Lottie (до ~370 КБ для отправки прямо в чат).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedTextField(
            value = pasteInput,
            onValueChange = { pasteInput = it },
            label = { Text("Lottie JSON") },
            maxLines = 6,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("chat_lottie_paste_input"),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val meta = StickerLottieValidator.parseMetadata(pasteInput)
            if (meta == null) {
              errorText = "JSON не является корректной Lottie-анимацией"
              showPasteDialog = false
              return@Button
            }
            val candidate = StickerLottieValidator.buildStickerItem(pasteInput.trim(), meta, meta.name)
            if (candidate.inlineBase64.length > MAX_CHAT_LOTTIE_INLINE_BASE64_LENGTH) {
              errorText = "Анимация слишком большая для сообщения чата (макс. ~370 КБ JSON)."
              showPasteDialog = false
              return@Button
            }
            previewJson = pasteInput.trim()
            previewMeta = meta
            previewLabel = meta.name.ifBlank { "Lottie стикер" }
            previewPlaying = true
            pasteInput = ""
            errorText = null
            showPasteDialog = false
          },
          enabled = pasteInput.isNotBlank(),
          modifier = Modifier.testTag("chat_lottie_paste_confirm"),
        ) {
          Text("Предпросмотр")
        }
      },
      dismissButton = {
        TextButton(onClick = { showPasteDialog = false }) {
          Text("Отмена")
        }
      },
    )
  }
}

@Composable
private fun LottieStickerGridTile(
  rawJson: String,
  label: String,
  tag: String,
  onClick: () -> Unit,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f),
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier
      .clip(RoundedCornerShape(16.dp))
      .clickable(onClick = onClick)
      .testTag(tag),
  ) {
    Column(
      modifier = Modifier.padding(6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      NovaLottieStickerArtwork(
        rawJson = rawJson,
        label = label,
        size = 76.dp,
        isPlaying = true,
        showBadge = true,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        fontSize = 10.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}
