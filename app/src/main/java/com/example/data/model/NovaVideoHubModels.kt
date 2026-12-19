package com.example.data.model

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
  val baseLikes: Int = 0,
  val baseDislikes: Int = 0,
  val accentStartArgb: Long = 0xFF0EA5E9L,
  val accentEndArgb: Long = 0xFF6366F1L,
  val createdAtMs: Long = 0L,
  val isUserUploaded: Boolean = false,
)

val VIDEO_HUB_CATEGORIES = listOf("Все", "Анимация", "Приключения", "Музыка", "Мои")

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
    baseLikes = 1284,
    baseDislikes = 24,
    accentStartArgb = 0xFF10B981L,
    accentEndArgb = 0xFF0284C7L,
  ),
  NovaVideoItem(
    id = "builtin_reg_elephants_dream",
    title = "Сон слонов",
    description = "Атмосферная фантастическая история о двух героях внутри огромного сюрреалистичного механизма.",
    author = "Orange Studio",
    category = "Анимация",
    kind = NovaVideoKind.REGULAR,
    mediaUrlOrPath = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
    durationSec = 653,
    baseLikes = 842,
    baseDislikes = 31,
    accentStartArgb = 0xFF6366F1L,
    accentEndArgb = 0xFF9333EAL,
  ),
  NovaVideoItem(
    id = "builtin_reg_sintel",
    title = "Синтел: Поиск дракона",
    description = "Эпическое приключение отважной девушки в поисках пропавшего маленького дракона.",
    author = "Durian Project",
    category = "Приключения",
    kind = NovaVideoKind.REGULAR,
    mediaUrlOrPath = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
    durationSec = 888,
    baseLikes = 2150,
    baseDislikes = 45,
    accentStartArgb = 0xFFF97316L,
    accentEndArgb = 0xFFDC2626L,
  ),
  NovaVideoItem(
    id = "builtin_reg_tears_of_steel",
    title = "Слёзы стали",
    description = "Научно-фантастическая короткометражка с кинематографичными спецэффектами и динамичным монтажом.",
    author = "Mango Open Movie",
    category = "Приключения",
    kind = NovaVideoKind.REGULAR,
    mediaUrlOrPath = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
    durationSec = 734,
    baseLikes = 1620,
    baseDislikes = 38,
    accentStartArgb = 0xFF06B6D4L,
    accentEndArgb = 0xFF1D4ED8L,
  ),
  NovaVideoItem(
    id = "builtin_reg_subaru_drive",
    title = "Драйв по городу и горам",
    description = "Живописный заезд под ритмичный саундтрек — асфальт, пыльные трассы и виды на природу.",
    author = "Drive Vibes",
    category = "Музыка",
    kind = NovaVideoKind.REGULAR,
    mediaUrlOrPath = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/SubaruOutbackOnStreetAndDirt.mp4",
    durationSec = 594,
    baseLikes = 615,
    baseDislikes = 19,
    accentStartArgb = 0xFFEC4899L,
    accentEndArgb = 0xFF7C3AEDL,
  ),
  NovaVideoItem(
    id = "builtin_short_blazes",
    title = "Огненный закат",
    description = "Короткий яркий ролик с динамичным светом и энергичной подачей.",
    author = "Nova Shorts",
    category = "Приключения",
    kind = NovaVideoKind.SHORT,
    mediaUrlOrPath = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
    durationSec = 15,
    baseLikes = 432,
    baseDislikes = 12,
    accentStartArgb = 0xFFEA580CL,
    accentEndArgb = 0xFFE11D48L,
  ),
  NovaVideoItem(
    id = "builtin_short_escapes",
    title = "Быстрый побег",
    description = "Свежий импульс путешествий и лёгкого настроения на 15 секунд.",
    author = "Travel Clip",
    category = "Приключения",
    kind = NovaVideoKind.SHORT,
    mediaUrlOrPath = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4",
    durationSec = 15,
    baseLikes = 518,
    baseDislikes = 9,
    accentStartArgb = 0xFF0891B2L,
    accentEndArgb = 0xFF0D9488L,
  ),
  NovaVideoItem(
    id = "builtin_short_fun",
    title = "Момент веселья",
    description = "Бодрый короткий клип с позитивным ритмом и яркой графикой.",
    author = "Beat Cut",
    category = "Музыка",
    kind = NovaVideoKind.SHORT,
    mediaUrlOrPath = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerFun.mp4",
    durationSec = 60,
    baseLikes = 790,
    baseDislikes = 18,
    accentStartArgb = 0xFF8B5CF6L,
    accentEndArgb = 0xFFEC4899L,
  ),
  NovaVideoItem(
    id = "builtin_short_joyrides",
    title = "Ночной драйв",
    description = "Плавный короткий заезд с атмосферой вечера и хорошей музыки.",
    author = "Night Pulse",
    category = "Музыка",
    kind = NovaVideoKind.SHORT,
    mediaUrlOrPath = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerJoyrides.mp4",
    durationSec = 15,
    baseLikes = 640,
    baseDislikes = 14,
    accentStartArgb = 0xFF2563EBL,
    accentEndArgb = 0xFF06B6D4L,
  ),
  NovaVideoItem(
    id = "builtin_short_meltdowns",
    title = "Яркий финал",
    description = "Динамичный анимированный ролик для короткой паузы в ленте.",
    author = "Clip Lab",
    category = "Анимация",
    kind = NovaVideoKind.SHORT,
    mediaUrlOrPath = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerMeltdowns.mp4",
    durationSec = 15,
    baseLikes = 385,
    baseDislikes = 11,
    accentStartArgb = 0xFFF59E0BL,
    accentEndArgb = 0xFFD946EFL,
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
