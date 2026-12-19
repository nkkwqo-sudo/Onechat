package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.imageLoader
import coil.memory.MemoryCache
import com.example.performance.NovaPerformanceOptimizer
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.request.ImageRequest
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

object NovaGifImageLoader {
  @Volatile
  private var fallbackInstance: ImageLoader? = null

  fun get(context: Context): ImageLoader {
    val app = context.applicationContext
    if (app is ImageLoaderFactory) {
      return app.imageLoader
    }
    fallbackInstance?.let { return it }
    return synchronized(this) {
      fallbackInstance ?: run {
        val perf = NovaPerformanceOptimizer.current(app)
        ImageLoader.Builder(app)
          .components {
            if (Build.VERSION.SDK_INT >= 28) {
              add(ImageDecoderDecoder.Factory())
            } else {
              add(GifDecoder.Factory())
            }
          }
          .allowRgb565(perf.preferRgb565)
          .allowHardware(Build.VERSION.SDK_INT >= 26 && !perf.isLowRamDevice)
          .bitmapConfig(if (perf.preferRgb565) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888)
          .memoryCache {
            MemoryCache.Builder(app)
              .maxSizePercent(perf.imageMemoryCachePercent)
              .build()
          }
          .diskCache {
            DiskCache.Builder()
              .directory(File(app.cacheDir, "nova_gif_cache"))
              .maxSizeBytes(perf.maxGifDiskCacheMb.coerceAtLeast(12L) * 1024L * 1024L)
              .build()
          }
          .crossfade(false)
          .build()
      }.also { fallbackInstance = it }
    }
  }
}

enum class GifCategory(val labelRu: String) {
  ALL("Все"),
  REACTIONS("Реакции"),
  VIBES("Вайб"),
  EFFECTS("Эффекты"),
  MEMES("Мемы"),
  GAMING("Игры"),
  ANIMALS_FOOD("Звери и еда"),
  COSMOS_TECH("Космос и тех"),
}

enum class GifAnimationPattern {
  WAVE_GREETING,
  CLOWN_BOUNCE,
  THUMBS_DOWN_SHAKE,
  FIRE_FLICKER,
  PARTY_CONFETTI,
  ROCKET_LAUNCH,
  HEART_PULSE,
  THUMBS_UP_BOUNCE,
  STAR_SPIN,
  LIGHTNING_STRIKE,
  NEON_RAIN,
  ALIEN_UFO,
  COFFEE_STEAM,
  TROPHY_SHINE,
  GHOST_FLOAT,
  MUSIC_BARS,
  DIAMOND_GLINT,
  COOL_SUNGLASSES,
  CAT_BLINK,
  PIZZA_SPIN,
  GAMING_PAD,
  DISCO_BALL,
  CROWN_GLOW,
  MONEY_WINGS,
  MINDBLOWN,
  CRY_LAUGH,
  SHIELD_PULSE,
  SUN_RAYS,
  MOON_SLEEP,
  CHECKMARK_POP,
  HOURGLASS_SAND,
  MEGAPHONE_WAVE,
  GIFT_BOUNCE,
  CAMERA_FLASH,
  SNOWFLAKE_DRIFT,
  RAINBOW_ARC,
  CLAP_APPLAUSE,
  THINKING_BUBBLE,
  SLEEP_ZZZ,
  RAGE_STEAM,
  LOVE_EYES,
  HUNDRED_POP,
  POPCORN_POP,
  ALIEN_WAVE,
  DRAGON_BREATH,
  METEOR_SHOWER,
  MAGIC_WAND,
  WAVE_OCEAN,
  FLOWER_BLOOM,
  MUSHROOM_BOUNCE,
  BATTERY_CHARGE,
  RADAR_PING,
  BELL_RING,
  LOCK_SECURE,
  DIAMOND_RING,
  CAKE_CANDLE,
  PLANET_ORBIT,
  HEART_BROKEN,
  HANDSHAKE_BUMP,
  EYE_BLINK,
  SUSHI_ROLL,
  AURORA_WAVE,
  BUTTERFLY_FLAP,
  BULLSEYE_HIT,
  DICE_ROLL,
  VINYL_SPIN,
  KEY_GLOW,
  PENGUIN_WADDLE,
  DOLPHIN_JUMP,
  OCTOPUS_WAVE,
  BEE_BUZZ,
  BURGER_STACK,
  DONUT_SPIN,
  ICECREAM_MELT,
  GALAXY_SPIRAL,
  SATELLITE_BEAM,
  ROBOT_BLINK,
  PANDA_MUNCh,
  UNICORN_SPARK,
  RACE_CAR_ZOOM,
  COMPASS_SPIN,
  VOLCANO_ERUPT,
  CHESS_KNIGHT,
  NEON_BOOM,
  SKULL_LAUGH,
  STONKS_ARROW,
  THIS_IS_FINE,
  SALUTE_RESPECT,
  CLOWN_HONK,
  CRINGE_FACE,
  PEPE_RAIN,
  SUS_GLASS,
  CHAD_SPARK,
  BRAIN_GLOW,
  PIXEL_SWORD,
  PIXEL_HEART_UP,
  TROPHY_GOLD,
  BOW_ARROW,
  JOYSTICK_COMBO,
  FOOTBALL_GOAL,
  BASKETBALL_DUNK,
  MEDAL_GG,
  ARCADE_COIN,
  SHIELD_BLOCK,
  FOX_WINK,
  DOG_BARK,
  FROG_HOP,
  TACO_DANCE,
  RAMEN_STEAM,
  STRAWBERRY_POP,
  AVOCADO_SPIN,
  OWL_HOOT,
  SHARK_FIN,
  CUPCAKE_GLOW,
  CYBER_CHIP,
  WIFI_MAX,
  QUANTUM_RING,
  TERMINAL_CODE,
  VR_NEON,
  LASER_GRID,
  DRONE_HOVER,
  MOON_FLAG,
  BLACK_HOLE,
  PULSE_OSCILLOSCOPE,
}

data class NovaGifPreset(
  val id: String,
  val emoji: String,
  val titleRu: String,
  val bgColorHex: Long,
  val pattern: GifAnimationPattern,
  val category: GifCategory = GifCategory.REACTIONS,
  val keywords: String = "",
)

object NovaGifCatalog {
  private val fileMemoryCache = ConcurrentHashMap<String, File>(128)
  private val radialDistSq72 by lazy(LazyThreadSafetyMode.PUBLICATION) {
    val w = 72
    val h = 72
    val cx = w / 2.0
    val cy = h / 2.0
    DoubleArray(w * h) { idx ->
      val x = idx % w
      val y = idx / w
      val dx = x - cx
      val dy = y - cy
      dx * dx + dy * dy
    }
  }

  val all: List<NovaGifPreset> = listOf(
    NovaGifPreset("gif_hello", "👋", "Привет!", 0xFF0EA5E9, GifAnimationPattern.WAVE_GREETING, GifCategory.REACTIONS, "hello hi привет"),
    NovaGifPreset("gif_clown", "🤡", "Клоун", 0xFFE11D48, GifAnimationPattern.CLOWN_BOUNCE, GifCategory.MEMES, "clown мем"),
    NovaGifPreset("gif_dislike", "👎", "Дизлайк", 0xFF475569, GifAnimationPattern.THUMBS_DOWN_SHAKE, GifCategory.REACTIONS, "dislike нет"),
    NovaGifPreset("gif_fire", "🔥", "Огонь!", 0xFFEA580C, GifAnimationPattern.FIRE_FLICKER, GifCategory.EFFECTS, "fire hot огонь"),
    NovaGifPreset("gif_party", "🎉", "Праздник!", 0xFF7C3AED, GifAnimationPattern.PARTY_CONFETTI, GifCategory.EFFECTS, "party ура"),
    NovaGifPreset("gif_rocket", "🚀", "В космос!", 0xFF1D4ED8, GifAnimationPattern.ROCKET_LAUNCH, GifCategory.COSMOS_TECH, "rocket космос"),
    NovaGifPreset("gif_heart", "❤️", "Любовь", 0xFFE11D48, GifAnimationPattern.HEART_PULSE, GifCategory.REACTIONS, "love heart"),
    NovaGifPreset("gif_like", "👍", "Супер!", 0xFF0284C7, GifAnimationPattern.THUMBS_UP_BOUNCE, GifCategory.REACTIONS, "like ok класс"),
    NovaGifPreset("gif_star", "🌟", "Звезда!", 0xFFD97706, GifAnimationPattern.STAR_SPIN, GifCategory.EFFECTS, "star блеск"),
    NovaGifPreset("gif_bolt", "⚡", "Молния", 0xFF2563EB, GifAnimationPattern.LIGHTNING_STRIKE, GifCategory.EFFECTS, "fast энергия"),
    NovaGifPreset("gif_rain", "🌧️", "Неон-дождь", 0xFF0F766E, GifAnimationPattern.NEON_RAIN, GifCategory.VIBES, "rain chill"),
    NovaGifPreset("gif_ufo", "🛸", "НЛО", 0xFF4338CA, GifAnimationPattern.ALIEN_UFO, GifCategory.COSMOS_TECH, "ufo тарелка"),
    NovaGifPreset("gif_coffee", "☕", "Кофе-брейк", 0xFF78350F, GifAnimationPattern.COFFEE_STEAM, GifCategory.ANIMALS_FOOD, "coffee утро"),
    NovaGifPreset("gif_trophy", "🏆", "Чемпион", 0xFFB45309, GifAnimationPattern.TROPHY_SHINE, GifCategory.GAMING, "win победа"),
    NovaGifPreset("gif_ghost", "👻", "Бу!", 0xFF6D28D9, GifAnimationPattern.GHOST_FLOAT, GifCategory.VIBES, "ghost бу"),
    NovaGifPreset("gif_music", "🎵", "Бит", 0xFFDB2777, GifAnimationPattern.MUSIC_BARS, GifCategory.VIBES, "music музыка"),
    NovaGifPreset("gif_diamond", "💎", "Алмаз", 0xFF0891B2, GifAnimationPattern.DIAMOND_GLINT, GifCategory.EFFECTS, "gem топ"),
    NovaGifPreset("gif_cool", "😎", "Круто!", 0xFF1E293B, GifAnimationPattern.COOL_SUNGLASSES, GifCategory.REACTIONS, "cool круто"),
    NovaGifPreset("gif_cat", "🐱", "Котик", 0xFFEA580C, GifAnimationPattern.CAT_BLINK, GifCategory.ANIMALS_FOOD, "cat мяу"),
    NovaGifPreset("gif_pizza", "🍕", "Пицца!", 0xFFD97706, GifAnimationPattern.PIZZA_SPIN, GifCategory.ANIMALS_FOOD, "pizza еда"),
    NovaGifPreset("gif_gamepad", "🎮", "Игры", 0xFF4F46E5, GifAnimationPattern.GAMING_PAD, GifCategory.GAMING, "game гейминг"),
    NovaGifPreset("gif_disco", "🪩", "Диско", 0xFF9333EA, GifAnimationPattern.DISCO_BALL, GifCategory.EFFECTS, "disco танец"),
    NovaGifPreset("gif_crown", "👑", "Король", 0xFFB45309, GifAnimationPattern.CROWN_GLOW, GifCategory.REACTIONS, "king босс"),
    NovaGifPreset("gif_money", "💸", "Донат", 0xFF15803D, GifAnimationPattern.MONEY_WINGS, GifCategory.VIBES, "money кэш"),
    NovaGifPreset("gif_mindblown", "🤯", "Шок!", 0xFFDC2626, GifAnimationPattern.MINDBLOWN, GifCategory.MEMES, "shock взрыв"),
    NovaGifPreset("gif_lol", "😂", "Ха-ха!", 0xFFCA8A04, GifAnimationPattern.CRY_LAUGH, GifCategory.REACTIONS, "lol смех"),
    NovaGifPreset("gif_shield", "🛡️", "Защита", 0xFF0369A1, GifAnimationPattern.SHIELD_PULSE, GifCategory.EFFECTS, "shield броня"),
    NovaGifPreset("gif_sun", "☀️", "Солнце", 0xFFEAB308, GifAnimationPattern.SUN_RAYS, GifCategory.EFFECTS, "sun лето"),
    NovaGifPreset("gif_moon", "🌙", "Спокойной ночи", 0xFF312E81, GifAnimationPattern.MOON_SLEEP, GifCategory.VIBES, "night ночь"),
    NovaGifPreset("gif_check", "✅", "Готово!", 0xFF059669, GifAnimationPattern.CHECKMARK_POP, GifCategory.REACTIONS, "done ок"),
    NovaGifPreset("gif_hourglass", "⏳", "Ждём...", 0xFF92400E, GifAnimationPattern.HOURGLASS_SAND, GifCategory.VIBES, "wait время"),
    NovaGifPreset("gif_megaphone", "📢", "Анонс!", 0xFFE11D48, GifAnimationPattern.MEGAPHONE_WAVE, GifCategory.EFFECTS, "news важно"),
    NovaGifPreset("gif_gift", "🎁", "Подарок", 0xFFDB2777, GifAnimationPattern.GIFT_BOUNCE, GifCategory.EFFECTS, "gift сюрприз"),
    NovaGifPreset("gif_camera", "📸", "Чиз!", 0xFF334155, GifAnimationPattern.CAMERA_FLASH, GifCategory.VIBES, "photo фото"),
    NovaGifPreset("gif_snow", "❄️", "Мороз", 0xFF0284C7, GifAnimationPattern.SNOWFLAKE_DRIFT, GifCategory.EFFECTS, "snow зима"),
    NovaGifPreset("gif_rainbow", "🌈", "Радуга", 0xFF7C3AED, GifAnimationPattern.RAINBOW_ARC, GifCategory.EFFECTS, "rainbow яркий"),
    NovaGifPreset("gif_clap", "👏", "Браво!", 0xFF059669, GifAnimationPattern.CLAP_APPLAUSE, GifCategory.REACTIONS, "clap аплодисменты"),
    NovaGifPreset("gif_think", "🤔", "Думаю...", 0xFF4F46E5, GifAnimationPattern.THINKING_BUBBLE, GifCategory.REACTIONS, "hmm мысль"),
    NovaGifPreset("gif_sleep", "😴", "Сплю...", 0xFF1E293B, GifAnimationPattern.SLEEP_ZZZ, GifCategory.VIBES, "sleep zzz"),
    NovaGifPreset("gif_rage", "😡", "Злюсь!", 0xFFDC2626, GifAnimationPattern.RAGE_STEAM, GifCategory.REACTIONS, "angry злость"),
    NovaGifPreset("gif_love_eyes", "😍", "Восторг!", 0xFFEC4899, GifAnimationPattern.LOVE_EYES, GifCategory.REACTIONS, "wow мило"),
    NovaGifPreset("gif_hundred", "💯", "Сотка!", 0xFFE11D48, GifAnimationPattern.HUNDRED_POP, GifCategory.REACTIONS, "100 факт"),
    NovaGifPreset("gif_popcorn", "🍿", "Кино!", 0xFFD97706, GifAnimationPattern.POPCORN_POP, GifCategory.ANIMALS_FOOD, "popcorn фильм"),
    NovaGifPreset("gif_alien", "👽", "Пришелец", 0xFF15803D, GifAnimationPattern.ALIEN_WAVE, GifCategory.COSMOS_TECH, "alien инопланетянин"),
    NovaGifPreset("gif_dragon", "🐉", "Дракон", 0xFF047857, GifAnimationPattern.DRAGON_BREATH, GifCategory.EFFECTS, "dragon пламя"),
    NovaGifPreset("gif_meteor", "☄️", "Метеор", 0xFF7C2D12, GifAnimationPattern.METEOR_SHOWER, GifCategory.COSMOS_TECH, "meteor комета"),
    NovaGifPreset("gif_magic", "🪄", "Магия!", 0xFF6D28D9, GifAnimationPattern.MAGIC_WAND, GifCategory.EFFECTS, "magic волшебство"),
    NovaGifPreset("gif_ocean", "🌊", "Волна", 0xFF0284C7, GifAnimationPattern.WAVE_OCEAN, GifCategory.VIBES, "wave море"),
    NovaGifPreset("gif_flower", "🌸", "Весна", 0xFFDB2777, GifAnimationPattern.FLOWER_BLOOM, GifCategory.VIBES, "flower цветок"),
    NovaGifPreset("gif_mushroom", "🍄", "Бонус!", 0xFFDC2626, GifAnimationPattern.MUSHROOM_BOUNCE, GifCategory.GAMING, "bonus апгрейд"),
    NovaGifPreset("gif_battery", "🔋", "Заряд!", 0xFF16A34A, GifAnimationPattern.BATTERY_CHARGE, GifCategory.COSMOS_TECH, "battery энергия"),
    NovaGifPreset("gif_radar", "📡", "Сигнал", 0xFF0891B2, GifAnimationPattern.RADAR_PING, GifCategory.COSMOS_TECH, "radar связь"),
    NovaGifPreset("gif_bell", "🔔", "Дзынь!", 0xFFD97706, GifAnimationPattern.BELL_RING, GifCategory.REACTIONS, "bell уведомление"),
    NovaGifPreset("gif_lock", "🔒", "Секрет", 0xFF0F766E, GifAnimationPattern.LOCK_SECURE, GifCategory.COSMOS_TECH, "lock e2ee"),
    NovaGifPreset("gif_ring", "💍", "Шикарно!", 0xFF0EA5E9, GifAnimationPattern.DIAMOND_RING, GifCategory.REACTIONS, "ring блеск"),
    NovaGifPreset("gif_cake", "🎂", "С ДР!", 0xFFF43F5E, GifAnimationPattern.CAKE_CANDLE, GifCategory.ANIMALS_FOOD, "cake торт"),
    NovaGifPreset("gif_planet", "🪐", "Сатурн", 0xFF4338CA, GifAnimationPattern.PLANET_ORBIT, GifCategory.COSMOS_TECH, "planet орбита"),
    NovaGifPreset("gif_heartbreak", "💔", "Ой...", 0xFF9F1239, GifAnimationPattern.HEART_BROKEN, GifCategory.REACTIONS, "sad грусть"),
    NovaGifPreset("gif_handshake", "🤝", "Договор!", 0xFF0284C7, GifAnimationPattern.HANDSHAKE_BUMP, GifCategory.REACTIONS, "deal ок"),
    NovaGifPreset("gif_eyes", "👀", "Смотрю", 0xFF334155, GifAnimationPattern.EYE_BLINK, GifCategory.MEMES, "eyes слежу"),
    NovaGifPreset("gif_sushi", "🍣", "Суши!", 0xFFE11D48, GifAnimationPattern.SUSHI_ROLL, GifCategory.ANIMALS_FOOD, "sushi ролл"),
    NovaGifPreset("gif_aurora", "🌌", "Сияние", 0xFF0F766E, GifAnimationPattern.AURORA_WAVE, GifCategory.EFFECTS, "aurora космос"),
    NovaGifPreset("gif_butterfly", "🦋", "Порхаю", 0xFF2563EB, GifAnimationPattern.BUTTERFLY_FLAP, GifCategory.ANIMALS_FOOD, "butterfly бабочка"),
    NovaGifPreset("gif_target", "🎯", "В точку!", 0xFFDC2626, GifAnimationPattern.BULLSEYE_HIT, GifCategory.GAMING, "target точность"),
    NovaGifPreset("gif_dice", "🎲", "Удача!", 0xFF7C3AED, GifAnimationPattern.DICE_ROLL, GifCategory.GAMING, "dice кубик"),
    NovaGifPreset("gif_vinyl", "💿", "Трек!", 0xFF4338CA, GifAnimationPattern.VINYL_SPIN, GifCategory.VIBES, "vinyl музыка"),
    NovaGifPreset("gif_key", "🔑", "Доступ", 0xFF0284C7, GifAnimationPattern.KEY_GLOW, GifCategory.EFFECTS, "key ключ"),
    NovaGifPreset("gif_penguin", "🐧", "Пингвин", 0xFF1E293B, GifAnimationPattern.PENGUIN_WADDLE, GifCategory.ANIMALS_FOOD, "penguin linux"),
    NovaGifPreset("gif_dolphin", "🐬", "На волне", 0xFF0284C7, GifAnimationPattern.DOLPHIN_JUMP, GifCategory.ANIMALS_FOOD, "dolphin дельфин"),
    NovaGifPreset("gif_octopus", "🐙", "Кракен", 0xFF9333EA, GifAnimationPattern.OCTOPUS_WAVE, GifCategory.ANIMALS_FOOD, "octopus осьминог"),
    NovaGifPreset("gif_bee", "🐝", "Вжух!", 0xFFB45309, GifAnimationPattern.BEE_BUZZ, GifCategory.ANIMALS_FOOD, "bee пчела"),
    NovaGifPreset("gif_burger", "🍔", "Бургер", 0xFFB45309, GifAnimationPattern.BURGER_STACK, GifCategory.ANIMALS_FOOD, "burger бургер"),
    NovaGifPreset("gif_donut", "🍩", "Пончик", 0xFFDB2777, GifAnimationPattern.DONUT_SPIN, GifCategory.ANIMALS_FOOD, "donut пончик"),
    NovaGifPreset("gif_icecream", "🍦", "Мороженое", 0xFF0EA5E9, GifAnimationPattern.ICECREAM_MELT, GifCategory.ANIMALS_FOOD, "icecream сладкое"),
    NovaGifPreset("gif_galaxy", "🌀", "Галактика", 0xFF312E81, GifAnimationPattern.GALAXY_SPIRAL, GifCategory.COSMOS_TECH, "galaxy спираль"),
    NovaGifPreset("gif_satellite", "🛰️", "Орбита", 0xFF1E3A8A, GifAnimationPattern.SATELLITE_BEAM, GifCategory.COSMOS_TECH, "satellite спутник"),
    NovaGifPreset("gif_robot", "🤖", "Робот", 0xFF0284C7, GifAnimationPattern.ROBOT_BLINK, GifCategory.COSMOS_TECH, "robot бот"),
    NovaGifPreset("gif_panda", "🐼", "Панда", 0xFF334155, GifAnimationPattern.PANDA_MUNCh, GifCategory.ANIMALS_FOOD, "panda панда"),
    NovaGifPreset("gif_unicorn", "🦄", "Чудо!", 0xFFDB2777, GifAnimationPattern.UNICORN_SPARK, GifCategory.EFFECTS, "unicorn единорог"),
    NovaGifPreset("gif_racecar", "🏎️", "Форсаж!", 0xFFDC2626, GifAnimationPattern.RACE_CAR_ZOOM, GifCategory.GAMING, "car гонки"),
    NovaGifPreset("gif_compass", "🧭", "Курс", 0xFF0369A1, GifAnimationPattern.COMPASS_SPIN, GifCategory.VIBES, "compass навигация"),
    NovaGifPreset("gif_volcano", "🌋", "Вулкан!", 0xFF9F1239, GifAnimationPattern.VOLCANO_ERUPT, GifCategory.EFFECTS, "volcano лава"),
    NovaGifPreset("gif_chess", "♟️", "Шах и мат", 0xFF1E293B, GifAnimationPattern.CHESS_KNIGHT, GifCategory.GAMING, "chess шахматы"),
    NovaGifPreset("gif_boom", "💥", "Бум!", 0xFFDC2626, GifAnimationPattern.NEON_BOOM, GifCategory.EFFECTS, "boom взрыв"),
    // 40 New GIFs (total = 124)
    NovaGifPreset("gif_skull", "💀", "Умер со смеху", 0xFF1E293B, GifAnimationPattern.SKULL_LAUGH, GifCategory.MEMES, "skull лол мем"),
    NovaGifPreset("gif_stonks", "📈", "Stonks!", 0xFF15803D, GifAnimationPattern.STONKS_ARROW, GifCategory.MEMES, "stonks рост вверх"),
    NovaGifPreset("gif_fine", "🫠", "Всё норм", 0xFFB45309, GifAnimationPattern.THIS_IS_FINE, GifCategory.MEMES, "fine мем огонь"),
    NovaGifPreset("gif_salute", "🫡", "Респект", 0xFF0369A1, GifAnimationPattern.SALUTE_RESPECT, GifCategory.MEMES, "salute уважение"),
    NovaGifPreset("gif_honk", "📯", "Хонк!", 0xFFD97706, GifAnimationPattern.CLOWN_HONK, GifCategory.MEMES, "honk гудок"),
    NovaGifPreset("gif_cringe", "😬", "Кринж...", 0xFF475569, GifAnimationPattern.CRINGE_FACE, GifCategory.MEMES, "cringe упс"),
    NovaGifPreset("gif_pepe", "🐸", "Лягух-вайб", 0xFF16A34A, GifAnimationPattern.PEPE_RAIN, GifCategory.MEMES, "frog pepe дождь"),
    NovaGifPreset("gif_sus", "🧐", "Подозрительно", 0xFF312E81, GifAnimationPattern.SUS_GLASS, GifCategory.MEMES, "sus лупа"),
    NovaGifPreset("gif_chad", "🗿", "Мощь", 0xFF334155, GifAnimationPattern.CHAD_SPARK, GifCategory.MEMES, "chad гига"),
    NovaGifPreset("gif_brain", "🧠", "Мегамозг", 0xFF9333EA, GifAnimationPattern.BRAIN_GLOW, GifCategory.MEMES, "brain ум"),
    NovaGifPreset("gif_sword", "⚔️", "В бой!", 0xFFDC2626, GifAnimationPattern.PIXEL_SWORD, GifCategory.GAMING, "sword атака"),
    NovaGifPreset("gif_hp_up", "💖", "+1 Жизнь", 0xFFEC4899, GifAnimationPattern.PIXEL_HEART_UP, GifCategory.GAMING, "hp life"),
    NovaGifPreset("gif_top1", "🥇", "Топ-1!", 0xFFEAB308, GifAnimationPattern.TROPHY_GOLD, GifCategory.GAMING, "top1 золото"),
    NovaGifPreset("gif_bow", "🏹", "Хедшот!", 0xFF047857, GifAnimationPattern.BOW_ARROW, GifCategory.GAMING, "bow стрела"),
    NovaGifPreset("gif_combo", "🕹️", "Комбо!", 0xFF4F46E5, GifAnimationPattern.JOYSTICK_COMBO, GifCategory.GAMING, "combo аркада"),
    NovaGifPreset("gif_goal", "⚽", "ГОООЛ!", 0xFF16A34A, GifAnimationPattern.FOOTBALL_GOAL, GifCategory.GAMING, "goal футбол"),
    NovaGifPreset("gif_dunk", "🏀", "Данк!", 0xFFEA580C, GifAnimationPattern.BASKETBALL_DUNK, GifCategory.GAMING, "basketball баскетбол"),
    NovaGifPreset("gif_ggwp", "🏅", "GG WP!", 0xFF0EA5E9, GifAnimationPattern.MEDAL_GG, GifCategory.GAMING, "ggwp победа"),
    NovaGifPreset("gif_coin", "🪙", "Монетка", 0xFFD97706, GifAnimationPattern.ARCADE_COIN, GifCategory.GAMING, "coin золото"),
    NovaGifPreset("gif_parry", "🔰", "Парировал!", 0xFF0891B2, GifAnimationPattern.SHIELD_BLOCK, GifCategory.GAMING, "parry блок"),
    NovaGifPreset("gif_fox", "🦊", "Лисёнок", 0xFFEA580C, GifAnimationPattern.FOX_WINK, GifCategory.ANIMALS_FOOD, "fox лиса"),
    NovaGifPreset("gif_dog", "🐶", "Гав!", 0xFF92400E, GifAnimationPattern.DOG_BARK, GifCategory.ANIMALS_FOOD, "dog собака пёс"),
    NovaGifPreset("gif_frog", "🐸", "Ква-ква!", 0xFF15803D, GifAnimationPattern.FROG_HOP, GifCategory.ANIMALS_FOOD, "frog прыг"),
    NovaGifPreset("gif_taco", "🌮", "Тако!", 0xFFD97706, GifAnimationPattern.TACO_DANCE, GifCategory.ANIMALS_FOOD, "taco мексика"),
    NovaGifPreset("gif_ramen", "🍜", "Рамен", 0xFFE11D48, GifAnimationPattern.RAMEN_STEAM, GifCategory.ANIMALS_FOOD, "ramen лапша"),
    NovaGifPreset("gif_berry", "🍓", "Клубничка", 0xFFDC2626, GifAnimationPattern.STRAWBERRY_POP, GifCategory.ANIMALS_FOOD, "berry ягода"),
    NovaGifPreset("gif_avocado", "🥑", "Авокадо", 0xFF16A34A, GifAnimationPattern.AVOCADO_SPIN, GifCategory.ANIMALS_FOOD, "avocado зож"),
    NovaGifPreset("gif_owl", "🦉", "Совушка", 0xFF4338CA, GifAnimationPattern.OWL_HOOT, GifCategory.ANIMALS_FOOD, "owl сова ночь"),
    NovaGifPreset("gif_shark", "🦈", "Акула!", 0xFF0369A1, GifAnimationPattern.SHARK_FIN, GifCategory.ANIMALS_FOOD, "shark море"),
    NovaGifPreset("gif_cupcake", "🧁", "Кексик", 0xFFEC4899, GifAnimationPattern.CUPCAKE_GLOW, GifCategory.ANIMALS_FOOD, "cupcake десерт"),
    NovaGifPreset("gif_chip", "💾", "Чипсет", 0xFF0F766E, GifAnimationPattern.CYBER_CHIP, GifCategory.COSMOS_TECH, "chip cpu"),
    NovaGifPreset("gif_wifi", "📶", "Ловит!", 0xFF0284C7, GifAnimationPattern.WIFI_MAX, GifCategory.COSMOS_TECH, "wifi сеть 5g"),
    NovaGifPreset("gif_quantum", "⚛️", "Квант", 0xFF6D28D9, GifAnimationPattern.QUANTUM_RING, GifCategory.COSMOS_TECH, "atom физика"),
    NovaGifPreset("gif_code", "💻", "Код летит", 0xFF047857, GifAnimationPattern.TERMINAL_CODE, GifCategory.COSMOS_TECH, "code dev"),
    NovaGifPreset("gif_vr", "🥽", "Кибер-VR", 0xFF7C3AED, GifAnimationPattern.VR_NEON, GifCategory.COSMOS_TECH, "vr мета"),
    NovaGifPreset("gif_laser", "🔦", "Лазер", 0xFFE11D48, GifAnimationPattern.LASER_GRID, GifCategory.COSMOS_TECH, "laser луч"),
    NovaGifPreset("gif_drone", "🚁", "Дрон", 0xFF1E3A8A, GifAnimationPattern.DRONE_HOVER, GifCategory.COSMOS_TECH, "drone полёт"),
    NovaGifPreset("gif_moonflag", "🌕", "На Луне", 0xFF312E81, GifAnimationPattern.MOON_FLAG, GifCategory.COSMOS_TECH, "moon луна"),
    NovaGifPreset("gif_blackhole", "🕳️", "Сингулярность", 0xFF111827, GifAnimationPattern.BLACK_HOLE, GifCategory.COSMOS_TECH, "void космос"),
    NovaGifPreset("gif_scope", "〰️", "Импульс", 0xFF0891B2, GifAnimationPattern.PULSE_OSCILLOSCOPE, GifCategory.COSMOS_TECH, "wave осциллограф"),
  )

  fun findById(id: String): NovaGifPreset? = all.firstOrNull { it.id == id }

  fun peekCachedGifFile(context: Context, preset: NovaGifPreset): File? {
    fileMemoryCache[preset.id]?.let { cached ->
      if (cached.exists() && cached.length() > 128L) return cached
    }
    val dir = File(context.cacheDir, "nova_gifs")
    val outFile = File(dir, "${preset.id}_v1.gif")
    return if (outFile.exists() && outFile.length() > 128L) {
      fileMemoryCache[preset.id] = outFile
      outFile
    } else {
      null
    }
  }

  fun clearMemoryIndex() {
    fileMemoryCache.clear()
  }

  fun enforceDiskCacheBudget(context: Context, maxBytes: Long): Long {
    val dir = File(context.cacheDir, "nova_gifs")
    if (!dir.exists()) return 0L
    val files = dir.listFiles()?.filter { it.isFile } ?: return 0L
    var total = files.sumOf { it.length() }
    if (total <= maxBytes) return 0L
    var freed = 0L
    for (file in files.sortedBy { it.lastModified() }) {
      if (total <= maxBytes) break
      val len = file.length()
      if (runCatching { file.delete() }.getOrDefault(false)) {
        total -= len
        freed += len
        val idKey = file.name.removeSuffix("_v1.gif")
        fileMemoryCache.remove(idKey)
      }
    }
    return freed
  }

  fun prewarmPopularGifs(context: Context, limit: Int = 12) {
    val safeLimit = limit.coerceIn(0, all.size)
    for (i in 0 until safeLimit) {
      val preset = all[i]
      if (peekCachedGifFile(context, preset) == null) {
        ensureGifFile(context, preset)
      }
    }
  }

  fun ensureGifFile(context: Context, preset: NovaGifPreset): File {
    peekCachedGifFile(context, preset)?.let { return it }
    val dir = File(context.cacheDir, "nova_gifs").apply { mkdirs() }
    val outFile = File(dir, "${preset.id}_v1.gif")
    if (outFile.exists() && outFile.length() > 128L) {
      fileMemoryCache[preset.id] = outFile
      return outFile
    }
    val bytes = buildPresetGifBytes(preset)
    outFile.writeBytes(bytes)
    fileMemoryCache[preset.id] = outFile
    return outFile
  }

  fun buildPresetGifBytes(preset: NovaGifPreset): ByteArray {
    val width = 72
    val height = 72
    val frameCount = 8
    val palette = intArrayOf(
      0x0F172A, // 0: deep slate
      0x1E293B, // 1: dark bg
      0x0EA5E9, // 2: cyan
      0x2563EB, // 3: royal blue
      0x7C3AED, // 4: violet
      0xEC4899, // 5: pink
      0xE11D48, // 6: crimson red
      0xF97316, // 7: orange
      0xFACC15, // 8: bright yellow
      0x22C55E, // 9: green
      0xFFFFFF, // 10: white
      0xCBD5E1, // 11: light silver
      0xFDE047, // 12: warm gold
      0xFB7185, // 13: coral
      0x38BDF8, // 14: sky glow
      0x111827, // 15: outline black
    )

    val frames = List(frameCount) { frameIdx ->
      renderFramePixels(width, height, frameIdx, frameCount, preset.pattern)
    }
    return NovaGifEncoder.encodeLoopingGif(
      width = width,
      height = height,
      paletteRgb = palette,
      frames = frames,
      delayCs = 11,
    )
  }

  private fun renderFramePixels(
    w: Int,
    h: Int,
    frame: Int,
    totalFrames: Int,
    pattern: GifAnimationPattern,
  ): ByteArray {
    val px = ByteArray(w * h)
    val phase = (frame.toDouble() / totalFrames.toDouble()) * Math.PI * 2.0

    // Base radial backdrop
    val (bgPrimary, bgAccent, glowColor) = when (pattern) {
      GifAnimationPattern.WAVE_GREETING -> Triple(3, 2, 14)
      GifAnimationPattern.CLOWN_BOUNCE -> Triple(1, 6, 8)
      GifAnimationPattern.THUMBS_DOWN_SHAKE -> Triple(0, 1, 13)
      GifAnimationPattern.FIRE_FLICKER -> Triple(1, 7, 8)
      GifAnimationPattern.PARTY_CONFETTI -> Triple(4, 5, 12)
      GifAnimationPattern.ROCKET_LAUNCH -> Triple(0, 3, 14)
      GifAnimationPattern.HEART_PULSE -> Triple(1, 6, 13)
      GifAnimationPattern.THUMBS_UP_BOUNCE -> Triple(3, 2, 12)
      GifAnimationPattern.STAR_SPIN -> Triple(4, 3, 8)
      GifAnimationPattern.LIGHTNING_STRIKE -> Triple(0, 3, 12)
      GifAnimationPattern.NEON_RAIN -> Triple(0, 2, 14)
      GifAnimationPattern.ALIEN_UFO -> Triple(0, 4, 9)
      GifAnimationPattern.COFFEE_STEAM -> Triple(1, 7, 11)
      GifAnimationPattern.TROPHY_SHINE -> Triple(1, 7, 12)
      GifAnimationPattern.GHOST_FLOAT -> Triple(4, 1, 10)
      GifAnimationPattern.MUSIC_BARS -> Triple(4, 5, 14)
      GifAnimationPattern.DIAMOND_GLINT -> Triple(3, 2, 10)
      GifAnimationPattern.COOL_SUNGLASSES -> Triple(1, 3, 8)
      GifAnimationPattern.CAT_BLINK -> Triple(1, 7, 13)
      GifAnimationPattern.PIZZA_SPIN -> Triple(1, 7, 8)
      GifAnimationPattern.GAMING_PAD -> Triple(0, 4, 2)
      GifAnimationPattern.DISCO_BALL -> Triple(0, 4, 10)
      GifAnimationPattern.CROWN_GLOW -> Triple(1, 4, 12)
      GifAnimationPattern.MONEY_WINGS -> Triple(0, 9, 12)
      GifAnimationPattern.MINDBLOWN -> Triple(1, 6, 8)
      GifAnimationPattern.CRY_LAUGH -> Triple(1, 3, 8)
      GifAnimationPattern.SHIELD_PULSE -> Triple(0, 2, 10)
      GifAnimationPattern.SUN_RAYS -> Triple(3, 7, 12)
      GifAnimationPattern.MOON_SLEEP -> Triple(0, 4, 12)
      GifAnimationPattern.CHECKMARK_POP -> Triple(0, 9, 10)
      GifAnimationPattern.HOURGLASS_SAND -> Triple(1, 7, 12)
      GifAnimationPattern.MEGAPHONE_WAVE -> Triple(1, 6, 8)
      GifAnimationPattern.GIFT_BOUNCE -> Triple(4, 5, 12)
      GifAnimationPattern.CAMERA_FLASH -> Triple(0, 1, 14)
      GifAnimationPattern.SNOWFLAKE_DRIFT -> Triple(0, 3, 10)
      GifAnimationPattern.RAINBOW_ARC -> Triple(3, 4, 10)
      GifAnimationPattern.CLAP_APPLAUSE -> Triple(0, 9, 12)
      GifAnimationPattern.THINKING_BUBBLE -> Triple(0, 4, 14)
      GifAnimationPattern.SLEEP_ZZZ -> Triple(0, 1, 14)
      GifAnimationPattern.RAGE_STEAM -> Triple(1, 6, 8)
      GifAnimationPattern.LOVE_EYES -> Triple(1, 5, 13)
      GifAnimationPattern.HUNDRED_POP -> Triple(1, 6, 10)
      GifAnimationPattern.POPCORN_POP -> Triple(1, 7, 12)
      GifAnimationPattern.ALIEN_WAVE -> Triple(0, 9, 14)
      GifAnimationPattern.DRAGON_BREATH -> Triple(0, 9, 7)
      GifAnimationPattern.METEOR_SHOWER -> Triple(0, 7, 12)
      GifAnimationPattern.MAGIC_WAND -> Triple(4, 5, 12)
      GifAnimationPattern.WAVE_OCEAN -> Triple(0, 2, 10)
      GifAnimationPattern.FLOWER_BLOOM -> Triple(4, 5, 10)
      GifAnimationPattern.MUSHROOM_BOUNCE -> Triple(1, 6, 10)
      GifAnimationPattern.BATTERY_CHARGE -> Triple(0, 9, 12)
      GifAnimationPattern.RADAR_PING -> Triple(0, 2, 14)
      GifAnimationPattern.BELL_RING -> Triple(1, 7, 12)
      GifAnimationPattern.LOCK_SECURE -> Triple(0, 2, 9)
      GifAnimationPattern.DIAMOND_RING -> Triple(3, 2, 10)
      GifAnimationPattern.CAKE_CANDLE -> Triple(4, 5, 8)
      GifAnimationPattern.PLANET_ORBIT -> Triple(0, 4, 12)
      GifAnimationPattern.HEART_BROKEN -> Triple(0, 6, 13)
      GifAnimationPattern.HANDSHAKE_BUMP -> Triple(3, 2, 12)
      GifAnimationPattern.EYE_BLINK -> Triple(0, 1, 10)
      GifAnimationPattern.SUSHI_ROLL -> Triple(1, 6, 10)
      GifAnimationPattern.AURORA_WAVE -> Triple(0, 9, 14)
      GifAnimationPattern.BUTTERFLY_FLAP -> Triple(3, 4, 14)
      GifAnimationPattern.BULLSEYE_HIT -> Triple(0, 6, 10)
      GifAnimationPattern.DICE_ROLL -> Triple(4, 2, 10)
      GifAnimationPattern.VINYL_SPIN -> Triple(0, 5, 14)
      GifAnimationPattern.KEY_GLOW -> Triple(1, 3, 12)
      GifAnimationPattern.PENGUIN_WADDLE -> Triple(0, 2, 10)
      GifAnimationPattern.DOLPHIN_JUMP -> Triple(3, 2, 14)
      GifAnimationPattern.OCTOPUS_WAVE -> Triple(4, 5, 13)
      GifAnimationPattern.BEE_BUZZ -> Triple(1, 7, 8)
      GifAnimationPattern.BURGER_STACK -> Triple(1, 7, 12)
      GifAnimationPattern.DONUT_SPIN -> Triple(4, 5, 10)
      GifAnimationPattern.ICECREAM_MELT -> Triple(3, 5, 10)
      GifAnimationPattern.GALAXY_SPIRAL -> Triple(0, 4, 14)
      GifAnimationPattern.SATELLITE_BEAM -> Triple(0, 3, 14)
      GifAnimationPattern.ROBOT_BLINK -> Triple(0, 2, 14)
      GifAnimationPattern.PANDA_MUNCh -> Triple(0, 9, 10)
      GifAnimationPattern.UNICORN_SPARK -> Triple(4, 5, 12)
      GifAnimationPattern.RACE_CAR_ZOOM -> Triple(0, 6, 12)
      GifAnimationPattern.COMPASS_SPIN -> Triple(3, 2, 12)
      GifAnimationPattern.VOLCANO_ERUPT -> Triple(1, 6, 7)
      GifAnimationPattern.CHESS_KNIGHT -> Triple(0, 4, 11)
      GifAnimationPattern.NEON_BOOM -> Triple(1, 6, 8)
      GifAnimationPattern.SKULL_LAUGH -> Triple(0, 1, 10)
      GifAnimationPattern.STONKS_ARROW -> Triple(0, 9, 12)
      GifAnimationPattern.THIS_IS_FINE -> Triple(1, 7, 8)
      GifAnimationPattern.SALUTE_RESPECT -> Triple(3, 2, 12)
      GifAnimationPattern.CLOWN_HONK -> Triple(1, 6, 8)
      GifAnimationPattern.CRINGE_FACE -> Triple(0, 1, 8)
      GifAnimationPattern.PEPE_RAIN -> Triple(0, 9, 14)
      GifAnimationPattern.SUS_GLASS -> Triple(0, 4, 14)
      GifAnimationPattern.CHAD_SPARK -> Triple(0, 1, 12)
      GifAnimationPattern.BRAIN_GLOW -> Triple(4, 5, 14)
      GifAnimationPattern.PIXEL_SWORD -> Triple(1, 6, 10)
      GifAnimationPattern.PIXEL_HEART_UP -> Triple(1, 5, 10)
      GifAnimationPattern.TROPHY_GOLD -> Triple(1, 7, 12)
      GifAnimationPattern.BOW_ARROW -> Triple(0, 9, 12)
      GifAnimationPattern.JOYSTICK_COMBO -> Triple(0, 4, 14)
      GifAnimationPattern.FOOTBALL_GOAL -> Triple(0, 9, 10)
      GifAnimationPattern.BASKETBALL_DUNK -> Triple(1, 7, 8)
      GifAnimationPattern.MEDAL_GG -> Triple(3, 2, 12)
      GifAnimationPattern.ARCADE_COIN -> Triple(1, 7, 12)
      GifAnimationPattern.SHIELD_BLOCK -> Triple(0, 2, 14)
      GifAnimationPattern.FOX_WINK -> Triple(1, 7, 10)
      GifAnimationPattern.DOG_BARK -> Triple(1, 7, 12)
      GifAnimationPattern.FROG_HOP -> Triple(0, 9, 12)
      GifAnimationPattern.TACO_DANCE -> Triple(1, 7, 9)
      GifAnimationPattern.RAMEN_STEAM -> Triple(1, 6, 10)
      GifAnimationPattern.STRAWBERRY_POP -> Triple(1, 6, 9)
      GifAnimationPattern.AVOCADO_SPIN -> Triple(0, 9, 8)
      GifAnimationPattern.OWL_HOOT -> Triple(0, 4, 12)
      GifAnimationPattern.SHARK_FIN -> Triple(3, 2, 10)
      GifAnimationPattern.CUPCAKE_GLOW -> Triple(4, 5, 10)
      GifAnimationPattern.CYBER_CHIP -> Triple(0, 2, 9)
      GifAnimationPattern.WIFI_MAX -> Triple(0, 3, 14)
      GifAnimationPattern.QUANTUM_RING -> Triple(4, 2, 14)
      GifAnimationPattern.TERMINAL_CODE -> Triple(0, 9, 14)
      GifAnimationPattern.VR_NEON -> Triple(4, 5, 14)
      GifAnimationPattern.LASER_GRID -> Triple(0, 6, 13)
      GifAnimationPattern.DRONE_HOVER -> Triple(0, 3, 14)
      GifAnimationPattern.MOON_FLAG -> Triple(0, 4, 10)
      GifAnimationPattern.BLACK_HOLE -> Triple(0, 4, 5)
      GifAnimationPattern.PULSE_OSCILLOSCOPE -> Triple(0, 2, 9)
    }

    val cx = w / 2.0
    val cy = h / 2.0
    val pulse = 24.0 + 4.0 * sin(phase)
    val accentSq = (pulse * 0.65) * (pulse * 0.65)
    val primarySq = pulse * pulse
    val distSqArr = radialDistSq72
    val bgAccB = bgAccent.toByte()
    val bgPriB = bgPrimary.toByte()
    for (idx in 0 until w * h) {
      val dSq = distSqArr[idx]
      if (dSq < accentSq) {
        px[idx] = bgAccB
      } else if (dSq < primarySq) {
        px[idx] = bgPriB
      }
    }

    fun setPx(x: Int, y: Int, colorIdx: Int) {
      if (x in 0 until w && y in 0 until h) {
        px[y * w + x] = colorIdx.toByte()
      }
    }

    fun fillCircle(cx0: Double, cy0: Double, r: Double, colorIdx: Int) {
      val minX = (cx0 - r - 1).toInt().coerceAtLeast(0)
      val maxX = (cx0 + r + 1).toInt().coerceAtMost(w - 1)
      val minY = (cy0 - r - 1).toInt().coerceAtLeast(0)
      val maxY = (cy0 + r + 1).toInt().coerceAtMost(h - 1)
      val rSq = r * r
      val cByte = colorIdx.toByte()
      for (y in minY..maxY) {
        val dy = y - cy0
        val dySq = dy * dy
        val rowOffset = y * w
        for (x in minX..maxX) {
          val dx = x - cx0
          if (dx * dx + dySq <= rSq) {
            px[rowOffset + x] = cByte
          }
        }
      }
    }

    fun fillRect(x0: Int, y0: Int, rw: Int, rh: Int, colorIdx: Int) {
      for (y in y0 until (y0 + rh)) {
        for (x in x0 until (x0 + rw)) {
          setPx(x, y, colorIdx)
        }
      }
    }

    when (pattern) {
      GifAnimationPattern.WAVE_GREETING -> {
        val tilt = sin(phase) * 5.0
        fillCircle(cx + tilt * 0.4, cy + 2.0, 15.0, 8)
        fillCircle(cx - 8.0 + tilt, cy - 11.0, 4.0, 12)
        fillCircle(cx - 2.0 + tilt, cy - 14.0, 4.0, 12)
        fillCircle(cx + 5.0 + tilt, cy - 13.0, 4.0, 12)
        fillCircle(cx + 11.0 + tilt, cy - 9.0, 3.8, 12)
        fillCircle(cx - 22.0, cy - 18.0 + sin(phase) * 3.0, 2.2, 10)
        fillCircle(cx + 22.0, cy - 16.0 - sin(phase) * 3.0, 2.5, 14)
      }

      GifAnimationPattern.CLOWN_BOUNCE -> {
        val bounceY = sin(phase) * 4.5
        val centerY = cy + bounceY
        fillCircle(cx - 17.0, centerY - 6.0, 7.0, 2)
        fillCircle(cx - 15.0, centerY - 12.0, 6.0, 8)
        fillCircle(cx + 17.0, centerY - 6.0, 7.0, 4)
        fillCircle(cx + 15.0, centerY - 12.0, 6.0, 9)
        fillCircle(cx, centerY, 16.0, 10)
        fillCircle(cx - 6.0, centerY - 5.0, 2.8, 15)
        fillCircle(cx + 6.0, centerY - 5.0, 2.8, 15)
        fillCircle(cx - 6.8, centerY - 5.8, 1.0, 10)
        fillCircle(cx + 5.2, centerY - 5.8, 1.0, 10)
        fillCircle(cx, centerY + 1.0, 4.6, 6)
        fillCircle(cx - 1.5, centerY - 0.5, 1.3, 10)
        for (x in -9..9) {
          val smileY = (centerY + 9.0 - (x * x) * 0.045).toInt()
          fillCircle(cx + x, smileY.toDouble(), 1.8, 6)
        }
      }

      GifAnimationPattern.THUMBS_DOWN_SHAKE -> {
        val shiftX = sin(phase * 2.0) * 3.5
        val downShiftY = cos(phase) * 3.0
        val hx = (cx + shiftX).toInt()
        val hy = (cy + downShiftY).toInt()
        fillRect(hx + 10, hy - 14, 10, 18, 3)
        fillCircle(hx - 2.0, hy - 5.0, 12.0, 8)
        for (i in 0..2) {
          fillCircle(hx - 12.0, hy - 11.0 + i * 5.2, 3.2, 12)
        }
        fillCircle(hx - 4.0, hy + 11.0, 4.2, 8)
        fillCircle(hx - 5.0, hy + 17.0, 3.8, 12)
        fillCircle(cx - 22.0, cy - 18.0, 2.5, 6)
        fillCircle(cx + 22.0, cy + 18.0, 2.5, 6)
      }

      GifAnimationPattern.FIRE_FLICKER -> {
        val flicker = sin(phase * 2.0) * 3.5
        for (y in -18..18) {
          val radius = ((18 - y) * 0.45 + 6.0 * cos(y * 0.14)).coerceAtLeast(1.0)
          val offset = sin(phase + y * 0.2) * 2.2
          fillCircle(cx + offset, cy + y.toDouble() + 2.0, radius, 7)
        }
        for (y in -8..14) {
          val radius = ((14 - y) * 0.34).coerceAtLeast(1.0)
          fillCircle(cx + flicker * 0.5, cy + y.toDouble() + 4.0, radius, 8)
        }
        val sparkY = (cy - 18.0 - (frame * 3) % 14)
        fillCircle(cx - 8.0 + flicker, sparkY, 2.0, 12)
        fillCircle(cx + 10.0 - flicker, sparkY + 5.0, 1.8, 10)
      }

      GifAnimationPattern.PARTY_CONFETTI -> {
        val colors = intArrayOf(8, 5, 2, 9, 6, 10)
        for (i in 0 until 14) {
          val angle = (i * 0.45) + phase * 0.35
          val radius = 10.0 + ((i * 5 + frame * 3) % 24)
          val px0 = cx + cos(angle) * radius
          val py0 = cy + sin(angle) * radius
          fillCircle(px0, py0, 2.6, colors[i % colors.size])
        }
        for (step in 0..16) {
          val bx = cx - 12.0 + step * 0.9
          val by = cy + 14.0 - step * 0.9
          fillCircle(bx, by, (1.5 + step * 0.45), if (step % 4 < 2) 8 else 5)
        }
      }

      GifAnimationPattern.ROCKET_LAUNCH -> {
        val dy = -((frame.toDouble() / totalFrames.toDouble()) * 20.0) + 10.0
        val rx = cx
        val ry = cy + dy
        fillCircle(rx, ry + 17.0, 5.5 + (frame % 2) * 2.0, 7)
        fillCircle(rx, ry + 15.0, 3.2, 8)
        fillCircle(rx - 9.0, ry + 9.0, 4.5, 6)
        fillCircle(rx + 9.0, ry + 9.0, 4.5, 6)
        for (s in -14..10) {
          val r = if (s < -4) (14 + s) * 0.72 else 7.2
          fillCircle(rx, ry + s, r.coerceAtLeast(1.5), 10)
        }
        fillCircle(rx, ry - 12.0, 4.2, 6)
        fillCircle(rx, ry - 2.0, 3.4, 2)
        for (i in 0 until 6) {
          val sx = 10.0 + (i * 11) % (w - 20)
          val sy = ((i * 17 + frame * 7) % h).toDouble()
          fillCircle(sx, sy, 1.5, 11)
        }
      }

      GifAnimationPattern.HEART_PULSE -> {
        val scale = 1.0 + 0.16 * abs(sin(phase))
        fillCircle(cx - 8.0 * scale, cy - 5.0 * scale, 9.5 * scale, 6)
        fillCircle(cx + 8.0 * scale, cy - 5.0 * scale, 9.5 * scale, 6)
        for (s in 0..16) {
          val r = ((16 - s) * 0.95) * scale
          fillCircle(cx, cy - 1.0 + s * 1.05 * scale, r.coerceAtLeast(1.5), 6)
        }
        fillCircle(cx - 9.0 * scale, cy - 8.0 * scale, 2.4, 13)
        fillCircle(cx - 20.0, cy - 18.0 + sin(phase) * 3.0, 2.0, 10)
        fillCircle(cx + 21.0, cy + 16.0 - sin(phase) * 3.0, 2.0, 5)
      }

      GifAnimationPattern.THUMBS_UP_BOUNCE -> {
        val bounce = sin(phase) * 3.5
        val hy = (cy + bounce).toInt()
        fillRect(cx.toInt() - 20, hy - 2, 9, 18, 3)
        fillCircle(cx + 2.0, hy + 4.0, 11.5, 8)
        for (i in 0..2) {
          fillCircle(cx + 12.0, hy - 2.0 + i * 5.0, 3.0, 12)
        }
        fillCircle(cx + 1.0, hy - 11.0, 4.2, 8)
        fillCircle(cx + 2.0, hy - 17.0, 3.8, 12)
        fillCircle(cx + 20.0, cy - 18.0, 2.4, 9)
      }

      GifAnimationPattern.STAR_SPIN -> {
        val rot = phase * 0.5
        fillCircle(cx, cy, 8.0 + 2.0 * sin(phase), 12)
        for (i in 0 until 5) {
          val a = rot + i * (Math.PI * 2.0 / 5.0)
          for (step in 1..6) {
            val dist = step * 3.4
            fillCircle(cx + cos(a) * dist, cy + sin(a) * dist, (4.2 - step * 0.45).coerceAtLeast(1.2), 8)
          }
        }
        fillCircle(cx - 3.0, cy - 3.0, 2.0, 10)
      }

      GifAnimationPattern.LIGHTNING_STRIKE -> {
        val glow = if (frame % 2 == 0) 12 else 8
        for (s in -18..0) {
          val x0 = cx + 4.0 - (s + 18) * 0.55
          fillCircle(x0, cy + s, 4.2, glow)
        }
        fillRect((cx - 8).toInt(), (cy - 1).toInt(), 18, 6, 10)
        for (s in 0..18) {
          val x0 = cx + 6.0 - s * 0.55
          fillCircle(x0, cy + s, 4.0, glow)
        }
        fillCircle(cx - 20.0, cy - 14.0, 2.2, 14)
        fillCircle(cx + 20.0, cy + 14.0, 2.2, 14)
      }

      GifAnimationPattern.NEON_RAIN -> {
        fillCircle(cx - 10.0, cy - 12.0, 9.0, 11)
        fillCircle(cx + 2.0, cy - 14.0, 11.0, 10)
        fillCircle(cx + 12.0, cy - 11.0, 8.0, 11)
        for (drop in 0 until 5) {
          val dx = cx - 16.0 + drop * 8.0
          val dy = cy + ((drop * 6 + frame * 5) % 24).toDouble()
          fillRect(dx.toInt(), dy.toInt(), 2, 6, if (drop % 2 == 0) 14 else 2)
        }
      }

      GifAnimationPattern.ALIEN_UFO -> {
        val hover = sin(phase) * 3.5
        val ux = cx + cos(phase) * 4.0
        val uy = cy - 4.0 + hover
        // Tractor beam
        if (frame % 2 == 0) {
          for (s in 6..22) {
            fillCircle(ux, uy + s, s * 0.45, 9)
          }
        }
        // Dome
        fillCircle(ux, uy - 5.0, 9.0, 14)
        // Disc
        for (ox in -16..16 step 2) {
          fillCircle(ux + ox, uy + 1.0, 4.8, 11)
        }
        fillCircle(ux - 9.0, uy + 1.0, 2.2, 8)
        fillCircle(ux, uy + 2.0, 2.2, 5)
        fillCircle(ux + 9.0, uy + 1.0, 2.2, 8)
      }

      GifAnimationPattern.COFFEE_STEAM -> {
        // Cup
        fillRect((cx - 12).toInt(), (cy + 2).toInt(), 22, 18, 10)
        fillRect((cx - 10).toInt(), (cy + 4).toInt(), 18, 4, 7)
        fillCircle(cx + 13.0, cy + 10.0, 5.0, 10)
        fillCircle(cx + 13.0, cy + 10.0, 2.5, 1)
        // Rising wavy steam
        for (i in 0..2) {
          val sx = cx - 7.0 + i * 7.0 + sin(phase + i) * 2.5
          val sy = cy - 4.0 - ((frame * 3 + i * 4) % 16)
          fillCircle(sx, sy, 2.5, 11)
        }
      }

      GifAnimationPattern.TROPHY_SHINE -> {
        val gleam = if (frame % 2 == 0) 12 else 8
        fillCircle(cx - 13.0, cy - 6.0, 5.0, gleam)
        fillCircle(cx + 13.0, cy - 6.0, 5.0, gleam)
        fillCircle(cx - 13.0, cy - 6.0, 2.5, 1)
        fillCircle(cx + 13.0, cy - 6.0, 2.5, 1)
        fillRect((cx - 11).toInt(), (cy - 14).toInt(), 22, 16, gleam)
        fillCircle(cx, cy + 1.0, 10.0, gleam)
        fillRect((cx - 3).toInt(), (cy + 8).toInt(), 6, 9, 7)
        fillRect((cx - 10).toInt(), (cy + 16).toInt(), 20, 5, 7)
        fillCircle(cx - 5.0 + (frame % 4) * 3.0, cy - 8.0, 2.2, 10)
      }

      GifAnimationPattern.GHOST_FLOAT -> {
        val floatY = sin(phase) * 4.5
        val gy = cy + floatY
        fillCircle(cx, gy - 4.0, 14.0, 10)
        fillRect((cx - 14).toInt(), (gy - 4).toInt(), 28, 16, 10)
        for (i in -1..1) {
          fillCircle(cx + i * 9.0, gy + 12.0, 4.8, 10)
        }
        fillCircle(cx - 5.0, gy - 5.0, 3.0, 15)
        fillCircle(cx + 5.0, gy - 5.0, 3.0, 15)
        fillCircle(cx, gy + 3.0, 3.2, 5)
      }

      GifAnimationPattern.MUSIC_BARS -> {
        val barColors = intArrayOf(2, 5, 8, 9, 14)
        for (i in 0 until 5) {
          val height = (10.0 + 18.0 * abs(sin(phase + i * 0.9))).toInt()
          val bx = (cx - 18 + i * 8).toInt()
          val by = (cy + 16 - height).toInt()
          fillRect(bx, by, 6, height, barColors[i % barColors.size])
        }
        fillCircle(cx - 14.0, cy - 16.0 + sin(phase) * 3.0, 2.6, 10)
        fillCircle(cx + 14.0, cy - 18.0 - sin(phase) * 3.0, 2.6, 12)
      }

      GifAnimationPattern.DIAMOND_GLINT -> {
        val glint = if (frame % 2 == 0) 14 else 10
        fillRect((cx - 10).toInt(), (cy - 14).toInt(), 20, 6, 2)
        for (s in 0..18) {
          val halfW = (18 - s).coerceAtLeast(1)
          fillRect((cx - halfW).toInt(), (cy - 8 + s).toInt(), halfW * 2, 2, if (s % 4 == 0) 14 else 2)
        }
        fillCircle(cx - 5.0 + (frame % 3) * 4.0, cy - 8.0, 2.5, glint)
        fillCircle(cx + 16.0, cy - 14.0, 2.2, 10)
      }

      GifAnimationPattern.COOL_SUNGLASSES -> {
        val bob = sin(phase) * 2.5
        val fy = cy + bob
        fillCircle(cx, fy, 16.0, 8)
        // Glasses frames
        fillRect((cx - 14).toInt(), (fy - 6).toInt(), 12, 8, 15)
        fillRect((cx + 2).toInt(), (fy - 6).toInt(), 12, 8, 15)
        fillRect((cx - 2).toInt(), (fy - 4).toInt(), 4, 3, 15)
        // Glint
        val glintShift = (frame % 4) * 2
        fillRect((cx - 11 + glintShift).toInt(), (fy - 4).toInt(), 3, 2, 10)
        fillRect((cx + 5 + glintShift).toInt(), (fy - 4).toInt(), 3, 2, 10)
        // Smirk
        for (x in -6..7) {
          val sy = (fy + 8.0 - (x * 0.18)).toInt()
          fillCircle(cx + x, sy.toDouble(), 1.5, 15)
        }
      }

      GifAnimationPattern.CAT_BLINK -> {
        val bob = sin(phase) * 2.0
        val cy0 = cy + bob + 2.0
        // Ears
        for (i in 0..8) {
          fillRect((cx - 15 + i * 0.4).toInt(), (cy0 - 16 + i).toInt(), (9 - i).coerceAtLeast(1), 2, 7)
          fillRect((cx + 7).toInt(), (cy0 - 16 + i).toInt(), (9 - i).coerceAtLeast(1), 2, 7)
        }
        fillCircle(cx, cy0, 14.5, 8)
        // Blinking eyes
        if (frame % 4 == 3) {
          fillRect((cx - 8).toInt(), (cy0 - 3).toInt(), 5, 2, 15)
          fillRect((cx + 3).toInt(), (cy0 - 3).toInt(), 5, 2, 15)
        } else {
          fillCircle(cx - 5.5, cy0 - 3.0, 2.4, 9)
          fillCircle(cx + 5.5, cy0 - 3.0, 2.4, 9)
          fillCircle(cx - 5.5, cy0 - 3.0, 1.0, 15)
          fillCircle(cx + 5.5, cy0 - 3.0, 1.0, 15)
        }
        fillCircle(cx, cy0 + 2.0, 2.0, 13)
        fillRect((cx - 16).toInt(), (cy0 + 1).toInt(), 6, 1, 15)
        fillRect((cx + 10).toInt(), (cy0 + 1).toInt(), 6, 1, 15)
      }

      GifAnimationPattern.PIZZA_SPIN -> {
        val rot = phase * 0.5
        val r = 17.0
        for (aStep in 0..10) {
          val a = rot - 0.55 + aStep * 0.11
          for (d in 1..17) {
            val col = when {
              d > 14 -> 7
              else -> 12
            }
            fillCircle(cx + cos(a) * d, cy + sin(a) * d, 1.8, col)
          }
        }
        fillCircle(cx + cos(rot) * 8.0, cy + sin(rot) * 8.0, 2.5, 6)
        fillCircle(cx + cos(rot + 0.3) * 11.0, cy + sin(rot + 0.3) * 11.0, 2.2, 6)
        fillCircle(cx + cos(rot - 0.3) * 6.0, cy + sin(rot - 0.3) * 6.0, 1.6, 9)
      }

      GifAnimationPattern.GAMING_PAD -> {
        val tilt = sin(phase) * 2.5
        val gy = cy + tilt
        fillCircle(cx - 12.0, gy + 4.0, 9.0, 1)
        fillCircle(cx + 12.0, gy + 4.0, 9.0, 1)
        fillRect((cx - 12).toInt(), (gy - 6).toInt(), 24, 14, 11)
        fillRect((cx - 10).toInt(), (gy - 2).toInt(), 6, 2, 15)
        fillRect((cx - 8).toInt(), (gy - 4).toInt(), 2, 6, 15)
        fillCircle(cx + 8.0, gy - 2.0, 2.0, if (frame % 2 == 0) 2 else 9)
        fillCircle(cx + 12.0, gy + 1.0, 2.0, if (frame % 2 == 0) 5 else 8)
      }

      GifAnimationPattern.DISCO_BALL -> {
        fillRect((cx - 1).toInt(), 4, 2, 16, 11)
        fillCircle(cx, cy + 2.0, 15.0, 11)
        val shift = frame % 3
        for (y in -12..12 step 4) {
          for (x in -12..12 step 4) {
            if (x * x + y * y < 144) {
              val col = when ((x + y + shift) % 3) {
                0 -> 10
                1 -> 14
                else -> 5
              }
              fillRect((cx + x).toInt(), (cy + 2 + y).toInt(), 3, 3, col)
            }
          }
        }
        val rayA = phase
        for (i in 0 until 6) {
          val a = rayA + i * (Math.PI / 3.0)
          fillCircle(cx + cos(a) * 23.0, cy + 2.0 + sin(a) * 23.0, 2.0, if (i % 2 == 0) 12 else 14)
        }
      }

      GifAnimationPattern.CROWN_GLOW -> {
        val hover = sin(phase) * 2.5
        val base = (cy + 10.0 + hover).toInt()
        fillRect((cx - 16).toInt(), base - 6, 32, 10, 12)
        for (px0 in listOf(-13, 0, 13)) {
          val peak = if (px0 == 0) 18 else 14
          for (s in 0..peak) {
            fillCircle(cx + px0, (base - 6 - s).toDouble(), (4.2 - s * 0.16).coerceAtLeast(1.5), 8)
          }
          fillCircle(cx + px0, (base - 6 - peak).toDouble(), 2.8, if (frame % 2 == 0) 6 else 14)
        }
        fillCircle(cx, base - 1.0, 2.8, 2)
      }

      GifAnimationPattern.MONEY_WINGS -> {
        val flap = sin(phase * 2.0) * 5.0
        fillCircle(cx - 16.0, cy - 2.0 + flap, 6.0, 10)
        fillCircle(cx + 16.0, cy - 2.0 + flap, 6.0, 10)
        fillRect((cx - 12).toInt(), (cy - 7).toInt(), 24, 14, 9)
        fillRect((cx - 9).toInt(), (cy - 4).toInt(), 18, 8, 12)
        fillCircle(cx, cy, 3.0, 9)
        fillCircle(cx, cy - 17.0 + sin(phase) * 3.0, 2.0, 12)
      }

      GifAnimationPattern.MINDBLOWN -> {
        val pulseR = 12.0 + (frame % 3) * 2.5
        fillCircle(cx, cy + 6.0, 13.0, 8)
        fillCircle(cx - 5.0, cy + 4.0, 2.2, 15)
        fillCircle(cx + 5.0, cy + 4.0, 2.2, 15)
        fillCircle(cx, cy - 10.0, pulseR, 7)
        fillCircle(cx, cy - 12.0, pulseR * 0.65, 6)
        fillCircle(cx - 12.0, cy - 16.0 - frame % 4, 2.8, 12)
        fillCircle(cx + 12.0, cy - 16.0 - frame % 4, 2.8, 12)
      }

      GifAnimationPattern.CRY_LAUGH -> {
        val tilt = sin(phase * 2.0) * 3.0
        fillCircle(cx, cy + tilt, 15.5, 8)
        fillRect((cx - 9).toInt(), (cy - 5 + tilt).toInt(), 5, 2, 15)
        fillRect((cx + 4).toInt(), (cy - 5 + tilt).toInt(), 5, 2, 15)
        fillCircle(cx - 11.0, cy + 1.0 + tilt, 3.2, 14)
        fillCircle(cx + 11.0, cy + 1.0 + tilt, 3.2, 14)
        fillRect((cx - 7).toInt(), (cy + 3 + tilt).toInt(), 14, 7, 15)
        fillRect((cx - 5).toInt(), (cy + 4 + tilt).toInt(), 10, 3, 10)
      }

      GifAnimationPattern.SHIELD_PULSE -> {
        val glow = if (frame % 2 == 0) 14 else 2
        for (y in -15..16) {
          val wSpan = if (y < 0) 14 else ((16 - y) * 14 / 16).coerceAtLeast(2)
          fillRect((cx - wSpan).toInt(), (cy + y).toInt(), wSpan * 2, 2, glow)
        }
        fillCircle(cx, cy - 1.0, 7.0, 10)
        fillCircle(cx, cy - 1.0, 4.0, 9)
      }

      GifAnimationPattern.SUN_RAYS -> {
        val rot = phase * 0.5
        fillCircle(cx, cy, 11.0, 8)
        fillCircle(cx - 3.0, cy - 3.0, 4.0, 12)
        for (i in 0 until 8) {
          val a = rot + i * (Math.PI / 4.0)
          fillCircle(cx + cos(a) * 18.0, cy + sin(a) * 18.0, 3.0, 12)
        }
      }

      GifAnimationPattern.MOON_SLEEP -> {
        val drift = sin(phase) * 2.0
        fillCircle(cx, cy + drift, 14.0, 12)
        fillCircle(cx + 6.0, cy - 3.0 + drift, 12.0, bgPrimary)
        fillCircle(cx + 14.0, cy - 12.0, 2.2, 10)
        fillCircle(cx + 18.0, cy + 2.0, 1.8, 14)
        fillCircle(cx - 16.0, cy - 14.0, 1.8, 11)
      }

      GifAnimationPattern.CHECKMARK_POP -> {
        val scale = 1.0 + 0.12 * abs(sin(phase))
        fillCircle(cx, cy, 16.0 * scale, 9)
        for (i in 0..6) {
          fillCircle(cx - 8.0 + i * 1.4, cy + 1.0 + i * 1.3, 2.4, 10)
        }
        for (i in 0..10) {
          fillCircle(cx + 0.5 + i * 1.3, cy + 8.5 - i * 1.6, 2.4, 10)
        }
      }

      GifAnimationPattern.HOURGLASS_SAND -> {
        fillRect((cx - 11).toInt(), (cy - 17).toInt(), 22, 3, 12)
        fillRect((cx - 11).toInt(), (cy + 14).toInt(), 22, 3, 12)
        for (s in -12..12) {
          val span = abs(s).coerceAtLeast(2)
          fillRect((cx - span).toInt(), (cy + s).toInt(), span * 2, 1, 14)
        }
        val sandTop = 10 - (frame % 8)
        fillRect((cx - 6).toInt(), (cy - sandTop).toInt(), 12, sandTop.coerceAtLeast(1), 8)
        val sandBot = 2 + (frame % 8)
        fillRect((cx - 7).toInt(), (cy + 14 - sandBot).toInt(), 14, sandBot, 8)
      }

      GifAnimationPattern.MEGAPHONE_WAVE -> {
        val shake = sin(phase * 2.0) * 2.0
        for (x in -14..2) {
          val h0 = ((x + 16) * 0.65).toInt().coerceAtLeast(3)
          fillRect((cx + x).toInt(), (cy - h0 + shake).toInt(), 2, h0 * 2, 10)
        }
        fillRect((cx - 10).toInt(), (cy + 4 + shake).toInt(), 5, 10, 6)
        val waveShift = (frame % 3) * 4
        fillCircle(cx + 12.0 + waveShift, cy - 6.0, 2.2, 8)
        fillCircle(cx + 15.0 + waveShift, cy, 2.4, 12)
        fillCircle(cx + 12.0 + waveShift, cy + 6.0, 2.2, 8)
      }

      GifAnimationPattern.GIFT_BOUNCE -> {
        val bounce = abs(sin(phase)) * 6.0
        val gy = cy + 4.0 - bounce
        fillRect((cx - 13).toInt(), (gy - 8).toInt(), 26, 20, 6)
        fillRect((cx - 15).toInt(), (gy - 13).toInt(), 30, 6, 5)
        fillRect((cx - 2).toInt(), (gy - 13).toInt(), 4, 25, 12)
        fillCircle(cx - 5.0, gy - 16.0, 4.0, 12)
        fillCircle(cx + 5.0, gy - 16.0, 4.0, 12)
      }

      GifAnimationPattern.CAMERA_FLASH -> {
        fillRect((cx - 16).toInt(), (cy - 9).toInt(), 32, 22, 11)
        fillRect((cx - 8).toInt(), (cy - 14).toInt(), 16, 6, 11)
        fillCircle(cx, cy + 2.0, 7.5, 0)
        fillCircle(cx, cy + 2.0, 4.2, 2)
        if (frame % 4 == 1) {
          fillCircle(cx + 12.0, cy - 14.0, 6.0, 10)
          fillCircle(cx + 12.0, cy - 14.0, 9.0, 12)
        } else {
          fillCircle(cx + 10.0, cy - 5.0, 2.0, 6)
        }
      }

      GifAnimationPattern.SNOWFLAKE_DRIFT -> {
        val driftY = (frame % 8) * 1.5
        val colors = intArrayOf(10, 14)
        fillRect((cx - 1).toInt(), (cy - 16).toInt(), 2, 32, 10)
        fillRect((cx - 16).toInt(), (cy - 1).toInt(), 32, 2, 10)
        for (i in -10..10 step 2) {
          fillCircle(cx + i, cy + i, 1.4, 14)
          fillCircle(cx + i, cy - i, 1.4, 14)
        }
        fillCircle(cx - 18.0, 10.0 + driftY * 3.0, 2.2, colors[frame % 2])
        fillCircle(cx + 18.0, 14.0 + driftY * 2.5, 2.0, colors[(frame + 1) % 2])
      }

      GifAnimationPattern.RAINBOW_ARC -> {
        val cols = intArrayOf(6, 7, 8, 9, 2, 4)
        for (band in cols.indices) {
          val r = 22.0 - band * 2.5
          val col = cols[(band + frame) % cols.size]
          for (step in 0..24) {
            val a = Math.PI + (step / 24.0) * Math.PI
            fillCircle(cx + cos(a) * r, cy + 8.0 + sin(a) * r, 1.7, col)
          }
        }
        fillCircle(cx - 15.0, cy + 10.0, 5.5, 10)
        fillCircle(cx + 15.0, cy + 10.0, 5.5, 10)
      }

      GifAnimationPattern.CLAP_APPLAUSE -> {
        val gap = abs(sin(phase * 1.5)) * 8.0
        fillCircle(cx - 5.0 - gap, cy + 2.0, 9.5, 8)
        fillCircle(cx + 5.0 + gap, cy + 2.0, 9.5, 12)
        if (gap < 2.2) {
          fillCircle(cx, cy - 14.0, 3.0, 10)
          fillCircle(cx - 10.0, cy - 12.0, 2.2, 8)
          fillCircle(cx + 10.0, cy - 12.0, 2.2, 8)
        }
      }

      GifAnimationPattern.THINKING_BUBBLE -> {
        val bob = sin(phase) * 2.0
        fillCircle(cx, cy + 2.0 + bob, 14.0, 8)
        fillCircle(cx - 5.0, cy - 1.0 + bob, 2.0, 15)
        fillCircle(cx + 5.0, cy - 1.0 + bob, 2.0, 15)
        fillRect((cx - 4).toInt(), (cy + 6 + bob).toInt(), 8, 2, 15)
        fillCircle(cx + 14.0, cy - 10.0, 2.5 + (frame % 2) * 0.6, 10)
        fillCircle(cx + 20.0, cy - 17.0, 4.2 + (frame % 3) * 0.5, 10)
      }

      GifAnimationPattern.SLEEP_ZZZ -> {
        fillCircle(cx, cy + 4.0, 14.5, 8)
        fillRect((cx - 8).toInt(), (cy + 1).toInt(), 5, 2, 15)
        fillRect((cx + 3).toInt(), (cy + 1).toInt(), 5, 2, 15)
        fillCircle(cx, cy + 9.0, 2.8, 15)
        val zRise = (frame % 4) * 3.0
        fillRect((cx + 10).toInt(), (cy - 10 - zRise).toInt(), 6, 2, 14)
        fillRect((cx + 16).toInt(), (cy - 18 - zRise).toInt(), 8, 2, 10)
      }

      GifAnimationPattern.RAGE_STEAM -> {
        val shake = sin(phase * 3.0) * 2.5
        fillCircle(cx + shake, cy + 2.0, 15.0, 6)
        fillRect((cx - 9 + shake).toInt(), (cy - 4).toInt(), 6, 2, 15)
        fillRect((cx + 3 + shake).toInt(), (cy - 4).toInt(), 6, 2, 15)
        fillRect((cx - 6 + shake).toInt(), (cy + 6).toInt(), 12, 3, 15)
        fillCircle(cx - 16.0, cy - 14.0 - (frame % 3) * 2.0, 4.0, 10)
        fillCircle(cx + 16.0, cy - 14.0 - (frame % 3) * 2.0, 4.0, 10)
      }

      GifAnimationPattern.LOVE_EYES -> {
        val pulse = 1.0 + 0.1 * abs(sin(phase))
        fillCircle(cx, cy, 15.5 * pulse, 8)
        fillCircle(cx - 5.5, cy - 3.0, 3.6, 6)
        fillCircle(cx + 5.5, cy - 3.0, 3.6, 6)
        for (x in -7..7) {
          fillCircle(cx + x, cy + 7.5 - (x * x) * 0.05, 1.8, 15)
        }
        fillCircle(cx - 18.0, cy - 14.0 + sin(phase) * 3.0, 2.2, 5)
        fillCircle(cx + 18.0, cy - 14.0 - sin(phase) * 3.0, 2.2, 5)
      }

      GifAnimationPattern.HUNDRED_POP -> {
        val s = 1.0 + 0.14 * abs(sin(phase))
        val col = if (frame % 2 == 0) 6 else 13
        fillRect((cx - 16).toInt(), (cy - 12).toInt(), 5, (20 * s).toInt().coerceAtMost(24), col)
        fillCircle(cx - 2.0, cy - 2.0, 7.0 * s, col)
        fillCircle(cx - 2.0, cy - 2.0, 3.4 * s, bgPrimary)
        fillCircle(cx + 13.0, cy - 2.0, 7.0 * s, col)
        fillCircle(cx + 13.0, cy - 2.0, 3.4 * s, bgPrimary)
        fillRect((cx - 15).toInt(), (cy + 13).toInt(), 30, 3, 10)
      }

      GifAnimationPattern.POPCORN_POP -> {
        for (i in -2..2) {
          val hop = abs(sin(phase + i)) * 5.0
          fillCircle(cx + i * 5.0, cy - 8.0 - hop, 4.2, if (i % 2 == 0) 10 else 12)
        }
        fillRect((cx - 12).toInt(), (cy - 2).toInt(), 24, 20, 6)
        fillRect((cx - 7).toInt(), (cy - 2).toInt(), 4, 20, 10)
        fillRect((cx + 3).toInt(), (cy - 2).toInt(), 4, 20, 10)
      }

      GifAnimationPattern.ALIEN_WAVE -> {
        val bob = sin(phase) * 2.5
        fillCircle(cx, cy - 3.0 + bob, 14.0, 9)
        fillCircle(cx, cy + 7.0 + bob, 8.0, 9)
        fillCircle(cx - 6.0, cy - 3.0 + bob, 4.0, 15)
        fillCircle(cx + 6.0, cy - 3.0 + bob, 4.0, 15)
        fillCircle(cx - 6.5, cy - 4.0 + bob, 1.2, 10)
        fillCircle(cx + 5.5, cy - 4.0 + bob, 1.2, 10)
        fillCircle(cx + 18.0, cy + 2.0 + sin(phase * 2.0) * 5.0, 3.5, 9)
      }

      GifAnimationPattern.DRAGON_BREATH -> {
        fillCircle(cx - 8.0, cy, 12.0, 9)
        fillCircle(cx - 12.0, cy - 12.0, 4.0, 12)
        fillCircle(cx - 4.0, cy - 12.0, 4.0, 12)
        fillCircle(cx - 5.0, cy - 3.0, 2.5, 8)
        val burst = 8.0 + (frame % 4) * 4.0
        fillCircle(cx + 8.0, cy + 2.0, 5.5, 7)
        fillCircle(cx + 14.0, cy + sin(phase) * 3.0, burst * 0.45, 8)
        fillCircle(cx + 20.0, cy - sin(phase) * 2.0, 3.2, 6)
      }

      GifAnimationPattern.METEOR_SHOWER -> {
        val shift = (frame % 4) * 4.0
        for (i in 0 until 3) {
          val mx = cx + 12.0 - i * 11.0 - shift
          val my = cy - 12.0 + i * 9.0 + shift
          fillCircle(mx, my, 4.5, 7)
          fillCircle(mx + 5.0, my - 5.0, 3.0, 8)
          fillCircle(mx + 9.0, my - 9.0, 1.8, 12)
        }
      }

      GifAnimationPattern.MAGIC_WAND -> {
        for (s in -12..12) {
          fillCircle(cx - s * 0.8, cy + s * 0.8, 2.2, if (s < -6) 10 else 15)
        }
        val r = 6.0 + (frame % 3) * 3.5
        fillCircle(cx + 11.0, cy - 11.0, 3.5, 12)
        fillCircle(cx + 11.0 + cos(phase) * r, cy - 11.0 + sin(phase) * r, 2.0, 10)
        fillCircle(cx + 11.0 - cos(phase) * r, cy - 11.0 - sin(phase) * r, 2.0, 14)
      }

      GifAnimationPattern.WAVE_OCEAN -> {
        for (x in -22..22) {
          val wy = cy + 6.0 + sin(phase + x * 0.22) * 5.0
          fillRect((cx + x).toInt(), wy.toInt(), 2, 16, 2)
          fillCircle(cx + x.toDouble(), wy, 2.0, 14)
        }
        fillCircle(cx + sin(phase) * 6.0, cy - 4.0, 2.4, 10)
      }

      GifAnimationPattern.FLOWER_BLOOM -> {
        val spread = 9.0 + 2.5 * sin(phase)
        for (i in 0 until 6) {
          val a = i * (Math.PI / 3.0) + phase * 0.25
          fillCircle(cx + cos(a) * spread, cy + sin(a) * spread, 6.0, 5)
        }
        fillCircle(cx, cy, 6.2, 8)
      }

      GifAnimationPattern.MUSHROOM_BOUNCE -> {
        val hop = abs(sin(phase)) * 5.0
        val my = cy - hop
        fillRect((cx - 6).toInt(), (my + 2).toInt(), 12, 14, 10)
        fillCircle(cx, my - 2.0, 15.0, 6)
        fillCircle(cx - 6.0, my - 6.0, 3.5, 10)
        fillCircle(cx + 6.0, my - 4.0, 3.0, 10)
        fillCircle(cx, my - 10.0, 2.8, 10)
      }

      GifAnimationPattern.BATTERY_CHARGE -> {
        fillRect((cx - 12).toInt(), (cy - 14).toInt(), 24, 30, 11)
        fillRect((cx - 5).toInt(), (cy - 19).toInt(), 10, 5, 11)
        fillRect((cx - 9).toInt(), (cy - 11).toInt(), 18, 24, 0)
        val level = (frame % 4) + 1
        for (b in 0 until level) {
          fillRect((cx - 7).toInt(), (cy + 7 - b * 5).toInt(), 14, 4, if (level >= 3) 9 else 8)
        }
      }

      GifAnimationPattern.RADAR_PING -> {
        val ring = 6.0 + (frame % 4) * 5.0
        for (aStep in 0 until 24) {
          val a = aStep * (Math.PI * 2.0 / 24.0)
          fillCircle(cx + cos(a) * ring, cy + sin(a) * ring, 1.6, 14)
        }
        fillCircle(cx, cy, 4.5, 10)
        fillCircle(cx + cos(phase) * 14.0, cy + sin(phase) * 14.0, 2.2, 9)
      }

      GifAnimationPattern.BELL_RING -> {
        val swing = sin(phase * 2.0) * 4.0
        fillCircle(cx + swing, cy - 2.0, 12.0, 8)
        fillRect((cx - 14 + swing).toInt(), (cy - 1).toInt(), 28, 11, 12)
        fillCircle(cx + swing * 1.4, cy + 13.0, 4.0, 7)
        fillCircle(cx - 18.0, cy - 10.0, 2.0, 10)
        fillCircle(cx + 18.0, cy - 10.0, 2.0, 10)
      }

      GifAnimationPattern.LOCK_SECURE -> {
        val pulse = if (frame % 2 == 0) 9 else 14
        for (aStep in 0..16) {
          val a = Math.PI + (aStep / 16.0) * Math.PI
          fillCircle(cx + cos(a) * 9.0, cy - 4.0 + sin(a) * 10.0, 2.2, 11)
        }
        fillRect((cx - 13).toInt(), (cy - 3).toInt(), 26, 20, pulse)
        fillCircle(cx, cy + 6.0, 3.2, 0)
      }

      GifAnimationPattern.DIAMOND_RING -> {
        for (aStep in 0 until 24) {
          val a = aStep * (Math.PI * 2.0 / 24.0)
          fillCircle(cx + cos(a) * 12.0, cy + 5.0 + sin(a) * 12.0, 2.2, 12)
        }
        fillCircle(cx, cy - 9.0, 7.0, if (frame % 2 == 0) 14 else 10)
        fillCircle(cx + 11.0, cy - 16.0, 2.2, 10)
      }

      GifAnimationPattern.CAKE_CANDLE -> {
        fillRect((cx - 14).toInt(), (cy - 1).toInt(), 28, 18, 5)
        fillRect((cx - 14).toInt(), (cy - 2).toInt(), 28, 5, 10)
        fillRect((cx - 2).toInt(), (cy - 12).toInt(), 4, 10, 14)
        fillCircle(cx + sin(phase * 2.0) * 1.5, cy - 16.0, 3.5, if (frame % 2 == 0) 8 else 7)
      }

      GifAnimationPattern.PLANET_ORBIT -> {
        fillCircle(cx, cy, 11.5, 7)
        for (step in -18..18) {
          val rx = cx + step * 1.1
          val ry = cy + sin(step * 0.14 + phase * 0.3) * 4.5
          fillCircle(rx, ry, 1.8, 12)
        }
        fillCircle(cx + cos(phase) * 20.0, cy + sin(phase) * 8.0, 2.6, 14)
      }

      GifAnimationPattern.HEART_BROKEN -> {
        val gap = 1.5 + abs(sin(phase)) * 3.0
        fillCircle(cx - 7.0 - gap, cy - 3.0, 9.0, 6)
        fillCircle(cx + 7.0 + gap, cy - 3.0, 9.0, 6)
        for (s in 0..12) {
          val r = ((12 - s) * 0.7).coerceAtLeast(1.5)
          fillCircle(cx - gap, cy + s.toDouble(), r, 6)
          fillCircle(cx + gap, cy + s.toDouble(), r, 6)
        }
      }

      GifAnimationPattern.HANDSHAKE_BUMP -> {
        val bump = abs(sin(phase)) * 5.0
        fillCircle(cx - 10.0 + bump, cy, 9.0, 8)
        fillCircle(cx + 10.0 - bump, cy, 9.0, 12)
        if (bump > 3.5) {
          fillCircle(cx, cy - 14.0, 2.5, 10)
          fillCircle(cx, cy + 14.0, 2.5, 14)
        }
      }

      GifAnimationPattern.EYE_BLINK -> {
        fillCircle(cx - 9.0, cy, 8.5, 10)
        fillCircle(cx + 9.0, cy, 8.5, 10)
        val lookX = sin(phase) * 3.2
        fillCircle(cx - 9.0 + lookX, cy, 4.0, 15)
        fillCircle(cx + 9.0 + lookX, cy, 4.0, 15)
        fillCircle(cx - 10.0 + lookX, cy - 1.5, 1.2, 10)
        fillCircle(cx + 8.0 + lookX, cy - 1.5, 1.2, 10)
      }

      GifAnimationPattern.SUSHI_ROLL -> {
        val bob = sin(phase) * 3.0
        fillCircle(cx, cy + bob, 15.0, 15)
        fillCircle(cx, cy + bob, 12.5, 10)
        fillCircle(cx, cy + bob, 5.5, 7)
        fillCircle(cx - 3.0, cy - 2.0 + bob, 2.0, 9)
      }

      GifAnimationPattern.AURORA_WAVE -> {
        val cols = intArrayOf(9, 2, 14, 4, 5)
        for (x in -24..24) {
          val wy = cy - 4.0 + sin(phase + x * 0.18) * 7.0
          val col = cols[((x + 24) / 10 + frame) % cols.size]
          fillRect((cx + x).toInt(), wy.toInt(), 2, 14, col)
        }
      }

      GifAnimationPattern.BUTTERFLY_FLAP -> {
        val wingW = 7.0 + abs(sin(phase * 1.5)) * 6.0
        fillCircle(cx - wingW, cy - 4.0, 7.5, 14)
        fillCircle(cx + wingW, cy - 4.0, 7.5, 14)
        fillCircle(cx - wingW * 0.8, cy + 7.0, 5.5, 5)
        fillCircle(cx + wingW * 0.8, cy + 7.0, 5.5, 5)
        fillRect((cx - 2).toInt(), (cy - 10).toInt(), 4, 20, 15)
      }

      GifAnimationPattern.BULLSEYE_HIT -> {
        fillCircle(cx, cy, 17.0, 10)
        fillCircle(cx, cy, 13.0, 6)
        fillCircle(cx, cy, 9.0, 10)
        fillCircle(cx, cy, 5.0, 6)
        val hitShift = ((totalFrames - 1 - (frame % 4)) * 3).toDouble()
        fillCircle(cx + hitShift, cy - hitShift, 2.2, 12)
        if (frame % 4 == 3) fillCircle(cx, cy, 3.0, 8)
      }

      GifAnimationPattern.DICE_ROLL -> {
        val tilt = sin(phase) * 3.0
        fillRect((cx - 13).toInt(), (cy - 13 + tilt).toInt(), 26, 26, 10)
        val dots = (frame % 4)
        fillCircle(cx, cy + tilt, 2.5, 15)
        if (dots >= 1) {
          fillCircle(cx - 7.0, cy - 7.0 + tilt, 2.2, 6)
          fillCircle(cx + 7.0, cy + 7.0 + tilt, 2.2, 6)
        }
        if (dots >= 2) {
          fillCircle(cx + 7.0, cy - 7.0 + tilt, 2.2, 15)
          fillCircle(cx - 7.0, cy + 7.0 + tilt, 2.2, 15)
        }
      }

      GifAnimationPattern.VINYL_SPIN -> {
        fillCircle(cx, cy, 17.0, 15)
        fillCircle(cx, cy, 13.0, 1)
        fillCircle(cx, cy, 6.5, 5)
        fillCircle(cx, cy, 2.2, 10)
        fillCircle(cx + cos(phase) * 11.0, cy + sin(phase) * 11.0, 1.8, 14)
      }

      GifAnimationPattern.KEY_GLOW -> {
        val glow = if (frame % 2 == 0) 12 else 8
        fillCircle(cx - 10.0, cy, 7.5, glow)
        fillCircle(cx - 10.0, cy, 3.2, bgPrimary)
        fillRect((cx - 3).toInt(), (cy - 2).toInt(), 18, 4, glow)
        fillRect((cx + 8).toInt(), (cy + 2).toInt(), 3, 5, glow)
        fillRect((cx + 13).toInt(), (cy + 2).toInt(), 3, 6, glow)
      }

      GifAnimationPattern.PENGUIN_WADDLE -> {
        val tilt = sin(phase * 1.5) * 3.5
        fillCircle(cx + tilt, cy + 2.0, 14.5, 15)
        fillCircle(cx + tilt, cy + 4.0, 10.5, 10)
        fillCircle(cx - 4.0 + tilt, cy - 4.0, 2.0, 15)
        fillCircle(cx + 4.0 + tilt, cy - 4.0, 2.0, 15)
        fillCircle(cx + tilt, cy - 1.0, 3.0, 7)
      }

      GifAnimationPattern.DOLPHIN_JUMP -> {
        val arcY = cy - abs(sin(phase)) * 10.0
        fillCircle(cx, arcY, 9.0, 14)
        fillCircle(cx - 8.0, arcY + 4.0, 5.5, 2)
        fillCircle(cx + 8.0, arcY + 4.0, 5.0, 14)
        fillRect((cx - 22).toInt(), (cy + 10).toInt(), 44, 12, 2)
      }

      GifAnimationPattern.OCTOPUS_WAVE -> {
        val bob = sin(phase) * 2.5
        fillCircle(cx, cy - 4.0 + bob, 12.0, 5)
        fillCircle(cx - 4.0, cy - 4.0 + bob, 2.2, 10)
        fillCircle(cx + 4.0, cy - 4.0 + bob, 2.2, 10)
        for (i in -2..2) {
          val tx = cx + i * 6.0 + sin(phase + i) * 2.0
          fillCircle(tx, cy + 12.0, 3.2, 13)
        }
      }

      GifAnimationPattern.BEE_BUZZ -> {
        val bx = cx + cos(phase) * 4.0
        val by = cy + sin(phase * 2.0) * 4.0
        fillCircle(bx - 5.0, by - 9.0, 5.0, 10)
        fillCircle(bx + 5.0, by - 9.0, 5.0, 10)
        fillCircle(bx, by, 10.0, 8)
        fillRect((bx - 6).toInt(), (by - 7).toInt(), 4, 14, 15)
        fillRect((bx + 2).toInt(), (by - 7).toInt(), 4, 14, 15)
      }

      GifAnimationPattern.BURGER_STACK -> {
        val bounce = abs(sin(phase)) * 3.0
        fillCircle(cx, cy - 6.0 - bounce, 13.0, 7)
        fillRect((cx - 14).toInt(), (cy - 1).toInt(), 28, 4, 9)
        fillRect((cx - 14).toInt(), (cy + 3).toInt(), 28, 5, 1)
        fillRect((cx - 13).toInt(), (cy + 8).toInt(), 26, 6, 7)
      }

      GifAnimationPattern.DONUT_SPIN -> {
        fillCircle(cx, cy, 16.0, 7)
        fillCircle(cx, cy, 13.5, 5)
        fillCircle(cx, cy, 5.5, bgPrimary)
        for (i in 0 until 6) {
          val a = phase + i * (Math.PI / 3.0)
          fillCircle(cx + cos(a) * 9.5, cy + sin(a) * 9.5, 1.8, if (i % 2 == 0) 10 else 8)
        }
      }

      GifAnimationPattern.ICECREAM_MELT -> {
        val drip = (frame % 4) * 2.0
        for (s in 0..16) {
          val wCone = ((16 - s) * 0.7).toInt().coerceAtLeast(1)
          fillRect((cx - wCone).toInt(), (cy + 1 + s).toInt(), wCone * 2, 2, 7)
        }
        fillCircle(cx, cy - 6.0, 11.0, 5)
        fillCircle(cx - 6.0, cy - 12.0, 7.0, 10)
        fillCircle(cx + 6.0, cy - 11.0, 7.0, 14)
        fillCircle(cx + 8.0, cy + 2.0 + drip, 2.2, 5)
      }

      GifAnimationPattern.GALAXY_SPIRAL -> {
        fillCircle(cx, cy, 5.0, 10)
        for (i in 0 until 18) {
          val a = phase + i * 0.45
          val r = 4.0 + i * 1.15
          fillCircle(cx + cos(a) * r, cy + sin(a) * r, 2.2, if (i % 2 == 0) 14 else 5)
        }
      }

      GifAnimationPattern.SATELLITE_BEAM -> {
        fillRect((cx - 18).toInt(), (cy - 5).toInt(), 10, 10, 2)
        fillRect((cx + 8).toInt(), (cy - 5).toInt(), 10, 10, 2)
        fillRect((cx - 6).toInt(), (cy - 6).toInt(), 12, 12, 11)
        val ping = (frame % 3) * 4.0
        fillCircle(cx, cy + 12.0 + ping, 2.2, 14)
      }

      GifAnimationPattern.ROBOT_BLINK -> {
        fillRect((cx - 1).toInt(), (cy - 20).toInt(), 2, 6, 11)
        fillCircle(cx, cy - 21.0, 2.8, if (frame % 2 == 0) 6 else 14)
        fillRect((cx - 13).toInt(), (cy - 14).toInt(), 26, 24, 11)
        fillCircle(cx - 5.0, cy - 4.0, 3.0, 14)
        fillCircle(cx + 5.0, cy - 4.0, 3.0, 14)
        fillRect((cx - 7).toInt(), (cy + 4).toInt(), 14, 3, 15)
      }

      GifAnimationPattern.PANDA_MUNCh -> {
        val chew = (frame % 2) * 1.5
        fillCircle(cx - 11.0, cy - 12.0, 5.5, 15)
        fillCircle(cx + 11.0, cy - 12.0, 5.5, 15)
        fillCircle(cx, cy, 14.5, 10)
        fillCircle(cx - 6.0, cy - 2.0, 4.2, 15)
        fillCircle(cx + 6.0, cy - 2.0, 4.2, 15)
        fillCircle(cx - 6.0, cy - 2.0, 1.4, 10)
        fillCircle(cx + 6.0, cy - 2.0, 1.4, 10)
        fillCircle(cx, cy + 5.0 + chew, 2.5, 15)
      }

      GifAnimationPattern.UNICORN_SPARK -> {
        fillCircle(cx, cy + 3.0, 13.0, 10)
        for (s in 0..10) {
          fillCircle(cx + s * 0.4, cy - 9.0 - s, (3.2 - s * 0.25).coerceAtLeast(1.0), 12)
        }
        fillCircle(cx - 14.0, cy - 8.0, 4.5, 5)
        fillCircle(cx + 16.0, cy - 12.0 + sin(phase) * 3.0, 2.2, 14)
      }

      GifAnimationPattern.RACE_CAR_ZOOM -> {
        val zoomX = sin(phase) * 4.0
        fillRect((cx - 16 + zoomX).toInt(), (cy - 4).toInt(), 32, 10, 6)
        fillRect((cx - 8 + zoomX).toInt(), (cy - 10).toInt(), 16, 7, 10)
        fillCircle(cx - 10.0 + zoomX, cy + 7.0, 4.5, 15)
        fillCircle(cx + 10.0 + zoomX, cy + 7.0, 4.5, 15)
        fillRect((cx - 24).toInt(), (cy + 2).toInt(), 6, 2, 12)
      }

      GifAnimationPattern.COMPASS_SPIN -> {
        fillCircle(cx, cy, 16.0, 11)
        fillCircle(cx, cy, 12.5, 0)
        val nx = cos(phase) * 10.0
        val ny = sin(phase) * 10.0
        fillCircle(cx + nx, cy + ny, 3.0, 6)
        fillCircle(cx - nx, cy - ny, 3.0, 10)
        fillCircle(cx, cy, 2.4, 12)
      }

      GifAnimationPattern.VOLCANO_ERUPT -> {
        for (s in 0..18) {
          val wV = (6 + s * 0.85).toInt()
          fillRect((cx - wV).toInt(), (cy - 2 + s).toInt(), wV * 2, 2, 1)
        }
        val spray = (frame % 4) * 3.0
        fillCircle(cx, cy - 5.0 - spray, 5.0, 7)
        fillCircle(cx - 7.0, cy - 10.0 - spray, 3.0, 8)
        fillCircle(cx + 7.0, cy - 10.0 - spray, 3.0, 6)
      }

      GifAnimationPattern.CHESS_KNIGHT -> {
        val hop = abs(sin(phase)) * 4.0
        fillRect((cx - 10).toInt(), (cy + 10 - hop).toInt(), 20, 6, 10)
        fillRect((cx - 6).toInt(), (cy - 4 - hop).toInt(), 12, 14, 11)
        fillCircle(cx + 2.0, cy - 8.0 - hop, 8.0, 10)
        fillCircle(cx + 5.0, cy - 10.0 - hop, 1.8, 15)
      }

      GifAnimationPattern.NEON_BOOM -> {
        val burstR = 8.0 + (frame % 4) * 4.5
        for (i in 0 until 8) {
          val a = i * (Math.PI / 4.0) + phase * 0.2
          fillCircle(cx + cos(a) * burstR, cy + sin(a) * burstR, 4.2, if (i % 2 == 0) 6 else 8)
        }
        fillCircle(cx, cy, burstR * 0.55, 12)
      }

      GifAnimationPattern.SKULL_LAUGH -> {
        val shake = sin(phase * 2.0) * 2.5
        fillCircle(cx, cy - 3.0 + shake, 14.0, 10)
        fillRect((cx - 8).toInt(), (cy + 5 + shake).toInt(), 16, 10, 10)
        fillCircle(cx - 5.0, cy - 3.0 + shake, 3.6, 15)
        fillCircle(cx + 5.0, cy - 3.0 + shake, 3.6, 15)
        for (i in -1..1) fillRect((cx + i * 4 - 1).toInt(), (cy + 8 + shake).toInt(), 2, 5, 15)
      }

      GifAnimationPattern.STONKS_ARROW -> {
        val climb = (frame % 4) * 3.0
        for (i in 0..4) {
          fillRect((cx - 18 + i * 8).toInt(), (cy + 12 - i * 4 - climb * 0.3).toInt(), 6, 4, 9)
        }
        fillCircle(cx + 14.0, cy - 12.0 - climb * 0.6, 5.0, 12)
      }

      GifAnimationPattern.THIS_IS_FINE -> {
        val melt = sin(phase) * 2.5
        fillCircle(cx, cy - 2.0, 13.0, 8)
        fillCircle(cx - 4.0, cy - 4.0, 2.0, 15)
        fillCircle(cx + 4.0, cy - 4.0, 2.0, 15)
        fillCircle(cx + 12.0, cy + 8.0 + melt, 4.0, 7)
        fillCircle(cx - 14.0, cy + 8.0 - melt, 4.0, 6)
      }

      GifAnimationPattern.SALUTE_RESPECT -> {
        val bob = sin(phase) * 2.0
        fillCircle(cx, cy + bob, 14.0, 8)
        fillRect((cx + 4).toInt(), (cy - 10 + bob).toInt(), 14, 4, 12)
        fillCircle(cx - 5.0, cy - 3.0 + bob, 2.2, 15)
        fillCircle(cx + 5.0, cy - 3.0 + bob, 2.2, 15)
      }

      GifAnimationPattern.CLOWN_HONK -> {
        val pulseR = 6.0 + (frame % 2) * 3.0
        fillCircle(cx, cy, 13.0, 10)
        fillCircle(cx, cy + 2.0, pulseR, 6)
        fillCircle(cx - 16.0, cy - 8.0, 2.4, 8)
        fillCircle(cx + 16.0, cy - 8.0, 2.4, 8)
      }

      GifAnimationPattern.CRINGE_FACE -> {
        val jitter = if (frame % 2 == 0) -1.5 else 1.5
        fillCircle(cx + jitter, cy, 14.0, 8)
        fillRect((cx - 8 + jitter).toInt(), (cy + 3).toInt(), 16, 5, 10)
        fillCircle(cx - 5.0 + jitter, cy - 4.0, 2.5, 15)
        fillCircle(cx + 5.0 + jitter, cy - 4.0, 2.5, 15)
      }

      GifAnimationPattern.PEPE_RAIN -> {
        fillCircle(cx, cy + 4.0, 14.0, 9)
        fillCircle(cx - 6.0, cy - 8.0, 5.0, 10)
        fillCircle(cx + 6.0, cy - 8.0, 5.0, 10)
        fillCircle(cx - 6.0, cy - 8.0, 2.2, 15)
        fillCircle(cx + 6.0, cy - 8.0, 2.2, 15)
        for (i in 0..4) {
          val ry = ((i * 11 + frame * 7) % h).toDouble()
          fillCircle(12.0 + i * 12.0, ry, 1.8, 14)
        }
      }

      GifAnimationPattern.SUS_GLASS -> {
        val pan = cos(phase) * 4.0
        fillCircle(cx + pan, cy, 12.0, 14)
        fillCircle(cx + pan, cy, 8.5, 10)
        fillRect((cx + 8 + pan).toInt(), (cy + 8).toInt(), 8, 4, 11)
      }

      GifAnimationPattern.CHAD_SPARK -> {
        fillRect((cx - 10).toInt(), (cy - 14).toInt(), 20, 28, 11)
        fillRect((cx - 8).toInt(), (cy - 6).toInt(), 16, 4, 15)
        val sp = if (frame % 2 == 0) 12 else 14
        fillCircle(cx + 15.0, cy - 15.0, 3.0, sp)
      }

      GifAnimationPattern.BRAIN_GLOW -> {
        val glowR = 11.0 + abs(sin(phase)) * 5.0
        fillCircle(cx - 6.0, cy, glowR * 0.7, 5)
        fillCircle(cx + 6.0, cy, glowR * 0.7, 13)
        fillCircle(cx, cy - 12.0, 3.0, 14)
      }

      GifAnimationPattern.PIXEL_SWORD -> {
        val swing = sin(phase) * 5.0
        for (i in -10..10) {
          fillRect((cx + i + swing * 0.3).toInt(), (cy - i).toInt(), 4, 4, 11)
        }
        fillRect((cx - 10).toInt(), (cy + 6).toInt(), 10, 4, 12)
      }

      GifAnimationPattern.PIXEL_HEART_UP -> {
        val lift = -((frame % 4) * 3.0)
        fillCircle(cx - 6.0, cy + lift, 7.0, 6)
        fillCircle(cx + 6.0, cy + lift, 7.0, 6)
        fillCircle(cx, cy + 6.0 + lift, 8.0, 6)
        fillCircle(cx + 14.0, cy - 10.0 + lift, 2.5, 10)
      }

      GifAnimationPattern.TROPHY_GOLD -> {
        val shine = if (frame % 2 == 0) 12 else 8
        fillRect((cx - 11).toInt(), (cy - 13).toInt(), 22, 16, shine)
        fillRect((cx - 3).toInt(), (cy + 3).toInt(), 6, 10, shine)
        fillRect((cx - 9).toInt(), (cy + 12).toInt(), 18, 4, 7)
      }

      GifAnimationPattern.BOW_ARROW -> {
        val drawX = (frame % 4) * 4.0
        for (a in -6..6) {
          fillCircle(cx - 8.0 + abs(a) * 0.6, cy + a * 2.5, 2.0, 7)
        }
        fillRect((cx - 12 + drawX).toInt(), (cy - 1).toInt(), 20, 3, 12)
      }

      GifAnimationPattern.JOYSTICK_COMBO -> {
        fillRect((cx - 14).toInt(), (cy + 4).toInt(), 28, 12, 15)
        val stickX = sin(phase) * 6.0
        fillRect((cx - 2 + stickX * 0.5).toInt(), (cy - 8).toInt(), 4, 12, 11)
        fillCircle(cx + stickX, cy - 10.0, 5.5, 6)
      }

      GifAnimationPattern.FOOTBALL_GOAL -> {
        val bx = cx + cos(phase) * 8.0
        val by = cy + abs(sin(phase)) * -6.0
        fillCircle(bx, by, 13.0, 10)
        fillCircle(bx, by, 4.5, 15)
        fillCircle(bx - 7.0, by - 5.0, 2.5, 15)
        fillCircle(bx + 7.0, by + 5.0, 2.5, 15)
      }

      GifAnimationPattern.BASKETBALL_DUNK -> {
        val bounce = abs(sin(phase)) * 12.0
        fillCircle(cx, cy + 6.0 - bounce, 12.0, 7)
        fillRect((cx - 12).toInt(), (cy + 6.0 - bounce).toInt(), 24, 2, 15)
      }

      GifAnimationPattern.MEDAL_GG -> {
        fillRect((cx - 6).toInt(), (cy - 18).toInt(), 12, 14, 2)
        fillCircle(cx, cy + 4.0, 12.0, if (frame % 2 == 0) 12 else 8)
        fillCircle(cx, cy + 4.0, 5.0, 10)
      }

      GifAnimationPattern.ARCADE_COIN -> {
        val rx = (4.0 + abs(cos(phase)) * 9.0)
        fillCircle(cx, cy, 13.0, 12)
        fillRect((cx - rx * 0.4).toInt(), (cy - 6).toInt(), (rx * 0.8).toInt().coerceAtLeast(2), 12, 8)
      }

      GifAnimationPattern.SHIELD_BLOCK -> {
        val ringR = 11.0 + (frame % 3) * 3.0
        fillCircle(cx, cy, ringR, 14)
        fillCircle(cx, cy, 9.0, 2)
        fillCircle(cx, cy, 4.0, 10)
      }

      GifAnimationPattern.FOX_WINK -> {
        fillCircle(cx, cy + 2.0, 14.0, 7)
        fillCircle(cx - 10.0, cy - 11.0, 5.0, 7)
        fillCircle(cx + 10.0, cy - 11.0, 5.0, 7)
        fillCircle(cx - 5.0, cy, 2.0, 15)
        if (frame % 4 != 0) fillCircle(cx + 5.0, cy, 2.0, 15)
        fillCircle(cx, cy + 6.0, 2.6, 15)
      }

      GifAnimationPattern.DOG_BARK -> {
        val jump = abs(sin(phase)) * 4.0
        fillCircle(cx, cy - jump, 14.0, 7)
        fillCircle(cx - 13.0, cy + 2.0 - jump, 5.5, 1)
        fillCircle(cx + 13.0, cy + 2.0 - jump, 5.5, 1)
        fillCircle(cx, cy + 3.0 - jump, 5.5, 10)
        fillCircle(cx, cy + 1.0 - jump, 2.5, 15)
      }

      GifAnimationPattern.FROG_HOP -> {
        val hop = abs(sin(phase)) * 10.0
        fillCircle(cx, cy + 6.0 - hop, 13.0, 9)
        fillCircle(cx - 6.0, cy - 5.0 - hop, 4.5, 10)
        fillCircle(cx + 6.0, cy - 5.0 - hop, 4.5, 10)
        fillCircle(cx - 6.0, cy - 5.0 - hop, 2.0, 15)
        fillCircle(cx + 6.0, cy - 5.0 - hop, 2.0, 15)
      }

      GifAnimationPattern.TACO_DANCE -> {
        val tilt = sin(phase) * 4.0
        fillCircle(cx + tilt, cy + 4.0, 14.0, 12)
        fillRect((cx - 14 + tilt).toInt(), (cy + 4).toInt(), 28, 12, bgPrimary)
        fillCircle(cx - 5.0 + tilt, cy - 2.0, 3.0, 9)
        fillCircle(cx + 5.0 + tilt, cy - 2.0, 3.0, 6)
      }

      GifAnimationPattern.RAMEN_STEAM -> {
        fillCircle(cx, cy + 6.0, 14.0, 6)
        fillRect((cx - 14).toInt(), (cy - 6).toInt(), 28, 12, bgPrimary)
        fillCircle(cx, cy + 4.0, 11.0, 12)
        val sy = (frame % 4) * 3.0
        fillCircle(cx - 5.0, cy - 8.0 - sy, 2.2, 10)
        fillCircle(cx + 5.0, cy - 11.0 - sy, 2.2, 10)
      }

      GifAnimationPattern.STRAWBERRY_POP -> {
        val sc = 1.0 + abs(sin(phase)) * 0.14
        fillCircle(cx, cy + 2.0, 13.0 * sc, 6)
        fillCircle(cx, cy - 11.0 * sc, 6.0, 9)
        fillCircle(cx - 4.0, cy, 1.4, 12)
        fillCircle(cx + 4.0, cy + 4.0, 1.4, 12)
      }

      GifAnimationPattern.AVOCADO_SPIN -> {
        fillCircle(cx, cy + 3.0, 14.0, 9)
        fillCircle(cx, cy - 7.0, 9.0, 9)
        fillCircle(cx, cy + 4.0, 6.0, 7)
      }

      GifAnimationPattern.OWL_HOOT -> {
        fillCircle(cx, cy + 2.0, 14.0, 4)
        fillCircle(cx - 6.0, cy - 2.0, 5.5, 12)
        fillCircle(cx + 6.0, cy - 2.0, 5.5, 12)
        fillCircle(cx - 6.0, cy - 2.0, 2.2, 15)
        fillCircle(cx + 6.0, cy - 2.0, 2.2, 15)
      }

      GifAnimationPattern.SHARK_FIN -> {
        val sx = sin(phase) * 8.0
        for (s in 0..12) {
          fillRect((cx + sx - s * 0.5).toInt(), (cy - 10 + s).toInt(), (s + 2).coerceAtMost(14), 2, 11)
        }
        fillRect((cx - 22).toInt(), (cy + 4).toInt(), 44, 10, 2)
      }

      GifAnimationPattern.CUPCAKE_GLOW -> {
        fillRect((cx - 10).toInt(), (cy + 2).toInt(), 20, 14, 7)
        fillCircle(cx, cy - 2.0, 12.0, 5)
        fillCircle(cx, cy - 13.0, 3.5, if (frame % 2 == 0) 6 else 12)
      }

      GifAnimationPattern.CYBER_CHIP -> {
        fillRect((cx - 12).toInt(), (cy - 12).toInt(), 24, 24, 15)
        fillRect((cx - 7).toInt(), (cy - 7).toInt(), 14, 14, if (frame % 2 == 0) 2 else 9)
        for (i in -8..8 step 8) {
          fillRect((cx + i - 1).toInt(), (cy - 18).toInt(), 2, 6, 12)
          fillRect((cx + i - 1).toInt(), (cy + 12).toInt(), 2, 6, 12)
        }
      }

      GifAnimationPattern.WIFI_MAX -> {
        val activeBars = (frame % 4)
        fillCircle(cx, cy + 12.0, 3.2, 14)
        for (b in 1..3) {
          val col = if (b <= activeBars) 14 else 1
          fillCircle(cx, cy + 12.0 - b * 6.0, (4 + b * 3).toDouble(), col)
          fillCircle(cx, cy + 12.0 - b * 6.0 + 3.0, (2 + b * 2).toDouble(), bgPrimary)
        }
      }

      GifAnimationPattern.QUANTUM_RING -> {
        fillCircle(cx, cy, 4.5, 10)
        for (i in 0 until 3) {
          val a = phase + i * 2.1
          fillCircle(cx + cos(a) * 15.0, cy + sin(a) * 15.0, 3.0, if (i == 0) 14 else 5)
        }
      }

      GifAnimationPattern.TERMINAL_CODE -> {
        fillRect((cx - 16).toInt(), (cy - 13).toInt(), 32, 26, 15)
        for (row in 0..3) {
          val wBar = 8 + ((row * 5 + frame * 3) % 14)
          fillRect((cx - 12).toInt(), (cy - 8 + row * 6).toInt(), wBar, 3, if (row % 2 == 0) 9 else 14)
        }
      }

      GifAnimationPattern.VR_NEON -> {
        fillRect((cx - 16).toInt(), (cy - 8).toInt(), 32, 16, 4)
        val scanX = sin(phase) * 8.0
        fillRect((cx - 12).toInt(), (cy - 4).toInt(), 24, 8, 15)
        fillCircle(cx + scanX, cy, 3.2, 14)
      }

      GifAnimationPattern.LASER_GRID -> {
        val sweep = sin(phase) * 14.0
        fillRect((cx - 20).toInt(), (cy + sweep).toInt(), 40, 2, 6)
        fillRect((cx + sweep).toInt(), (cy - 20).toInt(), 2, 40, 14)
        fillCircle(cx + sweep, cy + sweep, 4.0, 10)
      }

      GifAnimationPattern.DRONE_HOVER -> {
        val hover = sin(phase) * 3.5
        fillRect((cx - 14).toInt(), (cy - 3 + hover).toInt(), 28, 6, 11)
        val rotorW = if (frame % 2 == 0) 12 else 6
        fillRect((cx - 14 - rotorW / 2).toInt(), (cy - 8 + hover).toInt(), rotorW, 2, 14)
        fillRect((cx + 14 - rotorW / 2).toInt(), (cy - 8 + hover).toInt(), rotorW, 2, 14)
        fillCircle(cx, cy + 4.0 + hover, 3.5, 2)
      }

      GifAnimationPattern.MOON_FLAG -> {
        fillCircle(cx, cy + 14.0, 18.0, 11)
        fillRect((cx - 2).toInt(), (cy - 16).toInt(), 2, 22, 10)
        fillRect(cx.toInt(), (cy - 16).toInt(), 12 + (frame % 2) * 2, 8, 2)
      }

      GifAnimationPattern.BLACK_HOLE -> {
        for (i in 0 until 12) {
          val a = phase + i * 0.52
          val r = 10.0 + (i % 3) * 3.5
          fillCircle(cx + cos(a) * r, cy + sin(a) * r, 2.2, if (i % 2 == 0) 4 else 7)
        }
        fillCircle(cx, cy, 8.0, 15)
      }

      GifAnimationPattern.PULSE_OSCILLOSCOPE -> {
        for (x in -20..20 step 2) {
          val y = cy + sin(phase + x * 0.35) * 10.0
          fillCircle(cx + x, y, 2.0, 9)
        }
      }
    }

    // Subtle sparkle border on alternating corners
    val cornerGlow = if (frame % 2 == 0) glowColor else 10
    fillCircle(10.0, 10.0, 1.4, cornerGlow)
    fillCircle(w - 11.0, 10.0, 1.4, cornerGlow)
    fillCircle(10.0, h - 11.0, 1.4, cornerGlow)
    fillCircle(w - 11.0, h - 11.0, 1.4, cornerGlow)
    return px
  }
}

object NovaGifEncoder {
  /**
   * Encodes an indexed-color multi-frame animated GIF89a with infinite looping (NETSCAPE2.0)
   * using fixed 5-bit codes (minCodeSize = 4, 16-color palette) and periodic Clear codes
   * every 12 pixels so dictionary expansion never exceeds 5-bit width.
   */
  fun encodeLoopingGif(
    width: Int,
    height: Int,
    paletteRgb: IntArray,
    frames: List<ByteArray>,
    delayCs: Int = 10,
  ): ByteArray {
    require(width in 1..4096 && height in 1..4096)
    require(frames.isNotEmpty())
    val out = ByteArrayOutputStream(width * height * frames.size)

    // Header: GIF89a
    out.write("GIF89a".toByteArray(Charsets.US_ASCII))

    // Logical Screen Descriptor (16-color GCT: packed = 0xB3 -> GCT=1, CR=3, Sort=0, Size=3 (2^(3+1)=16))
    writeShortLe(out, width)
    writeShortLe(out, height)
    out.write(0xB3)
    out.write(0x00) // Background color index
    out.write(0x00) // Pixel aspect ratio

    // Global Color Table: 16 entries * 3 bytes
    for (i in 0 until 16) {
      val rgb = if (i < paletteRgb.size) paletteRgb[i] else 0
      out.write((rgb ushr 16) and 0xFF)
      out.write((rgb ushr 8) and 0xFF)
      out.write(rgb and 0xFF)
    }

    // Netscape 2.0 Application Extension for infinite looping
    out.write(0x21)
    out.write(0xFF)
    out.write(0x0B)
    out.write("NETSCAPE2.0".toByteArray(Charsets.US_ASCII))
    out.write(0x03)
    out.write(0x01)
    writeShortLe(out, 0) // loop forever
    out.write(0x00)

    val safeDelay = delayCs.coerceIn(2, 600)
    for (frame in frames) {
      // Graphic Control Extension
      out.write(0x21)
      out.write(0xF9)
      out.write(0x04)
      out.write(0x04) // disposal=1 (do not dispose), no transparency
      writeShortLe(out, safeDelay)
      out.write(0x00) // transparent index unused
      out.write(0x00)

      // Image Descriptor
      out.write(0x2C)
      writeShortLe(out, 0)
      writeShortLe(out, 0)
      writeShortLe(out, width)
      writeShortLe(out, height)
      out.write(0x00) // no local color table, non-interlaced

      // LZW Image Data with minCodeSize = 4 (clear=16, eoi=17)
      out.write(0x04)
      val compressed = encodeFixed5BitLzw(frame, width * height)
      var offset = 0
      while (offset < compressed.size) {
        val chunkSize = minOf(255, compressed.size - offset)
        out.write(chunkSize)
        out.write(compressed, offset, chunkSize)
        offset += chunkSize
      }
      out.write(0x00) // Block terminator
    }

    // GIF Trailer
    out.write(0x3B)
    return out.toByteArray()
  }

  private fun encodeFixed5BitLzw(pixels: ByteArray, expectedCount: Int): ByteArray {
    val lzwOut = ByteArrayOutputStream(expectedCount)
    var bitBuffer = 0
    var bitCount = 0

    fun emit5Bits(code: Int) {
      bitBuffer = bitBuffer or ((code and 0x1F) shl bitCount)
      bitCount += 5
      while (bitCount >= 8) {
        lzwOut.write(bitBuffer and 0xFF)
        bitBuffer = bitBuffer ushr 8
        bitCount -= 8
      }
    }

    emit5Bits(16) // Clear code
    var sinceClear = 0
    val count = minOf(pixels.size, expectedCount)
    for (i in 0 until count) {
      emit5Bits(pixels[i].toInt() and 0x0F)
      sinceClear++
      if (sinceClear >= 12) {
        emit5Bits(16) // Reset dictionary before reaching 6-bit boundary (18 + 11 = 29 < 32)
        sinceClear = 0
      }
    }
    emit5Bits(17) // EOI code
    if (bitCount > 0) {
      lzwOut.write(bitBuffer and 0xFF)
    }
    return lzwOut.toByteArray()
  }

  private fun writeShortLe(out: ByteArrayOutputStream, value: Int) {
    out.write(value and 0xFF)
    out.write((value ushr 8) and 0xFF)
  }
}

@Composable
fun NovaGifPresetCard(
  preset: NovaGifPreset,
  size: Dp = 102.dp,
  autoPlayGifs: Boolean = true,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val imageLoader = remember(context) { NovaGifImageLoader.get(context) }
  val initialCached = remember(preset.id) { NovaGifCatalog.peekCachedGifFile(context, preset) }
  val gifFile by produceState<File?>(initialValue = initialCached, key1 = preset.id) {
    if (value == null) {
      value = withContext(NovaPerformanceOptimizer.mediaDispatcher) {
        NovaGifCatalog.ensureGifFile(context, preset)
      }
    }
  }

  Box(
    modifier = modifier
      .size(size)
      .clip(RoundedCornerShape(18.dp))
      .background(Color(preset.bgColorHex).copy(alpha = 0.28f))
      .clickable(onClick = onClick),
  ) {
    val readyFile = gifFile
    if (autoPlayGifs && readyFile != null) {
      AsyncImage(
        model = ImageRequest.Builder(context)
          .data(readyFile)
          .build(),
        imageLoader = imageLoader,
        contentDescription = "GIF ${preset.titleRu}",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = preset.emoji,
          fontSize = (size.value * 0.36f).sp,
        )
      }
    }

    Surface(
      color = Color.Black.copy(alpha = 0.56f),
      shape = RoundedCornerShape(8.dp),
      modifier = Modifier
        .align(Alignment.TopStart)
        .padding(6.dp),
    ) {
      Text(
        text = if (autoPlayGifs) "GIF" else "GIF ⏸",
        color = Color.White,
        fontSize = 10.sp,
        fontWeight = FontWeight.ExtraBold,
        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
      )
    }

    Surface(
      color = Color.Black.copy(alpha = 0.52f),
      shape = RoundedCornerShape(10.dp),
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .padding(bottom = 6.dp, start = 6.dp, end = 6.dp),
    ) {
      Text(
        text = "${preset.emoji} ${preset.titleRu}",
        color = Color.White,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
      )
    }
  }
}
