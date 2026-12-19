package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DeepCobalt
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.NovaCyan
import kotlinx.coroutines.delay

private data class FeatureShowcaseItem(
  val title: String,
  val badge: String,
  val implementation: String,
  val whyGood: String,
  val icon: ImageVector,
  val accent: Color,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeaturesShowcaseScreen(
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val features = remember {
    listOf(
      FeatureShowcaseItem(
        title = "Сквозное шифрование (E2EE)",
        badge = "AES-256-GCM + ECDH P-256",
        implementation = "Ключевые пары EC P-256 создаются на устройстве, общие ключи выводятся через HKDF-SHA256, а каждое сообщение, фото и голосовое шифруется до отправки.",
        whyGood = "Даже при перехвате данных в облаке переписка остаётся конфиденциальной.",
        icon = Icons.Filled.Shield,
        accent = Color(0xFF10B981),
      ),
      FeatureShowcaseItem(
        title = "Статусы доставки и прочтения",
        badge = "Firestore Realtime + Offline",
        implementation = "Каждый объект сообщения в Firestore хранит deliveryStatus (Отправлено / Доставлено / Прочитано) и список readBy. Оффлайн-очередь автоматически синхронизируется при подключении.",
        whyGood = "Вы сразу видите, когда сообщение отправлено оффлайн, доставлено на сервер и прочитано собеседником.",
        icon = Icons.Filled.CloudOff,
        accent = Color(0xFF06B6D4),
      ),
      FeatureShowcaseItem(
        title = "Умный бот SpeakAI",
        badge = "OpenAI • ChatGPT",
        implementation = "Потоковая генерация ответов через ChatGPT API (SSE streaming) с анализом текста, фото и расшифровкой голосовых сообщений Whisper в отдельной вкладке.",
        whyGood = "Быстрые ответы на базе ChatGPT, поддержка изображений и безопасное хранение ключа в Secrets.",
        icon = Icons.Filled.AutoAwesome,
        accent = Color(0xFF6366F1),
      ),
      FeatureShowcaseItem(
        title = "Личные чаты, Группы и Каналы",
        badge = "Приглашения • 28+ Реакций • Комментарии",
        implementation = "Личные переписки, групповые чаты с добавлением новых участников, публичные каналы, расширенная панель из 28 реакций и ветки комментариев.",
        whyGood = "Удобно для личного общения, командной работы и авторских каналов в одном приложении.",
        icon = Icons.Filled.Forum,
        accent = Color(0xFFEC4899),
      ),
      FeatureShowcaseItem(
        title = "Кастомизация чатов и стикеры",
        badge = "Темы чатов • 20+ стикеров",
        implementation = "Гибкое оформление каждого чата (обои, цвета и форма пузырей, масштаб шрифта), сохранение в облаке, загрузка аватаров и 4 стикер-пака.",
        whyGood = "Настраивайте атмосферу каждого диалога под себя без потери производительности и плавности прокрутки.",
        icon = Icons.Filled.EmojiEmotions,
        accent = Color(0xFF8B5CF6),
      ),
      FeatureShowcaseItem(
        title = "Статусы, Уведомления и Код-пароль",
        badge = "Приватность и Google Sign-In",
        implementation = "Быстрый вход через аккаунт Google, статусы «В сети», «Не беспокоить» и «Невидимка», настройки звука для каждого чата и защита PIN-кодом.",
        whyGood = "Чистая авторизация без лишних шагов и полный контроль над приватностью.",
        icon = Icons.Filled.NotificationsActive,
        accent = Color(0xFFF59E0B),
      ),
      FeatureShowcaseItem(
        title = "Защищённая консоль и модерация",
        badge = "2 режима • Пароль доступа • Написать / Блок / Репорт",
        implementation = "Первый режим доступен всем пользователям, а второй открывается после верификации паролем. Нажатие на профиль открывает быстрые действия.",
        whyGood = "Быстрый переход к личному чату, блокировка нежелательных контактов и отправка жалоб.",
        icon = Icons.Filled.AdminPanelSettings,
        accent = Color(0xFF14B8A6),
      ),
      FeatureShowcaseItem(
        title = "Оптимизация под все Android OS",
        badge = "API 24 – API 36 • Adaptive",
        implementation = "Плавная виртуализированная прокрутка, Edge-to-Edge, адаптивная сетка для смартфонов и планшетов и тёмная тема.",
        whyGood = "Быстрый отклик без лагов при длинных переписках на любом Android-устройстве.",
        icon = Icons.Filled.PhoneAndroid,
        accent = Color(0xFF0EA5E9),
      ),
    )
  }

  var visibleCount by remember { mutableIntStateOf(0) }
  var replayCounter by remember { mutableIntStateOf(0) }

  LaunchedEffect(replayCounter) {
    visibleCount = 0
    for (i in 1..features.size) {
      delay(120L)
      visibleCount = i
    }
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text("Функции и архитектура Notechat") },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("features_back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
          }
        },
      )
    },
  ) { innerPadding ->
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .navigationBarsPadding(),
      contentAlignment = Alignment.TopCenter,
    ) {
      val isWideGrid = maxWidth >= 700.dp
      val containerMaxWidth = if (isWideGrid) 920.dp else 720.dp
      val listState = rememberLazyListState()
      val pairedFeatures = remember(features) { features.chunked(2) }

      LazyColumn(
        state = listState,
        modifier = Modifier
          .widthIn(max = containerMaxWidth)
          .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        item(key = "features_hero_banner", contentType = "HERO") {
          Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .background(
                  Brush.linearGradient(listOf(DeepCobalt, ElectricIndigo, NovaCyan)),
                )
                .padding(20.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Почему именно Notechat?",
                  style = MaterialTheme.typography.headlineSmall,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                )
              }
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = "Notechat сочетает скорость реального времени Firebase, криптографическую защиту E2EE, самоуничтожающиеся сообщения, облачный бэкап и встроенный ИИ SpeakAI на базе ChatGPT.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.92f),
              )
              Spacer(modifier = Modifier.height(12.dp))
              Button(
                onClick = { replayCounter++ },
                modifier = Modifier.testTag("replay_features_animation_button"),
              ) {
                Text("Повторить анимацию появления")
              }
            }
          }
        }

        if (isWideGrid) {
          itemsIndexed(
            items = pairedFeatures,
            key = { pairIdx, _ -> "feature_pair_$pairIdx" },
            contentType = { _, _ -> "FEATURE_PAIR" },
          ) { pairIdx, pair ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              pair.forEachIndexed { colIdx, item ->
                val index = pairIdx * 2 + colIdx
                Box(modifier = Modifier.weight(1f)) {
                  FeatureShowcaseAnimatedCard(
                    item = item,
                    index = index,
                    visibleCount = visibleCount,
                    replayCounter = replayCounter,
                  )
                }
              }
              if (pair.size == 1) {
                Spacer(modifier = Modifier.weight(1f))
              }
            }
          }
        } else {
          itemsIndexed(
            items = features,
            key = { index, item -> "feature_${index}_${item.title}" },
            contentType = { _, _ -> "FEATURE_CARD" },
          ) { index, item ->
            FeatureShowcaseAnimatedCard(
              item = item,
              index = index,
              visibleCount = visibleCount,
              replayCounter = replayCounter,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun FeatureShowcaseAnimatedCard(
  item: FeatureShowcaseItem,
  index: Int,
  visibleCount: Int,
  replayCounter: Int,
) {
  var visible by remember(replayCounter, index) { mutableStateOf(false) }
  LaunchedEffect(visibleCount) {
    if (index < visibleCount) visible = true
  }

  AnimatedVisibility(
    visible = visible,
    enter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
      slideInVertically(
        initialOffsetY = { it / 3 },
        animationSpec = spring(
          dampingRatio = Spring.DampingRatioLowBouncy,
          stiffness = Spring.StiffnessMediumLow,
        ),
      ),
  ) {
    Card(
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(16.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier = Modifier
              .size(44.dp)
              .clip(CircleShape)
              .background(item.accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = item.icon,
              contentDescription = item.title,
              tint = item.accent,
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = item.title,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Surface(
              color = item.accent.copy(alpha = 0.14f),
              shape = RoundedCornerShape(8.dp),
            ) {
              Text(
                text = item.badge,
                style = MaterialTheme.typography.labelSmall,
                color = item.accent,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = "Как реализовано: ${item.implementation}",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Top) {
          Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp).padding(top = 2.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Преимущество: ${item.whyGood}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}
