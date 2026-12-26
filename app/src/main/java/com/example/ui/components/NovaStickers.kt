package com.example.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import org.json.JSONArray
import org.json.JSONObject
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import com.example.ui.theme.NovaCyan
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.border
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.local.DEFAULT_INSTALLED_STICKER_PACK_IDS
import com.example.data.model.ChatRoom
import com.example.data.model.CustomStickerItem
import com.example.data.model.CustomStickerPack
import com.example.data.model.EMOJI_PICKER_CATEGORIES
import com.example.data.model.NovaStickerPackShareCodec
import com.example.data.model.PublicStickerPack
import com.example.data.model.RemoteStickerItem
import com.example.data.model.SharedStickerPackKind
import com.example.data.model.SharedStickerPackPayload
import com.example.data.model.StickerPackCatalogItem
import com.example.data.model.StorageStickerPack
import com.example.data.model.UiState
import com.example.performance.LocalNovaPerf
import com.example.ui.theme.NovaMotion
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class StickerMotionStyle {
  FLOAT,
  PULSE,
  WIGGLE,
  ORBIT,
  BOUNCE,
}

enum class StickerPack(
  val titleRu: String,
  val catalogId: String,
) {
  EVERYDAY("Повседневные", "MASCOT_NOVA"),
  WORK_DEV("Работа и Код", "TECH_WORK"),
  HOLIDAY_VIBE("Праздник и Вайб", "REACTIONS"),
  REACTIONS("Реакции", "REACTIONS"),
  MEMES_FUN("Мемы и Эмоции", "PIXEL_RETRO"),
  COSMOS_ANIMALS("Космос и Звери", "SPACE_ROVER"),
  GAMING_MEMES("Игры и Читы", "CYBER_CATS"),
  LOVE_PACK("Тепло и Искры", "LOVE_SPARK"),
  ANIME_VIBES("Аниме и Кавай", "ANIME_VIBES"),
  NEON_EMOJI_3D("Неон Эмодзи 3D", "NEON_EMOJI_3D"),
  NATURE_WEATHER("Стихии и Природа", "NATURE_WEATHER"),
  SPACE_MISSION("Космо-миссия", "SPACE_MISSION"),
  FOOD_PARTY("Вкусный Вайб", "FOOD_PARTY"),
  COZY_ANIMALS("Милые Звери", "COZY_ANIMALS"),
  CYBER_HYPE("Кибер-Хайп", "CYBER_HYPE"),
  MOOD_NOTES("Настроение дня", "MOOD_NOTES"),
  MAGIC_FANTASY("Магия и Фэнтези", "MAGIC_FANTASY"),
  SPORT_ENERGY("Спорт и Драйв", "SPORT_ENERGY"),
}

data class NovaSticker(
  val id: String,
  val pack: StickerPack,
  val emoji: String,
  val captionRu: String,
  val startColor: Long,
  val endColor: Long,
  val motion: StickerMotionStyle = StickerMotionStyle.BOUNCE,
)

object NovaStickerCatalog {
  val all: List<NovaSticker> = listOf(
    // MASCOT_NOVA (Everyday built-in)
    NovaSticker("stk_hello", StickerPack.EVERYDAY, "👋", "Привет!", 0xFF06B6D4, 0xFF2563EB, StickerMotionStyle.WIGGLE),
    NovaSticker("stk_hug", StickerPack.EVERYDAY, "🫂", "Обнял!", 0xFFEC4899, 0xFFF43F5E, StickerMotionStyle.PULSE),
    NovaSticker("stk_gn", StickerPack.EVERYDAY, "🌙", "Спокойной ночи", 0xFF312E81, 0xFF4F46E5, StickerMotionStyle.FLOAT),
    NovaSticker("stk_gm", StickerPack.EVERYDAY, "☀️", "Доброе утро!", 0xFFF59E0B, 0xFFF97316, StickerMotionStyle.ORBIT),
    NovaSticker("stk_deal", StickerPack.EVERYDAY, "🤝", "Договорились", 0xFF059669, 0xFF10B981, StickerMotionStyle.BOUNCE),
    NovaSticker("stk_ok", StickerPack.EVERYDAY, "👌", "Принято!", 0xFF0284C7, 0xFF38BDF8, StickerMotionStyle.BOUNCE),
    NovaSticker("stk_sleep", StickerPack.EVERYDAY, "😴", "Сплю уже...", 0xFF1E293B, 0xFF475569, StickerMotionStyle.FLOAT),
    NovaSticker("stk_food", StickerPack.EVERYDAY, "🍕", "Пора перекусить", 0xFFEA580C, 0xFFF59E0B, StickerMotionStyle.WIGGLE),
    NovaSticker("stk_onway", StickerPack.EVERYDAY, "🏃", "Уже бегу!", 0xFF0EA5E9, 0xFF14B8A6, StickerMotionStyle.BOUNCE),
    NovaSticker("stk_wait", StickerPack.EVERYDAY, "⌚", "5 минут!", 0xFF6366F1, 0xFF8B5CF6, StickerMotionStyle.WIGGLE),
    // TECH_WORK (Built-in)
    NovaSticker("stk_coffee", StickerPack.WORK_DEV, "☕", "На кофе и в код", 0xFF78350F, 0xFFD97706, StickerMotionStyle.FLOAT),
    NovaSticker("stk_release", StickerPack.WORK_DEV, "🚀", "В продакшн!", 0xFF1E3A8A, 0xFF06B6D4, StickerMotionStyle.ORBIT),
    NovaSticker("stk_genius", StickerPack.WORK_DEV, "🧠", "Гениально!", 0xFF7C3AED, 0xFFEC4899, StickerMotionStyle.PULSE),
    NovaSticker("stk_loading", StickerPack.WORK_DEV, "⏳", "Думаю...", 0xFF334155, 0xFF0EA5E9, StickerMotionStyle.WIGGLE),
    NovaSticker("stk_shield", StickerPack.WORK_DEV, "🛡️", "Защита Notechat", 0xFF064E3B, 0xFF0D9488, StickerMotionStyle.PULSE),
    NovaSticker("stk_bug", StickerPack.WORK_DEV, "🐛", "Это не баг, фича", 0xFF4C1D95, 0xFF2563EB, StickerMotionStyle.WIGGLE),
    NovaSticker("stk_bolt", StickerPack.WORK_DEV, "⚡", "Турбо-режим", 0xFF0284C7, 0xFF06B6D4, StickerMotionStyle.PULSE),
    NovaSticker("stk_deploy", StickerPack.WORK_DEV, "✅", "Деплой успешен", 0xFF047857, 0xFF22C55E, StickerMotionStyle.BOUNCE),
    NovaSticker("stk_deadline", StickerPack.WORK_DEV, "📅", "Дедлайн горит", 0xFFDC2626, 0xFFF97316, StickerMotionStyle.WIGGLE),
    // REACTIONS (Built-in)
    NovaSticker("stk_party", StickerPack.HOLIDAY_VIBE, "🎉", "С праздником!", 0xFFDB2777, 0xFF9333EA, StickerMotionStyle.BOUNCE),
    NovaSticker("stk_win", StickerPack.HOLIDAY_VIBE, "🏆", "Победа!", 0xFFD97706, 0xFFEAB308, StickerMotionStyle.ORBIT),
    NovaSticker("stk_chill", StickerPack.HOLIDAY_VIBE, "🎧", "На чилле", 0xFF4338CA, 0xFF06B6D4, StickerMotionStyle.FLOAT),
    NovaSticker("stk_luck", StickerPack.HOLIDAY_VIBE, "🍀", "Удачи!", 0xFF15803D, 0xFF22C55E, StickerMotionStyle.FLOAT),
    NovaSticker("stk_spark", StickerPack.HOLIDAY_VIBE, "✨", "Магия Notechat", 0xFF6D28D9, 0xFF2563EB, StickerMotionStyle.ORBIT),
    NovaSticker("stk_fire", StickerPack.REACTIONS, "🔥", "Огонь!", 0xFFEA580C, 0xFFDC2626, StickerMotionStyle.PULSE),
    NovaSticker("stk_top", StickerPack.REACTIONS, "💯", "Топ уровень", 0xFF2563EB, 0xFF7C3AED, StickerMotionStyle.PULSE),
    NovaSticker("stk_lol", StickerPack.REACTIONS, "🤣", "Ахахах!", 0xFFF59E0B, 0xFFEA580C, StickerMotionStyle.WIGGLE),
    NovaSticker("stk_wow", StickerPack.REACTIONS, "🤯", "Вау-эффект", 0xFF9333EA, 0xFFE11D48, StickerMotionStyle.PULSE),
    NovaSticker("stk_clap", StickerPack.REACTIONS, "👏", "Браво!", 0xFF0D9488, 0xFF06B6D4, StickerMotionStyle.BOUNCE),
    NovaSticker("stk_yes", StickerPack.REACTIONS, "👍", "Мощно!", 0xFF059669, 0xFF34D399, StickerMotionStyle.BOUNCE),
    NovaSticker("stk_dislike", StickerPack.REACTIONS, "👎", "Не зашло", 0xFFEF4444, 0xFF7C2D12, StickerMotionStyle.WIGGLE),
    // PIXEL_RETRO (Downloadable)
    NovaSticker("stk_clown", StickerPack.MEMES_FUN, "🤡", "Ну клоун!", 0xFFDC2626, 0xFFF43F5E, StickerMotionStyle.WIGGLE),
    NovaSticker("stk_skull", StickerPack.MEMES_FUN, "💀", "Я выпал", 0xFF1E293B, 0xFF0F172A, StickerMotionStyle.WIGGLE),
    NovaSticker("stk_moai", StickerPack.MEMES_FUN, "🗿", "База", 0xFF475569, 0xFF334155, StickerMotionStyle.FLOAT),
    NovaSticker("stk_think", StickerPack.MEMES_FUN, "🤔", "Очень странно...", 0xFF7C3AED, 0xFF4F46E5, StickerMotionStyle.WIGGLE),
    NovaSticker("stk_stonks", StickerPack.MEMES_FUN, "💸", "Стонкс!", 0xFF059669, 0xFF22C55E, StickerMotionStyle.FLOAT),
    NovaSticker("stk_salute", StickerPack.MEMES_FUN, "🫡", "Есть, сэр!", 0xFF0369A1, 0xFF0EA5E9, StickerMotionStyle.BOUNCE),
    NovaSticker("stk_ice", StickerPack.MEMES_FUN, "🧊", "Полегче, бро", 0xFF0284C7, 0xFF38BDF8, StickerMotionStyle.FLOAT),
    NovaSticker("stk_sus", StickerPack.MEMES_FUN, "🤨", "Подозрительно", 0xFF6D28D9, 0xFF312E81, StickerMotionStyle.WIGGLE),
    NovaSticker("stk_popcorn", StickerPack.MEMES_FUN, "🍿", "Смотрим шоу", 0xFFB91C1C, 0xFFF59E0B, StickerMotionStyle.BOUNCE),
    // SPACE_ROVER (Downloadable)
    NovaSticker("stk_ufo", StickerPack.COSMOS_ANIMALS, "🛸", "Прилетели!", 0xFF312E81, 0xFF10B981, StickerMotionStyle.ORBIT),
    NovaSticker("stk_fox", StickerPack.COSMOS_ANIMALS, "🦊", "Хитро придумано", 0xFFEA580C, 0xFFFACC15, StickerMotionStyle.WIGGLE),
    NovaSticker("stk_owl", StickerPack.COSMOS_ANIMALS, "🦉", "Ночной режим", 0xFF1E1B4B, 0xFF4338CA, StickerMotionStyle.FLOAT),
    NovaSticker("stk_dragon", StickerPack.COSMOS_ANIMALS, "🐉", "Мощь дракона", 0xFF047857, 0xFF0EA5E9, StickerMotionStyle.PULSE),
    NovaSticker("stk_comet", StickerPack.COSMOS_ANIMALS, "☄️", "Лечу на всех парах", 0xFF7C2D12, 0xFFF97316, StickerMotionStyle.ORBIT),
    NovaSticker("stk_panda", StickerPack.COSMOS_ANIMALS, "🐼", "Спокойствие", 0xFF334155, 0xFF059669, StickerMotionStyle.FLOAT),
    NovaSticker("stk_saturn", StickerPack.COSMOS_ANIMALS, "🪐", "На своей орбите", 0xFF4F46E5, 0xFF06B6D4, StickerMotionStyle.ORBIT),
    NovaSticker("stk_unicorn", StickerPack.COSMOS_ANIMALS, "🦄", "Редкий случай", 0xFFDB2777, 0xFF8B5CF6, StickerMotionStyle.BOUNCE),
    // CYBER_CATS (Downloadable)
    NovaSticker("stk_cat_love", StickerPack.GAMING_MEMES, "😻", "Милота", 0xFFEC4899, 0xFFF97316, StickerMotionStyle.PULSE),
    NovaSticker("stk_gg", StickerPack.GAMING_MEMES, "🎮", "GG WP!", 0xFF4F46E5, 0xFF06B6D4, StickerMotionStyle.BOUNCE),
    NovaSticker("stk_mvp", StickerPack.GAMING_MEMES, "🥇", "MVP матча", 0xFFD97706, 0xFFFACC15, StickerMotionStyle.ORBIT),
    NovaSticker("stk_afk", StickerPack.GAMING_MEMES, "💤", "Отошёл AFK", 0xFF1E293B, 0xFF64748B, StickerMotionStyle.FLOAT),
    NovaSticker("stk_clutch", StickerPack.GAMING_MEMES, "🎯", "Клатч 1 в 5!", 0xFFDC2626, 0xFF9333EA, StickerMotionStyle.PULSE),
    NovaSticker("stk_loot", StickerPack.GAMING_MEMES, "💎", "Легендарный лут", 0xFF0284C7, 0xFF22D3EE, StickerMotionStyle.ORBIT),
    NovaSticker("stk_lag", StickerPack.GAMING_MEMES, "📡", "Пинг 999...", 0xFF7F1D1D, 0xFFE11D48, StickerMotionStyle.WIGGLE),
    NovaSticker("stk_boss", StickerPack.GAMING_MEMES, "👾", "Финальный босс", 0xFF6D28D9, 0xFFEC4899, StickerMotionStyle.BOUNCE),
    NovaSticker("stk_cat_cool", StickerPack.GAMING_MEMES, "😼", "Хитрый кот", 0xFF0F766E, 0xFF2563EB, StickerMotionStyle.WIGGLE),
    NovaSticker("stk_cat_cry", StickerPack.GAMING_MEMES, "😿", "Проиграл катку", 0xFF334155, 0xFF1D4ED8, StickerMotionStyle.FLOAT),
    // LOVE_SPARK (Downloadable)
    NovaSticker("stk_love", StickerPack.LOVE_PACK, "💖", "Обожаю!", 0xFFE11D48, 0xFFF472B6, StickerMotionStyle.PULSE),
    NovaSticker("stk_love_rays", StickerPack.LOVE_PACK, "🫶", "Лучи добра", 0xFFF43F5E, 0xFFFB7185, StickerMotionStyle.PULSE),
    NovaSticker("stk_dance", StickerPack.LOVE_PACK, "🪩", "Танцуем!", 0xFFBE185D, 0xFF7C3AED, StickerMotionStyle.ORBIT),
    NovaSticker("stk_king", StickerPack.LOVE_PACK, "👑", "Король чата", 0xFFB45309, 0xFFFACC15, StickerMotionStyle.BOUNCE),
    NovaSticker("stk_gift", StickerPack.LOVE_PACK, "🎁", "Сюрприз!", 0xFFE11D48, 0xFFEC4899, StickerMotionStyle.BOUNCE),
    NovaSticker("stk_bday", StickerPack.LOVE_PACK, "🎂", "С Днём Рождения!", 0xFFF97316, 0xFFDB2777, StickerMotionStyle.PULSE),
    NovaSticker("stk_kiss", StickerPack.LOVE_PACK, "😘", "Чмок!", 0xFFDB2777, 0xFFF43F5E, StickerMotionStyle.PULSE),
    NovaSticker("stk_ring", StickerPack.LOVE_PACK, "💍", "Любовь навсегда", 0xFF0EA5E9, 0xFFEC4899, StickerMotionStyle.ORBIT),
    // ANIME_VIBES (Downloadable animated pack)
    NovaSticker("stk_sakura", StickerPack.ANIME_VIBES, "🌸", "Весна в сердце", 0xFFF472B6, 0xFFEC4899, StickerMotionStyle.FLOAT),
    NovaSticker("stk_onigiri", StickerPack.ANIME_VIBES, "🍙", "Ням-ням!", 0xFF0F766E, 0xFF14B8A6, StickerMotionStyle.BOUNCE),
    NovaSticker("stk_dango", StickerPack.ANIME_VIBES, "🍡", "Сладкий вайб", 0xFFEC4899, 0xFF8B5CF6, StickerMotionStyle.FLOAT),
    NovaSticker("stk_boba", StickerPack.ANIME_VIBES, "🧋", "Бабл-ти!", 0xFF9333EA, 0xFFF59E0B, StickerMotionStyle.WIGGLE),
    NovaSticker("stk_ribbon", StickerPack.ANIME_VIBES, "🎀", "Милый бант", 0xFFE11D48, 0xFFFB7185, StickerMotionStyle.PULSE),
    NovaSticker("stk_kitsune", StickerPack.ANIME_VIBES, "🦊", "Дух кицунэ", 0xFFEA580C, 0xFFDC2626, StickerMotionStyle.ORBIT),
    NovaSticker("stk_katana", StickerPack.ANIME_VIBES, "⚔️", "В бой!", 0xFF1E293B, 0xFF0EA5E9, StickerMotionStyle.WIGGLE),
    NovaSticker("stk_butterfly", StickerPack.ANIME_VIBES, "🦋", "Порхаю", 0xFF2563EB, 0xFF38BDF8, StickerMotionStyle.FLOAT),
    NovaSticker("stk_ramen", StickerPack.ANIME_VIBES, "🍜", "Горячий рамен", 0xFFB45309, 0xFFF97316, StickerMotionStyle.BOUNCE),
    NovaSticker("stk_starlight", StickerPack.ANIME_VIBES, "🌟", "Сенпай заметил!", 0xFF7C3AED, 0xFFFACC15, StickerMotionStyle.ORBIT),
    // NEON_EMOJI_3D (Downloadable animated pack)
    NovaSticker("stk_cool3d", StickerPack.NEON_EMOJI_3D, "😎", "Тотальный чилл", 0xFF0F172A, 0xFF06B6D4, StickerMotionStyle.WIGGLE),
    NovaSticker("stk_party3d", StickerPack.NEON_EMOJI_3D, "🥳", "Туса века!", 0xFF7C3AED, 0xFFEC4899, StickerMotionStyle.BOUNCE),
    NovaSticker("stk_freeze3d", StickerPack.NEON_EMOJI_3D, "🥶", "Ледяной стиль", 0xFF0369A1, 0xFF38BDF8, StickerMotionStyle.WIGGLE),
    NovaSticker("stk_plead3d", StickerPack.NEON_EMOJI_3D, "🥹", "Ну пожааалуйста", 0xFF6D28D9, 0xFFF472B6, StickerMotionStyle.PULSE),
    NovaSticker("stk_star_eyes", StickerPack.NEON_EMOJI_3D, "🤩", "Это шедевр!", 0xFFD97706, 0xFFF43F5E, StickerMotionStyle.ORBIT),
    NovaSticker("stk_devil3d", StickerPack.NEON_EMOJI_3D, "😈", "Хитрый план", 0xFF4C1D95, 0xFFE11D48, StickerMotionStyle.WIGGLE),
    NovaSticker("stk_shush3d", StickerPack.NEON_EMOJI_3D, "🤫", "Секретно!", 0xFF1E293B, 0xFF6366F1, StickerMotionStyle.FLOAT),
    NovaSticker("stk_melt3d", StickerPack.NEON_EMOJI_3D, "🫠", "Таю от милоты", 0xFFEA580C, 0xFFFACC15, StickerMotionStyle.FLOAT),
    NovaSticker("stk_crazy3d", StickerPack.NEON_EMOJI_3D, "🤪", "Полный отрыв", 0xFF059669, 0xFFEC4899, StickerMotionStyle.WIGGLE),
    NovaSticker("stk_halo3d", StickerPack.NEON_EMOJI_3D, "😇", "Я ангелочек", 0xFF0284C7, 0xFFFDE047, StickerMotionStyle.FLOAT),
    // NATURE_WEATHER (Downloadable animated pack)
    NovaSticker("stk_wave", StickerPack.NATURE_WEATHER, "🌊", "На одной волне", 0xFF0369A1, 0xFF06B6D4, StickerMotionStyle.FLOAT),
    NovaSticker("stk_volcano", StickerPack.NATURE_WEATHER, "🌋", "Взрыв эмоций!", 0xFF9F1239, 0xFFF97316, StickerMotionStyle.PULSE),
    NovaSticker("stk_snowflake", StickerPack.NATURE_WEATHER, "❄️", "Холодная голова", 0xFF1D4ED8, 0xFF7DD3FC, StickerMotionStyle.ORBIT),
    NovaSticker("stk_rainbow", StickerPack.NATURE_WEATHER, "🌈", "Яркий день", 0xFF7C3AED, 0xFF10B981, StickerMotionStyle.FLOAT),
    NovaSticker("stk_tornado", StickerPack.NATURE_WEATHER, "🌪️", "Вихрь дел", 0xFF334155, 0xFF0EA5E9, StickerMotionStyle.ORBIT),
    NovaSticker("stk_hibiscus", StickerPack.NATURE_WEATHER, "🌺", "Тропик вайб", 0xFFE11D48, 0xFFF59E0B, StickerMotionStyle.PULSE),
    NovaSticker("stk_mushroom", StickerPack.NATURE_WEATHER, "🍄", "Бонус найден", 0xFFDC2626, 0xFF10B981, StickerMotionStyle.BOUNCE),
    NovaSticker("stk_aurora", StickerPack.NATURE_WEATHER, "🌌", "Северное небо", 0xFF0F172A, 0xFF14B8A6, StickerMotionStyle.FLOAT),
    NovaSticker("stk_thunder", StickerPack.NATURE_WEATHER, "🌩️", "Гроза чата", 0xFF312E81, 0xFFFACC15, StickerMotionStyle.WIGGLE),
    NovaSticker("stk_crystal", StickerPack.NATURE_WEATHER, "🔮", "Предсказание", 0xFF6D28D9, 0xFF2563EB, StickerMotionStyle.ORBIT),
    // SPACE_MISSION (Downloadable animated pack)
    NovaSticker("stk_astronaut", StickerPack.SPACE_MISSION, "🧑‍🚀", "В открытом космосе", 0xFF0F172A, 0xFF38BDF8, StickerMotionStyle.FLOAT),
    NovaSticker("stk_galaxy", StickerPack.SPACE_MISSION, "🌀", "Гиперпрыжок", 0xFF312E81, 0xFF9333EA, StickerMotionStyle.ORBIT),
    NovaSticker("stk_satellite", StickerPack.SPACE_MISSION, "🛰️", "На связи с орбиты", 0xFF1E3A8A, 0xFF06B6D4, StickerMotionStyle.ORBIT),
    NovaSticker("stk_telescope", StickerPack.SPACE_MISSION, "🔭", "Наблюдаю звёзды", 0xFF0F172A, 0xFF6366F1, StickerMotionStyle.FLOAT),
    NovaSticker("stk_fullmoon", StickerPack.SPACE_MISSION, "🌕", "Полнолуние", 0xFF1E1B4B, 0xFFFACC15, StickerMotionStyle.PULSE),
    NovaSticker("stk_alien_hi", StickerPack.SPACE_MISSION, "👽", "Контакт установлен", 0xFF064E3B, 0xFF10B981, StickerMotionStyle.WIGGLE),
    NovaSticker("stk_robot_ai", StickerPack.SPACE_MISSION, "🤖", "Сигнал принят", 0xFF0284C7, 0xFF22D3EE, StickerMotionStyle.BOUNCE),
    NovaSticker("stk_meteor2", StickerPack.SPACE_MISSION, "🌠", "Загадай желание", 0xFF4C1D95, 0xFFF472B6, StickerMotionStyle.ORBIT),
    NovaSticker("stk_compass", StickerPack.SPACE_MISSION, "🧭", "Курс на успех", 0xFF0369A1, 0xFFF59E0B, StickerMotionStyle.ORBIT),
    NovaSticker("stk_rocket2", StickerPack.SPACE_MISSION, "🚀", "Поехали!", 0xFF1D4ED8, 0xFFEC4899, StickerMotionStyle.BOUNCE),
    // FOOD_PARTY (Downloadable animated pack)
    NovaSticker("stk_burger", StickerPack.FOOD_PARTY, "🍔", "Сочный бургер", 0xFFB45309, 0xFFEF4444, StickerMotionStyle.BOUNCE),
    NovaSticker("stk_sushi", StickerPack.FOOD_PARTY, "🍣", "Суши-тайм", 0xFFE11D48, 0xFFF97316, StickerMotionStyle.WIGGLE),
    NovaSticker("stk_taco", StickerPack.FOOD_PARTY, "🌮", "Тако-вторник", 0xFFD97706, 0xFF22C55E, StickerMotionStyle.BOUNCE),
    NovaSticker("stk_donut", StickerPack.FOOD_PARTY, "🍩", "Пончик для тебя", 0xFFDB2777, 0xFFF472B6, StickerMotionStyle.ORBIT),
    NovaSticker("stk_icecream", StickerPack.FOOD_PARTY, "🍦", "Сладкий чилл", 0xFF0EA5E9, 0xFFF472B6, StickerMotionStyle.FLOAT),
    NovaSticker("stk_cake_slice", StickerPack.FOOD_PARTY, "🍰", "Кусочек радости", 0xFFE11D48, 0xFFFBBF24, StickerMotionStyle.PULSE),
    NovaSticker("stk_fries", StickerPack.FOOD_PARTY, "🍟", "Хрустим вместе", 0xFFDC2626, 0xFFFACC15, StickerMotionStyle.WIGGLE),
    NovaSticker("stk_strawberry", StickerPack.FOOD_PARTY, "🍓", "Ягодный бум", 0xFFBE123C, 0xFFFB7185, StickerMotionStyle.PULSE),
    NovaSticker("stk_cocktail", StickerPack.FOOD_PARTY, "🍹", "Летний вайб", 0xFF059669, 0xFFF59E0B, StickerMotionStyle.FLOAT),
    NovaSticker("stk_avocado", StickerPack.FOOD_PARTY, "🥑", "Авокадо-баланс", 0xFF15803D, 0xFF84CC16, StickerMotionStyle.BOUNCE),
    // COZY_ANIMALS (Downloadable animated pack)
    NovaSticker("stk_puppy", StickerPack.COZY_ANIMALS, "🐶", "Хороший мальчик!", 0xFFD97706, 0xFFF59E0B, StickerMotionStyle.BOUNCE),
    NovaSticker("stk_bunny", StickerPack.COZY_ANIMALS, "🐰", "Прыг-скок", 0xFFEC4899, 0xFFA855F7, StickerMotionStyle.BOUNCE),
    NovaSticker("stk_bear", StickerPack.COZY_ANIMALS, "🐻", "Тёплый мишка", 0xFF78350F, 0xFFD97706, StickerMotionStyle.PULSE),
    NovaSticker("stk_penguin", StickerPack.COZY_ANIMALS, "🐧", "Стильный пингвин", 0xFF1E293B, 0xFF38BDF8, StickerMotionStyle.WIGGLE),
    NovaSticker("stk_dolphin", StickerPack.COZY_ANIMALS, "🐬", "На волне удачи", 0xFF0284C7, 0xFF2DD4BF, StickerMotionStyle.FLOAT),
    NovaSticker("stk_octopus", StickerPack.COZY_ANIMALS, "🐙", "Многозадачность", 0xFF9333EA, 0xFFEC4899, StickerMotionStyle.WIGGLE),
    NovaSticker("stk_bee", StickerPack.COZY_ANIMALS, "🐝", "Тружусь как пчёлка", 0xFFB45309, 0xFFFACC15, StickerMotionStyle.ORBIT),
    NovaSticker("stk_lion", StickerPack.COZY_ANIMALS, "🦁", "Царь чата", 0xFFEA580C, 0xFFFACC15, StickerMotionStyle.PULSE),
    NovaSticker("stk_flamingo", StickerPack.COZY_ANIMALS, "🦩", "Грация и стиль", 0xFFDB2777, 0xFFFB7185, StickerMotionStyle.FLOAT),
    NovaSticker("stk_koala", StickerPack.COZY_ANIMALS, "🐨", "Обнимашки коалы", 0xFF475569, 0xFF10B981, StickerMotionStyle.FLOAT),
    NovaSticker("stk_turtle", StickerPack.COZY_ANIMALS, "🐢", "Не тороплюсь", 0xFF047857, 0xFF34D399, StickerMotionStyle.FLOAT),
    // CYBER_HYPE (Downloadable animated pack)
    NovaSticker("stk_neon_boom", StickerPack.CYBER_HYPE, "💥", "МЕГА-БУМ!", 0xFFDC2626, 0xFFFACC15, StickerMotionStyle.PULSE),
    NovaSticker("stk_cyber_key", StickerPack.CYBER_HYPE, "🔑", "Ключ доступа", 0xFF0284C7, 0xFFFACC15, StickerMotionStyle.ORBIT),
    NovaSticker("stk_neon_dice", StickerPack.CYBER_HYPE, "🎲", "Испытаем удачу!", 0xFF7C3AED, 0xFF06B6D4, StickerMotionStyle.ORBIT),
    NovaSticker("stk_cyber_lock", StickerPack.CYBER_HYPE, "🔐", "Зашифровано E2EE", 0xFF065F46, 0xFF0EA5E9, StickerMotionStyle.PULSE),
    NovaSticker("stk_vinyl", StickerPack.CYBER_HYPE, "💿", "Свежий трек", 0xFF4338CA, 0xFFEC4899, StickerMotionStyle.ORBIT),
    NovaSticker("stk_battery_full", StickerPack.CYBER_HYPE, "🔋", "Заряд 100%", 0xFF15803D, 0xFF22C55E, StickerMotionStyle.PULSE),
    NovaSticker("stk_neon_target", StickerPack.CYBER_HYPE, "🎯", "В яблочко!", 0xFFBE123C, 0xFF2563EB, StickerMotionStyle.BOUNCE),
    NovaSticker("stk_chess", StickerPack.CYBER_HYPE, "♟️", "Шах и мат!", 0xFF1E293B, 0xFF6366F1, StickerMotionStyle.WIGGLE),
    NovaSticker("stk_gold_medal", StickerPack.CYBER_HYPE, "🥇", "Первое место!", 0xFFD97706, 0xFFFDE047, StickerMotionStyle.BOUNCE),
    NovaSticker("stk_neon_mic", StickerPack.CYBER_HYPE, "🎙️", "В эфире!", 0xFF7C3AED, 0xFFE11D48, StickerMotionStyle.PULSE),
    NovaSticker("stk_neon_race", StickerPack.CYBER_HYPE, "🏎️", "Полный газ!", 0xFFDC2626, 0xFF0EA5E9, StickerMotionStyle.WIGGLE),
    // Extra built-in Everyday & Work & Reactions
    NovaSticker("stk_eyes_on", StickerPack.EVERYDAY, "👀", "Я всё вижу", 0xFF1E293B, 0xFF0EA5E9, StickerMotionStyle.WIGGLE),
    NovaSticker("stk_cheers", StickerPack.EVERYDAY, "🥂", "За успех!", 0xFFD97706, 0xFFF43F5E, StickerMotionStyle.BOUNCE),
    NovaSticker("stk_music_flow", StickerPack.EVERYDAY, "🎵", "Любимый бит", 0xFF7C3AED, 0xFF06B6D4, StickerMotionStyle.FLOAT),
    NovaSticker("stk_call_me", StickerPack.EVERYDAY, "📲", "Набери мне", 0xFF059669, 0xFF0EA5E9, StickerMotionStyle.WIGGLE),
    NovaSticker("stk_night_owl", StickerPack.WORK_DEV, "💻", "Кодим ночью", 0xFF0F172A, 0xFF6366F1, StickerMotionStyle.PULSE),
    NovaSticker("stk_level_up", StickerPack.WORK_DEV, "📈", "Рост x10", 0xFF047857, 0xFF10B981, StickerMotionStyle.BOUNCE),
    NovaSticker("stk_clean_code", StickerPack.WORK_DEV, "🧼", "Чистый код", 0xFF0284C7, 0xFF2DD4BF, StickerMotionStyle.FLOAT),
    NovaSticker("stk_heart_fire", StickerPack.REACTIONS, "❤️‍🔥", "В самое сердце", 0xFFDC2626, 0xFFEC4899, StickerMotionStyle.PULSE),
    NovaSticker("stk_mind_blown", StickerPack.REACTIONS, "🫨", "Шок-контент", 0xFF6D28D9, 0xFFF97316, StickerMotionStyle.WIGGLE),
    NovaSticker("stk_legend", StickerPack.REACTIONS, "🐐", "Легенда!", 0xFFB45309, 0xFFFACC15, StickerMotionStyle.ORBIT),
    // MOOD_NOTES (Built-in daily moods)
    NovaSticker("stk_mood_chill", StickerPack.MOOD_NOTES, "🧋", "На чилле", 0xFF0EA5E9, 0xFF8B5CF6, StickerMotionStyle.FLOAT),
    NovaSticker("stk_mood_focus", StickerPack.MOOD_NOTES, "🎯", "В потоке", 0xFF1E3A8A, 0xFF06B6D4, StickerMotionStyle.PULSE),
    NovaSticker("stk_mood_love", StickerPack.MOOD_NOTES, "🩷", "Вайб любви", 0xFFEC4899, 0xFFF472B6, StickerMotionStyle.PULSE),
    NovaSticker("stk_mood_battery", StickerPack.MOOD_NOTES, "🪫", "Нужен отдых", 0xFF475569, 0xFFEF4444, StickerMotionStyle.FLOAT),
    NovaSticker("stk_mood_sun", StickerPack.MOOD_NOTES, "🌤️", "Тёплый день", 0xFFF59E0B, 0xFF38BDF8, StickerMotionStyle.ORBIT),
    NovaSticker("stk_mood_secret", StickerPack.MOOD_NOTES, "🤫", "Тсс, секрет", 0xFF312E81, 0xFF6D28D9, StickerMotionStyle.WIGGLE),
    NovaSticker("stk_mood_idea", StickerPack.MOOD_NOTES, "💡", "Эврика!", 0xFFEAB308, 0xFFF97316, StickerMotionStyle.PULSE),
    NovaSticker("stk_mood_rain", StickerPack.MOOD_NOTES, "🌧️", "Уютный дождь", 0xFF1E293B, 0xFF0284C7, StickerMotionStyle.FLOAT),
    // MAGIC_FANTASY (Downloadable animated pack)
    NovaSticker("stk_magic_wand", StickerPack.MAGIC_FANTASY, "🪄", "Вжух — готово!", 0xFF6D28D9, 0xFFEC4899, StickerMotionStyle.ORBIT),
    NovaSticker("stk_magic_potion", StickerPack.MAGIC_FANTASY, "🧪", "Эликсир дня", 0xFF059669, 0xFF7C3AED, StickerMotionStyle.FLOAT),
    NovaSticker("stk_magic_crown", StickerPack.MAGIC_FANTASY, "👑", "Трон ваш!", 0xFFB45309, 0xFFFDE047, StickerMotionStyle.BOUNCE),
    NovaSticker("stk_magic_phoenix", StickerPack.MAGIC_FANTASY, "🐦‍🔥", "Возрождение", 0xFFDC2626, 0xFFFACC15, StickerMotionStyle.PULSE),
    NovaSticker("stk_magic_castle", StickerPack.MAGIC_FANTASY, "🏰", "Моя крепость", 0xFF312E81, 0xFF2563EB, StickerMotionStyle.FLOAT),
    NovaSticker("stk_magic_gem", StickerPack.MAGIC_FANTASY, "💠", "Руна силы", 0xFF0284C7, 0xFF38BDF8, StickerMotionStyle.ORBIT),
    NovaSticker("stk_magic_genie", StickerPack.MAGIC_FANTASY, "🧞", "Исполню 3 желания", 0xFF4F46E5, 0xFF06B6D4, StickerMotionStyle.FLOAT),
    NovaSticker("stk_magic_ghost", StickerPack.MAGIC_FANTASY, "👻", "Буу! Привет", 0xFF334155, 0xFF8B5CF6, StickerMotionStyle.WIGGLE),
    // SPORT_ENERGY (Downloadable animated pack)
    NovaSticker("stk_sport_goal", StickerPack.SPORT_ENERGY, "⚽", "ГОООЛ!", 0xFF047857, 0xFF22C55E, StickerMotionStyle.BOUNCE),
    NovaSticker("stk_sport_dunk", StickerPack.SPORT_ENERGY, "🏀", "Точный бросок!", 0xFFEA580C, 0xFFF59E0B, StickerMotionStyle.BOUNCE),
    NovaSticker("stk_sport_box", StickerPack.SPORT_ENERGY, "🥊", "Нокаут!", 0xFFDC2626, 0xFF7F1D1D, StickerMotionStyle.WIGGLE),
    NovaSticker("stk_sport_medal", StickerPack.SPORT_ENERGY, "🏅", "Чемпион!", 0xFFD97706, 0xFF0EA5E9, StickerMotionStyle.ORBIT),
    NovaSticker("stk_sport_gym", StickerPack.SPORT_ENERGY, "🏋️", "Мощь и форма", 0xFF1E293B, 0xFF10B981, StickerMotionStyle.PULSE),
    NovaSticker("stk_sport_skate", StickerPack.SPORT_ENERGY, "🛹", "На стиле!", 0xFF7C3AED, 0xFF06B6D4, StickerMotionStyle.WIGGLE),
    NovaSticker("stk_sport_bike", StickerPack.SPORT_ENERGY, "🚴", "Полный вперёд", 0xFF0284C7, 0xFF14B8A6, StickerMotionStyle.FLOAT),
    NovaSticker("stk_sport_surf", StickerPack.SPORT_ENERGY, "🏄", "Ловим волну", 0xFF0369A1, 0xFF22D3EE, StickerMotionStyle.FLOAT),
  )

  val packCatalog: List<StickerPackCatalogItem> = listOf(
    StickerPackCatalogItem(
      id = "MASCOT_NOVA",
      titleRu = "Notechat и Быт",
      descriptionRu = "Анимированные приветствия, встречи и базовые эмоции",
      badgeEmoji = "👋",
      isBuiltIn = true,
      stickerCount = all.count { it.pack.catalogId == "MASCOT_NOVA" },
      downloadSizeLabel = "Встроенный",
      isAnimated = true,
    ),
    StickerPackCatalogItem(
      id = "REACTIONS",
      titleRu = "Реакции и Вайб",
      descriptionRu = "Огонь, победы, салюты и живые реакции",
      badgeEmoji = "🔥",
      isBuiltIn = true,
      stickerCount = all.count { it.pack.catalogId == "REACTIONS" },
      downloadSizeLabel = "Встроенный",
      isAnimated = true,
    ),
    StickerPackCatalogItem(
      id = "TECH_WORK",
      titleRu = "Работа и Код",
      descriptionRu = "Дедлайны, кофе, релизы и баги-фичи",
      badgeEmoji = "🚀",
      isBuiltIn = true,
      stickerCount = all.count { it.pack.catalogId == "TECH_WORK" },
      downloadSizeLabel = "Встроенный",
      isAnimated = true,
    ),
    StickerPackCatalogItem(
      id = "CYBER_CATS",
      titleRu = "Кибер-коты и Гейминг",
      descriptionRu = "Анимированный гейминг, лут, котики и GG WP",
      badgeEmoji = "😻",
      isBuiltIn = false,
      stickerCount = all.count { it.pack.catalogId == "CYBER_CATS" },
      downloadSizeLabel = "165 КБ",
      isAnimated = true,
    ),
    StickerPackCatalogItem(
      id = "SPACE_ROVER",
      titleRu = "Космо-звери",
      descriptionRu = "Драконы, НЛО, Сатурн и ночные совы в движении",
      badgeEmoji = "🛸",
      isBuiltIn = false,
      stickerCount = all.count { it.pack.catalogId == "SPACE_ROVER" },
      downloadSizeLabel = "150 КБ",
      isAnimated = true,
    ),
    StickerPackCatalogItem(
      id = "PIXEL_RETRO",
      titleRu = "Мемы и База",
      descriptionRu = "Моаи, стонкс, салют и попкорн для чата",
      badgeEmoji = "🗿",
      isBuiltIn = false,
      stickerCount = all.count { it.pack.catalogId == "PIXEL_RETRO" },
      downloadSizeLabel = "155 КБ",
      isAnimated = true,
    ),
    StickerPackCatalogItem(
      id = "LOVE_SPARK",
      titleRu = "Тепло и Искры",
      descriptionRu = "Пульсирующие сердечки, подарки, танцы и короны",
      badgeEmoji = "💖",
      isBuiltIn = false,
      stickerCount = all.count { it.pack.catalogId == "LOVE_SPARK" },
      downloadSizeLabel = "135 КБ",
      isAnimated = true,
    ),
    StickerPackCatalogItem(
      id = "ANIME_VIBES",
      titleRu = "Аниме и Кавай",
      descriptionRu = "Сакура, бабл-ти, кицунэ и рамен с живой анимацией",
      badgeEmoji = "🌸",
      isBuiltIn = false,
      stickerCount = all.count { it.pack.catalogId == "ANIME_VIBES" },
      downloadSizeLabel = "180 КБ",
      isAnimated = true,
    ),
    StickerPackCatalogItem(
      id = "NEON_EMOJI_3D",
      titleRu = "Неон Эмодзи 3D",
      descriptionRu = "Яркие неоновые 3D-эмоции с плавным движением",
      badgeEmoji = "🤩",
      isBuiltIn = false,
      stickerCount = all.count { it.pack.catalogId == "NEON_EMOJI_3D" },
      downloadSizeLabel = "175 КБ",
      isAnimated = true,
    ),
    StickerPackCatalogItem(
      id = "NATURE_WEATHER",
      titleRu = "Стихии и Природа",
      descriptionRu = "Волны, гроза, сияние и космос в анимированном стиле",
      badgeEmoji = "🌊",
      isBuiltIn = false,
      stickerCount = all.count { it.pack.catalogId == "NATURE_WEATHER" },
      downloadSizeLabel = "160 КБ",
      isAnimated = true,
    ),
    StickerPackCatalogItem(
      id = "SPACE_MISSION",
      titleRu = "Космо-миссия",
      descriptionRu = "Астронавты, спутники, метеоры и далёкие галактики",
      badgeEmoji = "🧑‍🚀",
      isBuiltIn = false,
      stickerCount = all.count { it.pack.catalogId == "SPACE_MISSION" },
      downloadSizeLabel = "170 КБ",
      isAnimated = true,
    ),
    StickerPackCatalogItem(
      id = "FOOD_PARTY",
      titleRu = "Вкусный Вайб",
      descriptionRu = "Бургеры, суши, пончики и летние коктейли",
      badgeEmoji = "🍔",
      isBuiltIn = false,
      stickerCount = all.count { it.pack.catalogId == "FOOD_PARTY" },
      downloadSizeLabel = "165 КБ",
      isAnimated = true,
    ),
    StickerPackCatalogItem(
      id = "COZY_ANIMALS",
      titleRu = "Милые Звери",
      descriptionRu = "Щенки, зайки, пингвины, коалы и пчёлки",
      badgeEmoji = "🐶",
      isBuiltIn = false,
      stickerCount = all.count { it.pack.catalogId == "COZY_ANIMALS" },
      downloadSizeLabel = "185 КБ",
      isAnimated = true,
    ),
    StickerPackCatalogItem(
      id = "CYBER_HYPE",
      titleRu = "Кибер-Хайп",
      descriptionRu = "Шифрование, эфиры, гонки и неоновые рекорды",
      badgeEmoji = "💥",
      isBuiltIn = false,
      stickerCount = all.count { it.pack.catalogId == "CYBER_HYPE" },
      downloadSizeLabel = "190 КБ",
      isAnimated = true,
    ),
    StickerPackCatalogItem(
      id = "MOOD_NOTES",
      titleRu = "Настроение дня",
      descriptionRu = "Чилл, фокус, идеи, дождь и живые эмоции",
      badgeEmoji = "💡",
      isBuiltIn = true,
      stickerCount = all.count { it.pack.catalogId == "MOOD_NOTES" },
      downloadSizeLabel = "Встроенный",
      isAnimated = true,
    ),
    StickerPackCatalogItem(
      id = "MAGIC_FANTASY",
      titleRu = "Магия и Фэнтези",
      descriptionRu = "Волшебные палочки, зелья, руны и замки",
      badgeEmoji = "🪄",
      isBuiltIn = false,
      stickerCount = all.count { it.pack.catalogId == "MAGIC_FANTASY" },
      downloadSizeLabel = "165 КБ",
      isAnimated = true,
    ),
    StickerPackCatalogItem(
      id = "SPORT_ENERGY",
      titleRu = "Спорт и Драйв",
      descriptionRu = "Голы, медали, бокс, скейт и энергия побед",
      badgeEmoji = "⚽",
      isBuiltIn = false,
      stickerCount = all.count { it.pack.catalogId == "SPORT_ENERGY" },
      downloadSizeLabel = "170 КБ",
      isAnimated = true,
    ),
  )

  fun findById(id: String): NovaSticker? = all.firstOrNull { it.id == id }

  fun findCatalogPackById(packId: String): StickerPackCatalogItem? =
    packCatalog.firstOrNull { it.id == packId }

  fun stickersForCatalogPack(catalogId: String): List<NovaSticker> =
    all.filter { it.pack.catalogId == catalogId }

  fun encodeCustomEmojiToken(emoji: String, startHex: Long, endHex: Long): String {
    val cleanEmoji = emoji.trim().ifBlank { "✨" }.take(8)
    val sHex = (startHex and 0xFFFFFFFFL).toString(16).padStart(8, '0')
    val eHex = (endHex and 0xFFFFFFFFL).toString(16).padStart(8, '0')
    return "ce|$cleanEmoji|$sHex|$eHex".take(64)
  }

  fun decodeCustomEmojiToken(token: String, label: String = "Стикер"): CustomStickerItem? {
    if (!token.startsWith("ce|")) return null
    val parts = token.split('|')
    if (parts.size < 4) return null
    val emoji = parts[1].ifBlank { "✨" }
    val start = parts[2].toLongOrNull(16) ?: 0xFF06B6D4L
    val end = parts[3].toLongOrNull(16) ?: 0xFF2563EBL
    return CustomStickerItem(
      id = token,
      label = label.ifBlank { emoji },
      emoji = emoji,
      startHex = start,
      endHex = end,
    )
  }
}

@Composable
fun NovaRemoteStickerArtwork(
  imageUrl: String,
  label: String,
  size: Dp = 132.dp,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val enableAnimated = com.example.performance.LocalNovaPerf.current.allowInfiniteUiAnimations
  Box(
    modifier = modifier
      .size(size)
      .clip(RoundedCornerShape(22.dp))
      .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    contentAlignment = Alignment.Center,
  ) {
    AsyncImage(
      model = remember(imageUrl, context, enableAnimated) {
        ImageRequest.Builder(context)
          .data(imageUrl)
          .crossfade(false)
          .build()
      },
      imageLoader = remember(context) { NovaGifImageLoader.get(context) },
      contentDescription = label.ifBlank { "Стикер" },
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )
  }
}

@Composable
fun NovaInlineBase64StickerArtwork(
  inlineBase64: String,
  label: String,
  size: Dp = 132.dp,
  neonBorderHex: Long = 0L,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val enableAnimated = com.example.performance.LocalNovaPerf.current.allowInfiniteUiAnimations
  val lottieJson = remember(inlineBase64) {
    if (StickerLottieValidator.isLottieInlineBase64(inlineBase64)) {
      StickerLottieValidator.decodeLottieJson(inlineBase64)
    } else {
      null
    }
  }
  if (lottieJson != null) {
    NovaLottieStickerArtwork(
      rawJson = lottieJson,
      label = label,
      size = size,
      isPlaying = enableAnimated,
      showBadge = true,
      neonBorderHex = neonBorderHex,
      modifier = modifier,
    )
    return
  }
  val decodedBytes = remember(inlineBase64) {
    runCatching {
      val clean = inlineBase64.substringAfter("base64,", inlineBase64)
      Base64.decode(clean, Base64.DEFAULT)
    }.getOrNull()
  }
  val isAnimatedMedia = remember(decodedBytes) {
    StickerAnimFormatDetector.isGifBytes(decodedBytes) ||
      StickerAnimFormatDetector.isAnimatedWebpBytes(decodedBytes)
  }
  val staticBitmap = remember(decodedBytes, isAnimatedMedia, enableAnimated) {
    if (decodedBytes == null || (isAnimatedMedia && enableAnimated)) null
    else runCatching {
      BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)?.asImageBitmap()
    }.getOrNull()
  }
  val borderMod = if (neonBorderHex != 0L) {
    Modifier.border(
      width = 2.dp,
      color = Color(neonBorderHex),
      shape = RoundedCornerShape(22.dp),
    )
  } else {
    Modifier
  }
  Box(
    modifier = modifier
      .size(size)
      .clip(RoundedCornerShape(22.dp))
      .then(borderMod)
      .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    contentAlignment = Alignment.Center,
  ) {
    when {
      isAnimatedMedia && enableAnimated && decodedBytes != null -> {
        AsyncImage(
          model = remember(decodedBytes, context) {
            ImageRequest.Builder(context)
              .data(decodedBytes)
              .crossfade(false)
              .build()
          },
          imageLoader = remember(context) { NovaGifImageLoader.get(context) },
          contentDescription = label.ifBlank { "Анимированный стикер" },
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      }
      staticBitmap != null -> {
        Image(
          bitmap = staticBitmap,
          contentDescription = label.ifBlank { "Свой стикер" },
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      }
      else -> {
        Text("🖼️", fontSize = 36.sp)
      }
    }
    if (isAnimatedMedia) {
      val animBadge = if (StickerAnimFormatDetector.isGifBytes(decodedBytes)) "GIF" else "WebP"
      Surface(
        color = Color.Black.copy(alpha = 0.62f),
        shape = RoundedCornerShape(6.dp),
        modifier = Modifier
          .align(Alignment.BottomStart)
          .padding(4.dp),
      ) {
        Text(
          text = animBadge,
          style = MaterialTheme.typography.labelSmall,
          fontSize = 8.sp,
          fontWeight = FontWeight.Bold,
          color = Color.White,
          modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
        )
      }
    }
  }
}

@Composable
fun NovaCustomEmojiStickerArtwork(
  item: CustomStickerItem,
  labelOverride: String = "",
  size: Dp = 132.dp,
  animateBounce: Boolean = true,
  enableLoopAnimation: Boolean = true,
  sharedPhase: Float? = null,
  modifier: Modifier = Modifier,
) {
  val pseudoSticker = remember(item.id, labelOverride) {
    NovaSticker(
      id = item.id,
      pack = StickerPack.EVERYDAY,
      emoji = item.emoji.ifBlank { "✨" },
      captionRu = labelOverride.ifBlank { item.label }.ifBlank { item.emoji },
      startColor = item.startHex,
      endColor = item.endHex,
      motion = StickerMotionStyle.PULSE,
    )
  }
  NovaStickerArtwork(
    sticker = pseudoSticker,
    size = size,
    animateBounce = animateBounce,
    enableLoopAnimation = enableLoopAnimation,
    sharedPhase = sharedPhase,
    modifier = modifier,
  )
}

@Composable
fun NovaStickerArtwork(
  sticker: NovaSticker,
  size: Dp = 132.dp,
  animateBounce: Boolean = true,
  enableLoopAnimation: Boolean = true,
  sharedPhase: Float? = null,
  modifier: Modifier = Modifier,
) {
  val perf = LocalNovaPerf.current
  val allowLoop = enableLoopAnimation && perf.enablePulseAnimations

  var appeared by remember(sticker.id) { mutableStateOf(!animateBounce) }
  LaunchedEffect(sticker.id) {
    if (animateBounce) appeared = true
  }
  val appearScale by animateFloatAsState(
    targetValue = if (appeared) 1f else 0.78f,
    animationSpec = NovaMotion.stickerSpring(),
    label = "sticker_bounce",
  )

  val phase = when {
    !allowLoop -> 0f
    sharedPhase != null -> sharedPhase
    else -> {
      val transition = rememberInfiniteTransition(label = "sticker_loop_${sticker.id}")
      val p by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
          animation = tween(durationMillis = 2000, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
        label = "sticker_phase",
      )
      p
    }
  }

  val sVal = sin(phase.toDouble()).toFloat()
  val cVal = cos(phase.toDouble()).toFloat()
  var glyphScale = 1f
  var glyphRot = 0f
  var glyphTy = 0f
  var glyphTx = 0f
  if (allowLoop) {
    when (sticker.motion) {
      StickerMotionStyle.FLOAT -> {
        glyphTy = sVal * (size.value * 0.032f)
        glyphRot = cVal * 3f
      }
      StickerMotionStyle.PULSE -> {
        glyphScale = 0.96f + abs(sVal) * 0.12f
      }
      StickerMotionStyle.WIGGLE -> {
        glyphRot = sin((phase * 2f).toDouble()).toFloat() * 7.5f
        glyphTy = -abs(sVal) * (size.value * 0.02f)
      }
      StickerMotionStyle.ORBIT -> {
        glyphTx = cVal * (size.value * 0.026f)
        glyphTy = sVal * (size.value * 0.026f)
        glyphRot = sVal * 6f
      }
      StickerMotionStyle.BOUNCE -> {
        glyphTy = -abs(sVal) * (size.value * 0.045f)
        glyphScale = 0.97f + abs(sVal) * 0.07f
      }
    }
  }

  val bgBrush = remember(sticker.startColor, sticker.endColor) {
    Brush.linearGradient(listOf(Color(sticker.startColor), Color(sticker.endColor)))
  }
  val glowPrimary = remember { Color.White.copy(alpha = 0.14f) }
  val glowSecondary = remember { Color.White.copy(alpha = 0.10f) }

  Box(
    modifier = modifier
      .size(size)
      .graphicsLayer {
        scaleX = appearScale
        scaleY = appearScale
      }
      .clip(RoundedCornerShape(24.dp))
      .background(bgBrush),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val drift = if (allowLoop) sVal * this.size.minDimension * 0.04f else 0f
      drawCircle(
        color = glowPrimary,
        radius = this.size.minDimension * 0.42f,
        center = Offset(this.size.width * 0.2f + drift, this.size.height * 0.2f - drift),
      )
      drawCircle(
        color = glowSecondary,
        radius = this.size.minDimension * 0.28f,
        center = Offset(this.size.width * 0.85f - drift, this.size.height * 0.82f + drift),
      )
    }

    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
      modifier = Modifier.padding(8.dp),
    ) {
      Text(
        text = sticker.emoji,
        fontSize = (size.value * 0.36f).sp,
        modifier = Modifier.graphicsLayer {
          scaleX = glyphScale
          scaleY = glyphScale
          rotationZ = glyphRot
          translationY = glyphTy
          translationX = glyphTx
        },
      )
      Spacer(modifier = Modifier.height(4.dp))
      Surface(
        color = Color.Black.copy(alpha = 0.28f),
        shape = RoundedCornerShape(10.dp),
      ) {
        Text(
          text = sticker.captionRu,
          color = Color.White,
          fontWeight = FontWeight.Bold,
          fontSize = (size.value * 0.105f).coerceIn(10f, 14f).sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
      }
    }
  }
}

@Composable
fun SharedStickerPackBubbleCard(
  payload: SharedStickerPackPayload,
  isInstalled: Boolean,
  isMine: Boolean,
  onInstallOrOpen: () -> Unit,
  modifier: Modifier = Modifier,
  messageId: String = "",
) {
  val catalogMeta = remember(payload.packId) {
    if (payload.kind == SharedStickerPackKind.CATALOG) {
      NovaStickerCatalog.findCatalogPackById(payload.packId)
    } else {
      null
    }
  }
  val catalogStickers = remember(payload.packId) {
    if (payload.kind == SharedStickerPackKind.CATALOG) {
      NovaStickerCatalog.stickersForCatalogPack(payload.packId)
    } else {
      emptyList()
    }
  }
  val title = catalogMeta?.titleRu ?: payload.title
  val badge = catalogMeta?.badgeEmoji ?: payload.badgeEmoji
  val stickerCount = when (payload.kind) {
    SharedStickerPackKind.CATALOG -> catalogStickers.size
    SharedStickerPackKind.CLOUD -> payload.remoteStickers.size
    SharedStickerPackKind.CUSTOM -> payload.customStickers.size
  }

  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
    shape = RoundedCornerShape(22.dp),
    border = BorderStroke(
      width = 1.dp,
      color = if (isMine) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
      else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
    ),
    modifier = modifier
      .width(268.dp)
      .testTag("shared_pack_card_${messageId.ifBlank { payload.packId }}"),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(text = badge, fontSize = 24.sp)
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.AutoAwesome,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(13.dp),
            )
            Text(
              text = if (stickerCount > 0) "Анимированный • $stickerCount шт." else "Анимированный набор",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        when (payload.kind) {
          SharedStickerPackKind.CATALOG -> {
            catalogStickers.take(4).forEach { stk ->
              NovaStickerArtwork(
                sticker = stk,
                size = 56.dp,
                animateBounce = false,
                enableLoopAnimation = true,
              )
            }
          }
          SharedStickerPackKind.CLOUD -> {
            payload.remoteStickers.take(4).forEach { r ->
              NovaRemoteStickerArtwork(
                imageUrl = r.imageUrl,
                label = r.label,
                size = 56.dp,
              )
            }
          }
          SharedStickerPackKind.CUSTOM -> {
            payload.customStickers.take(4).forEach { c ->
              if (c.imageUrl.isNotBlank()) {
                NovaRemoteStickerArtwork(imageUrl = c.imageUrl, label = c.label, size = 56.dp)
              } else {
                NovaCustomEmojiStickerArtwork(
                  item = c,
                  size = 56.dp,
                  animateBounce = false,
                  enableLoopAnimation = true,
                )
              }
            }
          }
        }
      }

      Button(
        onClick = onInstallOrOpen,
        modifier = Modifier
          .fillMaxWidth()
          .height(40.dp)
          .testTag("install_shared_pack_${messageId.ifBlank { payload.packId }}"),
      ) {
        Icon(
          imageVector = if (isInstalled) Icons.Filled.CheckCircle else Icons.Filled.Download,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(if (isInstalled) "Установлен • Открыть" else "Скачать набор")
      }
    }
  }
}

private enum class PickerMediaTab {
  EMOJI,
  STICKERS,
  LOTTIE,
  GIFS,
}

@Composable
fun StickerPickerSheetContent(
  remoteStickers: List<RemoteStickerItem> = emptyList(),
  installedPackIds: Set<String> = DEFAULT_INSTALLED_STICKER_PACK_IDS,
  customStickerPacks: List<CustomStickerPack> = emptyList(),
  favoriteCustomStickers: List<CustomStickerItem> = emptyList(),
  onToggleFavoriteCustomSticker: ((CustomStickerItem) -> Unit)? = null,
  storageStickerPacks: List<StorageStickerPack> = emptyList(),
  installedStoragePackIds: Set<String> = emptySet(),
  storagePacksError: String? = null,
  isLoadingRemoteStickers: Boolean = false,
  autoPlayGifs: Boolean = true,
  recentGifIds: List<String> = emptyList(),
  onEmojiSelected: (String) -> Unit = {},
  onStickerSelected: (NovaSticker) -> Unit,
  onCustomStickerSelected: (CustomStickerItem) -> Unit = {},
  onSaveLottieToPack: ((CustomStickerItem) -> Unit)? = null,
  onRemoteStickerSelected: (RemoteStickerItem) -> Unit = {},
  onGifSelected: (NovaGifPreset) -> Unit = {},
  onPickDeviceGif: () -> Unit = {},
  onOpenStickerManager: () -> Unit = {},
  onRetryLoadStoragePacks: () -> Unit = {},
  onSharePackInChat: ((SharedStickerPackPayload) -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  var activeTab by remember { mutableStateOf(PickerMediaTab.STICKERS) }
  var selectedCatalogId by remember { mutableStateOf<String?>(null) }
  var selectedStoragePackId by remember { mutableStateOf<String?>(null) }
  var showCloudPack by remember { mutableStateOf(false) }
  var showFavoritesPack by remember { mutableStateOf(false) }
  var selectedEmojiCatId by remember { mutableStateOf<String?>(null) }
  var selectedGifCategory by remember { mutableStateOf(GifCategory.ALL) }
  var gifSearchQuery by remember { mutableStateOf("") }
  val favoriteCustomIds = remember(favoriteCustomStickers) {
    favoriteCustomStickers.map { it.id }.toSet()
  }

  val visibleStoragePacks = remember(storageStickerPacks, installedStoragePackIds) {
    if (installedStoragePackIds.isEmpty()) storageStickerPacks
    else storageStickerPacks.filter { it.id in installedStoragePackIds }.ifEmpty { storageStickerPacks }
  }
  val activeStoragePack = remember(selectedStoragePackId, visibleStoragePacks) {
    visibleStoragePacks.firstOrNull { it.id == selectedStoragePackId }
  }

  val installedCatalogPacks = remember(installedPackIds) {
    NovaStickerCatalog.packCatalog.filter { it.id in installedPackIds }
  }
  val activeCustomPack = remember(selectedCatalogId, customStickerPacks) {
    customStickerPacks.firstOrNull { it.id == selectedCatalogId }
  }
  val visibleStickers = remember(selectedCatalogId, installedPackIds) {
    when {
      selectedCatalogId == null -> NovaStickerCatalog.all.filter { it.pack.catalogId in installedPackIds }
      else -> NovaStickerCatalog.stickersForCatalogPack(selectedCatalogId!!)
    }
  }
  val allInstalledCustomStickers = remember(customStickerPacks, selectedCatalogId, installedPackIds) {
    if (selectedCatalogId != null) {
      activeCustomPack?.stickers.orEmpty()
    } else {
      customStickerPacks.filter { it.id in installedPackIds }.flatMap { it.stickers }
    }
  }

  val displayedEmojis = remember(selectedEmojiCatId) {
    if (selectedEmojiCatId == null) {
      EMOJI_PICKER_CATEGORIES.flatMap { it.emojis }.distinct()
    } else {
      EMOJI_PICKER_CATEGORIES.firstOrNull { it.id == selectedEmojiCatId }?.emojis.orEmpty()
    }
  }

  val totalAvailableStickers = remember(visibleStickers, allInstalledCustomStickers, remoteStickers) {
    visibleStickers.size + allInstalledCustomStickers.size + remoteStickers.size
  }

  BoxWithConstraints(
    modifier = modifier
      .fillMaxWidth()
      .imePadding()
      .navigationBarsPadding(),
  ) {
    val isCompactHeight = maxHeight < 420.dp
    val isWidePicker = maxWidth >= 600.dp
    val emojiGridHeight = if (isCompactHeight) 172.dp else 250.dp
    val stickerGridHeight = if (isCompactHeight) 184.dp else 270.dp
    val gifGridHeight = if (isCompactHeight) 168.dp else 248.dp
    val gifCardSize = if (isWidePicker) 114.dp else 102.dp

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(bottom = 12.dp),
    ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
        SegmentedButton(
          selected = activeTab == PickerMediaTab.EMOJI,
          onClick = { activeTab = PickerMediaTab.EMOJI },
          shape = SegmentedButtonDefaults.itemShape(index = 0, count = 4),
          modifier = Modifier.testTag("picker_tab_emoji"),
        ) {
          Text("Эмодзи", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        SegmentedButton(
          selected = activeTab == PickerMediaTab.STICKERS,
          onClick = { activeTab = PickerMediaTab.STICKERS },
          shape = SegmentedButtonDefaults.itemShape(index = 1, count = 4),
          modifier = Modifier.testTag("picker_tab_stickers"),
        ) {
          Text("Стикеры", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        SegmentedButton(
          selected = activeTab == PickerMediaTab.LOTTIE,
          onClick = { activeTab = PickerMediaTab.LOTTIE },
          shape = SegmentedButtonDefaults.itemShape(index = 2, count = 4),
          modifier = Modifier.testTag("picker_tab_lottie"),
        ) {
          Text("Lottie", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        SegmentedButton(
          selected = activeTab == PickerMediaTab.GIFS,
          onClick = { activeTab = PickerMediaTab.GIFS },
          shape = SegmentedButtonDefaults.itemShape(index = 3, count = 4),
          modifier = Modifier.testTag("picker_tab_gifs"),
        ) {
          Text("GIF", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }
      if (isLoadingRemoteStickers) {
        Spacer(modifier = Modifier.width(8.dp))
        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
      }
    }

    when (activeTab) {
      PickerMediaTab.EMOJI -> {
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 2.dp),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.AutoAwesome,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = "Отправьте 1–3 эмодзи без текста — они станут анимированными",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Spacer(modifier = Modifier.height(4.dp))
        LazyRow(
          contentPadding = PaddingValues(horizontal = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          item {
            FilterChip(
              selected = selectedEmojiCatId == null,
              onClick = { selectedEmojiCatId = null },
              label = { Text("Все (${EMOJI_PICKER_CATEGORIES.sumOf { it.emojis.size }})") },
            )
          }
          items(EMOJI_PICKER_CATEGORIES, key = { it.id }) { cat ->
            FilterChip(
              selected = selectedEmojiCatId == cat.id,
              onClick = { selectedEmojiCatId = cat.id },
              label = { Text(cat.titleRu) },
            )
          }
        }
        Spacer(modifier = Modifier.height(6.dp))
        val perf = LocalNovaPerf.current
        val sharedEmojiFactor = if (perf.enablePulseAnimations) {
          val transition = rememberInfiniteTransition(label = "picker_emoji_shared")
          val factor by transition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
              animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
              repeatMode = RepeatMode.Reverse,
            ),
            label = "picker_emoji_shared_factor",
          )
          factor
        } else {
          0f
        }
        LazyVerticalGrid(
          columns = GridCells.Adaptive(minSize = 48.dp),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(emojiGridHeight),
        ) {
          items(
            count = displayedEmojis.size,
            key = { idx -> "emj_$idx" },
            contentType = { "emoji_cell" },
          ) { idx ->
            val emoji = displayedEmojis[idx]
            Surface(
              color = MaterialTheme.colorScheme.surfaceContainerHigh,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable { onEmojiSelected(emoji) }
                .testTag("emoji_picker_item_$idx"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                AnimatedPickerEmojiGlyph(
                  emoji = emoji,
                  animate = idx < 24,
                  fontSize = 24.sp,
                  sharedFactor = sharedEmojiFactor,
                )
              }
            }
          }
        }
      }

      PickerMediaTab.STICKERS -> {
        LazyRow(
          contentPadding = PaddingValues(horizontal = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          item {
            FilterChip(
              selected = false,
              onClick = onOpenStickerManager,
              leadingIcon = {
                Icon(
                  imageVector = Icons.Filled.Storefront,
                  contentDescription = "Магазин и наборы стикеров",
                  modifier = Modifier.size(16.dp),
                )
              },
              label = { Text("Магазин") },
              modifier = Modifier.testTag("open_sticker_manager_button"),
            )
          }
          item {
            FilterChip(
              selected = showFavoritesPack,
              onClick = {
                showFavoritesPack = true
                showCloudPack = false
                selectedCatalogId = null
                selectedStoragePackId = null
              },
              leadingIcon = {
                Icon(
                  imageVector = Icons.Filled.Star,
                  contentDescription = null,
                  tint = Color(0xFFF59E0B),
                  modifier = Modifier.size(16.dp),
                )
              },
              label = { Text("Избранное (${favoriteCustomStickers.size})") },
              modifier = Modifier.testTag("picker_sticker_pack_favorites"),
            )
          }
          item {
            FilterChip(
              selected = !showFavoritesPack && !showCloudPack && selectedCatalogId == null && selectedStoragePackId == null,
              onClick = {
                showFavoritesPack = false
                showCloudPack = false
                selectedCatalogId = null
                selectedStoragePackId = null
              },
              label = { Text("Мои стикеры") },
            )
          }
          items(visibleStoragePacks, key = { "spack_${it.id}" }) { spack ->
            FilterChip(
              selected = !showFavoritesPack && !showCloudPack && selectedStoragePackId == spack.id,
              onClick = {
                showFavoritesPack = false
                showCloudPack = false
                selectedCatalogId = null
                selectedStoragePackId = spack.id
              },
              label = { Text("${spack.badgeEmoji} ${spack.title} (${spack.stickers.size})") },
              modifier = Modifier.testTag("storage_pack_chip_${spack.id}"),
            )
          }
          items(customStickerPacks, key = { "cpack_${it.id}" }) { cpack ->
            FilterChip(
              selected = !showFavoritesPack && !showCloudPack && selectedStoragePackId == null && selectedCatalogId == cpack.id,
              onClick = {
                showFavoritesPack = false
                showCloudPack = false
                selectedStoragePackId = null
                selectedCatalogId = cpack.id
              },
              label = { Text("${cpack.badgeEmoji} ${cpack.title}") },
              modifier = Modifier.testTag("sticker_pack_chip_${cpack.id}"),
            )
          }
          items(installedCatalogPacks, key = { "ipack_${it.id}" }) { pack ->
            FilterChip(
              selected = !showFavoritesPack && !showCloudPack && selectedStoragePackId == null && selectedCatalogId == pack.id,
              onClick = {
                showFavoritesPack = false
                showCloudPack = false
                selectedStoragePackId = null
                selectedCatalogId = pack.id
              },
              label = { Text("${pack.badgeEmoji} ${pack.titleRu}") },
              modifier = Modifier.testTag("sticker_pack_chip_${pack.id}"),
            )
          }
          if (remoteStickers.isNotEmpty()) {
            item {
              FilterChip(
                selected = !showFavoritesPack && showCloudPack,
                onClick = {
                  showFavoritesPack = false
                  selectedStoragePackId = null
                  selectedCatalogId = null
                  showCloudPack = true
                },
                label = { Text("Все облачные (${remoteStickers.size})") },
                modifier = Modifier.testTag("sticker_pack_cloud"),
              )
            }
          } else if (storagePacksError != null && !isLoadingRemoteStickers) {
            item {
              FilterChip(
                selected = false,
                onClick = onRetryLoadStoragePacks,
                leadingIcon = {
                  Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                label = { Text("Обновить облако") },
                modifier = Modifier.testTag("retry_storage_packs_chip"),
              )
            }
          }
        }

        val activeSharePayload = remember(selectedCatalogId, activeCustomPack, activeStoragePack, onSharePackInChat) {
          if (onSharePackInChat == null) null
          else when {
            activeStoragePack != null -> SharedStickerPackPayload(
              kind = SharedStickerPackKind.CLOUD,
              packId = activeStoragePack.id,
              title = activeStoragePack.title,
              badgeEmoji = activeStoragePack.badgeEmoji,
              description = activeStoragePack.description,
              remoteStickers = activeStoragePack.stickers,
            )
            activeCustomPack != null -> SharedStickerPackPayload(
              kind = SharedStickerPackKind.CUSTOM,
              packId = activeCustomPack.id,
              title = activeCustomPack.title,
              badgeEmoji = activeCustomPack.badgeEmoji,
              customStickers = activeCustomPack.stickers,
            )
            selectedCatalogId != null -> NovaStickerCatalog.findCatalogPackById(selectedCatalogId!!)?.let { cat ->
              SharedStickerPackPayload(
                kind = SharedStickerPackKind.CATALOG,
                packId = cat.id,
                title = cat.titleRu,
                badgeEmoji = cat.badgeEmoji,
                description = cat.descriptionRu,
              )
            }
            else -> null
          }
        }

        if (activeSharePayload != null && onSharePackInChat != null) {
          Spacer(modifier = Modifier.height(6.dp))
          OutlinedButton(
            onClick = { onSharePackInChat(activeSharePayload) },
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp)
              .testTag("picker_share_pack_button"),
          ) {
            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Поделиться набором «${activeSharePayload.title}» в чате")
          }
        }

        Spacer(modifier = Modifier.height(8.dp))

        val stickerPerf = LocalNovaPerf.current
        val sharedStickerPhase = if (stickerPerf.enablePulseAnimations) {
          val transition = rememberInfiniteTransition(label = "sticker_grid_shared")
          val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
              animation = tween(durationMillis = 2000, easing = LinearEasing),
              repeatMode = RepeatMode.Restart,
            ),
            label = "sticker_grid_phase",
          )
          p
        } else {
          0f
        }

        LazyVerticalGrid(
          columns = GridCells.Adaptive(minSize = 96.dp),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(stickerGridHeight),
        ) {
          if (showFavoritesPack) {
            if (favoriteCustomStickers.isEmpty()) {
              item(span = { GridItemSpan(maxLineSpan) }, key = "fav_stickers_empty") {
                Card(
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                  shape = RoundedCornerShape(18.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("picker_favorites_empty"),
                ) {
                  Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Text(
                      text = "⭐ Пока нет избранных стикеров",
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      textAlign = TextAlign.Center,
                    )
                    Text(
                      text = "Отметьте стикеры звёздочкой в Sticker Studio или в ваших наборах — они появятся здесь сразу.",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      textAlign = TextAlign.Center,
                    )
                    FilledTonalButton(
                      onClick = onOpenStickerManager,
                      modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                      Text("Открыть стикеры")
                    }
                  }
                }
              }
            } else {
              items(
                items = favoriteCustomStickers,
                key = { "fav_stk_${it.id}" },
                contentType = { "favorite_sticker" },
              ) { custom ->
                AnimatedStickerGridCell(
                  itemKey = "fav_stk_${custom.id}",
                  modifier = Modifier
                    .animateItem(
                      fadeInSpec = tween(220),
                      fadeOutSpec = tween(180),
                      placementSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow),
                    ),
                ) {
                Box(
                  modifier = Modifier
                    .testTag("favorite_sticker_item_${custom.id}")
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onCustomStickerSelected(custom) },
                  contentAlignment = Alignment.Center,
                ) {
                  when {
                    custom.imageUrl.isNotBlank() -> NovaRemoteStickerArtwork(
                      imageUrl = custom.imageUrl,
                      label = custom.label,
                      size = 96.dp,
                    )
                    custom.inlineBase64.isNotBlank() -> NovaInlineBase64StickerArtwork(
                      inlineBase64 = custom.inlineBase64,
                      label = custom.label,
                      size = 96.dp,
                    )
                    else -> NovaCustomEmojiStickerArtwork(
                      item = custom,
                      size = 96.dp,
                      animateBounce = false,
                      enableLoopAnimation = true,
                      sharedPhase = sharedStickerPhase,
                    )
                  }
                  if (onToggleFavoriteCustomSticker != null) {
                    Box(
                      modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onToggleFavoriteCustomSticker(custom) }
                        .padding(2.dp)
                        .testTag("picker_favorite_item_star_${custom.id}"),
                      contentAlignment = Alignment.TopEnd,
                    ) {
                      Surface(
                        shape = CircleShape,
                        color = Color(0xFFF59E0B).copy(alpha = 0.92f),
                        modifier = Modifier.size(24.dp),
                      ) {
                        Box(contentAlignment = Alignment.Center) {
                          Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = "Убрать стикер ${custom.label} из избранного",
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
            }
          } else if (activeStoragePack != null) {
            items(
              items = activeStoragePack.stickers,
              key = { "sp_${activeStoragePack.id}_${it.id}" },
              contentType = { "remote_sticker" },
            ) { remote ->
              AnimatedStickerGridCell(
                itemKey = "sp_${activeStoragePack.id}_${remote.id}",
                modifier = Modifier.animateItem(
                  fadeInSpec = tween(220),
                  fadeOutSpec = tween(180),
                  placementSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow),
                ),
              ) {
                Box(
                  modifier = Modifier
                    .testTag("remote_sticker_${remote.id}")
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onRemoteStickerSelected(remote) },
                  contentAlignment = Alignment.Center,
                ) {
                  NovaRemoteStickerArtwork(
                    imageUrl = remote.imageUrl,
                    label = remote.label,
                    size = 96.dp,
                  )
                }
              }
            }
          } else if (showCloudPack) {
            items(
              items = remoteStickers,
              key = { "remote_${it.id}" },
              contentType = { "remote_sticker" },
            ) { remote ->
              AnimatedStickerGridCell(
                itemKey = "remote_${remote.id}",
                modifier = Modifier.animateItem(
                  fadeInSpec = tween(220),
                  fadeOutSpec = tween(180),
                  placementSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow),
                ),
              ) {
                Box(
                  modifier = Modifier
                    .testTag("remote_sticker_${remote.id}")
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onRemoteStickerSelected(remote) },
                  contentAlignment = Alignment.Center,
                ) {
                  NovaRemoteStickerArtwork(
                    imageUrl = remote.imageUrl,
                    label = remote.label,
                    size = 96.dp,
                  )
                }
              }
            }
          } else {
            items(
              items = allInstalledCustomStickers,
              key = { "cstk_${it.id}" },
              contentType = { "custom_sticker" },
            ) { custom ->
              val isFav = custom.id in favoriteCustomIds
              AnimatedStickerGridCell(
                itemKey = "cstk_${custom.id}",
                modifier = Modifier.animateItem(
                  fadeInSpec = tween(220),
                  fadeOutSpec = tween(180),
                  placementSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow),
                ),
              ) {
              Box(
                modifier = Modifier
                  .testTag("custom_sticker_item_${custom.id}")
                  .clip(RoundedCornerShape(18.dp))
                  .clickable { onCustomStickerSelected(custom) },
                contentAlignment = Alignment.Center,
              ) {
                when {
                  custom.imageUrl.isNotBlank() -> NovaRemoteStickerArtwork(
                    imageUrl = custom.imageUrl,
                    label = custom.label,
                    size = 96.dp,
                  )
                  custom.inlineBase64.isNotBlank() -> NovaInlineBase64StickerArtwork(
                    inlineBase64 = custom.inlineBase64,
                    label = custom.label,
                    size = 96.dp,
                  )
                  else -> NovaCustomEmojiStickerArtwork(
                    item = custom,
                    size = 96.dp,
                    animateBounce = false,
                    enableLoopAnimation = true,
                    sharedPhase = sharedStickerPhase,
                  )
                }
                if (onToggleFavoriteCustomSticker != null) {
                  Box(
                    modifier = Modifier
                      .align(Alignment.TopEnd)
                      .size(48.dp)
                      .clip(CircleShape)
                      .clickable { onToggleFavoriteCustomSticker(custom) }
                      .padding(2.dp)
                      .testTag("picker_sticker_fav_${custom.id}"),
                    contentAlignment = Alignment.TopEnd,
                  ) {
                    Surface(
                      shape = CircleShape,
                      color = if (isFav) Color(0xFFF59E0B).copy(alpha = 0.92f) else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                      modifier = Modifier.size(24.dp),
                    ) {
                      Box(contentAlignment = Alignment.Center) {
                        Icon(
                          imageVector = if (isFav) Icons.Filled.Star else Icons.Outlined.StarBorder,
                          contentDescription = if (isFav) "Убрать из избранного" else "В избранное",
                          tint = if (isFav) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                          modifier = Modifier.size(14.dp),
                        )
                      }
                    }
                  }
                }
              }
              }
            }
            items(
              items = visibleStickers,
              key = { it.id },
              contentType = { "builtin_sticker" },
            ) { sticker ->
              AnimatedStickerGridCell(
                itemKey = "builtin_${sticker.id}",
                modifier = Modifier.animateItem(
                  fadeInSpec = tween(220),
                  fadeOutSpec = tween(180),
                  placementSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow),
                ),
              ) {
                Box(
                  modifier = Modifier
                    .testTag("sticker_item_${sticker.id}")
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onStickerSelected(sticker) },
                  contentAlignment = Alignment.Center,
                ) {
                  NovaStickerArtwork(
                    sticker = sticker,
                    size = 96.dp,
                    animateBounce = false,
                    enableLoopAnimation = true,
                    sharedPhase = sharedStickerPhase,
                  )
                }
              }
            }
            if (selectedCatalogId == null) {
              val cloudItems = visibleStoragePacks.flatMap { it.stickers }.ifEmpty { remoteStickers }
              items(cloudItems, key = { "all_remote_${it.id}" }) { remote ->
                AnimatedStickerGridCell(
                  itemKey = "all_remote_${remote.id}",
                  modifier = Modifier.animateItem(
                    fadeInSpec = tween(220),
                    fadeOutSpec = tween(180),
                    placementSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow),
                  ),
                ) {
                  Box(
                    modifier = Modifier
                      .testTag("remote_sticker_${remote.id}")
                      .clip(RoundedCornerShape(18.dp))
                      .clickable { onRemoteStickerSelected(remote) },
                    contentAlignment = Alignment.Center,
                  ) {
                    NovaRemoteStickerArtwork(
                      imageUrl = remote.imageUrl,
                      label = remote.label,
                      size = 96.dp,
                    )
                  }
                }
              }
            }
          }
        }
      }

      PickerMediaTab.LOTTIE -> {
        ChatLottiePickerSection(
          customStickerPacks = customStickerPacks,
          favoriteCustomStickers = favoriteCustomStickers,
          gridHeight = stickerGridHeight,
          onSendLottieSticker = onCustomStickerSelected,
          onSaveLottieToPack = onSaveLottieToPack,
          onOpenStickerManager = onOpenStickerManager,
        )
      }

      PickerMediaTab.GIFS -> {
        val gifCountsByCategory = remember {
          GifCategory.entries.associateWith { cat ->
            if (cat == GifCategory.ALL) NovaGifCatalog.all.size
            else NovaGifCatalog.all.count { it.category == cat }
          }
        }
        val recentGifs = remember(recentGifIds) {
          recentGifIds.mapNotNull { rid -> NovaGifCatalog.all.firstOrNull { it.id == rid } }
        }
        val visibleGifs = remember(selectedGifCategory, gifSearchQuery) {
          val base = if (selectedGifCategory == GifCategory.ALL) {
            NovaGifCatalog.all
          } else {
            NovaGifCatalog.all.filter { it.category == selectedGifCategory }
          }
          val q = gifSearchQuery.trim()
          if (q.isEmpty()) {
            base
          } else {
            base.filter { preset ->
              preset.titleRu.contains(q, ignoreCase = true) ||
                preset.emoji.contains(q) ||
                preset.keywords.contains(q, ignoreCase = true) ||
                preset.category.labelRu.contains(q, ignoreCase = true)
            }
          }
        }
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = gifSearchQuery,
            onValueChange = { gifSearchQuery = it },
            placeholder = { Text("Поиск среди ${NovaGifCatalog.all.size} GIF (мемы, игры, вайб...)") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
              if (gifSearchQuery.isNotEmpty()) {
                IconButton(
                  onClick = { gifSearchQuery = "" },
                  modifier = Modifier.testTag("gif_clear_search_button"),
                ) {
                  Icon(Icons.Filled.Close, contentDescription = "Очистить поиск GIF")
                }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp)
              .testTag("gif_search_input"),
          )

          if (recentGifs.isNotEmpty() && gifSearchQuery.isBlank()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = "Недавние GIF",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
              )
              LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("gif_recent_row"),
              ) {
                items(
                  items = recentGifs,
                  key = { "recent_gif_${it.id}" },
                  contentType = { "recent_gif_card" },
                ) { preset ->
                  NovaGifPresetCard(
                    preset = preset,
                    size = 72.dp,
                    autoPlayGifs = autoPlayGifs,
                    onClick = { onGifSelected(preset) },
                    modifier = Modifier.testTag("recent_gif_item_${preset.id}"),
                  )
                }
              }
            }
          }

          LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(
              items = GifCategory.entries,
              key = { it.name },
              contentType = { "gif_category_chip" },
            ) { cat ->
              val count = gifCountsByCategory[cat] ?: 0
              FilterChip(
                selected = selectedGifCategory == cat,
                onClick = { selectedGifCategory = cat },
                label = { Text("${cat.labelRu} ($count)") },
                modifier = Modifier.testTag("gif_category_${cat.name}"),
              )
            }
          }
          OutlinedButton(
            onClick = onPickDeviceGif,
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp)
              .testTag("pick_device_gif_button"),
          ) {
            Text("Выбрать GIF с устройства (до 1 ГБ)")
          }
          if (visibleGifs.isEmpty()) {
            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("gif_empty_state"),
            ) {
              Text(
                text = "По запросу GIF не найдены",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
              )
            }
          } else {
            LazyVerticalGrid(
              columns = GridCells.Adaptive(minSize = gifCardSize),
              contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(gifGridHeight),
            ) {
              items(
                items = visibleGifs,
                key = { it.id },
                contentType = { "gif_card" },
              ) { preset ->
                NovaGifPresetCard(
                  preset = preset,
                  size = gifCardSize,
                  autoPlayGifs = autoPlayGifs,
                  onClick = { onGifSelected(preset) },
                  modifier = Modifier.testTag("gif_item_${preset.id}"),
                )
              }
            }
          }
        }
      }
    }
    }
  }
}

private enum class StickerManagerTab(val labelRu: String) {
  CATALOG("Каталог"),
  MARKET("Маркет"),
  INSTALLED("Мои"),
  CLOUD("Облако"),
  CREATE("Создать"),
}

private enum class StoreFilterMode(val labelRu: String) {
  ALL("Все"),
  NEW_ONLY("Новые"),
  DOWNLOADED("Скачанные"),
}

private val CUSTOM_STICKER_GRADIENTS = listOf(
  0xFF06B6D4L to 0xFF2563EBL,
  0xFFEC4899L to 0xFF9333EAL,
  0xFFF97316L to 0xFFFACC15L,
  0xFF059669L to 0xFF14B8A6L,
  0xFF4F46E5L to 0xFF0EA5E9L,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StickerManagerModalSheet(
  installedPackIds: Set<String>,
  customStickerPacks: List<CustomStickerPack>,
  isUploadingStickerImage: Boolean = false,
  storageStickerPacksState: UiState<List<StorageStickerPack>> = UiState.Success(emptyList()),
  installedStoragePackIds: Set<String> = emptySet(),
  availableChats: List<ChatRoom> = emptyList(),
  currentChatId: String? = null,
  onToggleInstallPack: (String) -> Unit,
  onCreateCustomPack: (title: String, badgeEmoji: String, stickers: List<CustomStickerItem>) -> Unit,
  onUploadPhotoForNewPack: (uri: Uri, onReady: (url: String, inlineBase64: String) -> Unit) -> Unit,
  onDeleteCustomPack: (String) -> Unit,
  onToggleInstallStoragePack: (String) -> Unit = {},
  onRefreshStoragePacks: () -> Unit = {},
  onSharePackToChat: (ChatRoom, SharedStickerPackPayload) -> Unit = { _, _ -> },
  marketPacksState: UiState<List<PublicStickerPack>> = UiState.Success(emptyList()),
  currentUserId: String = "",
  isPublishingMarketPack: Boolean = false,
  onDownloadMarketPack: (PublicStickerPack) -> Unit = {},
  onToggleLikeMarketPack: (PublicStickerPack) -> Unit = {},
  onPublishMarketPack: (CustomStickerPack, String, List<String>) -> Unit = { _, _, _ -> },
  onDeleteMarketPack: (PublicStickerPack) -> Unit = {},
  onRefreshMarketPacks: () -> Unit = {},
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val scope = rememberCoroutineScope()
  var activeTab by remember { mutableStateOf(StickerManagerTab.CATALOG) }

  var storeSearchQuery by remember { mutableStateOf("") }
  var isStoreSearchExpanded by remember { mutableStateOf(false) }
  var storeFilter by remember { mutableStateOf(StoreFilterMode.ALL) }
  var selectedTagFilter by remember { mutableStateOf<String?>(null) }
  var packTagsMap by remember(context) { mutableStateOf(StickerPackTagStore.loadAll(context)) }
  var editingTagPack by remember { mutableStateOf<Pair<String, String>?>(null) }
  val downloadingPackIds = remember { mutableStateListOf<String>() }
  val exportingZipPackIds = remember { mutableStateListOf<String>() }
  var zipExportStatus by remember { mutableStateOf<String?>(null) }
  var pendingSharePayload by remember { mutableStateOf<SharedStickerPackPayload?>(null) }

  var newPackTitle by remember { mutableStateOf("") }
  var newBadgeEmoji by remember { mutableStateOf("🎨") }
  var newPackTagsInput by remember { mutableStateOf("") }
  var itemLabel by remember { mutableStateOf("Супер!") }
  var itemEmoji by remember { mutableStateOf("✨") }
  var selectedGradientIdx by remember { mutableStateOf(0) }
  var showCreateSketchpad by remember { mutableStateOf(false) }
  val draftStickers = remember { mutableStateListOf<CustomStickerItem>() }

  val allAvailableTags = remember(packTagsMap, customStickerPacks) {
    val tags = linkedSetOf<String>()
    NovaStickerCatalog.packCatalog.forEach { pack ->
      tags.addAll(StickerPackTagStore.tagsForPack(pack.id, packTagsMap))
    }
    customStickerPacks.forEach { cpack ->
      tags.addAll(StickerPackTagStore.tagsForPack(cpack.id, packTagsMap))
    }
    tags.toList().sorted()
  }

  val filteredCatalogPacks = remember(storeSearchQuery, storeFilter, installedPackIds, selectedTagFilter, packTagsMap) {
    val q = storeSearchQuery.trim()
    NovaStickerCatalog.packCatalog.filter { pack ->
      val packTags = StickerPackTagStore.tagsForPack(pack.id, packTagsMap)
      val matchesFilter = when (storeFilter) {
        StoreFilterMode.ALL -> true
        StoreFilterMode.NEW_ONLY -> !pack.isBuiltIn && pack.id !in installedPackIds
        StoreFilterMode.DOWNLOADED -> pack.id in installedPackIds
      }
      val matchesTag = selectedTagFilter == null || packTags.any { it.equals(selectedTagFilter, ignoreCase = true) }
      val matchesQuery = if (q.isEmpty()) {
        true
      } else {
        pack.titleRu.contains(q, ignoreCase = true) ||
          pack.descriptionRu.contains(q, ignoreCase = true) ||
          packTags.any { it.contains(q.removePrefix("#"), ignoreCase = true) } ||
          NovaStickerCatalog.stickersForCatalogPack(pack.id).any {
            it.captionRu.contains(q, ignoreCase = true) || it.emoji.contains(q)
          }
      }
      matchesFilter && matchesTag && matchesQuery
    }
  }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      val cleanLabel = itemLabel.trim().ifBlank { "Фото-стикер" }.take(24)
      onUploadPhotoForNewPack(uri) { url, inlineB64 ->
        draftStickers.add(
          CustomStickerItem(
            id = "cs_${System.currentTimeMillis()}_${draftStickers.size}",
            label = cleanLabel,
            emoji = "🖼️",
            imageUrl = url,
            inlineBase64 = inlineB64,
          ),
        )
      }
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    modifier = Modifier.testTag("sticker_manager_sheet"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .imePadding()
        .navigationBarsPadding()
        .padding(horizontal = 18.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Магазин и менеджер стикеров",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "${NovaStickerCatalog.packCatalog.size} анимированных наборов • ${NovaStickerCatalog.all.size} стикеров",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (activeTab == StickerManagerTab.CATALOG) {
          IconButton(
            onClick = {
              isStoreSearchExpanded = !isStoreSearchExpanded
              if (!isStoreSearchExpanded) storeSearchQuery = ""
            },
            modifier = Modifier.testTag("sticker_manager_search_toggle"),
          ) {
            Icon(
              imageVector = if (isStoreSearchExpanded) Icons.Filled.Close else Icons.Filled.Search,
              contentDescription = if (isStoreSearchExpanded) "Закрыть поиск стикеров" else "Открыть поиск стикеров",
              tint = if (isStoreSearchExpanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(StickerManagerTab.entries) { tab ->
          FilterChip(
            selected = activeTab == tab,
            onClick = { activeTab = tab },
            label = {
              Text(
                text = tab.labelRu,
                maxLines = 1,
                softWrap = false,
              )
            },
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("sticker_manager_tab_${tab.name}"),
          )
        }
      }

      when (activeTab) {
        StickerManagerTab.MARKET -> {
          StickerMarketTabContent(
            marketPacksState = marketPacksState,
            currentUserId = currentUserId,
            customStickerPacks = customStickerPacks,
            installedPackIds = installedPackIds,
            isPublishing = isPublishingMarketPack,
            onDownloadPack = onDownloadMarketPack,
            onToggleLikePack = onToggleLikeMarketPack,
            onPublishPack = onPublishMarketPack,
            onDeletePack = onDeleteMarketPack,
            onRefresh = onRefreshMarketPacks,
          )
        }

        StickerManagerTab.CATALOG -> {
          AnimatedVisibility(
            visible = isStoreSearchExpanded || storeSearchQuery.isNotEmpty(),
            enter = expandVertically(
              animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f),
            ) + fadeIn(tween(220)),
            exit = shrinkVertically(tween(170)) + fadeOut(tween(140)),
          ) {
            OutlinedTextField(
              value = storeSearchQuery,
              onValueChange = { storeSearchQuery = it },
              placeholder = { Text("Поиск стикерпаков по названию или эмодзи...") },
              leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
              trailingIcon = {
                if (storeSearchQuery.isNotEmpty()) {
                  IconButton(onClick = { storeSearchQuery = "" }) {
                    Icon(Icons.Filled.Close, contentDescription = "Очистить поиск")
                  }
                }
              },
              singleLine = true,
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("sticker_store_search_input"),
            )
          }

          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(StoreFilterMode.entries) { fm ->
              FilterChip(
                selected = storeFilter == fm,
                onClick = { storeFilter = fm },
                label = { Text(fm.labelRu) },
                modifier = Modifier.testTag("store_filter_${fm.name}"),
              )
            }
          }

          if (allAvailableTags.isNotEmpty()) {
            LazyRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              modifier = Modifier.testTag("sticker_tag_filter_row"),
            ) {
              item(key = "tag_filter_all") {
                FilterChip(
                  selected = selectedTagFilter == null,
                  onClick = { selectedTagFilter = null },
                  label = { Text("Все теги") },
                  modifier = Modifier.testTag("sticker_tag_filter_all"),
                )
              }
              items(allAvailableTags, key = { "tag_chip_$it" }) { tag ->
                val isSelected = selectedTagFilter.equals(tag, ignoreCase = true)
                FilterChip(
                  selected = isSelected,
                  onClick = { selectedTagFilter = if (isSelected) null else tag },
                  label = { Text("#$tag") },
                  modifier = Modifier.testTag("sticker_tag_filter_$tag"),
                )
              }
            }
          }

          if (filteredCatalogPacks.isEmpty()) {
            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
              shape = RoundedCornerShape(18.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = "По запросу стикерпаки не найдены",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
              )
            }
          } else {
            LazyColumn(
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 320.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              items(filteredCatalogPacks, key = { "cat_${it.id}" }) { pack ->
                val isInstalled = pack.id in installedPackIds
                val isDownloading = pack.id in downloadingPackIds
                val previewStickers = remember(pack.id) {
                  NovaStickerCatalog.stickersForCatalogPack(pack.id).take(5)
                }
                val sharePayload = remember(pack.id) {
                  SharedStickerPackPayload(
                    kind = SharedStickerPackKind.CATALOG,
                    packId = pack.id,
                    title = pack.titleRu,
                    badgeEmoji = pack.badgeEmoji,
                    description = pack.descriptionRu,
                  )
                }
                val packTags = remember(pack.id, packTagsMap) {
                  StickerPackTagStore.tagsForPack(pack.id, packTagsMap)
                }
                Card(
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                  shape = RoundedCornerShape(20.dp),
                  modifier = Modifier
                    .animateItem(
                      fadeInSpec = tween(220),
                      fadeOutSpec = tween(180),
                      placementSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow),
                    )
                    .testTag("catalog_pack_card_${pack.id}"),
                ) {
                  Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Row(
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                          Text(
                            text = "${pack.badgeEmoji} ${pack.titleRu}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                          )
                          if (pack.isAnimated) {
                            Surface(
                              color = MaterialTheme.colorScheme.primaryContainer,
                              shape = RoundedCornerShape(8.dp),
                            ) {
                              Text(
                                text = "✨ Аним.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                              )
                            }
                          }
                        }
                        Text(
                          text = "${pack.descriptionRu} (${pack.stickerCount} шт. • ${pack.downloadSizeLabel})",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      items(previewStickers, key = { "prev_${pack.id}_${it.id}" }) { stk ->
                        AnimatedStickerGridCell(
                          itemKey = "prev_${pack.id}_${stk.id}",
                          modifier = Modifier.animateItem(),
                        ) {
                          NovaStickerArtwork(
                            sticker = stk,
                            size = 58.dp,
                            animateBounce = false,
                            enableLoopAnimation = true,
                          )
                        }
                      }
                    }

                    StickerPackTagsRow(
                      packId = pack.id,
                      tags = packTags,
                      onTagClick = { tag -> selectedTagFilter = if (selectedTagFilter == tag) null else tag },
                      onAddOrEditTags = { editingTagPack = pack.id to pack.titleRu },
                    )

                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      FilledTonalButton(
                        onClick = {
                          if (!isInstalled && !isDownloading) {
                            downloadingPackIds.add(pack.id)
                            scope.launch {
                              delay(240L)
                              downloadingPackIds.remove(pack.id)
                              onToggleInstallPack(pack.id)
                            }
                          } else if (isInstalled) {
                            onToggleInstallPack(pack.id)
                          }
                        },
                        enabled = !isDownloading,
                        modifier = Modifier
                          .weight(1f)
                          .testTag("sticker_pack_toggle_${pack.id}"),
                      ) {
                        if (isDownloading) {
                          CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                          Spacer(modifier = Modifier.width(6.dp))
                          Text("Загрузка...")
                        } else {
                          Icon(
                            imageVector = if (isInstalled) Icons.Filled.CheckCircle else Icons.Filled.Download,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                          )
                          Spacer(modifier = Modifier.width(4.dp))
                          Text(if (isInstalled) "Установлен" else "Скачать")
                        }
                      }
                      IconButton(
                        onClick = {
                          if (pack.id !in exportingZipPackIds) {
                            exportingZipPackIds.add(pack.id)
                            scope.launch {
                              runCatching {
                                val zip = StickerPackZipExporter.exportCatalogPackToZipFile(
                                  context = context,
                                  pack = pack,
                                  stickers = NovaStickerCatalog.stickersForCatalogPack(pack.id),
                                  tags = packTags,
                                )
                                StickerPackZipExporter.shareZipFile(context, zip, pack.titleRu)
                              }.onSuccess { ok ->
                                zipExportStatus = if (ok) "ZIP «${pack.titleRu}» готов к отправке" else "Не удалось открыть меню отправки ZIP"
                              }.onFailure {
                                zipExportStatus = "Ошибка экспорта ZIP: ${it.localizedMessage ?: "неизвестно"}"
                              }
                              exportingZipPackIds.remove(pack.id)
                            }
                          }
                        },
                        enabled = pack.id !in exportingZipPackIds,
                        modifier = Modifier.testTag("export_zip_catalog_pack_${pack.id}"),
                      ) {
                        if (pack.id in exportingZipPackIds) {
                          CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                          Icon(
                            imageVector = Icons.Filled.FolderZip,
                            contentDescription = "Экспортировать «${pack.titleRu}» в ZIP",
                            tint = NovaCyan,
                          )
                        }
                      }
                      if (availableChats.isNotEmpty()) {
                        OutlinedButton(
                          onClick = { pendingSharePayload = sharePayload },
                          modifier = Modifier.testTag("share_catalog_pack_${pack.id}"),
                        ) {
                          Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Поделиться стикерпаком",
                            modifier = Modifier.size(16.dp),
                          )
                          Spacer(modifier = Modifier.width(4.dp))
                          Text("В чат")
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }

        StickerManagerTab.INSTALLED -> {
          val storagePacksList = (storageStickerPacksState as? UiState.Success)?.data.orEmpty()
          val installedStoragePacks = storagePacksList.filter { it.id in installedStoragePackIds }.filter { sp ->
            selectedTagFilter == null || StickerPackTagStore.tagsForPack(sp.id, packTagsMap).any { it.equals(selectedTagFilter, ignoreCase = true) }
          }
          val installedCustomFiltered = customStickerPacks.filter { cp ->
            selectedTagFilter == null || StickerPackTagStore.tagsForPack(cp.id, packTagsMap).any { it.equals(selectedTagFilter, ignoreCase = true) }
          }
          val installedCatalog = NovaStickerCatalog.packCatalog.filter { it.id in installedPackIds }.filter { cp ->
            selectedTagFilter == null || StickerPackTagStore.tagsForPack(cp.id, packTagsMap).any { it.equals(selectedTagFilter, ignoreCase = true) }
          }

          if (allAvailableTags.isNotEmpty()) {
            LazyRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              modifier = Modifier.testTag("installed_sticker_tag_filter_row"),
            ) {
              item(key = "inst_tag_all") {
                FilterChip(
                  selected = selectedTagFilter == null,
                  onClick = { selectedTagFilter = null },
                  label = { Text("Все теги") },
                )
              }
              items(allAvailableTags, key = { "inst_tag_$it" }) { tag ->
                val isSelected = selectedTagFilter.equals(tag, ignoreCase = true)
                FilterChip(
                  selected = isSelected,
                  onClick = { selectedTagFilter = if (isSelected) null else tag },
                  label = { Text("#$tag") },
                )
              }
            }
          }

          LazyColumn(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(max = 320.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            items(installedStoragePacks, key = { "mgr_sp_${it.id}" }) { spack ->
              Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                shape = RoundedCornerShape(18.dp),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "${spack.badgeEmoji} ${spack.title}",
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = "Firebase Storage • ${spack.stickers.size} стикеров",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  IconButton(
                    onClick = {
                      if (spack.id !in exportingZipPackIds) {
                        exportingZipPackIds.add(spack.id)
                        scope.launch {
                          runCatching {
                            val zip = StickerPackZipExporter.exportStoragePackToZipFile(
                              context = context,
                              pack = spack,
                              tags = StickerPackTagStore.tagsForPack(spack.id, packTagsMap),
                            )
                            StickerPackZipExporter.shareZipFile(context, zip, spack.title)
                          }.onSuccess { ok ->
                            zipExportStatus = if (ok) "ZIP «${spack.title}» готов к отправке" else "Не удалось открыть меню отправки ZIP"
                          }.onFailure {
                            zipExportStatus = "Ошибка экспорта ZIP"
                          }
                          exportingZipPackIds.remove(spack.id)
                        }
                      }
                    },
                    enabled = spack.id !in exportingZipPackIds,
                    modifier = Modifier.testTag("export_zip_storage_pack_${spack.id}"),
                  ) {
                    if (spack.id in exportingZipPackIds) {
                      CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                      Icon(
                        imageVector = Icons.Filled.FolderZip,
                        contentDescription = "Экспортировать «${spack.title}» в ZIP",
                        tint = NovaCyan,
                      )
                    }
                  }
                  if (availableChats.isNotEmpty()) {
                    IconButton(
                      onClick = {
                        pendingSharePayload = SharedStickerPackPayload(
                          kind = SharedStickerPackKind.CLOUD,
                          packId = spack.id,
                          title = spack.title,
                          badgeEmoji = spack.badgeEmoji,
                          description = spack.description,
                          remoteStickers = spack.stickers,
                        )
                      },
                      modifier = Modifier.testTag("share_installed_storage_${spack.id}"),
                    ) {
                      Icon(Icons.Filled.Share, contentDescription = "Поделиться в чате")
                    }
                  }
                  OutlinedButton(
                    onClick = { onToggleInstallStoragePack(spack.id) },
                    modifier = Modifier.testTag("storage_pack_remove_${spack.id}"),
                  ) {
                    Text("Скрыть")
                  }
                }
              }
            }
            items(installedCustomFiltered, key = { "mgr_custom_${it.id}" }) { cpack ->
              val cpackTags = remember(cpack.id, cpack.title, packTagsMap) {
                val byId = StickerPackTagStore.tagsForPack(cpack.id, packTagsMap)
                if (byId.isNotEmpty()) byId
                else packTagsMap["title_${cpack.title.trim().lowercase()}"].orEmpty()
              }
              Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.animateItem(
                  fadeInSpec = tween(220),
                  fadeOutSpec = tween(180),
                  placementSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow),
                ),
              ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = "${cpack.badgeEmoji} ${cpack.title}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                      )
                      Text(
                        text = "Ваш набор • ${cpack.stickers.size} стикеров",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    IconButton(
                      onClick = {
                        if (cpack.id !in exportingZipPackIds) {
                          exportingZipPackIds.add(cpack.id)
                          scope.launch {
                            runCatching {
                              val zip = StickerPackZipExporter.exportCustomPackToZipFile(
                                context = context,
                                pack = cpack,
                                tags = cpackTags,
                              )
                              StickerPackZipExporter.shareZipFile(context, zip, cpack.title)
                            }.onSuccess { ok ->
                              zipExportStatus = if (ok) "ZIP «${cpack.title}» готов к отправке" else "Не удалось открыть меню отправки ZIP"
                            }.onFailure {
                              zipExportStatus = "Ошибка экспорта ZIP"
                            }
                            exportingZipPackIds.remove(cpack.id)
                          }
                        }
                      },
                      enabled = cpack.id !in exportingZipPackIds,
                      modifier = Modifier.testTag("export_zip_custom_pack_${cpack.id}"),
                    ) {
                      if (cpack.id in exportingZipPackIds) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                      } else {
                        Icon(
                          imageVector = Icons.Filled.FolderZip,
                          contentDescription = "Экспортировать «${cpack.title}» в ZIP",
                          tint = NovaCyan,
                        )
                      }
                    }
                    if (availableChats.isNotEmpty()) {
                      IconButton(
                        onClick = {
                          pendingSharePayload = SharedStickerPackPayload(
                            kind = SharedStickerPackKind.CUSTOM,
                            packId = cpack.id,
                            title = cpack.title,
                            badgeEmoji = cpack.badgeEmoji,
                            customStickers = cpack.stickers,
                          )
                        },
                        modifier = Modifier.testTag("share_custom_pack_${cpack.id}"),
                      ) {
                        Icon(Icons.Filled.Share, contentDescription = "Поделиться в чате")
                      }
                    }
                    IconButton(
                      onClick = { onDeleteCustomPack(cpack.id) },
                      modifier = Modifier.testTag("delete_custom_pack_${cpack.id}"),
                    ) {
                      Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Удалить свой набор",
                        tint = MaterialTheme.colorScheme.error,
                      )
                    }
                  }
                  StickerPackTagsRow(
                    packId = cpack.id,
                    tags = cpackTags,
                    onTagClick = { tag -> selectedTagFilter = if (selectedTagFilter == tag) null else tag },
                    onAddOrEditTags = { editingTagPack = cpack.id to cpack.title },
                  )
                }
              }
            }
            items(installedCatalog, key = { "mgr_inst_${it.id}" }) { pack ->
              val packTags = remember(pack.id, packTagsMap) {
                StickerPackTagStore.tagsForPack(pack.id, packTagsMap)
              }
              Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.animateItem(
                  fadeInSpec = tween(220),
                  fadeOutSpec = tween(180),
                  placementSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow),
                ),
              ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = "${pack.badgeEmoji} ${pack.titleRu}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                      )
                      Text(
                        text = "${pack.stickerCount} анимированных • ${pack.downloadSizeLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    IconButton(
                      onClick = {
                        if (pack.id !in exportingZipPackIds) {
                          exportingZipPackIds.add(pack.id)
                          scope.launch {
                            runCatching {
                              val zip = StickerPackZipExporter.exportCatalogPackToZipFile(
                                context = context,
                                pack = pack,
                                stickers = NovaStickerCatalog.stickersForCatalogPack(pack.id),
                                tags = packTags,
                              )
                              StickerPackZipExporter.shareZipFile(context, zip, pack.titleRu)
                            }.onSuccess { ok ->
                              zipExportStatus = if (ok) "ZIP «${pack.titleRu}» готов к отправке" else "Не удалось открыть меню отправки ZIP"
                            }.onFailure {
                              zipExportStatus = "Ошибка экспорта ZIP"
                            }
                            exportingZipPackIds.remove(pack.id)
                          }
                        }
                      },
                      enabled = pack.id !in exportingZipPackIds,
                      modifier = Modifier.testTag("export_zip_installed_pack_${pack.id}"),
                    ) {
                      if (pack.id in exportingZipPackIds) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                      } else {
                        Icon(
                          imageVector = Icons.Filled.FolderZip,
                          contentDescription = "Экспортировать «${pack.titleRu}» в ZIP",
                          tint = NovaCyan,
                        )
                      }
                    }
                    if (availableChats.isNotEmpty()) {
                      IconButton(
                        onClick = {
                          pendingSharePayload = SharedStickerPackPayload(
                            kind = SharedStickerPackKind.CATALOG,
                            packId = pack.id,
                            title = pack.titleRu,
                            badgeEmoji = pack.badgeEmoji,
                            description = pack.descriptionRu,
                          )
                        },
                        modifier = Modifier.testTag("share_installed_pack_${pack.id}"),
                      ) {
                        Icon(Icons.Filled.Share, contentDescription = "Поделиться в чате")
                      }
                    }
                    OutlinedButton(
                      onClick = { onToggleInstallPack(pack.id) },
                      modifier = Modifier.testTag("sticker_pack_remove_${pack.id}"),
                    ) {
                      Text("Скрыть")
                    }
                  }
                  StickerPackTagsRow(
                    packId = pack.id,
                    tags = packTags,
                    onTagClick = { tag -> selectedTagFilter = if (selectedTagFilter == tag) null else tag },
                    onAddOrEditTags = { editingTagPack = pack.id to pack.titleRu },
                  )
                }
              }
            }
          }
        }

        StickerManagerTab.CLOUD -> {
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.CloudQueue,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = "Firebase Storage паки",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
              }
              OutlinedButton(
                onClick = onRefreshStoragePacks,
                modifier = Modifier.testTag("refresh_storage_packs_button"),
              ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Обновить")
              }
            }

            when (storageStickerPacksState) {
              is UiState.Loading -> {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .testTag("storage_packs_loading"),
                  contentAlignment = Alignment.Center,
                ) {
                  Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    CircularProgressIndicator()
                    Text(
                      text = "Загрузка стикерпаков из Firebase Storage...",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
              is UiState.Error -> {
                Card(
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)),
                  shape = RoundedCornerShape(18.dp),
                  modifier = Modifier.fillMaxWidth().testTag("storage_packs_error"),
                ) {
                  Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Text(
                      text = storageStickerPacksState.message,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    Button(
                      onClick = onRefreshStoragePacks,
                      modifier = Modifier.testTag("retry_storage_packs_button"),
                    ) {
                      Text("Повторить загрузку")
                    }
                  }
                }
              }
              is UiState.Success -> {
                val packs = storageStickerPacksState.data
                if (packs.isEmpty()) {
                  Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().testTag("storage_packs_empty"),
                  ) {
                    Column(
                      modifier = Modifier.padding(14.dp),
                      verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Text(
                        text = "В Firebase Storage пока нет стикерпаков",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                      )
                      Text(
                        text = "Загрузите изображения (.webp, .png, .gif) и manifest.json в каталог sticker_packs/<packId>/ или stickers/ в Firebase Storage.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                } else {
                  LazyColumn(
                    modifier = Modifier
                      .fillMaxWidth()
                      .heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    items(packs, key = { "cloud_pack_${it.id}" }) { pack ->
                      val isInstalled = installedStoragePackIds.isEmpty() || pack.id in installedStoragePackIds
                      Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.testTag("storage_pack_card_${pack.id}"),
                      ) {
                        Column(
                          modifier = Modifier.padding(14.dp),
                          verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                          Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                          ) {
                            Row(
                              modifier = Modifier.weight(1f),
                              verticalAlignment = Alignment.CenterVertically,
                              horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                              if (pack.coverUrl.isNotBlank()) {
                                NovaRemoteStickerArtwork(
                                  imageUrl = pack.coverUrl,
                                  label = pack.title,
                                  size = 44.dp,
                                )
                              } else {
                                Text(pack.badgeEmoji, fontSize = 26.sp)
                              }
                              Column(modifier = Modifier.weight(1f)) {
                                Text(
                                  text = "${pack.badgeEmoji} ${pack.title}",
                                  style = MaterialTheme.typography.titleSmall,
                                  fontWeight = FontWeight.Bold,
                                  maxLines = 1,
                                  overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                  text = "${pack.description.ifBlank { pack.sourcePath }} • ${pack.stickers.size} шт.",
                                  style = MaterialTheme.typography.labelSmall,
                                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                                  maxLines = 2,
                                  overflow = TextOverflow.Ellipsis,
                                )
                              }
                            }
                            if (availableChats.isNotEmpty()) {
                              IconButton(
                                onClick = {
                                  pendingSharePayload = SharedStickerPackPayload(
                                    kind = SharedStickerPackKind.CLOUD,
                                    packId = pack.id,
                                    title = pack.title,
                                    badgeEmoji = pack.badgeEmoji,
                                    description = pack.description,
                                    remoteStickers = pack.stickers,
                                  )
                                },
                                modifier = Modifier.testTag("share_cloud_pack_${pack.id}"),
                              ) {
                                Icon(Icons.Filled.Share, contentDescription = "Поделиться в чате")
                              }
                            }
                            FilledTonalButton(
                              onClick = { onToggleInstallStoragePack(pack.id) },
                              modifier = Modifier.testTag("storage_pack_toggle_${pack.id}"),
                            ) {
                              Icon(
                                imageVector = if (isInstalled) Icons.Filled.CheckCircle else Icons.Filled.Download,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                              )
                              Spacer(modifier = Modifier.width(4.dp))
                              Text(if (isInstalled) "В панели" else "Добавить")
                            }
                          }
                          if (pack.stickers.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                              items(pack.stickers.take(4), key = { "sp_prev_${it.id}" }) { item ->
                                NovaRemoteStickerArtwork(
                                  imageUrl = item.imageUrl,
                                  label = item.label,
                                  size = 56.dp,
                                )
                              }
                            }
                          }
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }

        StickerManagerTab.CREATE -> {
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            LazyColumn(
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 230.dp)
                .testTag("custom_pack_create_list"),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              item {
                OutlinedTextField(
                  value = newPackTitle,
                  onValueChange = { newPackTitle = it.take(40) },
                  label = { Text("Название набора стикеров") },
                  placeholder = { Text("Например: Мои мемы") },
                  singleLine = true,
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_pack_title_input"),
                )
              }
              item {
                OutlinedTextField(
                  value = newPackTagsInput,
                  onValueChange = { newPackTagsInput = it.take(100) },
                  label = { Text("Теги через запятую (необязательно)") },
                  placeholder = { Text("мемы, эмоции, друзья") },
                  singleLine = true,
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_pack_tags_input"),
                )
              }
              item {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  OutlinedTextField(
                    value = newBadgeEmoji,
                    onValueChange = { newBadgeEmoji = it.take(4) },
                    label = { Text("Значок") },
                    singleLine = true,
                    modifier = Modifier.weight(0.32f),
                  )
                  OutlinedTextField(
                    value = itemEmoji,
                    onValueChange = { itemEmoji = it.take(4) },
                    label = { Text("Эмодзи стикера") },
                    singleLine = true,
                    modifier = Modifier.weight(0.32f),
                  )
                  OutlinedTextField(
                    value = itemLabel,
                    onValueChange = { itemLabel = it.take(24) },
                    label = { Text("Подпись") },
                    singleLine = true,
                    modifier = Modifier.weight(0.55f),
                  )
                }
              }
              item {
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  CUSTOM_STICKER_GRADIENTS.forEachIndexed { idx, (start, end) ->
                    FilterChip(
                      selected = selectedGradientIdx == idx,
                      onClick = { selectedGradientIdx = idx },
                      label = { Text("Фон ${idx + 1}") },
                      leadingIcon = {
                        Box(
                          modifier = Modifier
                            .size(14.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Brush.linearGradient(listOf(Color(start), Color(end)))),
                        )
                      },
                    )
                  }
                }
              }
              item {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  OutlinedButton(
                    onClick = {
                      val (start, end) = CUSTOM_STICKER_GRADIENTS[selectedGradientIdx]
                      draftStickers.add(
                        CustomStickerItem(
                          id = "cs_${System.currentTimeMillis()}_${draftStickers.size}",
                          label = itemLabel.trim().ifBlank { "Стикер" }.take(24),
                          emoji = itemEmoji.trim().ifBlank { "✨" },
                          startHex = start,
                          endHex = end,
                        ),
                      )
                    },
                    modifier = Modifier
                      .weight(1f)
                      .testTag("add_emoji_sticker_to_pack_button"),
                  ) {
                    Text("+ Эмодзи-стикер")
                  }
                  OutlinedButton(
                    onClick = {
                      photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                      )
                    },
                    enabled = !isUploadingStickerImage,
                    modifier = Modifier
                      .weight(1f)
                      .testTag("add_photo_sticker_to_pack_button"),
                  ) {
                    if (isUploadingStickerImage) {
                      CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                      Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text("Из фото")
                    }
                  }
                }
              }
              item {
                StickerAnimUploadPreviewPanel(
                  defaultLabel = itemLabel,
                  compact = true,
                  onAddSticker = { animItem ->
                    if (draftStickers.size < 32) {
                      draftStickers.add(animItem)
                      zipExportStatus = "Добавлен стикер «${animItem.label}»"
                    }
                  },
                )
              }
              item {
                StickerLottieImportPreviewPanel(
                  defaultLabel = itemLabel,
                  compact = true,
                  onAddSticker = { lottieItem ->
                    if (draftStickers.size < 32) {
                      draftStickers.add(lottieItem)
                      zipExportStatus = "Добавлен Lottie-стикер «${lottieItem.label}»"
                    }
                  },
                )
              }
              item {
                OutlinedButton(
                  onClick = { showCreateSketchpad = !showCreateSketchpad },
                  modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("sticker_manager_sketchpad_toggle"),
                ) {
                  Icon(Icons.Filled.Brush, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(if (showCreateSketchpad) "Скрыть скетчпад" else "Нарисовать от руки (Скетчпад)")
                }
                if (showCreateSketchpad) {
                  Spacer(modifier = Modifier.height(6.dp))
                  StickerSketchpadPanel(
                    defaultLabel = itemLabel,
                    compact = true,
                    onAddSticker = { sketchItem ->
                      if (draftStickers.size < 32) {
                        draftStickers.add(sketchItem)
                        zipExportStatus = "Добавлен рисунок «${sketchItem.label}»"
                      }
                    },
                  )
                }
              }
              if (draftStickers.isNotEmpty()) {
                item {
                  LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(draftStickers, key = { it.id }) { stk ->
                      AnimatedStickerGridCell(
                        itemKey = "draft_${stk.id}",
                        modifier = Modifier.animateItem(
                          fadeInSpec = tween(220),
                          fadeOutSpec = tween(180),
                          placementSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow),
                        ),
                      ) {
                        Box(modifier = Modifier.size(76.dp)) {
                          Box(modifier = Modifier.align(Alignment.Center)) {
                            when {
                              stk.imageUrl.isNotBlank() -> NovaRemoteStickerArtwork(stk.imageUrl, stk.label, 72.dp)
                              stk.inlineBase64.isNotBlank() -> NovaInlineBase64StickerArtwork(stk.inlineBase64, stk.label, 72.dp)
                              else -> NovaCustomEmojiStickerArtwork(stk, size = 72.dp, animateBounce = false)
                            }
                          }
                          Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = CircleShape,
                            modifier = Modifier
                              .align(Alignment.TopEnd)
                              .size(22.dp)
                              .clip(CircleShape)
                              .clickable { draftStickers.remove(stk) }
                              .testTag("draft_sticker_remove_${stk.id}"),
                          ) {
                            Box(contentAlignment = Alignment.Center) {
                              Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Убрать стикер",
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(13.dp),
                              )
                            }
                          }
                        }
                      }
                    }
                  }
                }
              }
            }
            Button(
              onClick = {
                val parsedTags = StickerPackTagStore.parseCsvTags(newPackTagsInput)
                onCreateCustomPack(newPackTitle, newBadgeEmoji, draftStickers.toList())
                if (parsedTags.isNotEmpty()) {
                  packTagsMap = StickerPackTagStore.savePendingTitleTags(context, newPackTitle.trim(), parsedTags)
                }
                newPackTitle = ""
                newPackTagsInput = ""
                draftStickers.clear()
                activeTab = StickerManagerTab.INSTALLED
              },
              enabled = newPackTitle.trim().isNotEmpty() && draftStickers.isNotEmpty(),
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("create_custom_pack_button"),
            ) {
              Text("Сохранить стикерпак (${draftStickers.size})")
            }
          }
        }
      }

      if (!zipExportStatus.isNullOrBlank()) {
        Text(
          text = zipExportStatus!!,
          style = MaterialTheme.typography.labelSmall,
          color = NovaCyan,
          modifier = Modifier.testTag("sticker_manager_zip_status"),
        )
      }
      Spacer(modifier = Modifier.height(12.dp))
    }
  }

  pendingSharePayload?.let { payloadToShare ->
    val orderedChats = remember(availableChats, currentChatId) {
      availableChats.sortedByDescending { it.id == currentChatId }
    }
    AlertDialog(
      onDismissRequest = { pendingSharePayload = null },
      title = { Text("Отправить «${payloadToShare.badgeEmoji} ${payloadToShare.title}»") },
      text = {
        if (orderedChats.isEmpty()) {
          Text("Откройте или создайте любой чат, чтобы поделиться стикерпаком.")
        } else {
          LazyColumn(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(max = 280.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(orderedChats, key = { "share_target_${it.id}" }) { room ->
              val isCurrent = room.id == currentChatId
              Surface(
                color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(14.dp))
                  .clickable {
                    onSharePackToChat(room, payloadToShare)
                    pendingSharePayload = null
                    onDismiss()
                  }
                  .testTag("share_pack_chat_target_${room.id}"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = room.title.ifBlank { "Чат" },
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.SemiBold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    if (isCurrent) {
                      Text(
                        text = "Текущий открытый чат",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                      )
                    }
                  }
                  Icon(
                    imageVector = Icons.Filled.Share,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { pendingSharePayload = null }) {
          Text("Закрыть")
        }
      },
    )
  }

  editingTagPack?.let { (packId, packTitle) ->
    StickerPackTagEditorDialog(
      packTitle = packTitle,
      currentTags = StickerPackTagStore.tagsForPack(packId, packTagsMap),
      onSave = { updatedTags ->
        packTagsMap = StickerPackTagStore.saveTagsForPack(context, packId, updatedTags)
        editingTagPack = null
      },
      onDismiss = { editingTagPack = null },
    )
  }
}

object StickerPackTagStore {
  private const val PREFS_NAME = "nova_sticker_pack_tags"
  private const val KEY_MAP = "tags_map_json"

  val SUGGESTED_TAGS = listOf(
    "мемы",
    "эмоции",
    "привет",
    "любовь",
    "работа",
    "учёба",
    "коты",
    "игры",
    "еда",
    "вайб",
    "космос",
    "праздник",
  )

  private val DEFAULT_PACK_TAGS = mapOf(
    "MASCOT_NOVA" to listOf("привет", "быт", "эмоции"),
    "REACTIONS" to listOf("реакции", "вайб", "огонь"),
    "TECH_WORK" to listOf("работа", "код", "учёба"),
    "CYBER_CATS" to listOf("коты", "игры", "мемы"),
    "SPACE_ROVER" to listOf("космос", "звери"),
    "PIXEL_RETRO" to listOf("мемы", "реакции"),
    "LOVE_SPARK" to listOf("любовь", "праздник", "эмоции"),
    "ANIME_VIBES" to listOf("аниме", "вайб", "еда"),
    "NEON_EMOJI_3D" to listOf("эмоции", "неон"),
    "NATURE_WEATHER" to listOf("природа", "космос"),
    "SPACE_MISSION" to listOf("космос", "неон"),
    "FOOD_PARTY" to listOf("еда", "праздник"),
    "COZY_ANIMALS" to listOf("звери", "коты"),
    "CYBER_HYPE" to listOf("игры", "неон", "вайб"),
    "MOOD_NOTES" to listOf("эмоции", "учёба", "работа"),
    "MAGIC_FANTASY" to listOf("магия", "игры"),
    "SPORT_ENERGY" to listOf("спорт", "вайб"),
  )

  fun normalizeTag(raw: String): String =
    raw.trim().removePrefix("#").lowercase().take(20)

  fun parseCsvTags(raw: String): List<String> =
    raw.split(',', ';', ' ')
      .map { normalizeTag(it) }
      .filter { it.isNotBlank() }
      .distinct()
      .take(8)

  fun loadAll(context: Context): Map<String, List<String>> {
    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val raw = prefs.getString(KEY_MAP, null) ?: return emptyMap()
    return runCatching {
      val json = JSONObject(raw)
      buildMap {
        val keys = json.keys()
        while (keys.hasNext()) {
          val k = keys.next()
          val arr = json.optJSONArray(k) ?: continue
          val list = buildList {
            for (i in 0 until arr.length()) {
              val tag = normalizeTag(arr.optString(i))
              if (tag.isNotBlank()) add(tag)
            }
          }.distinct()
          put(k, list)
        }
      }
    }.getOrDefault(emptyMap())
  }

  fun tagsForPack(packId: String, overrides: Map<String, List<String>>): List<String> =
    overrides[packId] ?: DEFAULT_PACK_TAGS[packId].orEmpty()

  fun saveTagsForPack(context: Context, packId: String, tags: List<String>): Map<String, List<String>> {
    val next = loadAll(context).toMutableMap()
    next[packId] = tags.map(::normalizeTag).filter { it.isNotBlank() }.distinct().take(8)
    persist(context, next)
    return next
  }

  fun savePendingTitleTags(context: Context, title: String, tags: List<String>): Map<String, List<String>> {
    return saveTagsForPack(context, "title_${title.lowercase()}", tags)
  }

  private fun persist(context: Context, map: Map<String, List<String>>) {
    val json = JSONObject()
    map.forEach { (k, list) ->
      val arr = JSONArray()
      list.forEach { arr.put(it) }
      json.put(k, arr)
    }
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_MAP, json.toString())
      .apply()
  }
}

@Composable
private fun AnimatedStickerGridCell(
  itemKey: String,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val alphaAnim = remember(itemKey) { Animatable(0f) }
  val scaleAnim = remember(itemKey) { Animatable(0.84f) }

  LaunchedEffect(itemKey) {
    alphaAnim.animateTo(
      targetValue = 1f,
      animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
    )
  }
  LaunchedEffect(itemKey) {
    scaleAnim.animateTo(
      targetValue = 1f,
      animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
    )
  }

  Box(
    modifier = modifier.graphicsLayer {
      alpha = alphaAnim.value
      scaleX = scaleAnim.value
      scaleY = scaleAnim.value
    },
    contentAlignment = Alignment.Center,
  ) {
    content()
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StickerPackTagsRow(
  packId: String,
  tags: List<String>,
  onTagClick: (String) -> Unit,
  onAddOrEditTags: () -> Unit,
) {
  FlowRow(
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    tags.forEach { tag ->
      Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
        shape = RoundedCornerShape(50),
        modifier = Modifier
          .clip(RoundedCornerShape(50))
          .clickable { onTagClick(tag) }
          .testTag("pack_tag_chip_${packId}_$tag"),
      ) {
        Text(
          text = "#$tag",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSecondaryContainer,
          modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
        )
      }
    }
    Surface(
      color = MaterialTheme.colorScheme.surfaceContainerHighest,
      shape = RoundedCornerShape(50),
      modifier = Modifier
        .clip(RoundedCornerShape(50))
        .clickable(onClick = onAddOrEditTags)
        .testTag("pack_add_tag_$packId"),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.Add,
          contentDescription = "Настроить теги стикерпака",
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(12.dp),
        )
        Text(
          text = if (tags.isEmpty()) "Тег" else "Теги",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StickerPackTagEditorDialog(
  packTitle: String,
  currentTags: List<String>,
  onSave: (List<String>) -> Unit,
  onDismiss: () -> Unit,
) {
  var tagInput by remember { mutableStateOf("") }
  val editableTags = remember(currentTags) { mutableStateListOf<String>().apply { addAll(currentTags) } }

  fun addTag(raw: String) {
    val clean = StickerPackTagStore.normalizeTag(raw)
    if (clean.isNotBlank() && clean !in editableTags && editableTags.size < 8) {
      editableTags.add(clean)
      tagInput = ""
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Теги: $packTitle") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedTextField(
            value = tagInput,
            onValueChange = { tagInput = it.take(20) },
            placeholder = { Text("Новый тег...") },
            singleLine = true,
            modifier = Modifier
              .weight(1f)
              .testTag("pack_tag_input"),
          )
          FilledTonalButton(
            onClick = { addTag(tagInput) },
            enabled = StickerPackTagStore.normalizeTag(tagInput).isNotBlank() && editableTags.size < 8,
            modifier = Modifier.testTag("pack_tag_add_button"),
          ) {
            Text("+")
          }
        }
        if (editableTags.isNotEmpty()) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            editableTags.forEach { tag ->
              FilterChip(
                selected = true,
                onClick = { editableTags.remove(tag) },
                label = { Text("#$tag ×") },
                modifier = Modifier.testTag("pack_tag_remove_$tag"),
              )
            }
          }
        }
        Text(
          text = "Быстрые теги:",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          StickerPackTagStore.SUGGESTED_TAGS.filter { it !in editableTags }.take(8).forEach { suggested ->
            FilterChip(
              selected = false,
              onClick = { addTag(suggested) },
              label = { Text("#$suggested") },
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(editableTags.toList()) },
        modifier = Modifier.testTag("pack_tag_confirm_button"),
      ) {
        Text("Сохранить")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Отмена")
      }
    },
  )
}

