package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties
import java.util.Locale

enum class NovaVideoKind(val labelRu: String) {
  REGULAR("Видео"),
  SHORT("Короткое"),
}

enum class NovaVideoReaction {
  NONE,
  LIKE,
  DISLIKE,
}

@Keep
@IgnoreExtraProperties
data class NovaVideoChannel(
  val id: String = "",
  val title: String = "",
  val handle: String = "",
  val avatarEmoji: String = "📺",
  val description: String = "",
  val ownerUid: String = "",
  val linkedChatId: String = "",
  val baseSubscribers: Int = 0,
  val subscriberUids: List<String> = emptyList(),
  val isVerified: Boolean = false,
  val isPublic: Boolean = true,
  val accentStartArgb: Long = 0xFF0EA5E9L,
  val accentEndArgb: Long = 0xFF6366F1L,
  val createdAtMs: Long = 0L,
)

@Keep
@IgnoreExtraProperties
data class NovaVideoItem(
  val id: String,
  val title: String,
  val description: String,
  val author: String,
  val category: String,
  val kind: NovaVideoKind,
  val mediaUrlOrPath: String,
  val isLocalFile: Boolean = false,
  val durationSec: Int = 0,
  val baseViews: Int = 0,
  val remoteViewCount: Int = 0,
  val baseLikes: Int = 0,
  val baseDislikes: Int = 0,
  val accentStartArgb: Long = 0xFF0EA5E9L,
  val accentEndArgb: Long = 0xFF6366F1L,
  val createdAtMs: Long = 0L,
  val isUserUploaded: Boolean = false,
  val channelId: String = "",
  val channelTitle: String = "",
  val channelHandle: String = "",
  val channelAvatarEmoji: String = "📺",
  val isChannelVerified: Boolean = false,
  val authorUid: String = "",
  val linkedChatId: String = "",
  val isPublicForAll: Boolean = true,
  val likedBy: List<String> = emptyList(),
  val dislikedBy: List<String> = emptyList(),
  val viewedBy: List<String> = emptyList(),
) {
  fun resolvedChannelTitle(): String = channelTitle.ifBlank { author }.ifBlank { "Канал Notechat" }

  fun resolvedChannelHandle(): String =
    channelHandle.ifBlank { normalizeChannelHandle(resolvedChannelTitle()) }

  fun resolvedChannelId(): String =
    channelId.ifBlank { "ch_author_" + sanitizeChannelSlug(resolvedChannelTitle()) }
}

data class NovaChannelCreatorStats(
  val channel: NovaVideoChannel,
  val videoCount: Int,
  val regularCount: Int,
  val shortCount: Int,
  val totalViews: Int,
  val totalLikes: Int,
  val totalDislikes: Int,
  val subscriberCount: Int,
  val topVideo: NovaVideoItem? = null,
  val topVideoViews: Int = 0,
)

@Keep
@IgnoreExtraProperties
data class NovaVideoComment(
  val id: String = "",
  val videoId: String = "",
  val authorUid: String = "",
  val authorName: String = "",
  val authorAvatarEmoji: String = "👤",
  val text: String = "",
  val parentCommentId: String = "",
  val isCreatorReply: Boolean = false,
  val likedBy: List<String> = emptyList(),
  val createdAtMs: Long = 0L,
)

fun sanitizeChannelSlug(raw: String): String {
  val cleaned = raw.lowercase(Locale.ROOT)
    .replace(Regex("[^a-z0-9_]+"), "_")
    .trim('_')
  return cleaned.ifBlank { "channel_${raw.hashCode().toString().replace('-', 'n')}" }.take(40)
}

fun normalizeChannelHandle(raw: String, fallbackTitle: String = "channel"): String {
  val trimmed = raw.trim().removePrefix("@")
  val slug = trimmed.lowercase(Locale.ROOT)
    .replace(Regex("[^a-zа-яё0-9_]+"), "_")
    .trim('_')
  val candidate = slug.ifBlank { sanitizeChannelSlug(fallbackTitle) }
  return "@${candidate.take(36)}"
}

val VIDEO_HUB_CATEGORIES = listOf("Все", "Анимация", "Приключения", "Музыка", "Мои")

val BUILTIN_VIDEO_CHANNELS: List<NovaVideoChannel> = listOf(
  NovaVideoChannel(
    id = "ch_blender_open",
    title = "Blender Open Movie",
    handle = "@blender_open",
    avatarEmoji = "🎬",
    description = "Открытые 3D-мультфильмы, визуальные эксперименты и короткометражки студии Blender.",
    ownerUid = "",
    baseSubscribers = 24500,
    isVerified = true,
    isPublic = true,
    accentStartArgb = 0xFF10B981L,
    accentEndArgb = 0xFF0284C7L,
  ),
  NovaVideoChannel(
    id = "ch_durian_cinema",
    title = "Durian & Mango Cinema",
    handle = "@durian_cinema",
    avatarEmoji = "🐉",
    description = "Фантастические приключения, эпические сюжеты и кинематографичные спецэффекты.",
    ownerUid = "",
    baseSubscribers = 19200,
    isVerified = true,
    isPublic = true,
    accentStartArgb = 0xFFF97316L,
    accentEndArgb = 0xFFDC2626L,
  ),
  NovaVideoChannel(
    id = "ch_drive_pulse",
    title = "Drive & Night Pulse",
    handle = "@drive_pulse",
    avatarEmoji = "🚘",
    description = "Городские и горные маршруты, ночной драйв и атмосферные поездки под музыку.",
    ownerUid = "",
    baseSubscribers = 8750,
    isVerified = true,
    isPublic = true,
    accentStartArgb = 0xFFEC4899L,
    accentEndArgb = 0xFF7C3AEDL,
  ),
  NovaVideoChannel(
    id = "ch_nova_shorts",
    title = "Nova Travel & Shorts",
    handle = "@nova_shorts",
    avatarEmoji = "🔥",
    description = "Яркие короткие ролики о путешествиях, закатах и быстрых впечатлениях.",
    ownerUid = "",
    baseSubscribers = 14300,
    isVerified = true,
    isPublic = true,
    accentStartArgb = 0xFFEA580CL,
    accentEndArgb = 0xFFE11D48L,
  ),
  NovaVideoChannel(
    id = "ch_beat_cliplab",
    title = "Beat & Clip Lab",
    handle = "@beat_cliplab",
    avatarEmoji = "🎵",
    description = "Ритмичные музыкальные клипы, позитивный монтаж и динамичная анимация.",
    ownerUid = "",
    baseSubscribers = 11600,
    isVerified = true,
    isPublic = true,
    accentStartArgb = 0xFF8B5CF6L,
    accentEndArgb = 0xFFEC4899L,
  ),
)

val BUILTIN_NOVA_VIDEOS: List<NovaVideoItem> = listOf(
  NovaVideoItem(
    id = "builtin_reg_big_buck_bunny",
    title = "Большой кролик Бак",
    description = "Классический короткометражный 3D-мультфильм в высоком качестве с яркой анимацией природы.",
    author = "Blender Open Movie",
    category = "Анимация",
    kind = NovaVideoKind.REGULAR,
    mediaUrlOrPath = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
    durationSec = 596,
    baseViews = 42_800,
    baseLikes = 1284,
    baseDislikes = 24,
    accentStartArgb = 0xFF10B981L,
    accentEndArgb = 0xFF0284C7L,
    channelId = "ch_blender_open",
    channelTitle = "Blender Open Movie",
    channelHandle = "@blender_open",
    channelAvatarEmoji = "🎬",
    isChannelVerified = true,
  ),
  NovaVideoItem(
    id = "builtin_reg_elephants_dream",
    title = "Сон слонов",
    description = "Атмосферная фантастическая история о двух героях внутри огромного сюрреалистичного механизма.",
    author = "Blender Open Movie",
    category = "Анимация",
    kind = NovaVideoKind.REGULAR,
    mediaUrlOrPath = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
    durationSec = 653,
    baseViews = 19_400,
    baseLikes = 842,
    baseDislikes = 31,
    accentStartArgb = 0xFF6366F1L,
    accentEndArgb = 0xFF9333EAL,
    channelId = "ch_blender_open",
    channelTitle = "Blender Open Movie",
    channelHandle = "@blender_open",
    channelAvatarEmoji = "🎬",
    isChannelVerified = true,
  ),
  NovaVideoItem(
    id = "builtin_reg_sintel",
    title = "Синтел: Поиск дракона",
    description = "Эпическое приключение отважной девушки в поисках пропавшего маленького дракона.",
    author = "Durian & Mango Cinema",
    category = "Приключения",
    kind = NovaVideoKind.REGULAR,
    mediaUrlOrPath = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
    durationSec = 888,
    baseViews = 61_200,
    baseLikes = 2150,
    baseDislikes = 45,
    accentStartArgb = 0xFFF97316L,
    accentEndArgb = 0xFFDC2626L,
    channelId = "ch_durian_cinema",
    channelTitle = "Durian & Mango Cinema",
    channelHandle = "@durian_cinema",
    channelAvatarEmoji = "🐉",
    isChannelVerified = true,
  ),
  NovaVideoItem(
    id = "builtin_reg_tears_of_steel",
    title = "Слёзы стали",
    description = "Научно-фантастическая короткометражка с кинематографичными спецэффектами и динамичным монтажом.",
    author = "Durian & Mango Cinema",
    category = "Приключения",
    kind = NovaVideoKind.REGULAR,
    mediaUrlOrPath = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
    durationSec = 734,
    baseViews = 47_900,
    baseLikes = 1620,
    baseDislikes = 38,
    accentStartArgb = 0xFF06B6D4L,
    accentEndArgb = 0xFF1D4ED8L,
    channelId = "ch_durian_cinema",
    channelTitle = "Durian & Mango Cinema",
    channelHandle = "@durian_cinema",
    channelAvatarEmoji = "🐉",
    isChannelVerified = true,
  ),
  NovaVideoItem(
    id = "builtin_reg_subaru_drive",
    title = "Драйв по городу и горам",
    description = "Живописный заезд под ритмичный саундтрек — асфальт, пыльные трассы и виды на природу.",
    author = "Drive & Night Pulse",
    category = "Музыка",
    kind = NovaVideoKind.REGULAR,
    mediaUrlOrPath = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/SubaruOutbackOnStreetAndDirt.mp4",
    durationSec = 594,
    baseViews = 15_300,
    baseLikes = 615,
    baseDislikes = 19,
    accentStartArgb = 0xFFEC4899L,
    accentEndArgb = 0xFF7C3AEDL,
    channelId = "ch_drive_pulse",
    channelTitle = "Drive & Night Pulse",
    channelHandle = "@drive_pulse",
    channelAvatarEmoji = "🚘",
    isChannelVerified = true,
  ),
  NovaVideoItem(
    id = "builtin_short_blazes",
    title = "Огненный закат",
    description = "Короткий яркий ролик с динамичным светом и энергичной подачей.",
    author = "Nova Travel & Shorts",
    category = "Приключения",
    kind = NovaVideoKind.SHORT,
    mediaUrlOrPath = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
    durationSec = 15,
    baseViews = 12_600,
    baseLikes = 432,
    baseDislikes = 12,
    accentStartArgb = 0xFFEA580CL,
    accentEndArgb = 0xFFE11D48L,
    channelId = "ch_nova_shorts",
    channelTitle = "Nova Travel & Shorts",
    channelHandle = "@nova_shorts",
    channelAvatarEmoji = "🔥",
    isChannelVerified = true,
  ),
  NovaVideoItem(
    id = "builtin_short_escapes",
    title = "Быстрый побег",
    description = "Свежий импульс путешествий и лёгкого настроения на 15 секунд.",
    author = "Nova Travel & Shorts",
    category = "Приключения",
    kind = NovaVideoKind.SHORT,
    mediaUrlOrPath = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4",
    durationSec = 15,
    baseViews = 18_900,
    baseLikes = 518,
    baseDislikes = 9,
    accentStartArgb = 0xFF0891B2L,
    accentEndArgb = 0xFF0D9488L,
    channelId = "ch_nova_shorts",
    channelTitle = "Nova Travel & Shorts",
    channelHandle = "@nova_shorts",
    channelAvatarEmoji = "🔥",
    isChannelVerified = true,
  ),
  NovaVideoItem(
    id = "builtin_short_fun",
    title = "Момент веселья",
    description = "Бодрый короткий клип с позитивным ритмом и яркой графикой.",
    author = "Beat & Clip Lab",
    category = "Музыка",
    kind = NovaVideoKind.SHORT,
    mediaUrlOrPath = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerFun.mp4",
    durationSec = 60,
    baseViews = 27_400,
    baseLikes = 790,
    baseDislikes = 18,
    accentStartArgb = 0xFF8B5CF6L,
    accentEndArgb = 0xFFEC4899L,
    channelId = "ch_beat_cliplab",
    channelTitle = "Beat & Clip Lab",
    channelHandle = "@beat_cliplab",
    channelAvatarEmoji = "🎵",
    isChannelVerified = true,
  ),
  NovaVideoItem(
    id = "builtin_short_joyrides",
    title = "Ночной драйв",
    description = "Плавный короткий заезд с атмосферой вечера и хорошей музыки.",
    author = "Drive & Night Pulse",
    category = "Музыка",
    kind = NovaVideoKind.SHORT,
    mediaUrlOrPath = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerJoyrides.mp4",
    durationSec = 15,
    baseViews = 21_100,
    baseLikes = 640,
    baseDislikes = 14,
    accentStartArgb = 0xFF2563EBL,
    accentEndArgb = 0xFF06B6D4L,
    channelId = "ch_drive_pulse",
    channelTitle = "Drive & Night Pulse",
    channelHandle = "@drive_pulse",
    channelAvatarEmoji = "🚘",
    isChannelVerified = true,
  ),
  NovaVideoItem(
    id = "builtin_short_meltdowns",
    title = "Яркий финал",
    description = "Динамичный анимированный ролик для короткой паузы в ленте.",
    author = "Beat & Clip Lab",
    category = "Анимация",
    kind = NovaVideoKind.SHORT,
    mediaUrlOrPath = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerMeltdowns.mp4",
    durationSec = 15,
    baseViews = 11_800,
    baseLikes = 385,
    baseDislikes = 11,
    accentStartArgb = 0xFFF59E0BL,
    accentEndArgb = 0xFFD946EFL,
    channelId = "ch_beat_cliplab",
    channelTitle = "Beat & Clip Lab",
    channelHandle = "@beat_cliplab",
    channelAvatarEmoji = "🎵",
    isChannelVerified = true,
  ),
)

fun formatVideoDurationSec(totalSeconds: Int): String {
  val safe = totalSeconds.coerceAtLeast(0)
  val hours = safe / 3600
  val mins = (safe % 3600) / 60
  val secs = safe % 60
  return if (hours > 0) {
    String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
  } else {
    String.format(Locale.US, "%d:%02d", mins, secs)
  }
}

fun formatCompactCounter(count: Int): String {
  val safe = count.coerceAtLeast(0)
  return when {
    safe >= 1_000_000 -> String.format(Locale.US, "%.1fM", safe / 1_000_000f)
    safe >= 1_000 -> String.format(Locale.US, "%.1fK", safe / 1_000f)
    else -> safe.toString()
  }
}
