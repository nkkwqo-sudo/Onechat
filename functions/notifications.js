"use strict";

const MAX_TOKENS_PER_BATCH = 500;
const INVALID_TOKEN_CODES = new Set([
  "messaging/registration-token-not-registered",
  "messaging/invalid-registration-token",
]);

function str(val) {
  return typeof val === "string" ? val.trim() : "";
}

function sanitizeNotificationPreview(msg) {
  if (!msg || typeof msg !== "object") return "Новое сообщение";
  const type = str(msg.messageType).toUpperCase();
  if (type === "STICKER") return "✨ Стикер";
  if (type === "VOICE") return "🎤 Голосовое сообщение";
  if (type === "VIDEO_NOTE") return "🎥 Видеокружок";
  if (type === "IMAGE") {
    const mime = str(msg.mediaMimeType).toLowerCase();
    const file = str(msg.mediaFileName).toLowerCase();
    return mime === "image/gif" || file.endsWith(".gif") ? "🎞 GIF" : "📷 Фотография";
  }
  if (type === "VIDEO") return "🎬 Видео";
  if (type === "POLL") {
    const q = str(msg.pollQuestion);
    return q ? `📊 Опрос: ${q.slice(0, 80)}` : "📊 Опрос";
  }
  if (type === "FILE") {
    const name = str(msg.mediaFileName);
    return name ? `📎 Файл: ${name.slice(0, 60)}` : "📎 Документ";
  }
  if (msg.encrypted === true) {
    return "🔒 Новое сообщение";
  }
  const rawText = str(msg.ciphertext);
  if (!rawText || rawText.startsWith("E2EE:")) {
    return "🔒 Новое сообщение";
  }
  return rawText.slice(0, 140);
}

function extractRecipientTokens(deviceDocs) {
  if (!Array.isArray(deviceDocs)) return [];
  const seen = new Set();
  const refs = [];
  const tokens = [];

  for (const doc of deviceDocs) {
    if (!doc) continue;
    const data = typeof doc.data === "function" ? doc.data() : doc;
    const token = str(data && data.token);
    if (token.length < 16 || seen.has(token)) continue;
    seen.add(token);
    tokens.push(token);
    refs.push(doc.ref || null);
  }
  return { tokens, refs };
}

function chunkItems(items, size = MAX_TOKENS_PER_BATCH) {
  if (!Array.isArray(items) || items.length === 0) return [];
  const out = [];
  for (let i = 0; i < items.length; i += size) {
    out.push(items.slice(i, i + size));
  }
  return out;
}

function buildMessagePushMulticast({
  tokens,
  chatId,
  chatTitle,
  senderName,
  messageId,
  preview,
  senderUid,
}) {
  const cleanTitle = str(chatTitle) || str(senderName) || "Notechat";
  const cleanSender = str(senderName);
  const cleanPreview = str(preview) || "Новое сообщение";
  const bodyLine =
    cleanSender && cleanSender !== cleanTitle
      ? `${cleanSender}: ${cleanPreview}`
      : cleanPreview;

  return {
    tokens,
    notification: {
      title: cleanTitle,
      body: bodyLine,
    },
    android: {
      priority: "high",
      notification: {
        channelId: "nova_messages_channel",
        tag: `chat_${str(chatId)}`,
      },
    },
    data: {
      type: "MESSAGE",
      chatId: str(chatId),
      open_chat_id: str(chatId),
      chatTitle: cleanTitle,
      senderName: cleanSender,
      senderUid: str(senderUid),
      messageId: str(messageId),
      preview: cleanPreview,
    },
  };
}

function buildCallPushMulticast({
  tokens,
  callId,
  callerName,
  callType,
  callerUid,
}) {
  const cleanCaller = str(callerName) || "Абонент Notechat";
  const cleanType = str(callType).toUpperCase() === "VIDEO" ? "VIDEO" : "VOICE";
  const label = cleanType === "VIDEO" ? "Входящий видеозвонок" : "Входящий аудиозвонок";

  return {
    tokens,
    notification: {
      title: cleanCaller,
      body: label,
    },
    android: {
      priority: "high",
      notification: {
        channelId: "nova_calls_channel",
        tag: `call_${str(callId)}`,
      },
    },
    data: {
      type: "CALL",
      callId: str(callId),
      call_id: str(callId),
      callerName: cleanCaller,
      callType: cleanType,
      callerUid: str(callerUid),
    },
  };
}

function buildAppUpdatePushMulticast({
  tokens,
  releaseId,
  versionCode,
  versionName,
  title,
  changelog,
  releaseUrl,
  isMandatory,
}) {
  const vn = str(versionName) || String(versionCode || "1.0");
  const cleanTitle = str(title) || `Доступно обновление Notechat ${vn}`;
  const cleanBody = str(changelog) || "Вышла новая версия Notechat с улучшениями.";

  return {
    tokens,
    notification: {
      title: cleanTitle,
      body: cleanBody.slice(0, 180),
    },
    android: {
      priority: "high",
      notification: {
        channelId: "nova_updates_channel",
        tag: "notechat_app_update",
      },
    },
    data: {
      type: "APP_UPDATE",
      open_updates_dialog: "true",
      releaseId: str(releaseId) || `rel_${versionCode || 0}`,
      versionCode: String(Number(versionCode) || 0),
      versionName: vn,
      title: cleanTitle,
      changelog: cleanBody,
      releaseUrl: str(releaseUrl),
      isMandatory: isMandatory ? "true" : "false",
    },
  };
}

function collectInvalidTokenRefs(batchRefs, sendResponse) {
  if (!sendResponse || !Array.isArray(sendResponse.responses) || !Array.isArray(batchRefs)) {
    return [];
  }
  const staleRefs = [];
  sendResponse.responses.forEach((resp, idx) => {
    if (!resp || resp.success) return;
    const code = resp.error && resp.error.code;
    if (INVALID_TOKEN_CODES.has(code) && batchRefs[idx]) {
      staleRefs.push(batchRefs[idx]);
    }
  });
  return staleRefs;
}

module.exports = {
  MAX_TOKENS_PER_BATCH,
  INVALID_TOKEN_CODES,
  sanitizeNotificationPreview,
  extractRecipientTokens,
  chunkItems,
  buildMessagePushMulticast,
  buildCallPushMulticast,
  buildAppUpdatePushMulticast,
  collectInvalidTokenRefs,
};
